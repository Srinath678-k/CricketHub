package com.crickethub;

import com.crickethub.dto.OtpDtos;
import com.crickethub.entity.OtpChallenge;
import com.crickethub.entity.OtpPurpose;
import com.crickethub.entity.Role;
import com.crickethub.entity.User;
import com.crickethub.repository.OtpChallengeRepository;
import com.crickethub.repository.UserRepository;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.time.Instant;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.cookie;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class Phase19MobileOtpAuthTests {

    @Autowired private MockMvc mockMvc;
    @Autowired private ObjectMapper objectMapper;
    @Autowired private UserRepository userRepository;
    @Autowired private OtpChallengeRepository otpChallengeRepository;
    @Autowired private PasswordEncoder passwordEncoder;

    private String uniqueMobile(int suffix) {
        long tail = (System.nanoTime() + suffix) % 100000000L;
        return String.format("98%08d", Math.abs(tail));
    }

    @Test
    void fullOtpRegistrationLoginSessionAndSecurityLifecycle() throws Exception {
        String mobile = uniqueMobile(1);
        String e164 = "+91" + mobile;
        String username = "otp_user_" + System.nanoTime();

        // 1. Request registration OTP (optional email omitted)
        var reqReg = new OtpDtos.RequestRegistrationOtpRequest(
            "Rohit Sharma",
            username,
            "+91",
            mobile,
            null,
            null,
            true
        );

        MvcResult regDispatch = mockMvc.perform(post("/api/auth/otp/request-registration")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(reqReg)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data.devMode").value(true))
            .andExpect(jsonPath("$.data.developmentOtp").isNotEmpty())
            .andExpect(jsonPath("$.data.normalizedPhone").value(e164))
            .andReturn();

        String devOtp = objectMapper.readTree(regDispatch.getResponse().getContentAsString())
            .path("data").path("developmentOtp").asText();
        assertEquals(6, devOtp.length());
        assertNotEquals("123456", devOtp);

        // User must NOT exist before OTP verification succeeds
        assertFalse(userRepository.existsByPhone(e164));

        // 2. Resend cooldown (within 60s) -> 429
        mockMvc.perform(post("/api/auth/otp/request-registration")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(reqReg)))
            .andExpect(status().isTooManyRequests());

        // 3. Invalid OTP -> 401
        mockMvc.perform(post("/api/auth/otp/verify-registration")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(
                    new OtpDtos.VerifyRegistrationOtpRequest("+91", mobile, null, "000000")
                )))
            .andExpect(status().isUnauthorized());

        // 4. Verify registration OTP -> 201 + JWT + HttpOnly cookie
        MvcResult regVerify = mockMvc.perform(post("/api/auth/otp/verify-registration")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(
                    new OtpDtos.VerifyRegistrationOtpRequest("+91", mobile, null, devOtp)
                )))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.data.accessToken").isNotEmpty())
            .andExpect(jsonPath("$.data.user.username").value(username))
            .andExpect(cookie().exists("crickethub_token"))
            .andReturn();

        User createdUser = userRepository.findByPhone(e164).orElseThrow();
        assertTrue(createdUser.isPhoneVerified());
        assertNotNull(createdUser.getTermsAcceptedAt());

        // 5. OTP reuse prevented -> 401
        mockMvc.perform(post("/api/auth/otp/verify-registration")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(
                    new OtpDtos.VerifyRegistrationOtpRequest("+91", mobile, null, devOtp)
                )))
            .andExpect(status().isUnauthorized());

        // 6. Duplicate mobile & duplicate username blocked -> 409
        mockMvc.perform(post("/api/auth/otp/request-registration")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(
                    new OtpDtos.RequestRegistrationOtpRequest(
                        "Dup Phone", "other_" + System.nanoTime(), "+91", mobile, null, null, true
                    )
                )))
            .andExpect(status().isConflict());

        mockMvc.perform(post("/api/auth/otp/request-registration")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(
                    new OtpDtos.RequestRegistrationOtpRequest(
                        "Dup User", username, "+91", uniqueMobile(2), null, null, true
                    )
                )))
            .andExpect(status().isConflict());

        // 7. Unknown phone login request -> generic 200 without developmentOtp
        mockMvc.perform(post("/api/auth/otp/request-login")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(
                    new OtpDtos.RequestLoginOtpRequest("+91", uniqueMobile(3), null)
                )))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data.developmentOtp").isEmpty());

        // 8. Known phone login OTP request + verify
        MvcResult loginDispatch = mockMvc.perform(post("/api/auth/otp/request-login")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(
                    new OtpDtos.RequestLoginOtpRequest("+91", mobile, null)
                )))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data.developmentOtp").isNotEmpty())
            .andReturn();

        String loginOtp = objectMapper.readTree(loginDispatch.getResponse().getContentAsString())
            .path("data").path("developmentOtp").asText();

        MvcResult loginVerify = mockMvc.perform(post("/api/auth/otp/verify-login")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(
                    new OtpDtos.VerifyLoginOtpRequest("+91", mobile, null, loginOtp)
                )))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data.accessToken").isNotEmpty())
            .andReturn();

        String token = objectMapper.readTree(loginVerify.getResponse().getContentAsString())
            .path("data").path("accessToken").asText();

        // 9. Session refresh (/api/auth/me) & RBAC (/api/admin/overview -> 403)
        mockMvc.perform(get("/api/auth/me").header("Authorization", "Bearer " + token))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data.username").value(username));

        mockMvc.perform(get("/api/admin/overview").header("Authorization", "Bearer " + token))
            .andExpect(status().isForbidden());

        // 10. Logout revokes token -> 401
        mockMvc.perform(post("/api/auth/logout").header("Authorization", "Bearer " + token))
            .andExpect(status().isOk());

        mockMvc.perform(get("/api/auth/me").header("Authorization", "Bearer " + token))
            .andExpect(status().isUnauthorized());
    }

    @Test
    void otpAttemptLimitAndExpiryEnforcement() throws Exception {
        String mobile = uniqueMobile(4);
        String e164 = "+91" + mobile;

        mockMvc.perform(post("/api/auth/otp/request-registration")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(
                    new OtpDtos.RequestRegistrationOtpRequest(
                        "Attempt Tester", "attempt_" + System.nanoTime(), "+91", mobile, null, null, true
                    )
                )))
            .andExpect(status().isOk());

        // 5 wrong attempts exhaust challenge
        for (int i = 0; i < 5; i++) {
            mockMvc.perform(post("/api/auth/otp/verify-registration")
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(objectMapper.writeValueAsString(
                        new OtpDtos.VerifyRegistrationOtpRequest("+91", mobile, null, "999999")
                    )))
                .andExpect(status().isUnauthorized());
        }

        OtpChallenge exhausted = otpChallengeRepository
            .findTopByPhoneAndPurposeOrderByCreatedAtDesc(e164, OtpPurpose.REGISTRATION)
            .orElseThrow();
        assertTrue(exhausted.isConsumed());
        assertEquals(5, exhausted.getAttempts());

        // Expired challenge rejected
        String mobileExp = uniqueMobile(5);
        String e164Exp = "+91" + mobileExp;
        mockMvc.perform(post("/api/auth/otp/request-registration")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(
                    new OtpDtos.RequestRegistrationOtpRequest(
                        "Expiry Tester", "expiry_" + System.nanoTime(), "+91", mobileExp, null, null, true
                    )
                )))
            .andExpect(status().isOk());

        OtpChallenge expChallenge = otpChallengeRepository
            .findTopByPhoneAndPurposeAndConsumedFalseOrderByCreatedAtDesc(e164Exp, OtpPurpose.REGISTRATION)
            .orElseThrow();
        expChallenge.setExpiresAt(Instant.now().minusSeconds(10));
        otpChallengeRepository.save(expChallenge);

        mockMvc.perform(post("/api/auth/otp/verify-registration")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(
                    new OtpDtos.VerifyRegistrationOtpRequest("+91", mobileExp, null, "111111")
                )))
            .andExpect(status().isUnauthorized());
    }

    @Test
    void existingAccountMigrationRequiresExistingCredentialsAndOtp() throws Exception {
        String email = "legacy_" + System.nanoTime() + "@crickethub.test";
        User legacy = new User();
        legacy.setFullName("Legacy Captain");
        legacy.setUsername("legacy_" + System.nanoTime());
        legacy.setEmail(email);
        legacy.setPasswordHash(passwordEncoder.encode("LegacyPass123!"));
        legacy.setAccountRole(Role.CAPTAIN);
        legacy.setActive(true);
        userRepository.save(legacy);

        String mobile = uniqueMobile(6);

        // Wrong password rejected -> 401
        mockMvc.perform(post("/api/auth/migration/request-otp")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(
                    new OtpDtos.RequestMigrationOtpRequest(email, "WrongPass", "+91", mobile, null)
                )))
            .andExpect(status().isUnauthorized());

        // Valid credentials -> OTP issued
        MvcResult dispatch = mockMvc.perform(post("/api/auth/migration/request-otp")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(
                    new OtpDtos.RequestMigrationOtpRequest(email, "LegacyPass123!", "+91", mobile, null)
                )))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data.developmentOtp").isNotEmpty())
            .andReturn();

        JsonNode node = objectMapper.readTree(dispatch.getResponse().getContentAsString());
        String otp = node.path("data").path("developmentOtp").asText();

        // Verify migration -> preserves ID and Role.CAPTAIN, sets phoneVerified=true
        mockMvc.perform(post("/api/auth/migration/verify-otp")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(
                    new OtpDtos.VerifyMigrationOtpRequest(email, "LegacyPass123!", "+91", mobile, null, otp)
                )))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data.accessToken").isNotEmpty())
            .andExpect(jsonPath("$.data.user.accountRole").value("CAPTAIN"));

        User migrated = userRepository.findById(legacy.getId()).orElseThrow();
        assertEquals("+91" + mobile, migrated.getPhone());
        assertTrue(migrated.isPhoneVerified());
    }

    @Test
    void prodProfileNeverExposesDevelopmentOtp() {
        var prodEnv = new org.springframework.mock.env.MockEnvironment();
        prodEnv.setActiveProfiles("prod");
        var provider = new com.crickethub.service.DevelopmentOtpDeliveryProvider(true, prodEnv);
        assertFalse(provider.isDevelopmentMode());
        var result = provider.sendOtp("+919876543210", "654321", OtpPurpose.LOGIN);
        assertFalse(result.developmentMode());
        assertTrue(result.developmentOtp() == null);
    }
}

package com.crickethub;

import com.crickethub.entity.Role;
import com.crickethub.entity.User;
import com.crickethub.repository.UserRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class Phase38HardeningTests {

    @Autowired private MockMvc mockMvc;
    @Autowired private UserRepository userRepository;
    @Autowired private ObjectMapper objectMapper;

    @Test
    void spoofedXForwardedForCannotBypassOtpIpRateLimit() throws Exception {
        // Direct client (remoteAddr = 10.38.0.1, not in trustedProxies) spoofs a different X-Forwarded-For every call.
        // IP limit is 15 per 900s; the 16th request must still be rejected with 429 Too Many Requests.
        for (int i = 0; i < 15; i++) {
            String phone = String.format("980000%04d", i);
            mockMvc.perform(post("/api/auth/otp/request-login")
                    .with(req -> {
                        req.setRemoteAddr("10.38.0.1");
                        return req;
                    })
                    .header("X-Forwarded-For", "198.51.100." + (i + 1))
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(objectMapper.writeValueAsString(Map.of(
                        "countryCode", "+91",
                        "mobileNumber", phone
                    ))))
                .andExpect(status().isOk());
        }

        mockMvc.perform(post("/api/auth/otp/request-login")
                .with(req -> {
                    req.setRemoteAddr("10.38.0.1");
                    return req;
                })
                .header("X-Forwarded-For", "203.0.113.99")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(Map.of(
                    "countryCode", "+91",
                    "mobileNumber", "9800009999"
                ))))
            .andExpect(status().isTooManyRequests());
    }

    @Test
    void findByIdentifierMatchesPhoneEmailAndUsernameInSingleQuery() {
        User u = new User();
        u.setFullName("Identifier User");
        u.setUsername("id_user_38");
        u.setEmail("id_user_38@crickethub.test");
        u.setPhone("+919876500038");
        u.setPasswordHash("hashed");
        u.setAccountRole(Role.PLAYER);
        u.setActive(true);
        userRepository.save(u);

        assertEquals(u.getId(), userRepository.findByIdentifier("+919876500038").orElseThrow().getId());
        assertEquals(u.getId(), userRepository.findByIdentifier("ID_USER_38@crickethub.test").orElseThrow().getId());
        assertEquals(u.getId(), userRepository.findByIdentifier("ID_USER_38").orElseThrow().getId());
        assertTrue(userRepository.findByIdentifier("  ").isEmpty());
    }
}

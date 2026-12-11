package com.crickethub;

import com.crickethub.config.AdminDataSeeder;
import com.crickethub.dto.UserSummaryDto;
import com.crickethub.entity.Role;
import com.crickethub.entity.User;
import com.crickethub.exception.GlobalExceptionHandler;
import com.crickethub.repository.UserRepository;
import com.crickethub.service.AdminService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.mapping.PropertyReferenceException;
import org.springframework.data.util.TypeInformation;
import org.springframework.http.MediaType;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MaxUploadSizeExceededException;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class SecurityAndAdminTests {

    @Autowired private MockMvc mockMvc;
    @Autowired private UserRepository userRepository;
    @Autowired private AdminService adminService;
    @Autowired private GlobalExceptionHandler globalExceptionHandler;
    @Autowired private PasswordEncoder passwordEncoder;

    private User legacyUser;

    @BeforeEach
    void setUp() {
        legacyUser = new User();
        legacyUser.setFullName("Legacy Player");
        legacyUser.setUsername("legacy_player_32");
        legacyUser.setEmail(null);
        legacyUser.setPhone("+919876543210");
        legacyUser.setPasswordHash("hashed");
        legacyUser.setAccountRole(Role.PLAYER);
        legacyUser = userRepository.save(legacyUser);
    }

    @Test
    @WithMockUser(username = "player1@crickethub.test", roles = {"PLAYER"})
    void getAllUsersForbiddenForNonAdmin() throws Exception {
        mockMvc.perform(get("/api/users"))
            .andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(username = "admin@crickethub.test", roles = {"ADMIN"})
    void getAllUsersAllowedForAdmin() throws Exception {
        mockMvc.perform(get("/api/users"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.success").value(true));
    }

    @Test
    void adminServiceGetUsersHandlesNullEmailSafely() {
        List<UserSummaryDto> all = adminService.getUsers("legacy_player_32");
        assertEquals(1, all.size());
        assertEquals("legacy_player_32", all.get(0).username());

        List<UserSummaryDto> unmatched = adminService.getUsers("nonexistent_query_xyz");
        assertTrue(unmatched.isEmpty());
    }

    @Test
    @WithMockUser(username = "admin@crickethub.test", roles = {"ADMIN"})
    void adminStatusAndRoleRejectMissingOrInvalidBodies() throws Exception {
        // Missing active field must be rejected with 400 rather than defaulting to false
        mockMvc.perform(put("/api/admin/users/" + legacyUser.getId() + "/status")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{}"))
            .andExpect(status().isBadRequest());

        // Null role must be rejected with 400
        mockMvc.perform(put("/api/admin/users/" + legacyUser.getId() + "/role")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"role\": null}"))
            .andExpect(status().isBadRequest());

        // Invalid role enum must be rejected with 400
        mockMvc.perform(put("/api/admin/users/" + legacyUser.getId() + "/role")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"role\": \"SUPERUSER\"}"))
            .andExpect(status().isBadRequest());

        // Malformed JSON must be rejected with 400
        mockMvc.perform(put("/api/admin/users/" + legacyUser.getId() + "/status")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{bad-json"))
            .andExpect(status().isBadRequest());

        // Valid status & role updates still work
        mockMvc.perform(put("/api/admin/users/" + legacyUser.getId() + "/status")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"active\": false}"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data.active").value(false));

        mockMvc.perform(put("/api/admin/users/" + legacyUser.getId() + "/role")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"role\": \"CAPTAIN\"}"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data.accountRole").value("CAPTAIN"));
    }

    @Test
    void globalExceptionHandlerMapsIntegritySortReadableAndUploadExceptions() {
        var conflict = globalExceptionHandler.handleDataIntegrityViolation(
            new DataIntegrityViolationException("SQL constraint detail")
        );
        assertEquals(409, conflict.getStatusCode().value());

        var badSort = globalExceptionHandler.handlePropertyReference(
            new PropertyReferenceException("invalidField", TypeInformation.of(User.class), List.of())
        );
        assertEquals(400, badSort.getStatusCode().value());

        var unreadable = globalExceptionHandler.handleUnreadableMessage(
            new HttpMessageNotReadableException("bad json")
        );
        assertEquals(400, unreadable.getStatusCode().value());

        var tooLarge = globalExceptionHandler.handleMaxUploadSize(
            new MaxUploadSizeExceededException(2_097_152L)
        );
        assertEquals(413, tooLarge.getStatusCode().value());
    }

    @Test
    void adminDataSeederIsIdempotentAcrossEmailAndUsernameDuplicates() {
        long beforeCount = userRepository.count();
        String initialEmail = "admin_seed_1@crickethub.test";
        AdminDataSeeder seeder1 = new AdminDataSeeder(
            userRepository,
            passwordEncoder,
            initialEmail,
            "StrongAdminPass@123"
        );
        seeder1.run(null);
        assertEquals(beforeCount + 1, userRepository.count());

        User seeded = userRepository.findByEmailIgnoreCase(initialEmail).orElseThrow();
        String originalHash = seeded.getPasswordHash();

        // Repeated restart with same email must not duplicate or overwrite password
        AdminDataSeeder seederRepeat = new AdminDataSeeder(
            userRepository,
            passwordEncoder,
            initialEmail,
            "DifferentPassword@999"
        );
        seederRepeat.run(null);
        assertEquals(beforeCount + 1, userRepository.count());
        assertEquals(originalHash, userRepository.findByEmailIgnoreCase(initialEmail).orElseThrow().getPasswordHash());

        // Restart with a DIFFERENT email when username "admin" already exists must not throw SQL 1062
        AdminDataSeeder seederDifferentEmail = new AdminDataSeeder(
            userRepository,
            passwordEncoder,
            "admin_seed_2@crickethub.test",
            "AnotherPassword@999"
        );
        seederDifferentEmail.run(null);
        assertEquals(beforeCount + 1, userRepository.count());
        assertTrue(userRepository.findByEmailIgnoreCase("admin_seed_2@crickethub.test").isEmpty());
        assertEquals(originalHash, userRepository.findByUsernameIgnoreCase("admin").orElseThrow().getPasswordHash());
    }
}

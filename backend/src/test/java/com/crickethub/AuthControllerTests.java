package com.crickethub;

import com.crickethub.dto.LoginRequest;
import com.crickethub.dto.RegisterRequest;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class AuthControllerTests {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    void fullAuthLifecycleAndTokenRevocation() throws Exception {
        String email = "phase9_" + System.currentTimeMillis() + "@crickethub.test";
        String username = "p9user_" + System.currentTimeMillis();

        RegisterRequest registerReq = new RegisterRequest(
            "Phase Nine Tester",
            username,
            email,
            "+61412345678",
            "StrongPass123",
            "StrongPass123"
        );

        // 1. Successful registration
        mockMvc.perform(post("/api/auth/register")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(registerReq)))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.success").value(true))
            .andExpect(jsonPath("$.data.email").value(email));

        // 2. Duplicate email registration
        RegisterRequest dupEmailReq = new RegisterRequest(
            "Other Name",
            "other_" + System.currentTimeMillis(),
            email,
            null,
            "StrongPass123",
            "StrongPass123"
        );
        mockMvc.perform(post("/api/auth/register")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(dupEmailReq)))
            .andExpect(status().isConflict());

        // 3. Duplicate username registration
        RegisterRequest dupUserReq = new RegisterRequest(
            "Other Name",
            username,
            "other_" + System.currentTimeMillis() + "@crickethub.test",
            null,
            "StrongPass123",
            "StrongPass123"
        );
        mockMvc.perform(post("/api/auth/register")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(dupUserReq)))
            .andExpect(status().isConflict());

        // 4. Invalid password login
        LoginRequest badLogin = new LoginRequest(email, "WrongPassword99");
        mockMvc.perform(post("/api/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(badLogin)))
            .andExpect(status().isUnauthorized());

        // 5. Successful login
        LoginRequest validLogin = new LoginRequest(email, "StrongPass123");
        MvcResult loginResult = mockMvc.perform(post("/api/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(validLogin)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data.accessToken").isNotEmpty())
            .andReturn();

        JsonNode root = objectMapper.readTree(loginResult.getResponse().getContentAsString());
        String token = root.path("data").path("accessToken").asText();

        // 6. Protected endpoint without token -> 401
        mockMvc.perform(get("/api/auth/me"))
            .andExpect(status().isUnauthorized());

        // 7. Protected endpoint with valid token -> 200
        mockMvc.perform(get("/api/auth/me")
                .header("Authorization", "Bearer " + token))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data.email").value(email));

        // 8. Invalid token -> 401
        mockMvc.perform(get("/api/auth/me")
                .header("Authorization", "Bearer invalid.jwt.token"))
            .andExpect(status().isUnauthorized());

        // 9. Logout revokes token -> subsequent call returns 401
        mockMvc.perform(post("/api/auth/logout")
                .header("Authorization", "Bearer " + token))
            .andExpect(status().isOk());

        mockMvc.perform(get("/api/auth/me")
                .header("Authorization", "Bearer " + token))
            .andExpect(status().isUnauthorized());
    }
}

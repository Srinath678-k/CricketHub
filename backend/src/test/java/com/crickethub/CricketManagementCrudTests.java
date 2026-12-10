package com.crickethub;

import com.crickethub.dto.TeamRequest;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class CricketManagementCrudTests {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    void publicReadAndRoleBasedCrudAuthorization() throws Exception {
        // Public GET endpoints succeed without authentication
        mockMvc.perform(get("/api/teams")).andExpect(status().isOk());
        mockMvc.perform(get("/api/players")).andExpect(status().isOk());
        mockMvc.perform(get("/api/matches")).andExpect(status().isOk());
        mockMvc.perform(get("/api/tournaments")).andExpect(status().isOk());

        // Unauthenticated POST returns 401
        TeamRequest req = new TeamRequest(
            "Test Hawks " + System.currentTimeMillis(),
            "THW",
            null,
            "Australia",
            "Melbourne",
            "Coach A",
            "Capt A",
            "MCG",
            "T20",
            "Club",
            18,
            "Test team"
        );
        mockMvc.perform(post("/api/teams")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(req)))
            .andExpect(status().isUnauthorized());
    }

    @Test
    @WithMockUser(roles = "PLAYER")
    void authenticatedPlayerCanCreateTeam() throws Exception {
        TeamRequest req = new TeamRequest(
            "Player Created Team " + System.nanoTime(),
            "PCT",
            null,
            "UK",
            "London",
            null,
            null,
            null,
            "T20",
            "Club",
            18,
            "Created by authenticated player"
        );
        mockMvc.perform(post("/api/teams")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(req)))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.success").value(true));
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void adminCanCrudTeamAndHandleInvalidId() throws Exception {
        String uniqueName = "Admin Strikers " + System.currentTimeMillis();
        TeamRequest createReq = new TeamRequest(
            uniqueName,
            "AST",
            null,
            "Australia",
            "Sydney",
            "Coach B",
            "Capt B",
            "SCG",
            "T20",
            "Club",
            20,
            "Created by admin test"
        );

        MvcResult created = mockMvc.perform(post("/api/teams")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(createReq)))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.data.name").value(uniqueName))
            .andReturn();

        JsonNode root = objectMapper.readTree(created.getResponse().getContentAsString());
        long teamId = root.path("data").path("id").asLong();

        TeamRequest updateReq = new TeamRequest(
            uniqueName + " Updated",
            "ASU",
            null,
            "Australia",
            "Sydney",
            "Coach B",
            "Capt B",
            "SCG",
            "ODI",
            "Club",
            22,
            "Updated description"
        );

        mockMvc.perform(put("/api/teams/" + teamId)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(updateReq)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data.format").value("ODI"));

        mockMvc.perform(delete("/api/teams/" + teamId))
            .andExpect(status().isOk());

        mockMvc.perform(get("/api/teams/" + teamId))
            .andExpect(status().isNotFound());
    }
}

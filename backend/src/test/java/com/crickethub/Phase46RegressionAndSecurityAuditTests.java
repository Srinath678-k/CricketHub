package com.crickethub;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class Phase46RegressionAndSecurityAuditTests {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void verifiesConsistentPublicAccessForExternalApiAliasesAndHealth() throws Exception {
        mockMvc.perform(get("/api/health"))
            .andExpect(status().isOk());

        mockMvc.perform(get("/api/external/status"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data.provider").value("CricketData.org (CricAPI)"));

        mockMvc.perform(get("/api/external-cricket/status"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data.provider").value("CricketData.org (CricAPI)"));

        mockMvc.perform(get("/api/external-cricket/matches/upcoming"))
            .andExpect(status().isOk());
    }

    @Test
    void returns405ForUnsupportedHttpMethodInsteadOf500() throws Exception {
        mockMvc.perform(post("/api/health"))
            .andExpect(status().isMethodNotAllowed())
            .andExpect(jsonPath("$.success").value(false));
    }

    @Test
    void rejectsUnauthenticatedAdminAndPrivateRequests() throws Exception {
        mockMvc.perform(get("/api/admin/overview"))
            .andExpect(status().isUnauthorized());

        mockMvc.perform(get("/api/notifications"))
            .andExpect(status().isUnauthorized());
    }

    @Test
    @WithMockUser(roles = "PLAYER")
    void rejectsNonAdminFromAdminEndpoints() throws Exception {
        mockMvc.perform(get("/api/admin/overview"))
            .andExpect(status().isForbidden());
    }
}

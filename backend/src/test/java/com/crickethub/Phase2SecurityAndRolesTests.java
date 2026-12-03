package com.crickethub;

import com.crickethub.dto.TeamRequest;
import com.crickethub.entity.Role;
import com.crickethub.entity.User;
import com.crickethub.repository.UserRepository;
import com.crickethub.security.LoginRateLimiter;
import com.crickethub.service.TeamService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class Phase2SecurityAndRolesTests {

    @Autowired private MockMvc mockMvc;
    @Autowired private UserRepository userRepository;
    @Autowired private TeamService teamService;
    @Autowired private LoginRateLimiter loginRateLimiter;

    private User captainUser;
    private User otherUser;

    @BeforeEach
    void setUp() {
        captainUser = new User();
        captainUser.setFullName("Captain One");
        captainUser.setUsername("captain1");
        captainUser.setEmail("captain1@crickethub.test");
        captainUser.setPasswordHash("hashed");
        captainUser.setAccountRole(Role.PLAYER);
        captainUser = userRepository.save(captainUser);

        otherUser = new User();
        otherUser.setFullName("Other Player");
        otherUser.setUsername("other1");
        otherUser.setEmail("other1@crickethub.test");
        otherUser.setPasswordHash("hashed");
        otherUser.setAccountRole(Role.PLAYER);
        otherUser = userRepository.save(otherUser);
    }

    @Test
    void testCaptainOwnershipPromotionAndAccessControl() {
        var authCaptain = new UsernamePasswordAuthenticationToken(
            captainUser.getEmail(), null, List.of(new SimpleGrantedAuthority("ROLE_PLAYER"))
        );
        var authOther = new UsernamePasswordAuthenticationToken(
            otherUser.getEmail(), null, List.of(new SimpleGrantedAuthority("ROLE_PLAYER"))
        );

        var team = teamService.createTeam(
            new TeamRequest("Chennai Strikers", "CSK", null, "India", "Chennai", null, null, "Chepauk", "T20", "Club", 18, null),
            authCaptain
        );
        assertEquals(Role.CAPTAIN, userRepository.findById(captainUser.getId()).orElseThrow().getAccountRole());

        assertThrows(AccessDeniedException.class, () -> teamService.updateTeam(
            team.id(),
            new TeamRequest("Hacked Name", "HCK", null, "India", "Chennai", null, null, null, "T20", "Club", 18, null),
            authOther
        ));
    }

    @Test
    void testLoginRateLimiterBlocksAfterFiveFailures() {
        String key = "ratelimit@crickethub.test";
        loginRateLimiter.clear(key);
        for (int i = 0; i < 5; i++) {
            loginRateLimiter.checkAllowed(key);
            loginRateLimiter.recordFailure(key);
        }
        assertThrows(ResponseStatusException.class, () -> loginRateLimiter.checkAllowed(key));
        loginRateLimiter.clear(key);
    }

    @Test
    @WithMockUser(username = "other1@crickethub.test", roles = "PLAYER")
    void testAdminEndpointBlockedForPlayer() throws Exception {
        mockMvc.perform(get("/api/admin/overview")).andExpect(status().isForbidden());
    }
}

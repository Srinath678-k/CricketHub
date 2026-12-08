package com.crickethub;

import com.crickethub.entity.Role;
import com.crickethub.entity.User;
import com.crickethub.repository.UserRepository;
import com.crickethub.security.JwtService;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.http.MediaType;
import org.springframework.messaging.converter.MappingJackson2MessageConverter;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.messaging.simp.stomp.StompFrameHandler;
import org.springframework.messaging.simp.stomp.StompHeaders;
import org.springframework.messaging.simp.stomp.StompSession;
import org.springframework.messaging.simp.stomp.StompSessionHandlerAdapter;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.web.socket.WebSocketHttpHeaders;
import org.springframework.web.socket.client.standard.StandardWebSocketClient;
import org.springframework.web.socket.messaging.WebSocketStompClient;
import org.springframework.web.socket.sockjs.client.SockJsClient;
import org.springframework.web.socket.sockjs.client.WebSocketTransport;

import java.lang.reflect.Type;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@AutoConfigureMockMvc
class Phase33AuthAndWebSocketTests {

    @LocalServerPort
    private int port;

    @Autowired private MockMvc mockMvc;
    @Autowired private UserRepository userRepository;
    @Autowired private PasswordEncoder passwordEncoder;
    @Autowired private JwtService jwtService;
    @Autowired private SimpMessagingTemplate messagingTemplate;
    @Autowired private ObjectMapper objectMapper;

    private User wsUser;

    @BeforeEach
    void setUp() {
        wsUser = userRepository.findByEmailIgnoreCase("ws_phase33@crickethub.test").orElseGet(() -> {
            User u = new User();
            u.setFullName("WS Phase33 User");
            u.setUsername("ws_phase33");
            u.setEmail("ws_phase33@crickethub.test");
            u.setPasswordHash(passwordEncoder.encode("StrongPass123!"));
            u.setAccountRole(Role.PLAYER);
            u.setActive(true);
            return userRepository.save(u);
        });
    }

    @Test
    void emailRegistrationEnforcesPasswordLengthAndDoesNotIssueJwt() throws Exception {
        // 6-char password rejected
        mockMvc.perform(post("/api/auth/register")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(Map.of(
                    "fullName", "Short Pass",
                    "username", "shortpass6",
                    "email", "short6@crickethub.test",
                    "password", "123456",
                    "confirmPassword", "123456"
                ))))
            .andExpect(status().isBadRequest());

        // 7-char password rejected
        mockMvc.perform(post("/api/auth/register")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(Map.of(
                    "fullName", "Short Pass7",
                    "username", "shortpass7",
                    "email", "short7@crickethub.test",
                    "password", "1234567",
                    "confirmPassword", "1234567"
                ))))
            .andExpect(status().isBadRequest());

        // Invalid email rejected
        mockMvc.perform(post("/api/auth/register")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(Map.of(
                    "fullName", "Bad Email",
                    "username", "bademail33",
                    "email", "not-an-email",
                    "password", "StrongPass123",
                    "confirmPassword", "StrongPass123"
                ))))
            .andExpect(status().isBadRequest());

        // Valid 8+ char registration returns UserSummaryDto without JWT cookie
        MvcResult result = mockMvc.perform(post("/api/auth/register")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(Map.of(
                    "fullName", "Valid Reg",
                    "username", "validreg33_" + System.nanoTime(),
                    "email", "validreg33_" + System.nanoTime() + "@crickethub.test",
                    "password", "StrongPass123",
                    "confirmPassword", "StrongPass123"
                ))))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.success").value(true))
            .andReturn();

        assertNull(result.getResponse().getCookie("crickethub_token"));
    }

    @Test
    void resetPasswordRejectsPasswordsBelow8Characters() throws Exception {
        mockMvc.perform(post("/api/auth/reset-password")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(Map.of(
                    "token", "dummy-token",
                    "newPassword", "1234567",
                    "confirmPassword", "1234567"
                ))))
            .andExpect(status().isBadRequest());
    }

    @Test
    void loginInvalidPasswordAndLogoutRevocation() throws Exception {
        mockMvc.perform(post("/api/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(Map.of(
                    "email", "ws_phase33@crickethub.test",
                    "password", "WrongPass999"
                ))))
            .andExpect(status().isUnauthorized());

        MvcResult loginResult = mockMvc.perform(post("/api/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(Map.of(
                    "email", "ws_phase33@crickethub.test",
                    "password", "StrongPass123!"
                ))))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data.accessToken").isNotEmpty())
            .andReturn();

        String token = objectMapper.readTree(loginResult.getResponse().getContentAsString())
            .path("data").path("accessToken").asText();

        mockMvc.perform(get("/api/auth/me").header("Authorization", "Bearer " + token))
            .andExpect(status().isOk());

        mockMvc.perform(post("/api/auth/logout").header("Authorization", "Bearer " + token))
            .andExpect(status().isOk());

        mockMvc.perform(get("/api/auth/me").header("Authorization", "Bearer " + token))
            .andExpect(status().isUnauthorized());
    }

    @Test
    void webSocketAuthenticatesViaHttpOnlyCookieWithoutStompHeader() throws Exception {
        String token = jwtService.generateToken(wsUser);

        SockJsClient sockJsClient = new SockJsClient(List.of(new WebSocketTransport(new StandardWebSocketClient())));
        WebSocketStompClient stompClient = new WebSocketStompClient(sockJsClient);
        stompClient.setMessageConverter(new MappingJackson2MessageConverter());

        WebSocketHttpHeaders httpHeaders = new WebSocketHttpHeaders();
        httpHeaders.add("Cookie", "crickethub_token=" + token);

        CompletableFuture<Map> received = new CompletableFuture<>();
        String url = "ws://localhost:" + port + "/ws";

        StompSession session = stompClient.connectAsync(
            url,
            httpHeaders,
            new StompHeaders(),
            new StompSessionHandlerAdapter() {}
        ).get(5, TimeUnit.SECONDS);

        session.subscribe("/user/queue/notifications", new StompFrameHandler() {
            @Override
            public Type getPayloadType(StompHeaders headers) {
                return Map.class;
            }

            @Override
            public void handleFrame(StompHeaders headers, Object payload) {
                received.complete((Map) payload);
            }
        });

        // Allow subscription registration on broker before pushing message
        Thread.sleep(200);

        Map<String, Object> outbound = Map.of(
            "id", 999L,
            "type", "MATCH_STARTED",
            "title", "Live Match",
            "message", "Cookie-authenticated notification delivered",
            "read", false,
            "createdAt", Instant.now().toString()
        );
        messagingTemplate.convertAndSendToUser(wsUser.getEmail(), "/queue/notifications", outbound);

        Map actual = received.get(5, TimeUnit.SECONDS);
        assertNotNull(actual);
        assertEquals(999, ((Number) actual.get("id")).intValue());
        assertEquals("Cookie-authenticated notification delivered", actual.get("message"));

        session.disconnect();
        stompClient.stop();
    }
}

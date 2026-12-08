package com.crickethub.config;

import com.crickethub.repository.RevokedTokenRepository;
import com.crickethub.security.CustomUserDetailsService;
import com.crickethub.security.JwtService;
import io.jsonwebtoken.Claims;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.server.ServerHttpRequest;
import org.springframework.http.server.ServerHttpResponse;
import org.springframework.http.server.ServletServerHttpRequest;
import org.springframework.messaging.Message;
import org.springframework.messaging.MessageChannel;
import org.springframework.messaging.MessageDeliveryException;
import org.springframework.messaging.simp.config.ChannelRegistration;
import org.springframework.messaging.simp.config.MessageBrokerRegistry;
import org.springframework.messaging.simp.stomp.StompCommand;
import org.springframework.messaging.simp.stomp.StompHeaderAccessor;
import org.springframework.messaging.support.ChannelInterceptor;
import org.springframework.messaging.support.MessageHeaderAccessor;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.socket.WebSocketHandler;
import org.springframework.web.socket.config.annotation.EnableWebSocketMessageBroker;
import org.springframework.web.socket.config.annotation.StompEndpointRegistry;
import org.springframework.web.socket.config.annotation.WebSocketMessageBrokerConfigurer;
import org.springframework.web.socket.server.HandshakeInterceptor;

import java.security.Principal;
import java.util.Map;

@Configuration
@EnableWebSocketMessageBroker
public class WebSocketConfig implements WebSocketMessageBrokerConfigurer {

    public static final String WS_AUTH_PRINCIPAL_ATTR = "WS_AUTH_PRINCIPAL";

    @Value("${app.cors.allowed-origins:http://localhost:5173,http://127.0.0.1:5173,http://localhost:4173,http://127.0.0.1:4173,http://localhost:5174}")
    private String[] allowedOrigins;

    private final JwtService jwtService;
    private final CustomUserDetailsService userDetailsService;
    private final RevokedTokenRepository revokedTokenRepository;
    private final String cookieName;

    public WebSocketConfig(
        JwtService jwtService,
        CustomUserDetailsService userDetailsService,
        RevokedTokenRepository revokedTokenRepository,
        @Value("${app.jwt.cookie-name:crickethub_token}") String cookieName
    ) {
        this.jwtService = jwtService;
        this.userDetailsService = userDetailsService;
        this.revokedTokenRepository = revokedTokenRepository;
        this.cookieName = cookieName;
    }

    @Override
    public void configureMessageBroker(MessageBrokerRegistry config) {
        config.enableSimpleBroker("/topic", "/queue");
        config.setApplicationDestinationPrefixes("/app");
        config.setUserDestinationPrefix("/user");
    }

    @Override
    public void registerStompEndpoints(StompEndpointRegistry registry) {
        registry.addEndpoint("/ws")
            .setAllowedOrigins(allowedOrigins)
            .addInterceptors(new HandshakeInterceptor() {
                @Override
                public boolean beforeHandshake(
                    ServerHttpRequest request,
                    ServerHttpResponse response,
                    WebSocketHandler wsHandler,
                    Map<String, Object> attributes
                ) {
                    if (request instanceof ServletServerHttpRequest servletRequest) {
                        String cookieToken = resolveCookieToken(servletRequest.getServletRequest());
                        Principal auth = authenticateToken(cookieToken);
                        if (auth != null) {
                            attributes.put(WS_AUTH_PRINCIPAL_ATTR, auth);
                        }
                    }
                    return true;
                }

                @Override
                public void afterHandshake(
                    ServerHttpRequest request,
                    ServerHttpResponse response,
                    WebSocketHandler wsHandler,
                    Exception exception
                ) {
                    // No-op
                }
            })
            .withSockJS();
    }

    @Override
    public void configureClientInboundChannel(ChannelRegistration registration) {
        registration.interceptors(new ChannelInterceptor() {
            @Override
            public Message<?> preSend(Message<?> message, MessageChannel channel) {
                StompHeaderAccessor accessor =
                    MessageHeaderAccessor.getAccessor(message, StompHeaderAccessor.class);
                if (accessor == null) {
                    return message;
                }

                if (StompCommand.CONNECT.equals(accessor.getCommand())) {
                    String token = resolveStompToken(accessor);
                    Principal auth = authenticateToken(token);
                    if (auth == null && accessor.getSessionAttributes() != null) {
                        Object attr = accessor.getSessionAttributes().get(WS_AUTH_PRINCIPAL_ATTR);
                        if (attr instanceof Principal principal) {
                            auth = principal;
                        }
                    }
                    if (auth != null) {
                        accessor.setUser(auth);
                    }
                } else if (StompCommand.SUBSCRIBE.equals(accessor.getCommand())) {
                    String dest = accessor.getDestination();
                    if (dest != null && dest.startsWith("/user/") && accessor.getUser() == null) {
                        throw new MessageDeliveryException(message, "Authentication required for private destinations");
                    }
                }
                return message;
            }
        });
    }

    private Principal authenticateToken(String token) {
        if (token == null || !jwtService.isTokenValid(token)) {
            return null;
        }
        try {
            Claims claims = jwtService.parseClaims(token);
            String tokenId = claims.getId();
            String subject = claims.getSubject();
            boolean revoked = tokenId != null && revokedTokenRepository.existsByTokenId(tokenId);
            if (!revoked && subject != null) {
                UserDetails userDetails = userDetailsService.loadUserByUsername(subject);
                if (userDetails.isEnabled()) {
                    return new UsernamePasswordAuthenticationToken(
                        userDetails,
                        null,
                        userDetails.getAuthorities()
                    );
                }
            }
        } catch (Exception ignored) {
            // Unauthenticated socket connections can still read public /topic/* live scores
        }
        return null;
    }

    private String resolveCookieToken(HttpServletRequest request) {
        Cookie[] cookies = request.getCookies();
        if (cookies == null) {
            return null;
        }
        for (Cookie cookie : cookies) {
            if (cookieName.equals(cookie.getName()) && cookie.getValue() != null && !cookie.getValue().isBlank()) {
                return cookie.getValue();
            }
        }
        return null;
    }

    private String resolveStompToken(StompHeaderAccessor accessor) {
        String authHeader = accessor.getFirstNativeHeader("Authorization");
        if (authHeader != null && authHeader.startsWith("Bearer ")) {
            return authHeader.substring(7);
        }
        String tokenHeader = accessor.getFirstNativeHeader("token");
        if (tokenHeader != null && !tokenHeader.isBlank()) {
            return tokenHeader.trim();
        }
        return null;
    }
}

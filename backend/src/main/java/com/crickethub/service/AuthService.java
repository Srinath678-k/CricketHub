package com.crickethub.service;

import com.crickethub.dto.AuthResponse;
import com.crickethub.dto.LoginRequest;
import com.crickethub.dto.RegisterRequest;
import com.crickethub.dto.UserSummaryDto;
import com.crickethub.entity.RevokedToken;
import com.crickethub.entity.Role;
import com.crickethub.entity.User;
import com.crickethub.exception.DuplicateResourceException;
import com.crickethub.exception.ResourceNotFoundException;
import com.crickethub.repository.RevokedTokenRepository;
import com.crickethub.repository.UserRepository;
import com.crickethub.security.JwtService;
import com.crickethub.security.LoginRateLimiter;
import io.jsonwebtoken.Claims;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;

@Service
public class AuthService {

    private final UserRepository userRepository;
    private final RevokedTokenRepository revokedTokenRepository;
    private final PasswordEncoder passwordEncoder;
    private final AuthenticationManager authenticationManager;
    private final JwtService jwtService;
    private final LoginRateLimiter loginRateLimiter;

    public AuthService(
        UserRepository userRepository,
        RevokedTokenRepository revokedTokenRepository,
        PasswordEncoder passwordEncoder,
        AuthenticationManager authenticationManager,
        JwtService jwtService,
        LoginRateLimiter loginRateLimiter
    ) {
        this.userRepository = userRepository;
        this.revokedTokenRepository = revokedTokenRepository;
        this.passwordEncoder = passwordEncoder;
        this.authenticationManager = authenticationManager;
        this.jwtService = jwtService;
        this.loginRateLimiter = loginRateLimiter;
    }

    @Transactional
    public UserSummaryDto register(RegisterRequest request) {
        if (!request.password().equals(request.confirmPassword())) {
            throw new IllegalArgumentException("Passwords do not match");
        }

        String normalizedEmail = request.email().trim().toLowerCase();
        String normalizedUsername = request.username().trim();

        if (userRepository.existsByEmailIgnoreCase(normalizedEmail)) {
            throw new DuplicateResourceException("email", "An account with this email already exists");
        }

        if (userRepository.existsByUsernameIgnoreCase(normalizedUsername)) {
            throw new DuplicateResourceException("username", "This username is already taken");
        }

        User user = new User();
        user.setFullName(request.fullName().trim());
        user.setUsername(normalizedUsername);
        user.setEmail(normalizedEmail);
        user.setPhone(request.phone() != null ? request.phone().trim() : null);
        user.setPasswordHash(passwordEncoder.encode(request.password()));
        user.setAccountRole(Role.PLAYER);
        user.setActive(true);

        User saved = userRepository.save(user);
        return toSummaryDto(saved);
    }

    @Transactional(readOnly = true)
    public AuthResponse login(LoginRequest request) {
        String normalizedEmail = request.email().trim().toLowerCase();
        loginRateLimiter.checkAllowed(normalizedEmail);

        try {
            authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(normalizedEmail, request.password())
            );
        } catch (BadCredentialsException ex) {
            loginRateLimiter.recordFailure(normalizedEmail);
            throw ex;
        }
        loginRateLimiter.clear(normalizedEmail);

        User user = userRepository.findByEmailIgnoreCase(normalizedEmail)
            .orElseThrow(() -> new ResourceNotFoundException("User not found"));

        String token = jwtService.generateToken(user);
        return new AuthResponse(
            token,
            "Bearer",
            jwtService.getExpirationMs(),
            toSummaryDto(user)
        );
    }

    @Transactional(readOnly = true)
    public UserSummaryDto getCurrentUser(String identifier) {
        User user = userRepository.findByIdentifier(identifier)
            .orElseThrow(() -> new ResourceNotFoundException("Authenticated user not found"));
        return toSummaryDto(user);
    }

    @Transactional
    public void logout(String token) {
        if (token == null || token.isBlank()) {
            return;
        }
        try {
            if (jwtService.isTokenValid(token)) {
                Claims claims = jwtService.parseClaims(token);
                String tokenId = claims.getId();
                Instant expiresAt = claims.getExpiration().toInstant();
                if (tokenId != null && !revokedTokenRepository.existsByTokenId(tokenId)) {
                    revokedTokenRepository.save(new RevokedToken(tokenId, expiresAt));
                }
            }
        } catch (Exception ignored) {
            // Already expired or invalid token; cookie will still be cleared
        }
    }

    public static UserSummaryDto toSummaryDto(User user) {
        return new UserSummaryDto(
            user.getId(),
            user.getFullName(),
            user.getUsername(),
            user.getEmail(),
            user.getLocation(),
            user.getAccountRole().name(),
            user.isActive()
        );
    }
}

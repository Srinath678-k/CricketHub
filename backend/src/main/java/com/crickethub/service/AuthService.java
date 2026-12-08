package com.crickethub.service;

import com.crickethub.dto.AuthResponse;
import com.crickethub.dto.EmailAuthDtos;
import com.crickethub.dto.LoginRequest;
import com.crickethub.dto.RegisterRequest;
import com.crickethub.dto.UserSummaryDto;
import com.crickethub.entity.EmailToken;
import com.crickethub.entity.RevokedToken;
import com.crickethub.entity.Role;
import com.crickethub.entity.User;
import com.crickethub.exception.DuplicateResourceException;
import com.crickethub.exception.ResourceNotFoundException;
import com.crickethub.repository.EmailTokenRepository;
import com.crickethub.repository.RevokedTokenRepository;
import com.crickethub.repository.UserRepository;
import com.crickethub.security.JwtService;
import com.crickethub.security.LoginRateLimiter;
import io.jsonwebtoken.Claims;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.security.SecureRandom;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Base64;

@Service
public class AuthService {

    private static final SecureRandom SECURE_RANDOM = new SecureRandom();

    private final UserRepository userRepository;
    private final RevokedTokenRepository revokedTokenRepository;
    private final EmailTokenRepository emailTokenRepository;
    private final EmailService emailService;
    private final PasswordEncoder passwordEncoder;
    private final AuthenticationManager authenticationManager;
    private final JwtService jwtService;
    private final LoginRateLimiter loginRateLimiter;
    private final boolean requireEmailVerification;

    public AuthService(
        UserRepository userRepository,
        RevokedTokenRepository revokedTokenRepository,
        EmailTokenRepository emailTokenRepository,
        EmailService emailService,
        PasswordEncoder passwordEncoder,
        AuthenticationManager authenticationManager,
        JwtService jwtService,
        LoginRateLimiter loginRateLimiter,
        @Value("${app.auth.require-email-verification:false}") boolean requireEmailVerification
    ) {
        this.userRepository = userRepository;
        this.revokedTokenRepository = revokedTokenRepository;
        this.emailTokenRepository = emailTokenRepository;
        this.emailService = emailService;
        this.passwordEncoder = passwordEncoder;
        this.authenticationManager = authenticationManager;
        this.jwtService = jwtService;
        this.loginRateLimiter = loginRateLimiter;
        this.requireEmailVerification = requireEmailVerification;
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
        user.setEmailVerified(false);

        User saved = userRepository.save(user);
        if (emailService.isConfigured()) {
            String token = generateSecureToken();
            saveEmailToken(saved, token, EmailToken.PURPOSE_EMAIL_VERIFY, 24 * 60);
            emailService.sendVerificationEmail(saved.getEmail(), saved.getFullName(), token);
        }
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

        if (requireEmailVerification && !user.isEmailVerified()) {
            throw new AccessDeniedException("Please verify your email address before logging in.");
        }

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

    @Transactional
    public void verifyEmail(String rawToken) {
        EmailToken token = emailTokenRepository
            .findByTokenAndPurpose(rawToken.trim(), EmailToken.PURPOSE_EMAIL_VERIFY)
            .orElseThrow(() -> new IllegalArgumentException("Invalid verification token."));
        if (token.getUsedAt() != null || token.getExpiresAt().isBefore(Instant.now())) {
            throw new IllegalArgumentException("This verification link has expired or already been used.");
        }
        User user = token.getUser();
        user.setEmailVerified(true);
        userRepository.save(user);
        token.setUsedAt(Instant.now());
        emailTokenRepository.save(token);
    }

    @Transactional
    public EmailAuthDtos.EmailStatusResponse resendVerification(String email) {
        String normalizedEmail = email.trim().toLowerCase();
        loginRateLimiter.checkAllowed("verify:" + normalizedEmail);
        loginRateLimiter.recordFailure("verify:" + normalizedEmail);

        if (!emailService.isConfigured()) {
            return new EmailAuthDtos.EmailStatusResponse(
                false,
                false,
                "SMTP is not configured on the backend. Set MAIL_HOST, MAIL_USERNAME, MAIL_PASSWORD, and MAIL_FROM to send verification emails."
            );
        }

        userRepository.findByEmailIgnoreCase(normalizedEmail).ifPresent((user) -> {
            if (!user.isEmailVerified()) {
                String token = generateSecureToken();
                saveEmailToken(user, token, EmailToken.PURPOSE_EMAIL_VERIFY, 24 * 60);
                emailService.sendVerificationEmail(user.getEmail(), user.getFullName(), token);
            }
        });

        return new EmailAuthDtos.EmailStatusResponse(
            true,
            true,
            "If an unverified account exists for that email, a verification link has been sent."
        );
    }

    @Transactional
    public EmailAuthDtos.EmailStatusResponse forgotPassword(String email) {
        String normalizedEmail = email.trim().toLowerCase();
        loginRateLimiter.checkAllowed("reset:" + normalizedEmail);
        loginRateLimiter.recordFailure("reset:" + normalizedEmail);

        if (!emailService.isConfigured()) {
            return new EmailAuthDtos.EmailStatusResponse(
                false,
                false,
                "SMTP is not configured on the backend. Set MAIL_HOST, MAIL_USERNAME, MAIL_PASSWORD, and MAIL_FROM to send password reset emails."
            );
        }

        userRepository.findByEmailIgnoreCase(normalizedEmail).ifPresent((user) -> {
            if (user.isActive()) {
                String token = generateSecureToken();
                saveEmailToken(user, token, EmailToken.PURPOSE_PASSWORD_RESET, 30);
                emailService.sendPasswordResetEmail(user.getEmail(), user.getFullName(), token);
            }
        });

        return new EmailAuthDtos.EmailStatusResponse(
            true,
            true,
            "If an account exists for that email, a password reset link has been sent."
        );
    }

    @Transactional
    public void resetPassword(EmailAuthDtos.ResetPasswordRequest req) {
        if (!req.newPassword().equals(req.confirmPassword())) {
            throw new IllegalArgumentException("Passwords do not match");
        }
        EmailToken token = emailTokenRepository
            .findByTokenAndPurpose(req.token().trim(), EmailToken.PURPOSE_PASSWORD_RESET)
            .orElseThrow(() -> new IllegalArgumentException("Invalid password reset token."));
        if (token.getUsedAt() != null || token.getExpiresAt().isBefore(Instant.now())) {
            throw new IllegalArgumentException("This password reset link has expired or already been used.");
        }
        User user = token.getUser();
        user.setPasswordHash(passwordEncoder.encode(req.newPassword()));
        userRepository.save(user);
        token.setUsedAt(Instant.now());
        emailTokenRepository.save(token);
    }

    private void saveEmailToken(User user, String rawToken, String purpose, long ttlMinutes) {
        EmailToken entity = new EmailToken();
        entity.setUser(user);
        entity.setToken(rawToken);
        entity.setPurpose(purpose);
        entity.setExpiresAt(Instant.now().plus(ttlMinutes, ChronoUnit.MINUTES));
        emailTokenRepository.save(entity);
    }

    private String generateSecureToken() {
        byte[] bytes = new byte[32];
        SECURE_RANDOM.nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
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

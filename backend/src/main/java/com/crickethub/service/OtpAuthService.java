package com.crickethub.service;

import com.crickethub.dto.AuthResponse;
import com.crickethub.dto.OtpDtos;
import com.crickethub.entity.OtpChallenge;
import com.crickethub.entity.OtpPurpose;
import com.crickethub.entity.Role;
import com.crickethub.entity.User;
import com.crickethub.exception.DuplicateResourceException;
import com.crickethub.exception.ResourceNotFoundException;
import com.crickethub.repository.OtpChallengeRepository;
import com.crickethub.repository.UserRepository;
import com.crickethub.security.JwtService;
import com.crickethub.security.LoginRateLimiter;
import com.crickethub.security.OtpRateLimiter;
import com.crickethub.util.PhoneNumberUtil;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.security.SecureRandom;
import java.time.Duration;
import java.time.Instant;
import java.util.List;

@Service
public class OtpAuthService {

    public static final long OTP_EXPIRY_SECONDS = 300; // 5 minutes
    public static final long RESEND_COOLDOWN_SECONDS = 60; // 60 seconds
    public static final int MAX_ATTEMPTS = 5;

    private static final SecureRandom SECURE_RANDOM = new SecureRandom();

    private final OtpChallengeRepository otpChallengeRepository;
    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final OtpRateLimiter otpRateLimiter;
    private final LoginRateLimiter loginRateLimiter;
    private final AuthenticationManager authenticationManager;
    private final OtpDeliveryProvider otpDeliveryProvider;

    public OtpAuthService(
        OtpChallengeRepository otpChallengeRepository,
        UserRepository userRepository,
        PasswordEncoder passwordEncoder,
        JwtService jwtService,
        OtpRateLimiter otpRateLimiter,
        LoginRateLimiter loginRateLimiter,
        AuthenticationManager authenticationManager,
        OtpDeliveryProvider otpDeliveryProvider
    ) {
        this.otpChallengeRepository = otpChallengeRepository;
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
        this.otpRateLimiter = otpRateLimiter;
        this.loginRateLimiter = loginRateLimiter;
        this.authenticationManager = authenticationManager;
        this.otpDeliveryProvider = otpDeliveryProvider;
    }

    @Transactional
    public OtpDtos.OtpDispatchResponse requestRegistrationOtp(
        OtpDtos.RequestRegistrationOtpRequest request,
        String clientIp
    ) {
        String normalizedPhone = PhoneNumberUtil.normalize(
            request.countryCode(), request.mobileNumber(), request.phone()
        );
        String normalizedUsername = request.username().trim();
        String normalizedEmail = (request.email() != null && !request.email().isBlank())
            ? request.email().trim().toLowerCase()
            : null;

        if (userRepository.existsByPhone(normalizedPhone)) {
            throw new DuplicateResourceException("phone", "An account with this mobile number already exists");
        }
        if (userRepository.existsByUsernameIgnoreCase(normalizedUsername)) {
            throw new DuplicateResourceException("username", "This username is already taken");
        }
        if (normalizedEmail != null && userRepository.existsByEmailIgnoreCase(normalizedEmail)) {
            throw new DuplicateResourceException("email", "An account with this email already exists");
        }

        enforceCooldown(normalizedPhone, OtpPurpose.REGISTRATION);
        otpRateLimiter.checkAndRecord(normalizedPhone, clientIp);

        consumeExistingChallenges(normalizedPhone, OtpPurpose.REGISTRATION);

        String otpCode = generateSixDigitOtp();
        Instant now = Instant.now();

        OtpChallenge challenge = new OtpChallenge();
        challenge.setPhone(normalizedPhone);
        challenge.setPurpose(OtpPurpose.REGISTRATION);
        challenge.setOtpHash(passwordEncoder.encode(otpCode));
        challenge.setExpiresAt(now.plusSeconds(OTP_EXPIRY_SECONDS));
        challenge.setResendAvailableAt(now.plusSeconds(RESEND_COOLDOWN_SECONDS));
        challenge.setPendingFullName(request.fullName().trim());
        challenge.setPendingUsername(normalizedUsername);
        challenge.setPendingEmail(normalizedEmail);
        challenge.setTermsAccepted(request.termsAccepted());
        challenge.setRequestIp(clientIp);
        otpChallengeRepository.save(challenge);

        OtpDeliveryProvider.OtpDeliveryResult delivery =
            otpDeliveryProvider.sendOtp(normalizedPhone, otpCode, OtpPurpose.REGISTRATION);

        return new OtpDtos.OtpDispatchResponse(
            "Verification OTP sent to " + PhoneNumberUtil.mask(normalizedPhone),
            PhoneNumberUtil.mask(normalizedPhone),
            normalizedPhone,
            OTP_EXPIRY_SECONDS,
            RESEND_COOLDOWN_SECONDS,
            delivery.developmentMode(),
            delivery.developmentOtp()
        );
    }

    @Transactional(noRollbackFor = { BadCredentialsException.class, IllegalArgumentException.class })
    public AuthResponse verifyRegistrationOtp(OtpDtos.VerifyRegistrationOtpRequest request) {
        String normalizedPhone = PhoneNumberUtil.normalize(
            request.countryCode(), request.mobileNumber(), request.phone()
        );

        OtpChallenge challenge = verifyAndConsume(normalizedPhone, OtpPurpose.REGISTRATION, request.otp());

        if (userRepository.existsByPhone(normalizedPhone)) {
            throw new DuplicateResourceException("phone", "An account with this mobile number already exists");
        }
        if (userRepository.existsByUsernameIgnoreCase(challenge.getPendingUsername())) {
            throw new DuplicateResourceException("username", "This username is already taken");
        }
        if (challenge.getPendingEmail() != null && userRepository.existsByEmailIgnoreCase(challenge.getPendingEmail())) {
            throw new DuplicateResourceException("email", "An account with this email already exists");
        }

        User user = new User();
        user.setFullName(challenge.getPendingFullName());
        user.setUsername(challenge.getPendingUsername());
        user.setEmail(challenge.getPendingEmail());
        user.setPhone(normalizedPhone);
        user.setPhoneVerified(true);
        user.setTermsAcceptedAt(Instant.now());
        user.setPasswordHash(null);
        user.setAccountRole(Role.PLAYER);
        user.setActive(true);

        User saved = userRepository.save(user);
        return buildAuthResponse(saved);
    }

    @Transactional
    public OtpDtos.OtpDispatchResponse requestLoginOtp(
        OtpDtos.RequestLoginOtpRequest request,
        String clientIp
    ) {
        String normalizedPhone = PhoneNumberUtil.normalize(
            request.countryCode(), request.mobileNumber(), request.phone()
        );

        enforceCooldown(normalizedPhone, OtpPurpose.LOGIN);
        otpRateLimiter.checkAndRecord(normalizedPhone, clientIp);

        User user = userRepository.findByPhone(normalizedPhone).orElse(null);
        String genericMessage = "If this mobile number is registered, a 6-digit OTP has been sent.";

        if (user == null || !user.isActive()) {
            return new OtpDtos.OtpDispatchResponse(
                genericMessage,
                PhoneNumberUtil.mask(normalizedPhone),
                normalizedPhone,
                OTP_EXPIRY_SECONDS,
                RESEND_COOLDOWN_SECONDS,
                otpDeliveryProvider.isDevelopmentMode(),
                null
            );
        }

        consumeExistingChallenges(normalizedPhone, OtpPurpose.LOGIN);

        String otpCode = generateSixDigitOtp();
        Instant now = Instant.now();

        OtpChallenge challenge = new OtpChallenge();
        challenge.setPhone(normalizedPhone);
        challenge.setPurpose(OtpPurpose.LOGIN);
        challenge.setOtpHash(passwordEncoder.encode(otpCode));
        challenge.setExpiresAt(now.plusSeconds(OTP_EXPIRY_SECONDS));
        challenge.setResendAvailableAt(now.plusSeconds(RESEND_COOLDOWN_SECONDS));
        challenge.setRequestIp(clientIp);
        otpChallengeRepository.save(challenge);

        OtpDeliveryProvider.OtpDeliveryResult delivery =
            otpDeliveryProvider.sendOtp(normalizedPhone, otpCode, OtpPurpose.LOGIN);

        return new OtpDtos.OtpDispatchResponse(
            genericMessage,
            PhoneNumberUtil.mask(normalizedPhone),
            normalizedPhone,
            OTP_EXPIRY_SECONDS,
            RESEND_COOLDOWN_SECONDS,
            delivery.developmentMode(),
            delivery.developmentOtp()
        );
    }

    @Transactional(noRollbackFor = { BadCredentialsException.class, IllegalArgumentException.class })
    public AuthResponse verifyLoginOtp(OtpDtos.VerifyLoginOtpRequest request) {
        String normalizedPhone = PhoneNumberUtil.normalize(
            request.countryCode(), request.mobileNumber(), request.phone()
        );

        verifyAndConsume(normalizedPhone, OtpPurpose.LOGIN, request.otp());

        User user = userRepository.findByPhone(normalizedPhone)
            .filter(User::isActive)
            .orElseThrow(() -> new BadCredentialsException("Invalid or expired OTP"));

        return buildAuthResponse(user);
    }

    @Transactional
    public OtpDtos.OtpDispatchResponse requestMigrationOtp(
        OtpDtos.RequestMigrationOtpRequest request,
        String clientIp
    ) {
        String normalizedEmail = request.email().trim().toLowerCase();
        User user = authenticateLegacyAccount(normalizedEmail, request.password());

        String normalizedPhone = PhoneNumberUtil.normalize(
            request.countryCode(), request.mobileNumber(), request.phone()
        );

        userRepository.findByPhone(normalizedPhone).ifPresent(existing -> {
            if (!existing.getId().equals(user.getId())) {
                throw new DuplicateResourceException("phone", "This mobile number is already linked to another account");
            }
        });

        enforceCooldown(normalizedPhone, OtpPurpose.ACCOUNT_MIGRATION);
        otpRateLimiter.checkAndRecord(normalizedPhone, clientIp);

        consumeExistingChallenges(normalizedPhone, OtpPurpose.ACCOUNT_MIGRATION);

        String otpCode = generateSixDigitOtp();
        Instant now = Instant.now();

        OtpChallenge challenge = new OtpChallenge();
        challenge.setPhone(normalizedPhone);
        challenge.setPurpose(OtpPurpose.ACCOUNT_MIGRATION);
        challenge.setOtpHash(passwordEncoder.encode(otpCode));
        challenge.setExpiresAt(now.plusSeconds(OTP_EXPIRY_SECONDS));
        challenge.setResendAvailableAt(now.plusSeconds(RESEND_COOLDOWN_SECONDS));
        challenge.setMigrationUserId(user.getId());
        challenge.setRequestIp(clientIp);
        otpChallengeRepository.save(challenge);

        OtpDeliveryProvider.OtpDeliveryResult delivery =
            otpDeliveryProvider.sendOtp(normalizedPhone, otpCode, OtpPurpose.ACCOUNT_MIGRATION);

        return new OtpDtos.OtpDispatchResponse(
            "Verification OTP sent to " + PhoneNumberUtil.mask(normalizedPhone),
            PhoneNumberUtil.mask(normalizedPhone),
            normalizedPhone,
            OTP_EXPIRY_SECONDS,
            RESEND_COOLDOWN_SECONDS,
            delivery.developmentMode(),
            delivery.developmentOtp()
        );
    }

    @Transactional(noRollbackFor = { BadCredentialsException.class, IllegalArgumentException.class })
    public AuthResponse verifyMigrationOtp(OtpDtos.VerifyMigrationOtpRequest request) {
        String normalizedEmail = request.email().trim().toLowerCase();
        User user = authenticateLegacyAccount(normalizedEmail, request.password());

        String normalizedPhone = PhoneNumberUtil.normalize(
            request.countryCode(), request.mobileNumber(), request.phone()
        );

        OtpChallenge challenge = verifyAndConsume(normalizedPhone, OtpPurpose.ACCOUNT_MIGRATION, request.otp());
        if (!user.getId().equals(challenge.getMigrationUserId())) {
            throw new BadCredentialsException("OTP challenge does not match this account");
        }

        userRepository.findByPhone(normalizedPhone).ifPresent(existing -> {
            if (!existing.getId().equals(user.getId())) {
                throw new DuplicateResourceException("phone", "This mobile number is already linked to another account");
            }
        });

        user.setPhone(normalizedPhone);
        user.setPhoneVerified(true);
        if (user.getTermsAcceptedAt() == null) {
            user.setTermsAcceptedAt(Instant.now());
        }
        User saved = userRepository.save(user);
        return buildAuthResponse(saved);
    }

    private User authenticateLegacyAccount(String normalizedEmail, String password) {
        loginRateLimiter.checkAllowed(normalizedEmail);
        try {
            authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(normalizedEmail, password)
            );
        } catch (BadCredentialsException ex) {
            loginRateLimiter.recordFailure(normalizedEmail);
            throw new BadCredentialsException("Invalid email or password for account verification");
        }
        loginRateLimiter.clear(normalizedEmail);

        return userRepository.findByEmailIgnoreCase(normalizedEmail)
            .filter(User::isActive)
            .orElseThrow(() -> new ResourceNotFoundException("Account not found or inactive"));
    }

    private void enforceCooldown(String normalizedPhone, OtpPurpose purpose) {
        otpChallengeRepository.findTopByPhoneAndPurposeOrderByCreatedAtDesc(normalizedPhone, purpose)
            .ifPresent(latest -> {
                if (!latest.isConsumed() && Instant.now().isBefore(latest.getResendAvailableAt())) {
                    long remaining = Math.max(
                        1,
                        Duration.between(Instant.now(), latest.getResendAvailableAt()).toSeconds()
                    );
                    throw new ResponseStatusException(
                        HttpStatus.TOO_MANY_REQUESTS,
                        "Please wait " + remaining + " seconds before requesting another OTP."
                    );
                }
            });
    }

    private void consumeExistingChallenges(String normalizedPhone, OtpPurpose purpose) {
        List<OtpChallenge> open = otpChallengeRepository
            .findAllByPhoneAndPurposeAndConsumedFalse(normalizedPhone, purpose);
        if (!open.isEmpty()) {
            open.forEach(c -> c.setConsumed(true));
            otpChallengeRepository.saveAll(open);
        }
    }

    private OtpChallenge verifyAndConsume(String normalizedPhone, OtpPurpose purpose, String otpInput) {
        OtpChallenge challenge = otpChallengeRepository
            .findTopByPhoneAndPurposeAndConsumedFalseOrderByCreatedAtDesc(normalizedPhone, purpose)
            .orElseThrow(() -> new BadCredentialsException("No active OTP found. Please request a new OTP."));

        Instant now = Instant.now();
        if (now.isAfter(challenge.getExpiresAt())) {
            challenge.setConsumed(true);
            otpChallengeRepository.save(challenge);
            throw new BadCredentialsException("OTP has expired. Please request a new OTP.");
        }

        if (challenge.getAttempts() >= MAX_ATTEMPTS) {
            challenge.setConsumed(true);
            otpChallengeRepository.save(challenge);
            throw new BadCredentialsException("Maximum OTP verification attempts exceeded. Please request a new OTP.");
        }

        if (otpInput == null || !passwordEncoder.matches(otpInput.trim(), challenge.getOtpHash())) {
            int nextAttempts = challenge.getAttempts() + 1;
            challenge.setAttempts(nextAttempts);
            if (nextAttempts >= MAX_ATTEMPTS) {
                challenge.setConsumed(true);
            }
            otpChallengeRepository.save(challenge);
            int remaining = Math.max(0, MAX_ATTEMPTS - nextAttempts);
            throw new BadCredentialsException(
                remaining > 0
                    ? "Invalid OTP. " + remaining + " attempt(s) remaining."
                    : "Maximum OTP verification attempts exceeded. Please request a new OTP."
            );
        }

        challenge.setConsumed(true);
        return otpChallengeRepository.save(challenge);
    }

    private AuthResponse buildAuthResponse(User user) {
        String token = jwtService.generateToken(user);
        return new AuthResponse(
            token,
            "Bearer",
            jwtService.getExpirationMs(),
            AuthService.toSummaryDto(user)
        );
    }

    private String generateSixDigitOtp() {
        int code = 100000 + SECURE_RANDOM.nextInt(900000);
        return String.valueOf(code);
    }
}

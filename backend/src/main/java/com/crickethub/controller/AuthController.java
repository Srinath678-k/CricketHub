package com.crickethub.controller;

import com.crickethub.dto.ApiResponse;
import com.crickethub.dto.AuthResponse;
import com.crickethub.dto.EmailAuthDtos;
import com.crickethub.dto.LoginRequest;
import com.crickethub.dto.OtpDtos;
import com.crickethub.dto.RegisterRequest;
import com.crickethub.dto.UserSummaryDto;
import com.crickethub.security.JwtAuthenticationFilter;
import com.crickethub.service.AuthService;
import com.crickethub.service.OtpAuthService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseCookie;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.Duration;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final AuthService authService;
    private final OtpAuthService otpAuthService;
    private final JwtAuthenticationFilter jwtAuthenticationFilter;
    private final String cookieName;
    private final boolean cookieSecure;
    private final long expirationMs;
    private final java.util.Set<String> trustedProxies;

    public AuthController(
        AuthService authService,
        OtpAuthService otpAuthService,
        JwtAuthenticationFilter jwtAuthenticationFilter,
        @Value("${app.jwt.cookie-name:crickethub_token}") String cookieName,
        @Value("${app.jwt.cookie-secure:false}") boolean cookieSecure,
        @Value("${app.jwt.expiration-ms:86400000}") long expirationMs,
        @Value("${app.security.trusted-proxies:}") String trustedProxiesRaw
    ) {
        this.authService = authService;
        this.otpAuthService = otpAuthService;
        this.jwtAuthenticationFilter = jwtAuthenticationFilter;
        this.cookieName = cookieName;
        this.cookieSecure = cookieSecure;
        this.expirationMs = expirationMs;
        this.trustedProxies = java.util.Arrays.stream(trustedProxiesRaw.split(","))
            .map(String::trim)
            .filter(s -> !s.isEmpty())
            .collect(java.util.stream.Collectors.toUnmodifiableSet());
    }

    @PostMapping("/register")
    public ResponseEntity<ApiResponse<UserSummaryDto>> register(
        @Valid @RequestBody RegisterRequest request
    ) {
        UserSummaryDto created = authService.register(request);
        return ResponseEntity.status(HttpStatus.CREATED)
            .body(ApiResponse.ok("Account registered successfully", created));
    }

    @PostMapping("/login")
    public ResponseEntity<ApiResponse<AuthResponse>> login(
        @Valid @RequestBody LoginRequest request,
        HttpServletResponse response
    ) {
        AuthResponse authResponse = authService.login(request);
        attachAuthCookie(response, authResponse.accessToken());
        return ResponseEntity.ok(ApiResponse.ok("Login successful", authResponse));
    }

    @PostMapping("/verify-email")
    public ResponseEntity<ApiResponse<Void>> verifyEmail(
        @Valid @RequestBody EmailAuthDtos.VerifyEmailRequest request
    ) {
        authService.verifyEmail(request.token());
        return ResponseEntity.ok(ApiResponse.ok("Email verified successfully. You can now log in.", null));
    }

    @PostMapping("/resend-verification")
    public ResponseEntity<ApiResponse<EmailAuthDtos.EmailStatusResponse>> resendVerification(
        @Valid @RequestBody EmailAuthDtos.EmailActionRequest request
    ) {
        EmailAuthDtos.EmailStatusResponse result = authService.resendVerification(request.email());
        return ResponseEntity.ok(ApiResponse.ok(result.message(), result));
    }

    @PostMapping("/forgot-password")
    public ResponseEntity<ApiResponse<EmailAuthDtos.EmailStatusResponse>> forgotPassword(
        @Valid @RequestBody EmailAuthDtos.EmailActionRequest request
    ) {
        EmailAuthDtos.EmailStatusResponse result = authService.forgotPassword(request.email());
        return ResponseEntity.ok(ApiResponse.ok(result.message(), result));
    }

    @PostMapping("/reset-password")
    public ResponseEntity<ApiResponse<Void>> resetPassword(
        @Valid @RequestBody EmailAuthDtos.ResetPasswordRequest request
    ) {
        authService.resetPassword(request);
        return ResponseEntity.ok(ApiResponse.ok("Password reset successfully. You can now log in.", null));
    }

    @PostMapping("/otp/request-registration")
    public ResponseEntity<ApiResponse<OtpDtos.OtpDispatchResponse>> requestRegistrationOtp(
        @Valid @RequestBody OtpDtos.RequestRegistrationOtpRequest request,
        HttpServletRequest httpRequest
    ) {
        OtpDtos.OtpDispatchResponse result =
            otpAuthService.requestRegistrationOtp(request, resolveClientIp(httpRequest));
        return ResponseEntity.ok(ApiResponse.ok(result.message(), result));
    }

    @PostMapping("/otp/verify-registration")
    public ResponseEntity<ApiResponse<AuthResponse>> verifyRegistrationOtp(
        @Valid @RequestBody OtpDtos.VerifyRegistrationOtpRequest request,
        HttpServletResponse response
    ) {
        AuthResponse authResponse = otpAuthService.verifyRegistrationOtp(request);
        attachAuthCookie(response, authResponse.accessToken());
        return ResponseEntity.status(HttpStatus.CREATED)
            .body(ApiResponse.ok("Account registered and verified successfully", authResponse));
    }

    @PostMapping("/otp/request-login")
    public ResponseEntity<ApiResponse<OtpDtos.OtpDispatchResponse>> requestLoginOtp(
        @Valid @RequestBody OtpDtos.RequestLoginOtpRequest request,
        HttpServletRequest httpRequest
    ) {
        OtpDtos.OtpDispatchResponse result =
            otpAuthService.requestLoginOtp(request, resolveClientIp(httpRequest));
        return ResponseEntity.ok(ApiResponse.ok(result.message(), result));
    }

    @PostMapping("/otp/verify-login")
    public ResponseEntity<ApiResponse<AuthResponse>> verifyLoginOtp(
        @Valid @RequestBody OtpDtos.VerifyLoginOtpRequest request,
        HttpServletResponse response
    ) {
        AuthResponse authResponse = otpAuthService.verifyLoginOtp(request);
        attachAuthCookie(response, authResponse.accessToken());
        return ResponseEntity.ok(ApiResponse.ok("Login successful", authResponse));
    }

    @PostMapping("/migration/request-otp")
    public ResponseEntity<ApiResponse<OtpDtos.OtpDispatchResponse>> requestMigrationOtp(
        @Valid @RequestBody OtpDtos.RequestMigrationOtpRequest request,
        HttpServletRequest httpRequest
    ) {
        OtpDtos.OtpDispatchResponse result =
            otpAuthService.requestMigrationOtp(request, resolveClientIp(httpRequest));
        return ResponseEntity.ok(ApiResponse.ok(result.message(), result));
    }

    @PostMapping("/migration/verify-otp")
    public ResponseEntity<ApiResponse<AuthResponse>> verifyMigrationOtp(
        @Valid @RequestBody OtpDtos.VerifyMigrationOtpRequest request,
        HttpServletResponse response
    ) {
        AuthResponse authResponse = otpAuthService.verifyMigrationOtp(request);
        attachAuthCookie(response, authResponse.accessToken());
        return ResponseEntity.ok(ApiResponse.ok("Mobile number verified and account migrated", authResponse));
    }

    @GetMapping("/me")
    public ResponseEntity<ApiResponse<UserSummaryDto>> getCurrentUser(Authentication authentication) {
        UserSummaryDto user = authService.getCurrentUser(authentication.getName());
        return ResponseEntity.ok(ApiResponse.ok("Authenticated user retrieved", user));
    }

    @PostMapping("/logout")
    public ResponseEntity<ApiResponse<Void>> logout(
        HttpServletRequest request,
        HttpServletResponse response
    ) {
        String token = jwtAuthenticationFilter.resolveToken(request);
        authService.logout(token);

        ResponseCookie clearedCookie = ResponseCookie.from(cookieName, "")
            .httpOnly(true)
            .secure(cookieSecure)
            .path("/")
            .maxAge(0)
            .sameSite("Lax")
            .build();

        response.addHeader(HttpHeaders.SET_COOKIE, clearedCookie.toString());
        return ResponseEntity.ok(ApiResponse.ok("Logged out successfully", null));
    }

    private void attachAuthCookie(HttpServletResponse response, String token) {
        ResponseCookie cookie = ResponseCookie.from(cookieName, token)
            .httpOnly(true)
            .secure(cookieSecure)
            .path("/")
            .maxAge(Duration.ofMillis(expirationMs))
            .sameSite("Lax")
            .build();
        response.addHeader(HttpHeaders.SET_COOKIE, cookie.toString());
    }

    private String resolveClientIp(HttpServletRequest request) {
        String remoteAddr = request.getRemoteAddr();
        if (!trustedProxies.isEmpty() && remoteAddr != null && trustedProxies.contains(remoteAddr)) {
            String forwarded = request.getHeader("X-Forwarded-For");
            if (forwarded != null && !forwarded.isBlank()) {
                return forwarded.split(",")[0].trim();
            }
        }
        return remoteAddr;
    }
}

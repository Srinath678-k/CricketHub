package com.crickethub.service;

import com.crickethub.entity.OtpPurpose;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.env.Environment;
import org.springframework.core.env.Profiles;
import org.springframework.stereotype.Service;

/**
 * Development-only OTP delivery provider.
 * Returns developmentOtp only when dev mode is enabled and the prod profile is NOT active.
 * Never logs OTP codes to application logs.
 */
@Service
public class DevelopmentOtpDeliveryProvider implements OtpDeliveryProvider {

    private final boolean devModeEnabled;

    public DevelopmentOtpDeliveryProvider(
        @Value("${app.otp.dev-mode:true}") boolean devModeFlag,
        Environment environment
    ) {
        boolean isProd = environment.acceptsProfiles(Profiles.of("prod"));
        this.devModeEnabled = devModeFlag && !isProd;
    }

    @Override
    public OtpDeliveryResult sendOtp(String e164Phone, String otpCode, OtpPurpose purpose) {
        if (devModeEnabled) {
            return new OtpDeliveryResult(true, otpCode);
        }
        return new OtpDeliveryResult(false, null);
    }

    @Override
    public boolean isDevelopmentMode() {
        return devModeEnabled;
    }
}

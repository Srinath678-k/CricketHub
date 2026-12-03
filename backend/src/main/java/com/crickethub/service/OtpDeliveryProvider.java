package com.crickethub.service;

import com.crickethub.entity.OtpPurpose;

/**
 * Abstraction for OTP delivery (development provider vs future SMS gateway).
 */
public interface OtpDeliveryProvider {

    record OtpDeliveryResult(boolean developmentMode, String developmentOtp) {}

    OtpDeliveryResult sendOtp(String e164Phone, String otpCode, OtpPurpose purpose);

    boolean isDevelopmentMode();
}

package com.crickethub.util;

import java.util.regex.Pattern;

/**
 * Normalizes mobile numbers to E.164 format, with strict Indian (+91) normalization.
 */
public final class PhoneNumberUtil {

    private static final Pattern INDIAN_E164 = Pattern.compile("^\\+91[6-9]\\d{9}$");
    private static final Pattern GENERIC_E164 = Pattern.compile("^\\+[1-9]\\d{7,14}$");

    private PhoneNumberUtil() {
    }

    public static String normalize(String countryCode, String mobileNumber, String combinedPhone) {
        String raw = combinedPhone;
        if ((raw == null || raw.isBlank()) && mobileNumber != null && !mobileNumber.isBlank()) {
            String digits = mobileNumber.replaceAll("[\\s\\-()]", "");
            if (digits.startsWith("+")) {
                raw = digits;
            } else {
                String cc = (countryCode == null || countryCode.isBlank()) ? "+91" : countryCode.trim();
                if (!cc.startsWith("+")) {
                    cc = "+" + cc.replaceAll("[^0-9]", "");
                }
                if ("+91".equals(cc) && digits.startsWith("0") && digits.length() == 11) {
                    digits = digits.substring(1);
                } else if ("+91".equals(cc) && digits.startsWith("91") && digits.length() == 12) {
                    digits = digits.substring(2);
                }
                raw = cc + digits;
            }
        }

        if (raw == null || raw.isBlank()) {
            throw new IllegalArgumentException("Mobile number is required");
        }

        String cleaned = raw.trim().replaceAll("[\\s\\-()]", "");
        if (!cleaned.startsWith("+")) {
            if (cleaned.matches("^[6-9]\\d{9}$")) {
                cleaned = "+91" + cleaned;
            } else if (cleaned.matches("^0[6-9]\\d{9}$")) {
                cleaned = "+91" + cleaned.substring(1);
            } else if (cleaned.matches("^91[6-9]\\d{9}$")) {
                cleaned = "+" + cleaned;
            } else if (cleaned.matches("^[1-9]\\d{7,14}$")) {
                cleaned = "+" + cleaned;
            }
        }

        if (cleaned.startsWith("+91")) {
            if (!INDIAN_E164.matcher(cleaned).matches()) {
                throw new IllegalArgumentException("Enter a valid 10-digit Indian mobile number starting with 6-9");
            }
            return cleaned;
        }

        if (!GENERIC_E164.matcher(cleaned).matches()) {
            throw new IllegalArgumentException("Enter a valid mobile number with country code (E.164 format)");
        }
        return cleaned;
    }

    public static String mask(String e164Phone) {
        if (e164Phone == null || e164Phone.length() < 6) {
            return "******";
        }
        int visibleTail = 4;
        int prefixLen = e164Phone.startsWith("+91") ? 3 : Math.min(3, e164Phone.length() - visibleTail);
        int maskLen = Math.max(2, e164Phone.length() - prefixLen - visibleTail);
        return e164Phone.substring(0, prefixLen)
            + "*".repeat(maskLen)
            + e164Phone.substring(e164Phone.length() - visibleTail);
    }
}

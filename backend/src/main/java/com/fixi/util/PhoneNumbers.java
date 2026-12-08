package com.fixi.util;

import com.fixi.exception.ApiException;
import org.springframework.http.HttpStatus;

/**
 * India-style mobile numbers: exactly 10 digits, starting with 6–9.
 * Accepts optional +91 / 91 country prefix and strips it.
 */
public final class PhoneNumbers {
    private PhoneNumbers() {}

    public static String normalize(String raw) {
        if (raw == null) return null;
        String digits = raw.replaceAll("\\D", "");
        if (digits.isEmpty()) return "";
        if (digits.length() == 12 && digits.startsWith("91")) {
            digits = digits.substring(2);
        } else if (digits.length() == 11 && digits.startsWith("0")) {
            digits = digits.substring(1);
        }
        return digits;
    }

    public static boolean isValid(String raw) {
        String digits = normalize(raw);
        return digits != null && digits.matches("[6-9]\\d{9}");
    }

    /** Blank allowed; non-blank must be a valid 10-digit Indian mobile. */
    public static String requireValidOrBlank(String raw) {
        if (raw == null || raw.isBlank()) return null;
        String digits = normalize(raw);
        if (!digits.matches("[6-9]\\d{9}")) {
            throw new ApiException(HttpStatus.BAD_REQUEST,
                    "Phone must be a valid 10-digit Indian mobile number");
        }
        return digits;
    }

    public static String requireValid(String raw) {
        String digits = requireValidOrBlank(raw);
        if (digits == null) {
            throw new ApiException(HttpStatus.BAD_REQUEST,
                    "Phone must be a valid 10-digit Indian mobile number");
        }
        return digits;
    }
}

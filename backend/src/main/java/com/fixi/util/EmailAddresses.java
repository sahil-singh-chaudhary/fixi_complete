package com.fixi.util;

import com.fixi.exception.ApiException;
import org.springframework.http.HttpStatus;

import java.util.regex.Pattern;

/**
 * Practical email format check for register / account update.
 * Intentionally looser than some HTML5 / Bean Validation defaults so common
 * real-world addresses (plus-tags, apostrophes, multi-part domains, .local demos) work.
 */
public final class EmailAddresses {
    private static final Pattern EMAIL = Pattern.compile(
            "^[A-Za-z0-9._%+'\\-]+@[A-Za-z0-9](?:[A-Za-z0-9-]*[A-Za-z0-9])?(?:\\.[A-Za-z0-9](?:[A-Za-z0-9-]*[A-Za-z0-9])?)+$"
    );

    private EmailAddresses() {}

    public static String normalize(String raw) {
        if (raw == null) return null;
        return raw.trim().toLowerCase();
    }

    public static boolean isValid(String raw) {
        if (raw == null || raw.isBlank()) return false;
        String email = normalize(raw);
        if (email.length() > 180) return false;
        if (email.contains(" ") || email.contains("..") || email.contains("@.")
                || email.startsWith(".") || email.endsWith(".")) {
            return false;
        }
        return EMAIL.matcher(email).matches();
    }

    public static String requireValid(String raw) {
        if (!isValid(raw)) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Enter a valid email address");
        }
        return normalize(raw);
    }
}

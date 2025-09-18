package com.letsplay.util;

import org.springframework.stereotype.Component;

import java.util.regex.Pattern;

@Component
public class InputSanitizer {

    // Pattern to detect potential MongoDB injection patterns
    private static final Pattern MONGO_INJECTION_PATTERN = Pattern.compile(
        ".*[\\$\\{\\}\\[\\]].*|.*\\b(function|eval|where)\\b.*",
        Pattern.CASE_INSENSITIVE
    );

    public String sanitizeString(String input) {
        if (input == null) {
            return null;
        }

        // Remove potential MongoDB operators and JavaScript
        String sanitized = input
            .replaceAll("[\\$\\{\\}\\[\\]]", "")
            .replaceAll("(?i)\\b(function|eval|where)\\b", "")
            .trim();

        return sanitized;
    }

    public boolean isValidInput(String input) {
        if (input == null || input.trim().isEmpty()) {
            return true; // Allow null/empty if validation allows
        }

        return !MONGO_INJECTION_PATTERN.matcher(input).matches();
    }
}

package edu.sst.independentmakersmarketplace.service;

import edu.sst.independentmakersmarketplace.exception.BadRequestException;
import java.util.LinkedHashSet;
import java.util.Set;
import java.util.regex.Pattern;

/**
 * Shared validation and normalization helpers for service-layer DTO handling.
 */
final class ServiceInputHelper {

    private static final Pattern EMAIL_PATTERN =
            Pattern.compile("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$");

    private ServiceInputHelper() {
    }

    static String requireNonBlank(String value, String fieldName, int maxLength) {
        if (value == null || value.isBlank()) {
            throw new BadRequestException(fieldName + " must not be null or blank");
        }
        String trimmed = value.trim();
        if (trimmed.length() > maxLength) {
            throw new BadRequestException(fieldName + " must be at most " + maxLength + " characters");
        }
        return trimmed;
    }

    static String normalizeOptionalText(String value, String fieldName, int maxLength) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        if (trimmed.length() > maxLength) {
            throw new BadRequestException(fieldName + " must be at most " + maxLength + " characters");
        }
        return trimmed;
    }

    static String validateEmail(String email) {
        String normalized = requireNonBlank(email, "email", 255);
        if (!EMAIL_PATTERN.matcher(normalized).matches()) {
            throw new BadRequestException("email must be a valid email address");
        }
        return normalized;
    }

    static Set<String> normalizeTags(Set<String> rawTags, String fieldName, boolean rejectNull) {
        if (rawTags == null) {
            if (rejectNull) {
                throw new BadRequestException(fieldName + " must not be null; supply [] to clear");
            }
            return new LinkedHashSet<>();
        }
        Set<String> normalized = new LinkedHashSet<>();
        for (String tag : rawTags) {
            if (tag == null || tag.isBlank()) {
                throw new BadRequestException(fieldName + " must not contain null or blank entries");
            }
            String trimmed = tag.trim();
            if (trimmed.length() > 100) {
                throw new BadRequestException(fieldName + " entries must be at most 100 characters");
            }
            normalized.add(trimmed);
        }
        return normalized;
    }
}

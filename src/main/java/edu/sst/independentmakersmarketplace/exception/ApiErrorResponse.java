package edu.sst.independentmakersmarketplace.exception;

import java.time.Instant;
import java.util.Map;

/**
 * Standardized API error payload returned to clients without internal details.
 */
public record ApiErrorResponse(
        Instant timestamp,
        int status,
        String error,
        String message,
        String path,
        Map<String, String> fieldErrors
) {
}

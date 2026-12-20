package com.krishinova.backend.dto.response;

/**
 * Safe configuration status for the Government Mandi API (never exposes secret keys).
 */
public record MandiConfigStatusResponse(
        boolean configured,
        boolean apiKeyConfigured,
        String resourceId,
        String baseUrl,
        String datasetName,
        String source,
        String message
) {
}

package com.krishinova.backend.dto.response;

import java.time.LocalDate;
import java.util.List;

/**
 * Paginated response payload for official Government Mandi prices.
 */
public record GovernmentMandiPriceResponse(
        List<MandiPriceDto> records,
        int page,
        int size,
        long totalElements,
        int totalPages,
        boolean hasNext,
        boolean hasPrevious,
        LocalDate latestArrivalDate,
        String datasetName,
        String resourceId,
        String source
) {

    public GovernmentMandiPriceResponse {
        records = records == null ? List.of() : List.copyOf(records);
    }
}

package com.krishinova.backend.dto.response;

import java.time.LocalDate;
import java.util.List;

/**
 * Mandi price comparison across markets sorted by modal price (descending).
 */
public record MandiComparisonResponse(
        String commodity,
        String state,
        LocalDate latestArrivalDate,
        MandiPriceDto highestModalMandi,
        MandiPriceDto lowestModalMandi,
        List<MandiPriceDto> markets,
        String datasetName,
        String resourceId,
        String source
) {

    public MandiComparisonResponse {
        markets = markets == null ? List.of() : List.copyOf(markets);
    }
}

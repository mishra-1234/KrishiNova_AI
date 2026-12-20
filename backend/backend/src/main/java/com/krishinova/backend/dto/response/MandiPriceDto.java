package com.krishinova.backend.dto.response;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * Normalized daily agricultural market (mandi) price entry from Data.gov.in / AGMARKNET.
 */
public record MandiPriceDto(
        String state,
        String district,
        String market,
        String commodity,
        String variety,
        String grade,
        LocalDate arrivalDate,
        String rawArrivalDate,
        BigDecimal minPrice,
        BigDecimal maxPrice,
        BigDecimal modalPrice,
        String priceUnit,
        String source
) {
}

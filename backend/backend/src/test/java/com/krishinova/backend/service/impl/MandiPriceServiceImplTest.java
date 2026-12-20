package com.krishinova.backend.service.impl;

import com.krishinova.backend.dto.response.GovernmentMandiPriceResponse;
import com.krishinova.backend.dto.response.MandiComparisonResponse;
import com.krishinova.backend.dto.response.MandiPriceDto;
import com.krishinova.backend.exception.BadRequestException;
import com.krishinova.backend.service.provider.GovernmentMandiProvider;
import com.krishinova.backend.service.provider.GovernmentMandiProvider.GovernmentMandiFetchResult;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class MandiPriceServiceImplTest {

    @Mock
    private GovernmentMandiProvider provider;

    private MandiPriceServiceImpl service;

    @BeforeEach
    void setUp() {
        service = new MandiPriceServiceImpl(provider);
    }

    private MandiPriceDto dto(String state, String district, String market, String commodity,
                              LocalDate date, String min, String max, String modal) {
        return new MandiPriceDto(
                state,
                district,
                market,
                commodity,
                "FAQ",
                "A",
                date,
                date.toString(),
                new BigDecimal(min),
                new BigDecimal(max),
                new BigDecimal(modal),
                "INR/QUINTAL",
                GovernmentMandiProvider.OFFICIAL_SOURCE
        );
    }

    @Test
    void getMandiPrices_validatesFiltersAndSupportsPagination() {
        assertThrows(BadRequestException.class,
                () -> service.getMandiPrices(null, null, null, null, null, null, -1, 20));
        assertThrows(BadRequestException.class,
                () -> service.getMandiPrices(null, null, null, null, null, null, 0, 101));
        assertThrows(BadRequestException.class,
                () -> service.getMandiPrices(null, null, null, null,
                        LocalDate.of(2026, 12, 20), LocalDate.of(2026, 12, 18), 0, 20));

        List<MandiPriceDto> items = List.of(
                dto("Odisha", "Ganjam", "Brahmapur", "Rice", LocalDate.of(2026, 12, 18), "2100", "2350", "2250"),
                dto("Odisha", "Cuttack", "Cuttack", "Rice", LocalDate.of(2026, 12, 17), "2050", "2300", "2180")
        );
        when(provider.fetchRecords("Odisha", null, null, "Rice", null, 0, 20))
                .thenReturn(new GovernmentMandiFetchResult(items, 25L));
        when(provider.getDatasetName()).thenReturn(GovernmentMandiProvider.OFFICIAL_DATASET_NAME);
        when(provider.getResourceId()).thenReturn(GovernmentMandiProvider.OFFICIAL_RESOURCE_ID);

        GovernmentMandiPriceResponse res = service.getMandiPrices(
                " Odisha ", null, null, " Rice ", null, null, 0, 20);

        assertEquals(2, res.records().size());
        assertEquals(25L, res.totalElements());
        assertEquals(2, res.totalPages());
        assertTrue(res.hasNext());
        assertFalse(res.hasPrevious());
        assertEquals(LocalDate.of(2026, 12, 18), res.latestArrivalDate());
    }

    @Test
    void getStatesDistrictsAndCommodities_returnSortedDistinctValues() {
        List<MandiPriceDto> items = List.of(
                dto("Odisha", "Ganjam", "Brahmapur", "Rice", LocalDate.of(2026, 12, 18), "2100", "2300", "2200"),
                dto("Maharashtra", "Nashik", "Lasalgaon", "Onion", LocalDate.of(2026, 12, 18), "1500", "1900", "1750"),
                dto("Odisha", "Cuttack", "Cuttack", "Rice", LocalDate.of(2026, 12, 18), "2000", "2250", "2120")
        );
        when(provider.fetchRecords(null, null, null, null, null, 0, 500))
                .thenReturn(new GovernmentMandiFetchResult(items, 3L));

        assertEquals(List.of("Maharashtra", "Odisha"), service.getAvailableStates());
        assertEquals(List.of("Onion", "Rice"), service.getAvailableCommodities(null));
        assertThrows(BadRequestException.class, () -> service.getDistrictsByState("  "));

        when(provider.fetchRecords("Odisha", null, null, null, null, 0, 500))
                .thenReturn(new GovernmentMandiFetchResult(List.of(items.get(0), items.get(2)), 2L));
        assertEquals(List.of("Cuttack", "Ganjam"), service.getDistrictsByState("Odisha"));
    }

    @Test
    void compareMandiPrices_sortsDescendingByModalPriceAndFindsExtremes() {
        assertThrows(BadRequestException.class,
                () -> service.compareMandiPrices(" ", "Odisha", null, null, null));

        List<MandiPriceDto> items = List.of(
                dto("Odisha", "Cuttack", "Cuttack", "Rice", LocalDate.of(2026, 12, 18), "2000", "2200", "2100"),
                dto("Odisha", "Ganjam", "Brahmapur", "Rice", LocalDate.of(2026, 12, 18), "2250", "2500", "2400"),
                dto("Odisha", "Puri", "Nimapada", "Rice", LocalDate.of(2026, 12, 17), "2100", "2350", "2250")
        );
        when(provider.fetchRecords("Odisha", null, null, "Rice", null, 0, 200))
                .thenReturn(new GovernmentMandiFetchResult(items, 3L));
        when(provider.getDatasetName()).thenReturn(GovernmentMandiProvider.OFFICIAL_DATASET_NAME);
        when(provider.getResourceId()).thenReturn(GovernmentMandiProvider.OFFICIAL_RESOURCE_ID);

        MandiComparisonResponse comparison = service.compareMandiPrices("Rice", "Odisha", null, null, null);
        assertEquals("Brahmapur", comparison.highestModalMandi().market());
        assertEquals("Cuttack", comparison.lowestModalMandi().market());
        assertEquals(new BigDecimal("2400"), comparison.markets().get(0).modalPrice());
        assertEquals(new BigDecimal("2250"), comparison.markets().get(1).modalPrice());
        assertEquals(new BigDecimal("2100"), comparison.markets().get(2).modalPrice());
    }
}

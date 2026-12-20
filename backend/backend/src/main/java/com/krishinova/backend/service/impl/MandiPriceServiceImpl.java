package com.krishinova.backend.service.impl;

import com.krishinova.backend.dto.response.GovernmentMandiPriceResponse;
import com.krishinova.backend.dto.response.MandiComparisonResponse;
import com.krishinova.backend.dto.response.MandiConfigStatusResponse;
import com.krishinova.backend.dto.response.MandiPriceDto;
import com.krishinova.backend.exception.BadRequestException;
import com.krishinova.backend.service.MandiPriceService;
import com.krishinova.backend.service.provider.GovernmentMandiProvider;
import com.krishinova.backend.service.provider.GovernmentMandiProvider.GovernmentMandiFetchResult;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;

@Service
public class MandiPriceServiceImpl implements MandiPriceService {

    private static final int MAX_FILTER_LENGTH = 100;
    private static final int MAX_PAGE_SIZE = 100;
    private static final int LOOKUP_FETCH_LIMIT = 500;

    private final GovernmentMandiProvider provider;

    public MandiPriceServiceImpl(GovernmentMandiProvider provider) {
        this.provider = provider;
    }

    @Override
    public MandiConfigStatusResponse getConfigurationStatus() {
        boolean configured = provider.isConfigured();
        String message = configured
                ? "Government Mandi API configuration is active."
                : provider.getConfigurationIssueMessage();
        return new MandiConfigStatusResponse(
                configured,
                provider.isApiKeyConfigured(),
                provider.getResourceId(),
                provider.getBaseUrl(),
                provider.getDatasetName(),
                GovernmentMandiProvider.OFFICIAL_SOURCE,
                message
        );
    }

    @Override
    public GovernmentMandiPriceResponse getMandiPrices(
            String state,
            String district,
            String market,
            String commodity,
            LocalDate fromDate,
            LocalDate toDate,
            int page,
            int size) {
        if (page < 0) {
            throw new BadRequestException("Page index must be 0 or greater.");
        }
        if (size < 1 || size > MAX_PAGE_SIZE) {
            throw new BadRequestException("Page size must be between 1 and " + MAX_PAGE_SIZE + ".");
        }
        if (fromDate != null && toDate != null && fromDate.isAfter(toDate)) {
            throw new BadRequestException("fromDate must not be after toDate.");
        }

        String cleanState = cleanFilter(state, "state");
        String cleanDistrict = cleanFilter(district, "district");
        String cleanMarket = cleanFilter(market, "market");
        String cleanCommodity = cleanFilter(commodity, "commodity");

        boolean hasRange = (fromDate != null || toDate != null)
                && !(fromDate != null && fromDate.equals(toDate));

        if (!hasRange) {
            int offset = page * size;
            GovernmentMandiFetchResult result = provider.fetchRecords(
                    cleanState, cleanDistrict, cleanMarket, cleanCommodity, fromDate, offset, size);
            List<MandiPriceDto> records = result.records();
            long totalElements = result.total();
            int totalPages = totalElements == 0 ? 0 : (int) Math.ceil((double) totalElements / size);
            LocalDate latestDate = resolveLatestArrivalDate(records);
            return new GovernmentMandiPriceResponse(
                    records,
                    page,
                    size,
                    totalElements,
                    totalPages,
                    page + 1 < totalPages,
                    page > 0 && totalPages > 0,
                    latestDate,
                    provider.getDatasetName(),
                    provider.getResourceId(),
                    GovernmentMandiProvider.OFFICIAL_SOURCE
            );
        }

        GovernmentMandiFetchResult fetched = provider.fetchRecords(
                cleanState, cleanDistrict, cleanMarket, cleanCommodity, null, 0, LOOKUP_FETCH_LIMIT);
        List<MandiPriceDto> filtered = filterByDateRange(fetched.records(), fromDate, toDate);
        long totalElements = filtered.size();
        int totalPages = totalElements == 0 ? 0 : (int) Math.ceil((double) totalElements / size);
        int start = Math.min(page * size, filtered.size());
        int end = Math.min(start + size, filtered.size());
        List<MandiPriceDto> slice = filtered.subList(start, end);

        return new GovernmentMandiPriceResponse(
                slice,
                page,
                size,
                totalElements,
                totalPages,
                page + 1 < totalPages,
                page > 0 && totalPages > 0,
                resolveLatestArrivalDate(filtered),
                provider.getDatasetName(),
                provider.getResourceId(),
                GovernmentMandiProvider.OFFICIAL_SOURCE
        );
    }

    @Override
    public List<String> getAvailableStates() {
        GovernmentMandiFetchResult result = provider.fetchRecords(
                null, null, null, null, null, 0, LOOKUP_FETCH_LIMIT);
        return result.records().stream()
                .map(MandiPriceDto::state)
                .filter(s -> s != null && !s.isBlank())
                .distinct()
                .sorted(String.CASE_INSENSITIVE_ORDER)
                .toList();
    }

    @Override
    public List<String> getDistrictsByState(String state) {
        String cleanState = cleanRequiredFilter(state, "State");
        GovernmentMandiFetchResult result = provider.fetchRecords(
                cleanState, null, null, null, null, 0, LOOKUP_FETCH_LIMIT);
        return result.records().stream()
                .map(MandiPriceDto::district)
                .filter(d -> d != null && !d.isBlank())
                .distinct()
                .sorted(String.CASE_INSENSITIVE_ORDER)
                .toList();
    }

    @Override
    public List<String> getMarkets(String state, String district) {
        String cleanState = cleanFilter(state, "state");
        String cleanDistrict = cleanFilter(district, "district");
        GovernmentMandiFetchResult result = provider.fetchRecords(
                cleanState, cleanDistrict, null, null, null, 0, LOOKUP_FETCH_LIMIT);
        return result.records().stream()
                .map(MandiPriceDto::market)
                .filter(m -> m != null && !m.isBlank())
                .distinct()
                .sorted(String.CASE_INSENSITIVE_ORDER)
                .toList();
    }

    @Override
    public List<String> getAvailableCommodities(String state) {
        String cleanState = cleanFilter(state, "state");
        GovernmentMandiFetchResult result = provider.fetchRecords(
                cleanState, null, null, null, null, 0, LOOKUP_FETCH_LIMIT);
        return result.records().stream()
                .map(MandiPriceDto::commodity)
                .filter(c -> c != null && !c.isBlank())
                .distinct()
                .sorted(String.CASE_INSENSITIVE_ORDER)
                .toList();
    }

    @Override
    public MandiComparisonResponse compareMandiPrices(
            String commodity,
            String state,
            String district,
            LocalDate fromDate,
            LocalDate toDate) {
        String cleanCommodity = cleanRequiredFilter(commodity, "Commodity");
        String cleanState = cleanFilter(state, "state");
        String cleanDistrict = cleanFilter(district, "district");
        if (fromDate != null && toDate != null && fromDate.isAfter(toDate)) {
            throw new BadRequestException("fromDate must not be after toDate.");
        }

        LocalDate exactDate = (fromDate != null && fromDate.equals(toDate)) ? fromDate : null;
        GovernmentMandiFetchResult result = provider.fetchRecords(
                cleanState, cleanDistrict, null, cleanCommodity, exactDate, 0, 200);

        List<MandiPriceDto> filtered = exactDate != null
                ? result.records()
                : filterByDateRange(result.records(), fromDate, toDate);

        List<MandiPriceDto> sorted = filtered.stream()
                .sorted(Comparator
                        .comparing(MandiPriceDto::modalPrice, Comparator.nullsLast(Comparator.reverseOrder()))
                        .thenComparing(MandiPriceDto::market, Comparator.nullsLast(String.CASE_INSENSITIVE_ORDER)))
                .toList();

        List<MandiPriceDto> withModalPrice = sorted.stream()
                .filter(item -> item.modalPrice() != null)
                .toList();

        MandiPriceDto highest = withModalPrice.isEmpty() ? null : withModalPrice.getFirst();
        MandiPriceDto lowest = withModalPrice.isEmpty() ? null : withModalPrice.getLast();

        return new MandiComparisonResponse(
                cleanCommodity,
                cleanState,
                resolveLatestArrivalDate(sorted),
                highest,
                lowest,
                sorted,
                provider.getDatasetName(),
                provider.getResourceId(),
                GovernmentMandiProvider.OFFICIAL_SOURCE
        );
    }

    private List<MandiPriceDto> filterByDateRange(List<MandiPriceDto> records, LocalDate fromDate, LocalDate toDate) {
        if (fromDate == null && toDate == null) {
            return records;
        }
        return records.stream()
                .filter(item -> {
                    LocalDate date = item.arrivalDate();
                    if (date == null) {
                        return false;
                    }
                    if (fromDate != null && date.isBefore(fromDate)) {
                        return false;
                    }
                    return toDate == null || !date.isAfter(toDate);
                })
                .toList();
    }

    private LocalDate resolveLatestArrivalDate(List<MandiPriceDto> records) {
        return records.stream()
                .map(MandiPriceDto::arrivalDate)
                .filter(Objects::nonNull)
                .max(LocalDate::compareTo)
                .orElse(null);
    }

    private String cleanFilter(String value, String fieldName) {
        if (value == null || value.isBlank()) {
            return null;
        }
        String trimmed = value.trim();
        if (trimmed.length() > MAX_FILTER_LENGTH) {
            throw new BadRequestException(fieldName + " filter exceeds maximum length of " + MAX_FILTER_LENGTH);
        }
        return trimmed;
    }

    private String cleanRequiredFilter(String value, String fieldName) {
        String cleaned = cleanFilter(value, fieldName);
        if (cleaned == null) {
            throw new BadRequestException(fieldName + " query parameter is required.");
        }
        return cleaned;
    }
}

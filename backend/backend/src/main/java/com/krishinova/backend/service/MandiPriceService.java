package com.krishinova.backend.service;

import com.krishinova.backend.dto.response.GovernmentMandiPriceResponse;
import com.krishinova.backend.dto.response.MandiComparisonResponse;
import com.krishinova.backend.dto.response.MandiConfigStatusResponse;

import java.time.LocalDate;
import java.util.List;

public interface MandiPriceService {

    MandiConfigStatusResponse getConfigurationStatus();

    GovernmentMandiPriceResponse getMandiPrices(
            String state,
            String district,
            String market,
            String commodity,
            LocalDate fromDate,
            LocalDate toDate,
            int page,
            int size
    );

    List<String> getAvailableStates();

    List<String> getDistrictsByState(String state);

    List<String> getMarkets(String state, String district);

    List<String> getAvailableCommodities(String state);

    MandiComparisonResponse compareMandiPrices(
            String commodity,
            String state,
            String district,
            LocalDate fromDate,
            LocalDate toDate
    );
}

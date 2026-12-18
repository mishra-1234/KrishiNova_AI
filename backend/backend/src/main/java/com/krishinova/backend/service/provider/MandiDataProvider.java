package com.krishinova.backend.service.provider;

import com.krishinova.backend.dto.response.MandiPriceResponse;

import java.time.LocalDate;
import java.util.List;

public interface MandiDataProvider {

    boolean isConfigured();

    List<MandiPriceResponse> fetchPrices(String crop, String state, String district, String market, LocalDate date);

    List<String> fetchMarkets(String state, String district);
}

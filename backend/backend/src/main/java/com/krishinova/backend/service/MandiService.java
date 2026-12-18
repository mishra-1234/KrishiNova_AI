package com.krishinova.backend.service;

import com.krishinova.backend.dto.response.MandiPriceResponse;
import com.krishinova.backend.dto.response.PageResponse;

import java.time.LocalDate;
import java.util.List;

public interface MandiService {

    PageResponse<MandiPriceResponse> getPrices(
            String crop, String state, String district, String market, LocalDate date, int page, int size);

    List<MandiPriceResponse> getPricesByCrop(String cropName, String state, String district, LocalDate date);

    List<String> getMarkets(String state, String district);
}

package com.krishinova.backend.service;

import com.krishinova.backend.dto.request.YieldPredictionRequest;
import com.krishinova.backend.dto.response.PageResponse;
import com.krishinova.backend.dto.response.YieldPredictionResponse;

public interface YieldPredictionService {

    YieldPredictionResponse predictYield(String email, YieldPredictionRequest request);

    PageResponse<YieldPredictionResponse> getHistory(String email, int page, int size);

    YieldPredictionResponse getPredictionById(String email, Long id);
}

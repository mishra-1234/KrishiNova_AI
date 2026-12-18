package com.krishinova.backend.service;

import com.krishinova.backend.dto.request.FertilizerRequest;
import com.krishinova.backend.dto.response.FertilizerResponse;
import com.krishinova.backend.dto.response.PageResponse;

public interface FertilizerService {

    FertilizerResponse recommend(String email, FertilizerRequest request);

    PageResponse<FertilizerResponse> getHistory(String email, int page, int size);

    FertilizerResponse getById(String email, Long id);
}

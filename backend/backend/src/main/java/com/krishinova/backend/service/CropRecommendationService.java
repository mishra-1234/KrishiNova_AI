package com.krishinova.backend.service;

import com.krishinova.backend.dto.request.CropRecommendationRequest;
import com.krishinova.backend.dto.response.CropRecommendationResponse;
import com.krishinova.backend.dto.response.PageResponse;

public interface CropRecommendationService {

    CropRecommendationResponse recommendCrops(String email, CropRecommendationRequest request);

    PageResponse<CropRecommendationResponse> getMyRecommendations(String email, int page, int size);

    CropRecommendationResponse getRecommendationById(String email, Long id);
}

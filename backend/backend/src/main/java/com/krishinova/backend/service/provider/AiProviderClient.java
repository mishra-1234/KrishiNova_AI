package com.krishinova.backend.service.provider;

import com.krishinova.backend.dto.request.CropRecommendationRequest;
import com.krishinova.backend.dto.request.YieldPredictionRequest;
import com.krishinova.backend.dto.response.CropRecommendationResponse;
import com.krishinova.backend.dto.response.RiceDiseasePredictionResponse;
import com.krishinova.backend.entity.Crop;

import java.nio.file.Path;
import java.util.List;
import java.util.Optional;

public interface AiProviderClient {

    Optional<List<CropRecommendationResponse.RecommendedCropItem>> recommendCrops(CropRecommendationRequest request);

    Optional<YieldPredictionAiResult> predictYield(YieldPredictionRequest request, Crop crop);

    DiseaseDetectionAiResult detectDisease(Path imagePath, String cropName);

    RiceDiseasePredictionResponse predictRiceDisease(byte[] imageBytes, String fileName, String contentType);

    record YieldPredictionAiResult(
            Double estimatedYield,
            String yieldUnit,
            Double confidence,
            List<String> influencingFactors,
            List<String> improvementSuggestions
    ) {
    }

    record DiseaseDetectionAiResult(
            String diseaseName,
            Double confidence,
            String symptoms,
            String severity,
            String treatmentRecommendations
    ) {
    }
}

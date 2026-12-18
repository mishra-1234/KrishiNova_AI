package com.krishinova.backend.dto.response;

import java.util.List;

/**
 * Structured rice leaf disease prediction returned from the Python AI inference service.
 */
public record RiceDiseasePredictionResponse(
        boolean success,
        String predictedDisease,
        double confidence,
        List<DiseaseCandidate> top3Predictions,
        String modelVersion,
        String warning
) {

    public RiceDiseasePredictionResponse {
        top3Predictions = top3Predictions == null ? List.of() : List.copyOf(top3Predictions);
    }

    public record DiseaseCandidate(
            String disease,
            double confidence
    ) {
    }
}

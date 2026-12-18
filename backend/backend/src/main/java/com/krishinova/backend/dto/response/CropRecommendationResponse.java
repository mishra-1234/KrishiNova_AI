package com.krishinova.backend.dto.response;

import com.krishinova.backend.enums.Season;

import java.time.LocalDateTime;
import java.util.List;

public class CropRecommendationResponse {

    private Long id;
    private Long farmId;
    private String source;
    private boolean aiProviderConnected;
    private String notice;
    private List<RecommendedCropItem> recommendedCrops;
    private LocalDateTime createdAt;

    public CropRecommendationResponse() {
    }

    public static class RecommendedCropItem {
        private String cropName;
        private double suitabilityScore;
        private int expectedGrowingDurationDays;
        private String requiredWater;
        private Season suitableSeason;
        private String explanation;
        private String precautions;

        public RecommendedCropItem() {
        }

        public RecommendedCropItem(
                String cropName,
                double suitabilityScore,
                int expectedGrowingDurationDays,
                String requiredWater,
                Season suitableSeason,
                String explanation,
                String precautions) {
            this.cropName = cropName;
            this.suitabilityScore = suitabilityScore;
            this.expectedGrowingDurationDays = expectedGrowingDurationDays;
            this.requiredWater = requiredWater;
            this.suitableSeason = suitableSeason;
            this.explanation = explanation;
            this.precautions = precautions;
        }

        public String getCropName() {
            return cropName;
        }

        public void setCropName(String cropName) {
            this.cropName = cropName;
        }

        public double getSuitabilityScore() {
            return suitabilityScore;
        }

        public void setSuitabilityScore(double suitabilityScore) {
            this.suitabilityScore = suitabilityScore;
        }

        public int getExpectedGrowingDurationDays() {
            return expectedGrowingDurationDays;
        }

        public void setExpectedGrowingDurationDays(int expectedGrowingDurationDays) {
            this.expectedGrowingDurationDays = expectedGrowingDurationDays;
        }

        public String getRequiredWater() {
            return requiredWater;
        }

        public void setRequiredWater(String requiredWater) {
            this.requiredWater = requiredWater;
        }

        public Season getSuitableSeason() {
            return suitableSeason;
        }

        public void setSuitableSeason(Season suitableSeason) {
            this.suitableSeason = suitableSeason;
        }

        public String getExplanation() {
            return explanation;
        }

        public void setExplanation(String explanation) {
            this.explanation = explanation;
        }

        public String getPrecautions() {
            return precautions;
        }

        public void setPrecautions(String precautions) {
            this.precautions = precautions;
        }
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Long getFarmId() {
        return farmId;
    }

    public void setFarmId(Long farmId) {
        this.farmId = farmId;
    }

    public String getSource() {
        return source;
    }

    public void setSource(String source) {
        this.source = source;
    }

    public boolean isAiProviderConnected() {
        return aiProviderConnected;
    }

    public void setAiProviderConnected(boolean aiProviderConnected) {
        this.aiProviderConnected = aiProviderConnected;
    }

    public String getNotice() {
        return notice;
    }

    public void setNotice(String notice) {
        this.notice = notice;
    }

    public List<RecommendedCropItem> getRecommendedCrops() {
        return recommendedCrops;
    }

    public void setRecommendedCrops(List<RecommendedCropItem> recommendedCrops) {
        this.recommendedCrops = recommendedCrops;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }
}

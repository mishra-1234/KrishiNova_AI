package com.krishinova.backend.dto.response;

import com.krishinova.backend.enums.IrrigationType;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

public class YieldPredictionResponse {

    private Long id;
    private Long farmId;
    private Long cropId;
    private String cropName;
    private Double cultivatedArea;
    private IrrigationType irrigationType;
    private LocalDate sowingDate;
    private Double estimatedYield;
    private String yieldUnit;
    private Double predictionConfidence;
    private String source;
    private String limitations;
    private List<String> influencingFactors;
    private List<String> improvementSuggestions;
    private LocalDateTime createdAt;

    public YieldPredictionResponse() {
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

    public Long getCropId() {
        return cropId;
    }

    public void setCropId(Long cropId) {
        this.cropId = cropId;
    }

    public String getCropName() {
        return cropName;
    }

    public void setCropName(String cropName) {
        this.cropName = cropName;
    }

    public Double getCultivatedArea() {
        return cultivatedArea;
    }

    public void setCultivatedArea(Double cultivatedArea) {
        this.cultivatedArea = cultivatedArea;
    }

    public IrrigationType getIrrigationType() {
        return irrigationType;
    }

    public void setIrrigationType(IrrigationType irrigationType) {
        this.irrigationType = irrigationType;
    }

    public LocalDate getSowingDate() {
        return sowingDate;
    }

    public void setSowingDate(LocalDate sowingDate) {
        this.sowingDate = sowingDate;
    }

    public Double getEstimatedYield() {
        return estimatedYield;
    }

    public void setEstimatedYield(Double estimatedYield) {
        this.estimatedYield = estimatedYield;
    }

    public String getYieldUnit() {
        return yieldUnit;
    }

    public void setYieldUnit(String yieldUnit) {
        this.yieldUnit = yieldUnit;
    }

    public Double getPredictionConfidence() {
        return predictionConfidence;
    }

    public void setPredictionConfidence(Double predictionConfidence) {
        this.predictionConfidence = predictionConfidence;
    }

    public String getSource() {
        return source;
    }

    public void setSource(String source) {
        this.source = source;
    }

    public String getLimitations() {
        return limitations;
    }

    public void setLimitations(String limitations) {
        this.limitations = limitations;
    }

    public List<String> getInfluencingFactors() {
        return influencingFactors;
    }

    public void setInfluencingFactors(List<String> influencingFactors) {
        this.influencingFactors = influencingFactors;
    }

    public List<String> getImprovementSuggestions() {
        return improvementSuggestions;
    }

    public void setImprovementSuggestions(List<String> improvementSuggestions) {
        this.improvementSuggestions = improvementSuggestions;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }
}

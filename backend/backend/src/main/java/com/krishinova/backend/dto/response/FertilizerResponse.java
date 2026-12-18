package com.krishinova.backend.dto.response;

import com.krishinova.backend.entity.FertilizerRecommendation;

import java.time.LocalDateTime;

public class FertilizerResponse {

    private Long id;
    private Long farmId;
    private String cropName;
    private String fertilizerName;
    private String npkComposition;
    private Double suggestedQuantity;
    private String unit;
    private String applicationMethod;
    private String applicationTiming;
    private String precautions;
    private String explanation;
    private String source;
    private LocalDateTime createdAt;

    public FertilizerResponse() {
    }

    public static FertilizerResponse fromEntity(FertilizerRecommendation entity) {
        FertilizerResponse response = new FertilizerResponse();
        response.setId(entity.getId());
        response.setFarmId(entity.getFarm() != null ? entity.getFarm().getId() : null);
        response.setCropName(entity.getCropName());
        response.setFertilizerName(entity.getFertilizerName());
        response.setNpkComposition(entity.getNpkComposition());
        response.setSuggestedQuantity(entity.getSuggestedQuantity());
        response.setUnit(entity.getUnit());
        response.setApplicationMethod(entity.getApplicationMethod());
        response.setApplicationTiming(entity.getApplicationTiming());
        response.setPrecautions(entity.getPrecautions());
        response.setExplanation(entity.getExplanation());
        response.setSource(entity.getSource());
        response.setCreatedAt(entity.getCreatedAt());
        return response;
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

    public String getCropName() {
        return cropName;
    }

    public void setCropName(String cropName) {
        this.cropName = cropName;
    }

    public String getFertilizerName() {
        return fertilizerName;
    }

    public void setFertilizerName(String fertilizerName) {
        this.fertilizerName = fertilizerName;
    }

    public String getNpkComposition() {
        return npkComposition;
    }

    public void setNpkComposition(String npkComposition) {
        this.npkComposition = npkComposition;
    }

    public Double getSuggestedQuantity() {
        return suggestedQuantity;
    }

    public void setSuggestedQuantity(Double suggestedQuantity) {
        this.suggestedQuantity = suggestedQuantity;
    }

    public String getUnit() {
        return unit;
    }

    public void setUnit(String unit) {
        this.unit = unit;
    }

    public String getApplicationMethod() {
        return applicationMethod;
    }

    public void setApplicationMethod(String applicationMethod) {
        this.applicationMethod = applicationMethod;
    }

    public String getApplicationTiming() {
        return applicationTiming;
    }

    public void setApplicationTiming(String applicationTiming) {
        this.applicationTiming = applicationTiming;
    }

    public String getPrecautions() {
        return precautions;
    }

    public void setPrecautions(String precautions) {
        this.precautions = precautions;
    }

    public String getExplanation() {
        return explanation;
    }

    public void setExplanation(String explanation) {
        this.explanation = explanation;
    }

    public String getSource() {
        return source;
    }

    public void setSource(String source) {
        this.source = source;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }
}

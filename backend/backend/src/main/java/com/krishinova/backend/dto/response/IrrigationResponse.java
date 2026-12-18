package com.krishinova.backend.dto.response;

import com.krishinova.backend.entity.IrrigationRecommendation;
import com.krishinova.backend.enums.IrrigationType;
import com.krishinova.backend.enums.SoilType;

import java.time.LocalDateTime;

public class IrrigationResponse {

    private Long id;
    private Long farmId;
    private String cropName;
    private SoilType soilType;
    private IrrigationType irrigationType;
    private Double suggestedWaterLitersPerAcre;
    private Integer irrigationFrequencyDays;
    private Boolean irrigationNeededNow;
    private String explanation;
    private String limitations;
    private LocalDateTime createdAt;

    public IrrigationResponse() {
    }

    public static IrrigationResponse fromEntity(IrrigationRecommendation entity) {
        IrrigationResponse response = new IrrigationResponse();
        response.setId(entity.getId());
        response.setFarmId(entity.getFarm() != null ? entity.getFarm().getId() : null);
        response.setCropName(entity.getCropName());
        response.setSoilType(entity.getSoilType());
        response.setIrrigationType(entity.getIrrigationType());
        response.setSuggestedWaterLitersPerAcre(entity.getSuggestedWaterLitersPerAcre());
        response.setIrrigationFrequencyDays(entity.getIrrigationFrequencyDays());
        response.setIrrigationNeededNow(entity.getIrrigationNeededNow());
        response.setExplanation(entity.getExplanation());
        response.setLimitations(entity.getLimitations());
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

    public SoilType getSoilType() {
        return soilType;
    }

    public void setSoilType(SoilType soilType) {
        this.soilType = soilType;
    }

    public IrrigationType getIrrigationType() {
        return irrigationType;
    }

    public void setIrrigationType(IrrigationType irrigationType) {
        this.irrigationType = irrigationType;
    }

    public Double getSuggestedWaterLitersPerAcre() {
        return suggestedWaterLitersPerAcre;
    }

    public void setSuggestedWaterLitersPerAcre(Double suggestedWaterLitersPerAcre) {
        this.suggestedWaterLitersPerAcre = suggestedWaterLitersPerAcre;
    }

    public Integer getIrrigationFrequencyDays() {
        return irrigationFrequencyDays;
    }

    public void setIrrigationFrequencyDays(Integer irrigationFrequencyDays) {
        this.irrigationFrequencyDays = irrigationFrequencyDays;
    }

    public Boolean getIrrigationNeededNow() {
        return irrigationNeededNow;
    }

    public void setIrrigationNeededNow(Boolean irrigationNeededNow) {
        this.irrigationNeededNow = irrigationNeededNow;
    }

    public String getExplanation() {
        return explanation;
    }

    public void setExplanation(String explanation) {
        this.explanation = explanation;
    }

    public String getLimitations() {
        return limitations;
    }

    public void setLimitations(String limitations) {
        this.limitations = limitations;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }
}

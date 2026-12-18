package com.krishinova.backend.dto.response;

import com.krishinova.backend.entity.CropCycle;
import com.krishinova.backend.enums.CropCycleStatus;

import java.time.LocalDate;
import java.time.LocalDateTime;

public class CropCycleResponse {

    private Long id;
    private Long farmId;
    private String farmName;
    private Long cropId;
    private String cropName;
    private LocalDate sowingDate;
    private LocalDate expectedHarvestDate;
    private LocalDate actualHarvestDate;
    private Double cultivatedArea;
    private CropCycleStatus status;
    private Double expectedYield;
    private Double actualYield;
    private String yieldUnit;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    public CropCycleResponse() {
    }

    public static CropCycleResponse fromEntity(CropCycle cycle) {
        CropCycleResponse response = new CropCycleResponse();
        response.setId(cycle.getId());
        response.setFarmId(cycle.getFarm().getId());
        response.setFarmName(cycle.getFarm().getFarmName());
        response.setCropId(cycle.getCrop().getId());
        response.setCropName(cycle.getCrop().getName());
        response.setSowingDate(cycle.getSowingDate());
        response.setExpectedHarvestDate(cycle.getExpectedHarvestDate());
        response.setActualHarvestDate(cycle.getActualHarvestDate());
        response.setCultivatedArea(cycle.getCultivatedArea());
        response.setStatus(cycle.getStatus());
        response.setExpectedYield(cycle.getExpectedYield());
        response.setActualYield(cycle.getActualYield());
        response.setYieldUnit(cycle.getYieldUnit());
        response.setCreatedAt(cycle.getCreatedAt());
        response.setUpdatedAt(cycle.getUpdatedAt());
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

    public String getFarmName() {
        return farmName;
    }

    public void setFarmName(String farmName) {
        this.farmName = farmName;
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

    public LocalDate getSowingDate() {
        return sowingDate;
    }

    public void setSowingDate(LocalDate sowingDate) {
        this.sowingDate = sowingDate;
    }

    public LocalDate getExpectedHarvestDate() {
        return expectedHarvestDate;
    }

    public void setExpectedHarvestDate(LocalDate expectedHarvestDate) {
        this.expectedHarvestDate = expectedHarvestDate;
    }

    public LocalDate getActualHarvestDate() {
        return actualHarvestDate;
    }

    public void setActualHarvestDate(LocalDate actualHarvestDate) {
        this.actualHarvestDate = actualHarvestDate;
    }

    public Double getCultivatedArea() {
        return cultivatedArea;
    }

    public void setCultivatedArea(Double cultivatedArea) {
        this.cultivatedArea = cultivatedArea;
    }

    public CropCycleStatus getStatus() {
        return status;
    }

    public void setStatus(CropCycleStatus status) {
        this.status = status;
    }

    public Double getExpectedYield() {
        return expectedYield;
    }

    public void setExpectedYield(Double expectedYield) {
        this.expectedYield = expectedYield;
    }

    public Double getActualYield() {
        return actualYield;
    }

    public void setActualYield(Double actualYield) {
        this.actualYield = actualYield;
    }

    public String getYieldUnit() {
        return yieldUnit;
    }

    public void setYieldUnit(String yieldUnit) {
        this.yieldUnit = yieldUnit;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }

    public LocalDateTime getUpdatedAt() {
        return updatedAt;
    }

    public void setUpdatedAt(LocalDateTime updatedAt) {
        this.updatedAt = updatedAt;
    }
}

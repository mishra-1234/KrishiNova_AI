package com.krishinova.backend.dto.response;

import com.krishinova.backend.entity.Farm;
import com.krishinova.backend.enums.IrrigationType;
import com.krishinova.backend.enums.LandUnit;
import com.krishinova.backend.enums.SoilType;

import java.time.LocalDateTime;

/**
 * Public farm DTO. Exposes safe farmer identifier and name without internal entity graphs or passwords.
 */
public class FarmResponse {

    private Long id;
    private String farmName;
    private Double landArea;
    private LandUnit landUnit;
    private SoilType soilType;
    private IrrigationType irrigationType;
    private String state;
    private String district;
    private String village;
    private Long farmerId;
    private String farmerName;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    public FarmResponse() {
    }

    public static FarmResponse fromEntity(Farm farm) {
        FarmResponse response = new FarmResponse();
        response.setId(farm.getId());
        response.setFarmName(farm.getFarmName());
        response.setLandArea(farm.getLandArea());
        response.setLandUnit(farm.getLandUnit());
        response.setSoilType(farm.getSoilType());
        response.setIrrigationType(farm.getIrrigationType());
        response.setState(farm.getState());
        response.setDistrict(farm.getDistrict());
        response.setVillage(farm.getVillage());
        response.setFarmerId(farm.getFarmer().getId());
        response.setFarmerName(farm.getFarmer().getFullName());
        response.setCreatedAt(farm.getCreatedAt());
        response.setUpdatedAt(farm.getUpdatedAt());
        return response;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getFarmName() {
        return farmName;
    }

    public void setFarmName(String farmName) {
        this.farmName = farmName;
    }

    public Double getLandArea() {
        return landArea;
    }

    public void setLandArea(Double landArea) {
        this.landArea = landArea;
    }

    public LandUnit getLandUnit() {
        return landUnit;
    }

    public void setLandUnit(LandUnit landUnit) {
        this.landUnit = landUnit;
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

    public String getState() {
        return state;
    }

    public void setState(String state) {
        this.state = state;
    }

    public String getDistrict() {
        return district;
    }

    public void setDistrict(String district) {
        this.district = district;
    }

    public String getVillage() {
        return village;
    }

    public void setVillage(String village) {
        this.village = village;
    }

    public Long getFarmerId() {
        return farmerId;
    }

    public void setFarmerId(Long farmerId) {
        this.farmerId = farmerId;
    }

    public String getFarmerName() {
        return farmerName;
    }

    public void setFarmerName(String farmerName) {
        this.farmerName = farmerName;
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

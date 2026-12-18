package com.krishinova.backend.dto.request;

import com.krishinova.backend.enums.IrrigationType;
import com.krishinova.backend.enums.LandUnit;
import com.krishinova.backend.enums.SoilType;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

/**
 * Request DTO for creating or updating a farm.
 * Owner is derived strictly from the X-User-Email header, never from the request body.
 */
public class FarmRequest {

    @NotBlank(message = "Farm name is required")
    @Size(max = 120, message = "Farm name must not exceed 120 characters")
    private String farmName;

    @NotNull(message = "Land area is required")
    @Positive(message = "Land area must be greater than zero")
    private Double landArea;

    @NotNull(message = "Land unit is required")
    private LandUnit landUnit;

    @NotNull(message = "Soil type is required")
    private SoilType soilType;

    @NotNull(message = "Irrigation type is required")
    private IrrigationType irrigationType;

    @NotBlank(message = "State is required")
    @Size(max = 100, message = "State must not exceed 100 characters")
    private String state;

    @NotBlank(message = "District is required")
    @Size(max = 100, message = "District must not exceed 100 characters")
    private String district;

    @NotBlank(message = "Village is required")
    @Size(max = 100, message = "Village must not exceed 100 characters")
    private String village;

    public FarmRequest() {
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
}

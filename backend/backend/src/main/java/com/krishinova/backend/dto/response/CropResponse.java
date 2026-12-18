package com.krishinova.backend.dto.response;

import com.krishinova.backend.entity.Crop;
import com.krishinova.backend.enums.Season;

public class CropResponse {

    private Long id;
    private String name;
    private String category;
    private String scientificName;
    private Season growingSeason;
    private String suitableSoilTypes;
    private String suitableTemperatureRange;
    private String waterRequirement;
    private Integer growthDurationDays;
    private String description;

    public CropResponse() {
    }

    public static CropResponse fromEntity(Crop crop) {
        CropResponse response = new CropResponse();
        response.setId(crop.getId());
        response.setName(crop.getName());
        response.setCategory(crop.getCategory());
        response.setScientificName(crop.getScientificName());
        response.setGrowingSeason(crop.getGrowingSeason());
        response.setSuitableSoilTypes(crop.getSuitableSoilTypes());
        response.setSuitableTemperatureRange(
                String.format("%.1f°C - %.1f°C", crop.getMinTemperatureC(), crop.getMaxTemperatureC())
        );
        response.setWaterRequirement(crop.getWaterRequirement());
        response.setGrowthDurationDays(crop.getGrowthDurationDays());
        response.setDescription(crop.getDescription());
        return response;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getCategory() {
        return category;
    }

    public void setCategory(String category) {
        this.category = category;
    }

    public String getScientificName() {
        return scientificName;
    }

    public void setScientificName(String scientificName) {
        this.scientificName = scientificName;
    }

    public Season getGrowingSeason() {
        return growingSeason;
    }

    public void setGrowingSeason(Season growingSeason) {
        this.growingSeason = growingSeason;
    }

    public String getSuitableSoilTypes() {
        return suitableSoilTypes;
    }

    public void setSuitableSoilTypes(String suitableSoilTypes) {
        this.suitableSoilTypes = suitableSoilTypes;
    }

    public String getSuitableTemperatureRange() {
        return suitableTemperatureRange;
    }

    public void setSuitableTemperatureRange(String suitableTemperatureRange) {
        this.suitableTemperatureRange = suitableTemperatureRange;
    }

    public String getWaterRequirement() {
        return waterRequirement;
    }

    public void setWaterRequirement(String waterRequirement) {
        this.waterRequirement = waterRequirement;
    }

    public Integer getGrowthDurationDays() {
        return growthDurationDays;
    }

    public void setGrowthDurationDays(Integer growthDurationDays) {
        this.growthDurationDays = growthDurationDays;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }
}

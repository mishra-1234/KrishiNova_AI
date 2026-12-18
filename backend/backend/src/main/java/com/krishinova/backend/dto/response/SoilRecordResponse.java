package com.krishinova.backend.dto.response;

import com.krishinova.backend.entity.SoilRecord;
import com.krishinova.backend.enums.SoilType;

import java.time.LocalDateTime;

public class SoilRecordResponse {

    private Long id;
    private Long farmId;
    private String farmName;
    private SoilType soilType;
    private Double phValue;
    private Double nitrogen;
    private Double phosphorus;
    private Double potassium;
    private Double organicCarbon;
    private Double electricalConductivity;
    private Double moisture;
    private LocalDateTime recordedAt;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    public SoilRecordResponse() {
    }

    public static SoilRecordResponse fromEntity(SoilRecord record) {
        SoilRecordResponse response = new SoilRecordResponse();
        response.setId(record.getId());
        response.setFarmId(record.getFarm().getId());
        response.setFarmName(record.getFarm().getFarmName());
        response.setSoilType(record.getSoilType());
        response.setPhValue(record.getPhValue());
        response.setNitrogen(record.getNitrogen());
        response.setPhosphorus(record.getPhosphorus());
        response.setPotassium(record.getPotassium());
        response.setOrganicCarbon(record.getOrganicCarbon());
        response.setElectricalConductivity(record.getElectricalConductivity());
        response.setMoisture(record.getMoisture());
        response.setRecordedAt(record.getRecordedAt());
        response.setCreatedAt(record.getCreatedAt());
        response.setUpdatedAt(record.getUpdatedAt());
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

    public SoilType getSoilType() {
        return soilType;
    }

    public void setSoilType(SoilType soilType) {
        this.soilType = soilType;
    }

    public Double getPhValue() {
        return phValue;
    }

    public void setPhValue(Double phValue) {
        this.phValue = phValue;
    }

    public Double getNitrogen() {
        return nitrogen;
    }

    public void setNitrogen(Double nitrogen) {
        this.nitrogen = nitrogen;
    }

    public Double getPhosphorus() {
        return phosphorus;
    }

    public void setPhosphorus(Double phosphorus) {
        this.phosphorus = phosphorus;
    }

    public Double getPotassium() {
        return potassium;
    }

    public void setPotassium(Double potassium) {
        this.potassium = potassium;
    }

    public Double getOrganicCarbon() {
        return organicCarbon;
    }

    public void setOrganicCarbon(Double organicCarbon) {
        this.organicCarbon = organicCarbon;
    }

    public Double getElectricalConductivity() {
        return electricalConductivity;
    }

    public void setElectricalConductivity(Double electricalConductivity) {
        this.electricalConductivity = electricalConductivity;
    }

    public Double getMoisture() {
        return moisture;
    }

    public void setMoisture(Double moisture) {
        this.moisture = moisture;
    }

    public LocalDateTime getRecordedAt() {
        return recordedAt;
    }

    public void setRecordedAt(LocalDateTime recordedAt) {
        this.recordedAt = recordedAt;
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

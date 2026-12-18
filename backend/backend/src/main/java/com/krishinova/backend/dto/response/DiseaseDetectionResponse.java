package com.krishinova.backend.dto.response;

import com.krishinova.backend.entity.DiseaseDetection;

import java.time.LocalDateTime;

public class DiseaseDetectionResponse {

    private Long id;
    private Long farmId;
    private String cropName;
    private String originalFileName;
    private String diseaseName;
    private Double confidence;
    private String symptoms;
    private String severity;
    private String treatmentRecommendations;
    private LocalDateTime detectedAt;

    public DiseaseDetectionResponse() {
    }

    public static DiseaseDetectionResponse fromEntity(DiseaseDetection entity) {
        DiseaseDetectionResponse response = new DiseaseDetectionResponse();
        response.setId(entity.getId());
        response.setFarmId(entity.getFarm() != null ? entity.getFarm().getId() : null);
        response.setCropName(entity.getCropName());
        response.setOriginalFileName(entity.getOriginalFileName());
        response.setDiseaseName(entity.getDiseaseName());
        response.setConfidence(entity.getConfidence());
        response.setSymptoms(entity.getSymptoms());
        response.setSeverity(entity.getSeverity());
        response.setTreatmentRecommendations(entity.getTreatmentRecommendations());
        response.setDetectedAt(entity.getDetectedAt());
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

    public String getOriginalFileName() {
        return originalFileName;
    }

    public void setOriginalFileName(String originalFileName) {
        this.originalFileName = originalFileName;
    }

    public String getDiseaseName() {
        return diseaseName;
    }

    public void setDiseaseName(String diseaseName) {
        this.diseaseName = diseaseName;
    }

    public Double getConfidence() {
        return confidence;
    }

    public void setConfidence(Double confidence) {
        this.confidence = confidence;
    }

    public String getSymptoms() {
        return symptoms;
    }

    public void setSymptoms(String symptoms) {
        this.symptoms = symptoms;
    }

    public String getSeverity() {
        return severity;
    }

    public void setSeverity(String severity) {
        this.severity = severity;
    }

    public String getTreatmentRecommendations() {
        return treatmentRecommendations;
    }

    public void setTreatmentRecommendations(String treatmentRecommendations) {
        this.treatmentRecommendations = treatmentRecommendations;
    }

    public LocalDateTime getDetectedAt() {
        return detectedAt;
    }

    public void setDetectedAt(LocalDateTime detectedAt) {
        this.detectedAt = detectedAt;
    }
}

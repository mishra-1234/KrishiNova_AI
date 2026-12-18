package com.krishinova.backend.dto.response;

import com.krishinova.backend.entity.GovernmentScheme;

import java.time.LocalDate;

public class GovernmentSchemeResponse {

    private Long id;
    private String name;
    private String description;
    private String eligibility;
    private String benefits;
    private String requiredDocuments;
    private String applicationLink;
    private String stateApplicability;
    private String source;
    private Boolean verifiedCurrent;
    private LocalDate lastVerifiedDate;

    public GovernmentSchemeResponse() {
    }

    public static GovernmentSchemeResponse fromEntity(GovernmentScheme scheme) {
        GovernmentSchemeResponse response = new GovernmentSchemeResponse();
        response.setId(scheme.getId());
        response.setName(scheme.getName());
        response.setDescription(scheme.getDescription());
        response.setEligibility(scheme.getEligibility());
        response.setBenefits(scheme.getBenefits());
        response.setRequiredDocuments(scheme.getRequiredDocuments());
        response.setApplicationLink(scheme.getApplicationLink());
        response.setStateApplicability(scheme.getStateApplicability());
        response.setSource(scheme.getSource());
        response.setVerifiedCurrent(scheme.getVerifiedCurrent());
        response.setLastVerifiedDate(scheme.getLastVerifiedDate());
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

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public String getEligibility() {
        return eligibility;
    }

    public void setEligibility(String eligibility) {
        this.eligibility = eligibility;
    }

    public String getBenefits() {
        return benefits;
    }

    public void setBenefits(String benefits) {
        this.benefits = benefits;
    }

    public String getRequiredDocuments() {
        return requiredDocuments;
    }

    public void setRequiredDocuments(String requiredDocuments) {
        this.requiredDocuments = requiredDocuments;
    }

    public String getApplicationLink() {
        return applicationLink;
    }

    public void setApplicationLink(String applicationLink) {
        this.applicationLink = applicationLink;
    }

    public String getStateApplicability() {
        return stateApplicability;
    }

    public void setStateApplicability(String stateApplicability) {
        this.stateApplicability = stateApplicability;
    }

    public String getSource() {
        return source;
    }

    public void setSource(String source) {
        this.source = source;
    }

    public Boolean getVerifiedCurrent() {
        return verifiedCurrent;
    }

    public void setVerifiedCurrent(Boolean verifiedCurrent) {
        this.verifiedCurrent = verifiedCurrent;
    }

    public LocalDate getLastVerifiedDate() {
        return lastVerifiedDate;
    }

    public void setLastVerifiedDate(LocalDate lastVerifiedDate) {
        this.lastVerifiedDate = lastVerifiedDate;
    }
}

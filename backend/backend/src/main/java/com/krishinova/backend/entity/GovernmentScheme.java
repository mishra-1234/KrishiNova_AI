package com.krishinova.backend.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;

import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Entity
@Table(name = "government_schemes")
public class GovernmentScheme {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "name", nullable = false, unique = true, length = 150)
    private String name;

    @Column(name = "description", nullable = false, length = 800)
    private String description;

    @Column(name = "eligibility", nullable = false, length = 500)
    private String eligibility;

    @Column(name = "benefits", nullable = false, length = 500)
    private String benefits;

    @Column(name = "required_documents", nullable = false, length = 400)
    private String requiredDocuments;

    @Column(name = "application_link", length = 300)
    private String applicationLink;

    @Column(name = "state_applicability", nullable = false, length = 120)
    private String stateApplicability;

    @Column(name = "source", nullable = false, length = 80)
    private String source;

    @Column(name = "verified_current", nullable = false)
    private Boolean verifiedCurrent;

    @Column(name = "last_verified_date")
    private LocalDate lastVerifiedDate;

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    public GovernmentScheme() {
    }

    @PrePersist
    protected void onCreate() {
        this.createdAt = LocalDateTime.now(Clock.systemDefaultZone());
        if (this.verifiedCurrent == null) {
            this.verifiedCurrent = false;
        }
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

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }
}

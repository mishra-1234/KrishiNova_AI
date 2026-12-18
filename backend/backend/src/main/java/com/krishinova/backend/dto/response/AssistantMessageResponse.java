package com.krishinova.backend.dto.response;

import com.krishinova.backend.entity.AssistantMessage;

import java.time.LocalDateTime;

public class AssistantMessageResponse {

    private Long id;
    private String language;
    private String userMessage;
    private String assistantReply;
    private String providerSource;
    private LocalDateTime createdAt;

    public AssistantMessageResponse() {
    }

    public static AssistantMessageResponse fromEntity(AssistantMessage entity) {
        AssistantMessageResponse response = new AssistantMessageResponse();
        response.setId(entity.getId());
        response.setLanguage(entity.getLanguage());
        response.setUserMessage(entity.getUserMessage());
        response.setAssistantReply(entity.getAssistantReply());
        response.setProviderSource(entity.getProviderSource());
        response.setCreatedAt(entity.getCreatedAt());
        return response;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getLanguage() {
        return language;
    }

    public void setLanguage(String language) {
        this.language = language;
    }

    public String getUserMessage() {
        return userMessage;
    }

    public void setUserMessage(String userMessage) {
        this.userMessage = userMessage;
    }

    public String getAssistantReply() {
        return assistantReply;
    }

    public void setAssistantReply(String assistantReply) {
        this.assistantReply = assistantReply;
    }

    public String getProviderSource() {
        return providerSource;
    }

    public void setProviderSource(String providerSource) {
        this.providerSource = providerSource;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }
}

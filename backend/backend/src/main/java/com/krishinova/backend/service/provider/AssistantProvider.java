package com.krishinova.backend.service.provider;

public interface AssistantProvider {

    AssistantReply generateReply(Long userId, String message, String language);

    record AssistantReply(String reply, String providerSource) {
    }
}

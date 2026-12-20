package com.krishinova.backend.service.impl;

import com.krishinova.backend.dto.request.AssistantChatRequest;
import com.krishinova.backend.dto.response.AssistantMessageResponse;
import com.krishinova.backend.dto.response.PageResponse;
import com.krishinova.backend.entity.AssistantMessage;
import com.krishinova.backend.entity.User;
import com.krishinova.backend.repository.AssistantMessageRepository;
import com.krishinova.backend.service.AssistantService;
import com.krishinova.backend.service.provider.AssistantProvider;
import com.krishinova.backend.service.provider.AssistantProvider.AssistantReply;
import com.krishinova.backend.util.FarmerLookupHelper;
import org.springframework.data.domain.Page;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AssistantServiceImpl implements AssistantService {

    private final AssistantMessageRepository repository;
    private final AssistantProvider assistantProvider;
    private final FarmerLookupHelper lookupHelper;

    public AssistantServiceImpl(
            AssistantMessageRepository repository,
            AssistantProvider assistantProvider,
            FarmerLookupHelper lookupHelper) {
        this.repository = repository;
        this.assistantProvider = assistantProvider;
        this.lookupHelper = lookupHelper;
    }

    @Override
    @Transactional
    public AssistantMessageResponse chat(String email, AssistantChatRequest request) {
        User user = lookupHelper.requireActiveUser(email);
        String language = (request.getLanguage() == null || request.getLanguage().isBlank())
                ? "en"
                : request.getLanguage().trim().toLowerCase();

        AssistantReply reply = assistantProvider.generateReply(user.getId(), request.getMessage().trim(), language);
        String boundedReply = reply.reply().length() > 4000
                ? reply.reply().substring(0, 3997) + "..."
                : reply.reply();

        AssistantMessage saved = new AssistantMessage();
        saved.setUser(user);
        saved.setLanguage(language);
        saved.setUserMessage(request.getMessage().trim());
        saved.setAssistantReply(boundedReply);
        saved.setProviderSource(reply.providerSource() != null ? reply.providerSource() : "GOOGLE_GEMINI");

        return AssistantMessageResponse.fromEntity(repository.save(saved));
    }

    @Override
    @Transactional(readOnly = true)
    public PageResponse<AssistantMessageResponse> getHistory(String email, int page, int size) {
        User user = lookupHelper.requireActiveUser(email);
        Page<AssistantMessageResponse> mapped = repository
                .findByUserIdOrderByCreatedAtDesc(user.getId(), FarmerLookupHelper.safePage(page, size))
                .map(AssistantMessageResponse::fromEntity);
        return PageResponse.fromPage(mapped);
    }
}

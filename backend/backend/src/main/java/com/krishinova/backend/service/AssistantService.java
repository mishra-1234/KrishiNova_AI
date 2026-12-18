package com.krishinova.backend.service;

import com.krishinova.backend.dto.request.AssistantChatRequest;
import com.krishinova.backend.dto.response.AssistantMessageResponse;
import com.krishinova.backend.dto.response.PageResponse;

public interface AssistantService {

    AssistantMessageResponse chat(String email, AssistantChatRequest request);

    PageResponse<AssistantMessageResponse> getHistory(String email, int page, int size);
}

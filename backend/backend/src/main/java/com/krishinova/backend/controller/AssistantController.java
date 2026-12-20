package com.krishinova.backend.controller;

import com.krishinova.backend.dto.request.AssistantChatRequest;
import com.krishinova.backend.dto.response.ApiResponse;
import com.krishinova.backend.dto.response.AssistantMessageResponse;
import com.krishinova.backend.dto.response.PageResponse;
import com.krishinova.backend.security.AuthenticatedUser;
import com.krishinova.backend.service.AssistantService;
import com.krishinova.backend.util.FarmerLookupHelper;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/assistant")
@PreAuthorize("hasAnyRole('FARMER', 'ADMIN')")
public class AssistantController {

    private final AssistantService assistantService;

    public AssistantController(AssistantService assistantService) {
        this.assistantService = assistantService;
    }

    @PostMapping("/chat")
    public ResponseEntity<ApiResponse<AssistantMessageResponse>> chat(
            @AuthenticationPrincipal AuthenticatedUser currentUser,
            @Valid @RequestBody AssistantChatRequest request) {
        String email = FarmerLookupHelper.requirePrincipal(currentUser).getEmail();
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success("Assistant response generated successfully",
                        assistantService.chat(email, request)));
    }

    @GetMapping("/history")
    public ResponseEntity<ApiResponse<PageResponse<AssistantMessageResponse>>> getHistory(
            @AuthenticationPrincipal AuthenticatedUser currentUser,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        String email = FarmerLookupHelper.requirePrincipal(currentUser).getEmail();
        return ResponseEntity.ok(ApiResponse.success("Assistant conversation history fetched successfully",
                assistantService.getHistory(email, page, size)));
    }
}

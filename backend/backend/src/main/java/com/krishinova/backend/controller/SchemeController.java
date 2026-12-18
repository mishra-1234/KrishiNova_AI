package com.krishinova.backend.controller;

import com.krishinova.backend.dto.response.ApiResponse;
import com.krishinova.backend.dto.response.GovernmentSchemeResponse;
import com.krishinova.backend.dto.response.PageResponse;
import com.krishinova.backend.service.SchemeService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/schemes")
public class SchemeController {

    private final SchemeService schemeService;

    public SchemeController(SchemeService schemeService) {
        this.schemeService = schemeService;
    }

    @GetMapping
    public ResponseEntity<ApiResponse<PageResponse<GovernmentSchemeResponse>>> getAllSchemes(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return ResponseEntity.ok(ApiResponse.success("Government schemes fetched successfully",
                schemeService.getAllSchemes(page, size)));
    }

    @GetMapping("/{id}")
    public ResponseEntity<ApiResponse<GovernmentSchemeResponse>> getSchemeById(@PathVariable Long id) {
        return ResponseEntity.ok(ApiResponse.success("Government scheme fetched successfully",
                schemeService.getSchemeById(id)));
    }

    @GetMapping("/search")
    public ResponseEntity<ApiResponse<PageResponse<GovernmentSchemeResponse>>> searchSchemes(
            @RequestParam(required = false) String query,
            @RequestParam(required = false) String state,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return ResponseEntity.ok(ApiResponse.success("Government schemes search results",
                schemeService.searchSchemes(query, state, page, size)));
    }
}

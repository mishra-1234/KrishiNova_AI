package com.krishinova.backend.service;

import com.krishinova.backend.dto.response.GovernmentSchemeResponse;
import com.krishinova.backend.dto.response.PageResponse;

public interface SchemeService {

    PageResponse<GovernmentSchemeResponse> getAllSchemes(int page, int size);

    GovernmentSchemeResponse getSchemeById(Long id);

    PageResponse<GovernmentSchemeResponse> searchSchemes(String query, String state, int page, int size);
}

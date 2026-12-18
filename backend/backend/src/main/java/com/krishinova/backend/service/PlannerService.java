package com.krishinova.backend.service;

import com.krishinova.backend.dto.request.FarmActivityRequest;
import com.krishinova.backend.dto.response.FarmActivityResponse;
import com.krishinova.backend.dto.response.PageResponse;

public interface PlannerService {

    FarmActivityResponse createActivity(String email, FarmActivityRequest request);

    PageResponse<FarmActivityResponse> getMyActivities(String email, int page, int size);

    FarmActivityResponse getActivityById(String email, Long id);

    FarmActivityResponse updateActivity(String email, Long id, FarmActivityRequest request);

    void deleteActivity(String email, Long id);
}

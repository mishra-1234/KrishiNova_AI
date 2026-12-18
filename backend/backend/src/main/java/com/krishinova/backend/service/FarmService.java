package com.krishinova.backend.service;

import com.krishinova.backend.dto.request.FarmRequest;
import com.krishinova.backend.dto.response.FarmResponse;

import java.util.List;

public interface FarmService {

    FarmResponse createFarm(String email, FarmRequest request);

    List<FarmResponse> getMyFarms(String email);

    FarmResponse getFarmById(String email, Long farmId);

    FarmResponse updateFarm(String email, Long farmId, FarmRequest request);

    void deleteFarm(String email, Long farmId);
}

package com.krishinova.backend.service;

import com.krishinova.backend.dto.request.SoilRecordRequest;
import com.krishinova.backend.dto.response.PageResponse;
import com.krishinova.backend.dto.response.SoilRecordResponse;

import java.util.List;

public interface SoilService {

    SoilRecordResponse createSoilRecord(String email, SoilRecordRequest request);

    PageResponse<SoilRecordResponse> getMySoilRecords(String email, int page, int size);

    SoilRecordResponse getSoilRecordById(String email, Long id);

    List<SoilRecordResponse> getSoilRecordsByFarm(String email, Long farmId);

    SoilRecordResponse updateSoilRecord(String email, Long id, SoilRecordRequest request);

    void deleteSoilRecord(String email, Long id);
}

package com.krishinova.backend.service;

import com.krishinova.backend.dto.request.IrrigationRequest;
import com.krishinova.backend.dto.response.IrrigationResponse;
import com.krishinova.backend.dto.response.PageResponse;

public interface IrrigationService {

    IrrigationResponse recommend(String email, IrrigationRequest request);

    PageResponse<IrrigationResponse> getHistory(String email, int page, int size);
}

package com.krishinova.backend.service;

import com.krishinova.backend.dto.request.UpdateUserStatusRequest;
import com.krishinova.backend.dto.response.AdminDashboardResponse;
import com.krishinova.backend.dto.response.AdminUserResponse;
import com.krishinova.backend.dto.response.FarmResponse;
import com.krishinova.backend.dto.response.PageResponse;

import java.util.List;

public interface AdminService {

    AdminDashboardResponse getDashboardStats();

    List<AdminUserResponse> getAllUsers();

    AdminUserResponse getUserById(Long userId);

    AdminUserResponse updateUserStatus(Long userId, Long currentAdminId, UpdateUserStatusRequest request);

    PageResponse<FarmResponse> getAllFarms(int page, int size);

    FarmResponse getFarmById(Long farmId);
}

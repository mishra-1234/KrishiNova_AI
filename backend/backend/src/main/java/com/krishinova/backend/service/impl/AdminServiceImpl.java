package com.krishinova.backend.service.impl;

import com.krishinova.backend.dto.request.UpdateUserStatusRequest;
import com.krishinova.backend.dto.response.AdminDashboardResponse;
import com.krishinova.backend.dto.response.AdminUserResponse;
import com.krishinova.backend.dto.response.FarmResponse;
import com.krishinova.backend.dto.response.PageResponse;
import com.krishinova.backend.entity.Farm;
import com.krishinova.backend.entity.User;
import com.krishinova.backend.enums.Role;
import com.krishinova.backend.exception.BadRequestException;
import com.krishinova.backend.exception.ResourceNotFoundException;
import com.krishinova.backend.repository.FarmRepository;
import com.krishinova.backend.repository.UserRepository;
import com.krishinova.backend.service.AdminService;
import com.krishinova.backend.util.FarmerLookupHelper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.Page;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Objects;

@Service
public class AdminServiceImpl implements AdminService {

    private static final Logger log = LoggerFactory.getLogger(AdminServiceImpl.class);

    private final UserRepository userRepository;
    private final FarmRepository farmRepository;

    public AdminServiceImpl(UserRepository userRepository, FarmRepository farmRepository) {
        this.userRepository = userRepository;
        this.farmRepository = farmRepository;
    }

    @Override
    @Transactional(readOnly = true)
    public AdminDashboardResponse getDashboardStats() {
        long totalUsers = userRepository.count();
        long totalFarmers = userRepository.countByRole(Role.FARMER);
        long totalAdmins = userRepository.countByRole(Role.ADMIN);
        long totalFarms = farmRepository.count();
        long activeUsers = userRepository.countByActiveTrue();

        return new AdminDashboardResponse(
                totalUsers,
                totalFarmers,
                totalAdmins,
                totalFarms,
                activeUsers
        );
    }

    @Override
    @Transactional(readOnly = true)
    public List<AdminUserResponse> getAllUsers() {
        return userRepository.findAllByOrderByCreatedAtDesc()
                .stream()
                .map(AdminUserResponse::fromEntity)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public AdminUserResponse getUserById(Long userId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));
        return AdminUserResponse.fromEntity(user);
    }

    @Override
    @Transactional
    public AdminUserResponse updateUserStatus(Long userId, Long currentAdminId, UpdateUserStatusRequest request) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));

        if (Objects.equals(user.getId(), currentAdminId) && Boolean.FALSE.equals(request.getActive())) {
            throw new BadRequestException("Admin cannot deactivate their own account");
        }

        user.setActive(request.getActive());
        User updated = userRepository.save(user);
        log.info("Admin id={} updated active={} for user id={}", currentAdminId, updated.getActive(), updated.getId());
        return AdminUserResponse.fromEntity(updated);
    }

    @Override
    @Transactional(readOnly = true)
    public PageResponse<FarmResponse> getAllFarms(int page, int size) {
        Page<FarmResponse> farmPage = farmRepository.findAllByOrderByCreatedAtDesc(FarmerLookupHelper.safePage(page, size))
                .map(FarmResponse::fromEntity);
        return PageResponse.fromPage(farmPage);
    }

    @Override
    @Transactional(readOnly = true)
    public FarmResponse getFarmById(Long farmId) {
        Farm farm = farmRepository.findById(farmId)
                .orElseThrow(() -> new ResourceNotFoundException("Farm not found"));
        return FarmResponse.fromEntity(farm);
    }
}

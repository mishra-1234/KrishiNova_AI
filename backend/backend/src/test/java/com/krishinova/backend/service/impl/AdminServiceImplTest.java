package com.krishinova.backend.service.impl;

import com.krishinova.backend.dto.request.UpdateUserStatusRequest;
import com.krishinova.backend.dto.response.AdminDashboardResponse;
import com.krishinova.backend.dto.response.AdminUserResponse;
import com.krishinova.backend.dto.response.FarmResponse;
import com.krishinova.backend.dto.response.PageResponse;
import com.krishinova.backend.entity.Farm;
import com.krishinova.backend.entity.User;
import com.krishinova.backend.enums.IrrigationType;
import com.krishinova.backend.enums.LandUnit;
import com.krishinova.backend.enums.Role;
import com.krishinova.backend.enums.SoilType;
import com.krishinova.backend.exception.BadRequestException;
import com.krishinova.backend.exception.ResourceNotFoundException;
import com.krishinova.backend.repository.FarmRepository;
import com.krishinova.backend.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AdminServiceImplTest {

    @Mock
    private UserRepository userRepository;

    @Mock
    private FarmRepository farmRepository;

    @InjectMocks
    private AdminServiceImpl adminService;

    private User sampleFarmer() {
        User farmer = new User();
        farmer.setId(1L);
        farmer.setFullName("Demo Farmer");
        farmer.setEmail("farmer@example.com");
        farmer.setPhone("9876543210");
        farmer.setPassword("secret123");
        farmer.setState("Odisha");
        farmer.setDistrict("Ganjam");
        farmer.setVillage("Brahmapur");
        farmer.setRole(Role.FARMER);
        farmer.setActive(true);
        farmer.setCreatedAt(LocalDateTime.now());
        return farmer;
    }

    @Test
    void getDashboardStats_returnsAggregatedCounts() {
        when(userRepository.count()).thenReturn(15L);
        when(userRepository.countByRole(Role.FARMER)).thenReturn(13L);
        when(userRepository.countByRole(Role.ADMIN)).thenReturn(2L);
        when(farmRepository.count()).thenReturn(24L);
        when(userRepository.countByActiveTrue()).thenReturn(14L);

        AdminDashboardResponse response = adminService.getDashboardStats();

        assertEquals(15L, response.getTotalUsers());
        assertEquals(13L, response.getTotalFarmers());
        assertEquals(2L, response.getTotalAdmins());
        assertEquals(24L, response.getTotalFarms());
        assertEquals(14L, response.getActiveUsers());
    }

    @Test
    void getAllUsers_returnsMappedUsersWithoutPasswords() {
        when(userRepository.findAllByOrderByCreatedAtDesc()).thenReturn(List.of(sampleFarmer()));

        List<AdminUserResponse> users = adminService.getAllUsers();

        assertEquals(1, users.size());
        assertEquals("Demo Farmer", users.get(0).getFullName());
        assertEquals("farmer@example.com", users.get(0).getEmail());
        assertEquals(Role.FARMER, users.get(0).getRole());
        assertTrue(Boolean.TRUE.equals(users.get(0).getActive()));
    }

    @Test
    void getAllUsers_handlesEmptyList() {
        when(userRepository.findAllByOrderByCreatedAtDesc()).thenReturn(List.of());

        List<AdminUserResponse> users = adminService.getAllUsers();

        assertTrue(users.isEmpty());
    }

    @Test
    void getUserById_returnsUserOrThrows404() {
        when(userRepository.findById(1L)).thenReturn(Optional.of(sampleFarmer()));
        when(userRepository.findById(99L)).thenReturn(Optional.empty());

        AdminUserResponse found = adminService.getUserById(1L);
        assertEquals("farmer@example.com", found.getEmail());
        assertThrows(ResourceNotFoundException.class, () -> adminService.getUserById(99L));
    }

    @Test
    void updateUserStatus_updatesTargetAndBlocksSelfDeactivation() {
        User target = sampleFarmer();
        UpdateUserStatusRequest deactivate = new UpdateUserStatusRequest();
        deactivate.setActive(false);

        when(userRepository.findById(1L)).thenReturn(Optional.of(target));
        when(userRepository.save(any(User.class))).thenAnswer(inv -> inv.getArgument(0));

        AdminUserResponse updated = adminService.updateUserStatus(1L, 999L, deactivate);
        assertFalse(Boolean.TRUE.equals(updated.getActive()));

        assertThrows(BadRequestException.class, () -> adminService.updateUserStatus(1L, 1L, deactivate));
    }

    @Test
    void getAllFarmsAndGetFarmById_returnPaginatedAndSingleFarm() {
        User farmer = sampleFarmer();
        Farm farm = new Farm();
        farm.setId(10L);
        farm.setFarmName("North Field");
        farm.setLandArea(2.5);
        farm.setLandUnit(LandUnit.ACRE);
        farm.setSoilType(SoilType.LOAMY);
        farm.setIrrigationType(IrrigationType.DRIP);
        farm.setState("Odisha");
        farm.setDistrict("Ganjam");
        farm.setVillage("Brahmapur");
        farm.setFarmer(farmer);

        when(farmRepository.findAllByOrderByCreatedAtDesc(any(Pageable.class)))
                .thenReturn(new PageImpl<>(List.of(farm)));
        when(farmRepository.findById(10L)).thenReturn(Optional.of(farm));

        PageResponse<FarmResponse> page = adminService.getAllFarms(0, 20);
        assertEquals(1, page.getTotalElements());
        assertEquals("North Field", adminService.getFarmById(10L).getFarmName());
    }
}

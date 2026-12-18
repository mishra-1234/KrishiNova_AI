package com.krishinova.backend.controller;

import com.krishinova.backend.dto.response.AdminDashboardResponse;
import com.krishinova.backend.dto.response.AdminUserResponse;
import com.krishinova.backend.dto.response.FarmResponse;
import com.krishinova.backend.dto.response.PageResponse;
import com.krishinova.backend.entity.User;
import com.krishinova.backend.enums.IrrigationType;
import com.krishinova.backend.enums.LandUnit;
import com.krishinova.backend.enums.Role;
import com.krishinova.backend.enums.SoilType;
import com.krishinova.backend.exception.BadRequestException;
import com.krishinova.backend.exception.ResourceNotFoundException;
import com.krishinova.backend.repository.UserRepository;
import com.krishinova.backend.security.CustomAccessDeniedHandler;
import com.krishinova.backend.security.CustomAuthenticationEntryPoint;
import com.krishinova.backend.security.JwtAuthenticationFilter;
import com.krishinova.backend.security.JwtService;
import com.krishinova.backend.security.SecurityConfig;
import com.krishinova.backend.service.AdminService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.data.domain.PageImpl;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(AdminController.class)
@Import({
        SecurityConfig.class,
        JwtAuthenticationFilter.class,
        CustomAuthenticationEntryPoint.class,
        CustomAccessDeniedHandler.class,
        JwtService.class
})
class AdminControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JwtService jwtService;

    @MockitoBean
    private AdminService adminService;

    @MockitoBean
    private UserRepository userRepository;

    private String tokenFor(Long id, String email, Role role) {
        User user = new User();
        user.setId(id);
        user.setEmail(email);
        user.setRole(role);
        user.setActive(true);
        when(userRepository.findByEmail(email)).thenReturn(Optional.of(user));
        return jwtService.generateToken(user);
    }

    private AdminUserResponse sampleUserResponse() {
        AdminUserResponse user = new AdminUserResponse();
        user.setId(1L);
        user.setFullName("Demo Farmer");
        user.setEmail("farmer@example.com");
        user.setPhone("9876543210");
        user.setState("Odisha");
        user.setDistrict("Ganjam");
        user.setVillage("Brahmapur");
        user.setRole(Role.FARMER);
        user.setActive(true);
        user.setCreatedAt(LocalDateTime.now());
        return user;
    }

    @Test
    void getDashboard_returns200_forAdmin() throws Exception {
        String adminToken = tokenFor(100L, "admin@krishinova.com", Role.ADMIN);
        when(adminService.getDashboardStats()).thenReturn(new AdminDashboardResponse(10, 9, 1, 12, 9));

        mockMvc.perform(get("/api/admin/dashboard")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.totalUsers").value(10))
                .andExpect(jsonPath("$.data.totalFarmers").value(9))
                .andExpect(jsonPath("$.data.totalAdmins").value(1))
                .andExpect(jsonPath("$.data.totalFarms").value(12))
                .andExpect(jsonPath("$.data.activeUsers").value(9));
    }

    @Test
    void getDashboard_returns403_forFarmer() throws Exception {
        String farmerToken = tokenFor(1L, "farmer@example.com", Role.FARMER);

        mockMvc.perform(get("/api/admin/dashboard")
                        .header("Authorization", "Bearer " + farmerToken))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.success").value(false));
    }

    @Test
    void getDashboard_returns401_whenMissingOrInvalidToken() throws Exception {
        mockMvc.perform(get("/api/admin/dashboard"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.success").value(false));

        mockMvc.perform(get("/api/admin/dashboard")
                        .header("Authorization", "Bearer invalid.token.here"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.success").value(false));
    }

    @Test
    void getAllUsers_returns200AndExcludesPasswords_forAdmin() throws Exception {
        String adminToken = tokenFor(100L, "admin@krishinova.com", Role.ADMIN);
        when(adminService.getAllUsers()).thenReturn(List.of(sampleUserResponse()));

        mockMvc.perform(get("/api/admin/users")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.message").value("Users fetched successfully"))
                .andExpect(jsonPath("$.data[0].email").value("farmer@example.com"))
                .andExpect(jsonPath("$.data[0].role").value("FARMER"))
                .andExpect(jsonPath("$.data[0].password").doesNotExist());
    }

    @Test
    void getUserByIdAndStatusAndFarms_workForAdmin() throws Exception {
        String adminToken = tokenFor(100L, "admin@krishinova.com", Role.ADMIN);
        when(adminService.getUserById(1L)).thenReturn(sampleUserResponse());
        when(adminService.getUserById(999L)).thenThrow(new ResourceNotFoundException("User not found"));

        AdminUserResponse deactivated = sampleUserResponse();
        deactivated.setActive(false);
        when(adminService.updateUserStatus(eq(1L), eq(100L), any())).thenReturn(deactivated);
        when(adminService.updateUserStatus(eq(100L), eq(100L), any()))
                .thenThrow(new BadRequestException("Admin cannot deactivate their own account"));

        FarmResponse farm = new FarmResponse();
        farm.setId(5L);
        farm.setFarmName("Admin Inspected Farm");
        farm.setLandArea(3.0);
        farm.setLandUnit(LandUnit.ACRE);
        farm.setSoilType(SoilType.ALLUVIAL);
        farm.setIrrigationType(IrrigationType.CANAL);
        farm.setState("Odisha");
        farm.setDistrict("Ganjam");
        farm.setVillage("Brahmapur");
        farm.setFarmerId(1L);
        farm.setFarmerName("Demo Farmer");
        when(adminService.getAllFarms(0, 20)).thenReturn(PageResponse.fromPage(new PageImpl<>(List.of(farm))));
        when(adminService.getFarmById(5L)).thenReturn(farm);

        mockMvc.perform(get("/api/admin/users/1")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.email").value("farmer@example.com"));

        mockMvc.perform(get("/api/admin/users/999")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isNotFound());

        mockMvc.perform(put("/api/admin/users/1/status")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"active\": false}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.active").value(false));

        mockMvc.perform(put("/api/admin/users/100/status")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"active\": false}"))
                .andExpect(status().isBadRequest());

        mockMvc.perform(get("/api/admin/farms")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.content[0].farmName").value("Admin Inspected Farm"));

        mockMvc.perform(get("/api/admin/farms/5")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.id").value(5));
    }

    @Test
    void getAllUsers_returns200EmptyList_whenNoUsers() throws Exception {
        String adminToken = tokenFor(100L, "admin@krishinova.com", Role.ADMIN);
        when(adminService.getAllUsers()).thenReturn(List.of());

        mockMvc.perform(get("/api/admin/users")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data").isArray())
                .andExpect(jsonPath("$.data.length()").value(0));
    }

    @Test
    void getAllUsers_returns403_forFarmer() throws Exception {
        String farmerToken = tokenFor(1L, "farmer@example.com", Role.FARMER);

        mockMvc.perform(get("/api/admin/users")
                        .header("Authorization", "Bearer " + farmerToken))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.success").value(false));
    }

    @Test
    void getAllUsers_returns401_whenMissingOrInvalidToken() throws Exception {
        mockMvc.perform(get("/api/admin/users"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.success").value(false));

        mockMvc.perform(get("/api/admin/users")
                        .header("Authorization", "Bearer invalid.token.here"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.success").value(false));
    }
}

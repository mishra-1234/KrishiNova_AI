package com.krishinova.backend.service.impl;

import com.krishinova.backend.dto.request.UpdateFarmerProfileRequest;
import com.krishinova.backend.dto.response.FarmerProfileResponse;
import com.krishinova.backend.entity.User;
import com.krishinova.backend.enums.Role;
import com.krishinova.backend.exception.AccountInactiveException;
import com.krishinova.backend.exception.BadRequestException;
import com.krishinova.backend.exception.DuplicateResourceException;
import com.krishinova.backend.exception.ResourceNotFoundException;
import com.krishinova.backend.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class FarmerServiceImplTest {

    @Mock
    private UserRepository userRepository;

    @InjectMocks
    private FarmerServiceImpl farmerService;

    private User existingFarmer;

    @BeforeEach
    void setUp() {
        existingFarmer = new User();
        existingFarmer.setId(1L);
        existingFarmer.setFullName("Dibyajeet Mishra");
        existingFarmer.setEmail("farmer@example.com");
        existingFarmer.setPhone("9876543210");
        existingFarmer.setPassword("123456");
        existingFarmer.setState("Odisha");
        existingFarmer.setDistrict("Ganjam");
        existingFarmer.setVillage("Brahmapur");
        existingFarmer.setRole(Role.FARMER);
        existingFarmer.setActive(true);
        existingFarmer.setCreatedAt(LocalDateTime.now());
    }

    @Test
    void getProfile_returnsFarmerDetails() {
        when(userRepository.findByEmail("farmer@example.com")).thenReturn(Optional.of(existingFarmer));

        FarmerProfileResponse response = farmerService.getProfile("Farmer@Example.com");

        assertTrue(response.isSuccess());
        assertEquals("Farmer profile fetched successfully", response.getMessage());
        assertEquals("farmer@example.com", response.getFarmer().getEmail());
        assertEquals(Role.FARMER, response.getFarmer().getRole());
    }

    @Test
    void getProfile_throwsResourceNotFound_whenUserMissing() {
        when(userRepository.findByEmail("missing@example.com")).thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class, () -> farmerService.getProfile("missing@example.com"));
    }

    @Test
    void getProfile_throwsBadRequest_whenEmailInvalid() {
        assertThrows(BadRequestException.class, () -> farmerService.getProfile("bad-email"));
    }

    @Test
    void updateProfile_updatesAllowedFieldsAndKeepsEmailAndRole() {
        UpdateFarmerProfileRequest request = new UpdateFarmerProfileRequest();
        request.setFullName("Dibyajeet Kumar Mishra");
        request.setPhone("9876543211");
        request.setState("Odisha");
        request.setDistrict("Khordha");
        request.setVillage("Bhubaneswar");

        when(userRepository.findByEmail("farmer@example.com")).thenReturn(Optional.of(existingFarmer));
        when(userRepository.existsByPhoneAndIdNot("9876543211", 1L)).thenReturn(false);
        when(userRepository.save(any(User.class))).thenAnswer(invocation -> invocation.getArgument(0));

        FarmerProfileResponse response = farmerService.updateProfile("farmer@example.com", request);

        assertTrue(response.isSuccess());
        assertEquals("Farmer profile updated successfully", response.getMessage());
        assertEquals("Dibyajeet Kumar Mishra", response.getFarmer().getFullName());
        assertEquals("9876543211", response.getFarmer().getPhone());
        assertEquals("Khordha", response.getFarmer().getDistrict());
        assertEquals("Bhubaneswar", response.getFarmer().getVillage());
        assertEquals("farmer@example.com", response.getFarmer().getEmail());
        assertEquals(Role.FARMER, response.getFarmer().getRole());
        assertEquals("123456", existingFarmer.getPassword());
    }

    @Test
    void updateProfile_throwsDuplicateResource_whenPhoneBelongsToAnotherUser() {
        UpdateFarmerProfileRequest request = new UpdateFarmerProfileRequest();
        request.setFullName("Dibyajeet Mishra");
        request.setPhone("9999999999");
        request.setState("Odisha");
        request.setDistrict("Ganjam");
        request.setVillage("Brahmapur");

        when(userRepository.findByEmail("farmer@example.com")).thenReturn(Optional.of(existingFarmer));
        when(userRepository.existsByPhoneAndIdNot("9999999999", 1L)).thenReturn(true);

        assertThrows(
                DuplicateResourceException.class,
                () -> farmerService.updateProfile("farmer@example.com", request)
        );
    }

    @Test
    void updateProfile_throwsAccountInactive_whenUserInactive() {
        existingFarmer.setActive(false);
        UpdateFarmerProfileRequest request = new UpdateFarmerProfileRequest();
        request.setFullName("Dibyajeet Mishra");
        request.setPhone("9876543210");
        request.setState("Odisha");
        request.setDistrict("Ganjam");
        request.setVillage("Brahmapur");

        when(userRepository.findByEmail("farmer@example.com")).thenReturn(Optional.of(existingFarmer));

        assertThrows(
                AccountInactiveException.class,
                () -> farmerService.updateProfile("farmer@example.com", request)
        );
    }
}

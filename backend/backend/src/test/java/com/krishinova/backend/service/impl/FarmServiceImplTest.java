package com.krishinova.backend.service.impl;

import com.krishinova.backend.dto.request.FarmRequest;
import com.krishinova.backend.dto.response.FarmResponse;
import com.krishinova.backend.entity.Farm;
import com.krishinova.backend.entity.User;
import com.krishinova.backend.enums.IrrigationType;
import com.krishinova.backend.enums.LandUnit;
import com.krishinova.backend.enums.Role;
import com.krishinova.backend.enums.SoilType;
import com.krishinova.backend.exception.ResourceNotFoundException;
import com.krishinova.backend.repository.FarmRepository;
import com.krishinova.backend.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class FarmServiceImplTest {

    @Mock
    private FarmRepository farmRepository;

    @Mock
    private UserRepository userRepository;

    @InjectMocks
    private FarmServiceImpl farmService;

    private User farmer;
    private Farm farm;
    private FarmRequest farmRequest;

    @BeforeEach
    void setUp() {
        farmer = new User();
        farmer.setId(1L);
        farmer.setFullName("Demo Farmer");
        farmer.setEmail("farmer@example.com");
        farmer.setRole(Role.FARMER);
        farmer.setActive(true);

        farm = new Farm();
        farm.setId(10L);
        farm.setFarmName("Green Valley Plot");
        farm.setLandArea(3.5);
        farm.setLandUnit(LandUnit.ACRE);
        farm.setSoilType(SoilType.ALLUVIAL);
        farm.setIrrigationType(IrrigationType.CANAL);
        farm.setState("Odisha");
        farm.setDistrict("Ganjam");
        farm.setVillage("Brahmapur");
        farm.setFarmer(farmer);

        farmRequest = new FarmRequest();
        farmRequest.setFarmName("Green Valley Plot");
        farmRequest.setLandArea(3.5);
        farmRequest.setLandUnit(LandUnit.ACRE);
        farmRequest.setSoilType(SoilType.ALLUVIAL);
        farmRequest.setIrrigationType(IrrigationType.CANAL);
        farmRequest.setState("Odisha");
        farmRequest.setDistrict("Ganjam");
        farmRequest.setVillage("Brahmapur");
    }

    @Test
    void createFarm_associatesCurrentFarmer() {
        when(userRepository.findByEmail("farmer@example.com")).thenReturn(Optional.of(farmer));
        when(farmRepository.save(any(Farm.class))).thenReturn(farm);

        FarmResponse response = farmService.createFarm("farmer@example.com", farmRequest);

        assertEquals(10L, response.getId());
        assertEquals(1L, response.getFarmerId());
        assertEquals("Green Valley Plot", response.getFarmName());
    }

    @Test
    void getMyFarms_returnsOnlyOwnedFarms() {
        when(userRepository.findByEmail("farmer@example.com")).thenReturn(Optional.of(farmer));
        when(farmRepository.findByFarmerIdOrderByCreatedAtDesc(1L)).thenReturn(List.of(farm));

        List<FarmResponse> farms = farmService.getMyFarms("farmer@example.com");

        assertEquals(1, farms.size());
        assertEquals(10L, farms.get(0).getId());
    }

    @Test
    void getFarmById_throwsResourceNotFound_whenNotOwned() {
        when(userRepository.findByEmail("farmer@example.com")).thenReturn(Optional.of(farmer));
        when(farmRepository.findByIdAndFarmerId(99L, 1L)).thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class, () -> farmService.getFarmById("farmer@example.com", 99L));
    }

    @Test
    void updateFarm_updatesOwnedFarm() {
        farmRequest.setFarmName("Updated Plot");
        farmRequest.setLandArea(5.0);
        when(userRepository.findByEmail("farmer@example.com")).thenReturn(Optional.of(farmer));
        when(farmRepository.findByIdAndFarmerId(10L, 1L)).thenReturn(Optional.of(farm));
        when(farmRepository.save(any(Farm.class))).thenAnswer(inv -> inv.getArgument(0));

        FarmResponse updated = farmService.updateFarm("farmer@example.com", 10L, farmRequest);

        assertEquals("Updated Plot", updated.getFarmName());
        assertEquals(5.0, updated.getLandArea());
    }

    @Test
    void deleteFarm_deletesOwnedFarm() {
        when(userRepository.findByEmail("farmer@example.com")).thenReturn(Optional.of(farmer));
        when(farmRepository.findByIdAndFarmerId(10L, 1L)).thenReturn(Optional.of(farm));

        farmService.deleteFarm("farmer@example.com", 10L);

        verify(farmRepository).delete(farm);
    }
}

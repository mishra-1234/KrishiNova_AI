package com.krishinova.backend.service.impl;

import com.krishinova.backend.dto.request.FarmRequest;
import com.krishinova.backend.dto.response.FarmResponse;
import com.krishinova.backend.entity.Farm;
import com.krishinova.backend.entity.User;
import com.krishinova.backend.exception.AccountInactiveException;
import com.krishinova.backend.exception.ResourceNotFoundException;
import com.krishinova.backend.repository.FarmRepository;
import com.krishinova.backend.repository.UserRepository;
import com.krishinova.backend.service.FarmService;
import com.krishinova.backend.util.EmailValidator;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class FarmServiceImpl implements FarmService {

    private static final Logger log = LoggerFactory.getLogger(FarmServiceImpl.class);

    private final FarmRepository farmRepository;
    private final UserRepository userRepository;

    public FarmServiceImpl(FarmRepository farmRepository, UserRepository userRepository) {
        this.farmRepository = farmRepository;
        this.userRepository = userRepository;
    }

    @Override
    @Transactional
    public FarmResponse createFarm(String email, FarmRequest request) {
        User farmer = resolveActiveFarmer(email);

        Farm farm = new Farm();
        applyRequest(farm, request);
        farm.setFarmer(farmer);

        Farm savedFarm = farmRepository.save(farm);
        log.info("Created farm id={} for farmer id={}", savedFarm.getId(), farmer.getId());

        return FarmResponse.fromEntity(savedFarm);
    }

    @Override
    @Transactional(readOnly = true)
    public List<FarmResponse> getMyFarms(String email) {
        User farmer = resolveActiveFarmer(email);

        return farmRepository.findByFarmerIdOrderByCreatedAtDesc(farmer.getId())
                .stream()
                .map(FarmResponse::fromEntity)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public FarmResponse getFarmById(String email, Long farmId) {
        User farmer = resolveActiveFarmer(email);
        Farm farm = findOwnedFarm(farmId, farmer.getId());
        return FarmResponse.fromEntity(farm);
    }

    @Override
    @Transactional
    public FarmResponse updateFarm(String email, Long farmId, FarmRequest request) {
        User farmer = resolveActiveFarmer(email);
        Farm farm = findOwnedFarm(farmId, farmer.getId());

        applyRequest(farm, request);
        Farm updatedFarm = farmRepository.save(farm);
        log.info("Updated farm id={} for farmer id={}", updatedFarm.getId(), farmer.getId());

        return FarmResponse.fromEntity(updatedFarm);
    }

    @Override
    @Transactional
    public void deleteFarm(String email, Long farmId) {
        User farmer = resolveActiveFarmer(email);
        Farm farm = findOwnedFarm(farmId, farmer.getId());

        farmRepository.delete(farm);
        log.info("Deleted farm id={} for farmer id={}", farmId, farmer.getId());
    }

    private User resolveActiveFarmer(String email) {
        String normalizedEmail = EmailValidator.normalizeAndValidate(email);

        User user = userRepository.findByEmail(normalizedEmail)
                .orElseThrow(() -> new ResourceNotFoundException("Farmer not found"));

        if (!Boolean.TRUE.equals(user.getActive())) {
            throw new AccountInactiveException("Account is inactive. Please contact administrator.");
        }
        return user;
    }

    private Farm findOwnedFarm(Long farmId, Long farmerId) {
        return farmRepository.findByIdAndFarmerId(farmId, farmerId)
                .orElseThrow(() -> new ResourceNotFoundException("Farm not found"));
    }

    private void applyRequest(Farm farm, FarmRequest request) {
        farm.setFarmName(request.getFarmName().trim());
        farm.setLandArea(request.getLandArea());
        farm.setLandUnit(request.getLandUnit());
        farm.setSoilType(request.getSoilType());
        farm.setIrrigationType(request.getIrrigationType());
        farm.setState(request.getState().trim());
        farm.setDistrict(request.getDistrict().trim());
        farm.setVillage(request.getVillage().trim());
    }
}

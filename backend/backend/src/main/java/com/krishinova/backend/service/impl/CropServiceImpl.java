package com.krishinova.backend.service.impl;

import com.krishinova.backend.dto.request.CropCycleRequest;
import com.krishinova.backend.dto.response.CropCycleResponse;
import com.krishinova.backend.dto.response.CropResponse;
import com.krishinova.backend.dto.response.PageResponse;
import com.krishinova.backend.entity.Crop;
import com.krishinova.backend.entity.CropCycle;
import com.krishinova.backend.entity.Farm;
import com.krishinova.backend.entity.User;
import com.krishinova.backend.enums.CropCycleStatus;
import com.krishinova.backend.enums.Season;
import com.krishinova.backend.exception.BadRequestException;
import com.krishinova.backend.exception.ResourceNotFoundException;
import com.krishinova.backend.repository.CropCycleRepository;
import com.krishinova.backend.repository.CropRepository;
import com.krishinova.backend.service.CropService;
import com.krishinova.backend.util.FarmerLookupHelper;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class CropServiceImpl implements CropService {

    private final CropRepository cropRepository;
    private final CropCycleRepository cropCycleRepository;
    private final FarmerLookupHelper lookupHelper;

    public CropServiceImpl(
            CropRepository cropRepository,
            CropCycleRepository cropCycleRepository,
            FarmerLookupHelper lookupHelper) {
        this.cropRepository = cropRepository;
        this.cropCycleRepository = cropCycleRepository;
        this.lookupHelper = lookupHelper;
    }

    @Override
    @Transactional(readOnly = true)
    public PageResponse<CropResponse> getAllCrops(Season season, int page, int size) {
        Pageable pageable = FarmerLookupHelper.safePage(page, size);
        Page<Crop> crops = season != null
                ? cropRepository.findByGrowingSeasonOrderByNameAsc(season, pageable)
                : cropRepository.findAllByOrderByNameAsc(pageable);
        return PageResponse.fromPage(crops.map(CropResponse::fromEntity));
    }

    @Override
    @Transactional(readOnly = true)
    public CropResponse getCropById(Long id) {
        Crop crop = cropRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Crop not found"));
        return CropResponse.fromEntity(crop);
    }

    @Override
    @Transactional
    public CropCycleResponse createCropCycle(String email, CropCycleRequest request) {
        User farmer = lookupHelper.requireActiveUser(email);
        Farm farm = lookupHelper.requireOwnedFarm(request.getFarmId(), farmer.getId());
        Crop crop = cropRepository.findById(request.getCropId())
                .orElseThrow(() -> new ResourceNotFoundException("Crop not found"));
        validateDates(request);

        CropCycle cycle = new CropCycle();
        applyRequest(cycle, farm, crop, request);
        return CropCycleResponse.fromEntity(cropCycleRepository.save(cycle));
    }

    @Override
    @Transactional(readOnly = true)
    public PageResponse<CropCycleResponse> getMyCropCycles(String email, int page, int size) {
        User farmer = lookupHelper.requireActiveUser(email);
        Page<CropCycleResponse> cycles = cropCycleRepository
                .findByFarmFarmerIdOrderBySowingDateDesc(farmer.getId(), FarmerLookupHelper.safePage(page, size))
                .map(CropCycleResponse::fromEntity);
        return PageResponse.fromPage(cycles);
    }

    @Override
    @Transactional(readOnly = true)
    public CropCycleResponse getCropCycleById(String email, Long id) {
        User farmer = lookupHelper.requireActiveUser(email);
        CropCycle cycle = cropCycleRepository.findByIdAndFarmFarmerId(id, farmer.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Crop cycle not found"));
        return CropCycleResponse.fromEntity(cycle);
    }

    @Override
    @Transactional
    public CropCycleResponse updateCropCycle(String email, Long id, CropCycleRequest request) {
        User farmer = lookupHelper.requireActiveUser(email);
        CropCycle cycle = cropCycleRepository.findByIdAndFarmFarmerId(id, farmer.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Crop cycle not found"));
        Farm farm = lookupHelper.requireOwnedFarm(request.getFarmId(), farmer.getId());
        Crop crop = cropRepository.findById(request.getCropId())
                .orElseThrow(() -> new ResourceNotFoundException("Crop not found"));
        validateDates(request);

        applyRequest(cycle, farm, crop, request);
        return CropCycleResponse.fromEntity(cropCycleRepository.save(cycle));
    }

    @Override
    @Transactional
    public void deleteCropCycle(String email, Long id) {
        User farmer = lookupHelper.requireActiveUser(email);
        CropCycle cycle = cropCycleRepository.findByIdAndFarmFarmerId(id, farmer.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Crop cycle not found"));
        cropCycleRepository.delete(cycle);
    }

    private void validateDates(CropCycleRequest request) {
        if (request.getExpectedHarvestDate().isBefore(request.getSowingDate())) {
            throw new BadRequestException("Expected harvest date cannot be before sowing date");
        }
        if (request.getActualHarvestDate() != null
                && request.getActualHarvestDate().isBefore(request.getSowingDate())) {
            throw new BadRequestException("Actual harvest date cannot be before sowing date");
        }
    }

    private void applyRequest(CropCycle cycle, Farm farm, Crop crop, CropCycleRequest request) {
        cycle.setFarm(farm);
        cycle.setCrop(crop);
        cycle.setSowingDate(request.getSowingDate());
        cycle.setExpectedHarvestDate(request.getExpectedHarvestDate());
        cycle.setActualHarvestDate(request.getActualHarvestDate());
        cycle.setCultivatedArea(request.getCultivatedArea());
        cycle.setStatus(request.getStatus() != null ? request.getStatus() : CropCycleStatus.PLANNED);
        cycle.setExpectedYield(request.getExpectedYield());
        cycle.setActualYield(request.getActualYield());
        cycle.setYieldUnit(
                request.getYieldUnit() != null && !request.getYieldUnit().isBlank()
                        ? request.getYieldUnit().trim().toUpperCase()
                        : "QUINTAL"
        );
    }
}

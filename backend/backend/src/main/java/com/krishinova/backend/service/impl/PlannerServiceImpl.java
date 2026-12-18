package com.krishinova.backend.service.impl;

import com.krishinova.backend.dto.request.FarmActivityRequest;
import com.krishinova.backend.dto.response.FarmActivityResponse;
import com.krishinova.backend.dto.response.PageResponse;
import com.krishinova.backend.entity.CropCycle;
import com.krishinova.backend.entity.Farm;
import com.krishinova.backend.entity.FarmActivity;
import com.krishinova.backend.entity.User;
import com.krishinova.backend.enums.ActivityStatus;
import com.krishinova.backend.enums.Priority;
import com.krishinova.backend.exception.ResourceNotFoundException;
import com.krishinova.backend.repository.CropCycleRepository;
import com.krishinova.backend.repository.FarmActivityRepository;
import com.krishinova.backend.service.PlannerService;
import com.krishinova.backend.util.FarmerLookupHelper;
import org.springframework.data.domain.Page;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDateTime;

@Service
public class PlannerServiceImpl implements PlannerService {

    private final FarmActivityRepository activityRepository;
    private final CropCycleRepository cropCycleRepository;
    private final FarmerLookupHelper lookupHelper;

    public PlannerServiceImpl(
            FarmActivityRepository activityRepository,
            CropCycleRepository cropCycleRepository,
            FarmerLookupHelper lookupHelper) {
        this.activityRepository = activityRepository;
        this.cropCycleRepository = cropCycleRepository;
        this.lookupHelper = lookupHelper;
    }

    @Override
    @Transactional
    public FarmActivityResponse createActivity(String email, FarmActivityRequest request) {
        User farmer = lookupHelper.requireActiveUser(email);
        Farm farm = lookupHelper.requireOwnedFarm(request.getFarmId(), farmer.getId());
        CropCycle cycle = resolveOwnedCycle(request.getCropCycleId(), farmer.getId());

        FarmActivity activity = new FarmActivity();
        activity.setFarmer(farmer);
        applyRequest(activity, farm, cycle, request);
        return FarmActivityResponse.fromEntity(activityRepository.save(activity));
    }

    @Override
    @Transactional(readOnly = true)
    public PageResponse<FarmActivityResponse> getMyActivities(String email, int page, int size) {
        User farmer = lookupHelper.requireActiveUser(email);
        Page<FarmActivityResponse> mapped = activityRepository
                .findByFarmerIdOrderByScheduledDateAsc(farmer.getId(), FarmerLookupHelper.safePage(page, size))
                .map(FarmActivityResponse::fromEntity);
        return PageResponse.fromPage(mapped);
    }

    @Override
    @Transactional(readOnly = true)
    public FarmActivityResponse getActivityById(String email, Long id) {
        User farmer = lookupHelper.requireActiveUser(email);
        FarmActivity activity = activityRepository.findByIdAndFarmerId(id, farmer.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Farm activity not found"));
        return FarmActivityResponse.fromEntity(activity);
    }

    @Override
    @Transactional
    public FarmActivityResponse updateActivity(String email, Long id, FarmActivityRequest request) {
        User farmer = lookupHelper.requireActiveUser(email);
        FarmActivity activity = activityRepository.findByIdAndFarmerId(id, farmer.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Farm activity not found"));
        Farm farm = lookupHelper.requireOwnedFarm(request.getFarmId(), farmer.getId());
        CropCycle cycle = resolveOwnedCycle(request.getCropCycleId(), farmer.getId());

        applyRequest(activity, farm, cycle, request);
        return FarmActivityResponse.fromEntity(activityRepository.save(activity));
    }

    @Override
    @Transactional
    public void deleteActivity(String email, Long id) {
        User farmer = lookupHelper.requireActiveUser(email);
        FarmActivity activity = activityRepository.findByIdAndFarmerId(id, farmer.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Farm activity not found"));
        activityRepository.delete(activity);
    }

    private CropCycle resolveOwnedCycle(Long cropCycleId, Long farmerId) {
        if (cropCycleId == null) {
            return null;
        }
        return cropCycleRepository.findByIdAndFarmFarmerId(cropCycleId, farmerId)
                .orElseThrow(() -> new ResourceNotFoundException("Crop cycle not found"));
    }

    private void applyRequest(FarmActivity activity, Farm farm, CropCycle cycle, FarmActivityRequest request) {
        activity.setFarm(farm);
        activity.setCropCycle(cycle);
        activity.setTitle(request.getTitle().trim());
        activity.setDescription(request.getDescription() != null ? request.getDescription().trim() : null);
        activity.setActivityType(request.getActivityType());
        activity.setScheduledDate(request.getScheduledDate());
        ActivityStatus status = request.getStatus() != null ? request.getStatus() : ActivityStatus.PENDING;
        activity.setStatus(status);
        activity.setPriority(request.getPriority() != null ? request.getPriority() : Priority.MEDIUM);
        if (status == ActivityStatus.COMPLETED) {
            if (activity.getCompletedAt() == null) {
                activity.setCompletedAt(LocalDateTime.now(Clock.systemDefaultZone()));
            }
        } else {
            activity.setCompletedAt(null);
        }
    }
}

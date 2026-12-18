package com.krishinova.backend.service.impl;

import com.krishinova.backend.dto.request.SoilRecordRequest;
import com.krishinova.backend.dto.response.PageResponse;
import com.krishinova.backend.dto.response.SoilRecordResponse;
import com.krishinova.backend.entity.Farm;
import com.krishinova.backend.entity.SoilRecord;
import com.krishinova.backend.entity.User;
import com.krishinova.backend.exception.ResourceNotFoundException;
import com.krishinova.backend.repository.SoilRecordRepository;
import com.krishinova.backend.service.SoilService;
import com.krishinova.backend.util.FarmerLookupHelper;
import org.springframework.data.domain.Page;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.List;

@Service
public class SoilServiceImpl implements SoilService {

    private final SoilRecordRepository soilRecordRepository;
    private final FarmerLookupHelper lookupHelper;

    public SoilServiceImpl(SoilRecordRepository soilRecordRepository, FarmerLookupHelper lookupHelper) {
        this.soilRecordRepository = soilRecordRepository;
        this.lookupHelper = lookupHelper;
    }

    @Override
    @Transactional
    public SoilRecordResponse createSoilRecord(String email, SoilRecordRequest request) {
        User farmer = lookupHelper.requireActiveUser(email);
        Farm farm = lookupHelper.requireOwnedFarm(request.getFarmId(), farmer.getId());

        SoilRecord record = new SoilRecord();
        applyRequest(record, farm, request);
        return SoilRecordResponse.fromEntity(soilRecordRepository.save(record));
    }

    @Override
    @Transactional(readOnly = true)
    public PageResponse<SoilRecordResponse> getMySoilRecords(String email, int page, int size) {
        User farmer = lookupHelper.requireActiveUser(email);
        Page<SoilRecordResponse> records = soilRecordRepository
                .findByFarmFarmerIdOrderByRecordedAtDesc(farmer.getId(), FarmerLookupHelper.safePage(page, size))
                .map(SoilRecordResponse::fromEntity);
        return PageResponse.fromPage(records);
    }

    @Override
    @Transactional(readOnly = true)
    public SoilRecordResponse getSoilRecordById(String email, Long id) {
        User farmer = lookupHelper.requireActiveUser(email);
        SoilRecord record = soilRecordRepository.findByIdAndFarmFarmerId(id, farmer.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Soil record not found"));
        return SoilRecordResponse.fromEntity(record);
    }

    @Override
    @Transactional(readOnly = true)
    public List<SoilRecordResponse> getSoilRecordsByFarm(String email, Long farmId) {
        User farmer = lookupHelper.requireActiveUser(email);
        lookupHelper.requireOwnedFarm(farmId, farmer.getId());
        return soilRecordRepository.findByFarmIdAndFarmFarmerIdOrderByRecordedAtDesc(farmId, farmer.getId())
                .stream()
                .map(SoilRecordResponse::fromEntity)
                .toList();
    }

    @Override
    @Transactional
    public SoilRecordResponse updateSoilRecord(String email, Long id, SoilRecordRequest request) {
        User farmer = lookupHelper.requireActiveUser(email);
        SoilRecord record = soilRecordRepository.findByIdAndFarmFarmerId(id, farmer.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Soil record not found"));
        Farm farm = lookupHelper.requireOwnedFarm(request.getFarmId(), farmer.getId());

        applyRequest(record, farm, request);
        return SoilRecordResponse.fromEntity(soilRecordRepository.save(record));
    }

    @Override
    @Transactional
    public void deleteSoilRecord(String email, Long id) {
        User farmer = lookupHelper.requireActiveUser(email);
        SoilRecord record = soilRecordRepository.findByIdAndFarmFarmerId(id, farmer.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Soil record not found"));
        soilRecordRepository.delete(record);
    }

    private void applyRequest(SoilRecord record, Farm farm, SoilRecordRequest request) {
        record.setFarm(farm);
        record.setSoilType(request.getSoilType());
        record.setPhValue(request.getPhValue());
        record.setNitrogen(request.getNitrogen());
        record.setPhosphorus(request.getPhosphorus());
        record.setPotassium(request.getPotassium());
        record.setOrganicCarbon(request.getOrganicCarbon());
        record.setElectricalConductivity(request.getElectricalConductivity());
        record.setMoisture(request.getMoisture());
        if (request.getRecordedAt() != null) {
            record.setRecordedAt(request.getRecordedAt());
        } else if (record.getRecordedAt() == null) {
            record.setRecordedAt(LocalDateTime.now(Clock.systemDefaultZone()));
        }
    }
}

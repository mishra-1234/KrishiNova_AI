package com.krishinova.backend.service.impl;

import com.krishinova.backend.dto.request.FertilizerRequest;
import com.krishinova.backend.dto.response.FertilizerResponse;
import com.krishinova.backend.dto.response.PageResponse;
import com.krishinova.backend.entity.Farm;
import com.krishinova.backend.entity.FertilizerRecommendation;
import com.krishinova.backend.entity.User;
import com.krishinova.backend.exception.ResourceNotFoundException;
import com.krishinova.backend.repository.FertilizerRecommendationRepository;
import com.krishinova.backend.service.FertilizerService;
import com.krishinova.backend.util.FarmerLookupHelper;
import org.springframework.data.domain.Page;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class FertilizerServiceImpl implements FertilizerService {

    private static final double TARGET_N = 90.0;
    private static final double TARGET_P = 45.0;
    private static final double TARGET_K = 45.0;

    private final FertilizerRecommendationRepository repository;
    private final FarmerLookupHelper lookupHelper;

    public FertilizerServiceImpl(
            FertilizerRecommendationRepository repository,
            FarmerLookupHelper lookupHelper) {
        this.repository = repository;
        this.lookupHelper = lookupHelper;
    }

    @Override
    @Transactional
    public FertilizerResponse recommend(String email, FertilizerRequest request) {
        User farmer = lookupHelper.requireActiveUser(email);
        Farm farm = request.getFarmId() != null
                ? lookupHelper.requireOwnedFarm(request.getFarmId(), farmer.getId())
                : null;

        double nGap = Math.max(0.0, TARGET_N - request.getNitrogen());
        double pGap = Math.max(0.0, TARGET_P - request.getPhosphorus());
        double kGap = Math.max(0.0, TARGET_K - request.getPotassium());

        String fertilizerName;
        String npkComposition;
        double baseKgPerAcre;

        if (nGap >= pGap && nGap >= kGap && nGap > 0) {
            fertilizerName = "Urea (Nitrogen Supplement)";
            npkComposition = "46-0-0";
            baseKgPerAcre = Math.min(60.0, Math.round((nGap / 0.46) * 0.5 * 10.0) / 10.0);
        } else if (pGap >= nGap && pGap >= kGap && pGap > 0) {
            fertilizerName = "DAP (Diammonium Phosphate)";
            npkComposition = "18-46-0";
            baseKgPerAcre = Math.min(50.0, Math.round((pGap / 0.46) * 0.5 * 10.0) / 10.0);
        } else if (kGap > 0) {
            fertilizerName = "MOP (Muriate of Potash)";
            npkComposition = "0-0-60";
            baseKgPerAcre = Math.min(40.0, Math.round((kGap / 0.60) * 0.5 * 10.0) / 10.0);
        } else {
            fertilizerName = "Balanced Organic Compost / NPK Maintenance";
            npkComposition = "10-10-10";
            baseKgPerAcre = 25.0;
        }

        double totalQty = Math.round(baseKgPerAcre * request.getCultivatedArea() * 100.0) / 100.0;
        String phNote = request.getSoilPh() < 5.5
                ? "Soil pH is acidic (" + request.getSoilPh() + "); consider agricultural lime guidance before heavy nitrogen."
                : request.getSoilPh() > 8.0
                ? "Soil pH is alkaline (" + request.getSoilPh() + "); consider gypsum/organic matter to improve nutrient uptake."
                : "Soil pH (" + request.getSoilPh() + ") is suitable for nutrient absorption.";

        FertilizerRecommendation entity = new FertilizerRecommendation();
        entity.setFarmer(farmer);
        entity.setFarm(farm);
        entity.setCropName(request.getCropName().trim());
        entity.setNitrogen(request.getNitrogen());
        entity.setPhosphorus(request.getPhosphorus());
        entity.setPotassium(request.getPotassium());
        entity.setSoilPh(request.getSoilPh());
        entity.setCultivatedArea(request.getCultivatedArea());
        entity.setFertilizerName(fertilizerName);
        entity.setNpkComposition(npkComposition);
        entity.setSuggestedQuantity(totalQty);
        entity.setUnit("KG");
        entity.setApplicationMethod("Split broadcast or band placement in moist root-zone soil.");
        entity.setApplicationTiming("Apply 50% as basal dose at sowing and remaining top-dressing at vegetative stage.");
        entity.setPrecautions("Do not apply before heavy rain. Confirm exact dosage with a certified soil testing lab.");
        entity.setExplanation("Transparent rule-based gap calculation against reference NPK targets (90-45-45) for "
                + request.getCropName().trim() + ". " + phNote);
        entity.setSource("RULE_BASED_CALCULATION");

        return FertilizerResponse.fromEntity(repository.save(entity));
    }

    @Override
    @Transactional(readOnly = true)
    public PageResponse<FertilizerResponse> getHistory(String email, int page, int size) {
        User farmer = lookupHelper.requireActiveUser(email);
        Page<FertilizerResponse> mapped = repository
                .findByFarmerIdOrderByCreatedAtDesc(farmer.getId(), FarmerLookupHelper.safePage(page, size))
                .map(FertilizerResponse::fromEntity);
        return PageResponse.fromPage(mapped);
    }

    @Override
    @Transactional(readOnly = true)
    public FertilizerResponse getById(String email, Long id) {
        User farmer = lookupHelper.requireActiveUser(email);
        FertilizerRecommendation entity = repository.findByIdAndFarmerId(id, farmer.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Fertilizer recommendation not found"));
        return FertilizerResponse.fromEntity(entity);
    }
}

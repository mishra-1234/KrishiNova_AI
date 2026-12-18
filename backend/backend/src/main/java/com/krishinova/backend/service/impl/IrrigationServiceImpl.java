package com.krishinova.backend.service.impl;

import com.krishinova.backend.dto.request.IrrigationRequest;
import com.krishinova.backend.dto.response.IrrigationResponse;
import com.krishinova.backend.dto.response.PageResponse;
import com.krishinova.backend.entity.Farm;
import com.krishinova.backend.entity.IrrigationRecommendation;
import com.krishinova.backend.entity.User;
import com.krishinova.backend.enums.IrrigationType;
import com.krishinova.backend.enums.SoilType;
import com.krishinova.backend.repository.IrrigationRecommendationRepository;
import com.krishinova.backend.service.IrrigationService;
import com.krishinova.backend.util.FarmerLookupHelper;
import org.springframework.data.domain.Page;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class IrrigationServiceImpl implements IrrigationService {

    private final IrrigationRecommendationRepository repository;
    private final FarmerLookupHelper lookupHelper;

    public IrrigationServiceImpl(
            IrrigationRecommendationRepository repository,
            FarmerLookupHelper lookupHelper) {
        this.repository = repository;
        this.lookupHelper = lookupHelper;
    }

    @Override
    @Transactional
    public IrrigationResponse recommend(String email, IrrigationRequest request) {
        User farmer = lookupHelper.requireActiveUser(email);
        Farm farm = request.getFarmId() != null
                ? lookupHelper.requireOwnedFarm(request.getFarmId(), farmer.getId())
                : null;

        boolean lowMoisture = request.getSoilMoisture() < 35.0;
        boolean recentRain = request.getRainfall() >= 25.0;
        boolean neededNow = lowMoisture && !recentRain;

        double baseLiters = request.getIrrigationType() == IrrigationType.DRIP ? 12000.0 : 18000.0;
        if (request.getSoilType() == SoilType.SANDY) {
            baseLiters *= 1.15;
        } else if (request.getSoilType() == SoilType.CLAY || request.getSoilType() == SoilType.BLACK) {
            baseLiters *= 0.85;
        }
        if (request.getTemperature() > 34.0) {
            baseLiters *= 1.10;
        }
        if (recentRain) {
            baseLiters *= 0.5;
        }

        int frequencyDays = request.getSoilType() == SoilType.SANDY ? 4 : 7;
        if (request.getIrrigationType() == IrrigationType.DRIP) {
            frequencyDays = Math.max(2, frequencyDays - 2);
        }

        String explanation = neededNow
                ? "Soil moisture (" + request.getSoilMoisture() + "%) is below 35% with low recent rainfall; "
                  + "irrigation is advised using " + request.getIrrigationType() + " method."
                : "Current soil moisture (" + request.getSoilMoisture() + "%) or rainfall ("
                  + request.getRainfall() + " mm) indicates irrigation can be scheduled rather than immediate.";

        String limitations = "Heuristic guidance only; exact crop evapotranspiration (ETc) depends on growth stage, "
                + "wind speed, solar radiation, and field drainage not measured here.";

        IrrigationRecommendation entity = new IrrigationRecommendation();
        entity.setFarmer(farmer);
        entity.setFarm(farm);
        entity.setCropName(request.getCropName().trim());
        entity.setSoilType(request.getSoilType());
        entity.setSoilMoisture(request.getSoilMoisture());
        entity.setTemperature(request.getTemperature());
        entity.setHumidity(request.getHumidity());
        entity.setRainfall(request.getRainfall());
        entity.setCultivatedArea(request.getCultivatedArea());
        entity.setIrrigationType(request.getIrrigationType());
        entity.setSuggestedWaterLitersPerAcre(Math.round(baseLiters * 100.0) / 100.0);
        entity.setIrrigationFrequencyDays(frequencyDays);
        entity.setIrrigationNeededNow(neededNow);
        entity.setExplanation(explanation);
        entity.setLimitations(limitations);

        return IrrigationResponse.fromEntity(repository.save(entity));
    }

    @Override
    @Transactional(readOnly = true)
    public PageResponse<IrrigationResponse> getHistory(String email, int page, int size) {
        User farmer = lookupHelper.requireActiveUser(email);
        Page<IrrigationResponse> mapped = repository
                .findByFarmerIdOrderByCreatedAtDesc(farmer.getId(), FarmerLookupHelper.safePage(page, size))
                .map(IrrigationResponse::fromEntity);
        return PageResponse.fromPage(mapped);
    }
}

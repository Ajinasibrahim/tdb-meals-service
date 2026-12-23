package in.tdb.meals.meal.service;

import in.tdb.meals.centre.service.CentreService;
import in.tdb.meals.exception.ApiException;
import in.tdb.meals.exception.ErrorCode;
import in.tdb.meals.meal.contract.CreateMealTypeRequest;
import in.tdb.meals.meal.contract.MealTypeResponse;
import in.tdb.meals.meal.contract.UpdateMealTypeRequest;
import in.tdb.meals.meal.model.MealType;
import in.tdb.meals.meal.repository.MealTypeRepository;

import lombok.RequiredArgsConstructor;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class MealTypeService {

    private final CentreService centreService;
    private final MealTypeRepository mealTypeRepository;
    private final Clock appClock;

    @Transactional
    public MealTypeResponse createMealType(UUID centreId, CreateMealTypeRequest request) {
        centreService.getCentreEntity(centreId);
        String trimmedName = request.name().trim();
        if (mealTypeRepository.existsByCentreIdAndNameIgnoreCase(centreId, trimmedName)) {
            throw new ApiException(
                    ErrorCode.DUPLICATE_RESOURCE,
                    "A meal type with this name already exists at the centre",
                    Map.of("centreId", centreId, "name", trimmedName));
        }
        boolean active = request.active() == null || request.active();
        MealType mealType =
                MealType.create(
                        centreId,
                        trimmedName,
                        request.price(),
                        active,
                        request.dailyLimit(),
                        appClock.instant());
        try {
            mealType = mealTypeRepository.saveAndFlush(mealType);
        } catch (DataIntegrityViolationException ex) {
            throw new ApiException(
                    ErrorCode.DUPLICATE_RESOURCE,
                    "A meal type with this name already exists at the centre",
                    Map.of("centreId", centreId, "name", trimmedName));
        }
        return toResponse(mealType);
    }

    @Transactional(readOnly = true)
    public List<MealTypeResponse> listMealTypes(UUID centreId, Boolean active) {
        centreService.getCentreEntity(centreId);
        List<MealType> meals =
                active == null
                        ? mealTypeRepository.findAllByCentreIdOrderByNameAscIdAsc(centreId)
                        : mealTypeRepository.findAllByCentreIdAndActiveOrderByNameAscIdAsc(
                                centreId, active);
        return meals.stream().map(this::toResponse).toList();
    }

    @Transactional
    public MealTypeResponse updateMealType(
            UUID centreId, UUID mealTypeId, UpdateMealTypeRequest request) {
        centreService.getCentreEntity(centreId);
        MealType mealType =
                mealTypeRepository
                        .findByIdAndCentreId(mealTypeId, centreId)
                        .orElseThrow(
                                () ->
                                        new ApiException(
                                                ErrorCode.RESOURCE_NOT_FOUND,
                                                "Meal type not found at centre",
                                                Map.of(
                                                        "centreId",
                                                        centreId,
                                                        "mealTypeId",
                                                        mealTypeId)));
        if (request.name() != null && request.name().isBlank()) {
            throw new ApiException(ErrorCode.VALIDATION_FAILED, "Meal type name must not be blank");
        }
        if (request.name() != null
                && mealTypeRepository.existsByCentreIdAndNameIgnoreCaseAndIdNot(
                        centreId, request.name().trim(), mealTypeId)) {
            throw new ApiException(
                    ErrorCode.DUPLICATE_RESOURCE,
                    "A meal type with this name already exists at the centre",
                    Map.of("centreId", centreId, "name", request.name().trim()));
        }
        mealType.update(
                request.name(),
                request.price(),
                request.active(),
                request.dailyLimit(),
                Boolean.TRUE.equals(request.clearDailyLimit()));
        try {
            mealType = mealTypeRepository.saveAndFlush(mealType);
        } catch (DataIntegrityViolationException ex) {
            throw new ApiException(
                    ErrorCode.DUPLICATE_RESOURCE,
                    "A meal type with this name already exists at the centre",
                    Map.of("centreId", centreId));
        }
        return toResponse(mealType);
    }

    private MealTypeResponse toResponse(MealType mealType) {
        return new MealTypeResponse(
                mealType.getId(),
                mealType.getCentreId(),
                mealType.getName(),
                mealType.getPrice(),
                mealType.isActive(),
                mealType.getDailyLimit(),
                mealType.getCreatedAt());
    }
}

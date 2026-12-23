package in.tdb.meals.meal.controller;

import in.tdb.meals.common.Response;
import in.tdb.meals.meal.contract.CreateMealTypeRequest;
import in.tdb.meals.meal.contract.MealTypeResponse;
import in.tdb.meals.meal.contract.UpdateMealTypeRequest;
import in.tdb.meals.meal.service.MealTypeService;

import jakarta.validation.Valid;

import lombok.RequiredArgsConstructor;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/centres/{centreId}/meal-types")
@RequiredArgsConstructor
public class MealTypeController {

    private final MealTypeService mealTypeService;

    @PostMapping
    public ResponseEntity<Response<MealTypeResponse>> createMealType(
            @PathVariable UUID centreId, @Valid @RequestBody CreateMealTypeRequest request) {
        MealTypeResponse created = mealTypeService.createMealType(centreId, request);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(Response.of(created, "Meal type created"));
    }

    @GetMapping
    public ResponseEntity<Response<List<MealTypeResponse>>> listMealTypes(
            @PathVariable UUID centreId,
            @RequestParam(name = "active", required = false) Boolean active) {
        return ResponseEntity.ok(
                Response.of(mealTypeService.listMealTypes(centreId, active), "Meal types fetched"));
    }

    @PatchMapping("/{mealTypeId}")
    public ResponseEntity<Response<MealTypeResponse>> updateMealType(
            @PathVariable UUID centreId,
            @PathVariable UUID mealTypeId,
            @Valid @RequestBody UpdateMealTypeRequest request) {
        return ResponseEntity.ok(
                Response.of(
                        mealTypeService.updateMealType(centreId, mealTypeId, request),
                        "Meal type updated"));
    }
}

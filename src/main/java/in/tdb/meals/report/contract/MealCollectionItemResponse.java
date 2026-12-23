package in.tdb.meals.report.contract;

import java.math.BigDecimal;
import java.util.UUID;

public record MealCollectionItemResponse(
        UUID mealTypeId, String mealTypeName, long totalQuantity, BigDecimal totalAmount) {}

package in.tdb.meals.meal.contract;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

public record CreateMealTypeRequest(
        @NotBlank(message = "Meal type name is required")
                @Size(min = 2, max = 100, message = "Meal type name must be 2 to 100 characters")
                String name,
        @NotNull(message = "Price is required")
                @DecimalMin(value = "0.01", message = "Price must be at least 0.01")
                @DecimalMax(value = "999999.99", message = "Price must not exceed 999999.99")
                @Digits(
                        integer = 6,
                        fraction = 2,
                        message = "Price must have at most 6 integer and 2 fractional digits")
                BigDecimal price,
        Boolean active,
        @Min(value = 1, message = "Daily limit must be at least 1")
                @Max(value = 100000, message = "Daily limit must not exceed 100000")
                Integer dailyLimit) {}

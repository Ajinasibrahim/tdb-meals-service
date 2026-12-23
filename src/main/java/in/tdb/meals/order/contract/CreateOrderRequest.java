package in.tdb.meals.order.contract;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

public record CreateOrderRequest(
        @NotNull(message = "Centre id is required") UUID centreId,
        @NotBlank(message = "Pilgrim name is required")
                @Size(min = 2, max = 100, message = "Pilgrim name must be 2 to 100 characters")
                String pilgrimName,
        @NotBlank(message = "Pilgrim phone is required")
                @Size(min = 10, max = 20, message = "Pilgrim phone must be 10 to 20 characters")
                String pilgrimPhone,
        @NotBlank(message = "Dining hall is required")
                @Size(min = 2, max = 100, message = "Dining hall must be 2 to 100 characters")
                String diningHall,
        @NotNull(message = "Meal date is required") LocalDate mealDate,
        @NotEmpty(message = "At least one meal item is required")
                @Size(max = 20, message = "An order may contain at most 20 distinct meal types")
                List<@Valid @NotNull(message = "Order item must not be null") OrderItemRequest>
                        items) {}

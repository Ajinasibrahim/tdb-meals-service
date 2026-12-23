package in.tdb.meals.meal.model;

import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.time.LocalDate;
import java.util.Objects;
import java.util.UUID;

@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class DailyMealQuotaId implements Serializable {

    private UUID mealTypeId;
    private LocalDate mealDate;

    public DailyMealQuotaId(UUID mealTypeId, LocalDate mealDate) {
        this.mealTypeId = Objects.requireNonNull(mealTypeId, "mealTypeId must not be null");
        this.mealDate = Objects.requireNonNull(mealDate, "mealDate must not be null");
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof DailyMealQuotaId other)) {
            return false;
        }
        return Objects.equals(mealTypeId, other.mealTypeId)
                && Objects.equals(mealDate, other.mealDate);
    }

    @Override
    public int hashCode() {
        return Objects.hash(mealTypeId, mealDate);
    }
}

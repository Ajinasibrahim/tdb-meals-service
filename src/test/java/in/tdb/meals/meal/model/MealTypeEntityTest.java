package in.tdb.meals.meal.model;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import in.tdb.meals.exception.ApiException;
import in.tdb.meals.exception.ErrorCode;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

class MealTypeEntityTest {

    @Test
    void create_validPrice_normalizesToTwoDecimalPlaces() {
        // arrange
        UUID centreId = UUID.randomUUID();
        Instant now = Instant.parse("2026-04-10T04:00:00Z");

        // act
        MealType mealType =
                MealType.create(centreId, "  Veg Lunch Thali  ", new BigDecimal("60"), true, now);

        // assert
        assertThat(mealType.getName()).isEqualTo("Veg Lunch Thali");
        assertThat(mealType.getPrice()).isEqualByComparingTo("60.00");
        assertThat(mealType.getPrice().scale()).isEqualTo(2);
        assertThat(mealType.isActive()).isTrue();
    }

    @Test
    void create_moreThanTwoDecimals_throwsValidationFailed() {
        // arrange
        UUID centreId = UUID.randomUUID();
        Instant now = Instant.parse("2026-04-10T04:00:00Z");

        // act / assert
        assertThatThrownBy(
                        () ->
                                MealType.create(
                                        centreId, "Breakfast", new BigDecimal("40.125"), true, now))
                .isInstanceOf(ApiException.class)
                .extracting(ex -> ((ApiException) ex).getErrorCode())
                .isEqualTo(ErrorCode.VALIDATION_FAILED);
    }

    @Test
    void assertAvailableForCentre_inactiveMealType_throwsMealTypeInactive() {
        // arrange
        UUID centreId = UUID.randomUUID();
        MealType inactive =
                MealType.create(
                        centreId,
                        "Dinner",
                        new BigDecimal("80.00"),
                        false,
                        Instant.parse("2026-04-10T04:00:00Z"));

        // act / assert
        assertThatThrownBy(() -> inactive.assertAvailableForCentre(centreId))
                .isInstanceOf(ApiException.class)
                .extracting(ex -> ((ApiException) ex).getErrorCode())
                .isEqualTo(ErrorCode.MEAL_TYPE_INACTIVE);
    }

    @Test
    void assertAvailableForCentre_differentCentre_throwsCentreMismatch() {
        // arrange
        UUID centreId = UUID.randomUUID();
        UUID otherCentreId = UUID.randomUUID();
        MealType mealType =
                MealType.create(
                        centreId,
                        "Breakfast",
                        new BigDecimal("40.00"),
                        true,
                        Instant.parse("2026-04-10T04:00:00Z"));

        // act / assert
        assertThatThrownBy(() -> mealType.assertAvailableForCentre(otherCentreId))
                .isInstanceOf(ApiException.class)
                .extracting(ex -> ((ApiException) ex).getErrorCode())
                .isEqualTo(ErrorCode.MEAL_TYPE_CENTRE_MISMATCH);
    }
}

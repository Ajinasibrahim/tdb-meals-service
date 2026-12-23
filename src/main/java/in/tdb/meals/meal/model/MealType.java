package in.tdb.meals.meal.model;

import in.tdb.meals.exception.ApiException;
import in.tdb.meals.exception.ErrorCode;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;

@Entity
@Table(name = "meal_types")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class MealType {

    @Id
    @Column(name = "id", nullable = false, updatable = false)
    private UUID id;

    @Column(name = "centre_id", nullable = false, updatable = false)
    private UUID centreId;

    @Column(name = "name", nullable = false, length = 100)
    private String name;

    @Column(name = "price", nullable = false, precision = 12, scale = 2)
    private BigDecimal price;

    @Column(name = "active", nullable = false)
    private boolean active;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    private MealType(
            UUID id,
            UUID centreId,
            String name,
            BigDecimal price,
            boolean active,
            Instant createdAt) {
        this.id = id;
        this.centreId = centreId;
        this.name = name;
        this.price = price;
        this.active = active;
        this.createdAt = createdAt;
    }

    public static MealType create(
            UUID centreId, String name, BigDecimal price, boolean active, Instant createdAt) {
        return new MealType(
                UUID.randomUUID(),
                Objects.requireNonNull(centreId, "centreId must not be null"),
                normalizeName(name),
                normalizePrice(price),
                active,
                Objects.requireNonNull(createdAt, "createdAt must not be null"));
    }

    public void update(String newName, BigDecimal newPrice, Boolean newActive) {
        if (newName != null) {
            this.name = normalizeName(newName);
        }
        if (newPrice != null) {
            this.price = normalizePrice(newPrice);
        }
        if (newActive != null) {
            this.active = newActive;
        }
    }

    public void assertAvailableForCentre(UUID expectedCentreId) {
        if (!this.centreId.equals(expectedCentreId)) {
            throw new ApiException(
                    ErrorCode.MEAL_TYPE_CENTRE_MISMATCH,
                    "Meal type does not belong to the requested centre",
                    Map.of("mealTypeId", id, "centreId", expectedCentreId));
        }
        if (!this.active) {
            throw new ApiException(
                    ErrorCode.MEAL_TYPE_INACTIVE,
                    "Meal type is inactive and cannot be ordered",
                    Map.of("mealTypeId", id, "mealTypeName", name));
        }
    }

    private static String normalizeName(String rawName) {
        if (rawName == null || rawName.isBlank()) {
            throw new ApiException(ErrorCode.VALIDATION_FAILED, "Meal type name is required");
        }
        String trimmed = rawName.trim();
        if (trimmed.length() > 100) {
            throw new ApiException(
                    ErrorCode.VALIDATION_FAILED, "Meal type name must be at most 100 characters");
        }
        return trimmed;
    }

    private static BigDecimal normalizePrice(BigDecimal rawPrice) {
        if (rawPrice == null || rawPrice.compareTo(BigDecimal.ZERO) <= 0) {
            throw new ApiException(
                    ErrorCode.VALIDATION_FAILED, "Meal type price must be greater than zero");
        }
        BigDecimal scaled;
        try {
            scaled = rawPrice.setScale(2, RoundingMode.UNNECESSARY);
        } catch (ArithmeticException ex) {
            throw new ApiException(
                    ErrorCode.VALIDATION_FAILED,
                    "Meal type price must have at most 2 decimal places");
        }
        if (scaled.compareTo(new BigDecimal("999999.99")) > 0) {
            throw new ApiException(
                    ErrorCode.VALIDATION_FAILED, "Meal type price must not exceed 999999.99");
        }
        return scaled;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof MealType other)) {
            return false;
        }
        return id != null && id.equals(other.id);
    }

    @Override
    public int hashCode() {
        return Objects.hashCode(id);
    }
}

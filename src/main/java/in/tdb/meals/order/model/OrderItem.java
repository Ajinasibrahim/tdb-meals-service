package in.tdb.meals.order.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Objects;
import java.util.UUID;

@Entity
@Table(name = "order_items")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class OrderItem {

    @Id
    @Column(name = "id", nullable = false, updatable = false)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "order_id", nullable = false, updatable = false)
    private Order order;

    @Column(name = "meal_type_id", nullable = false, updatable = false)
    private UUID mealTypeId;

    @Column(name = "meal_type_name", nullable = false, length = 100, updatable = false)
    private String mealTypeName;

    @Column(name = "unit_price", nullable = false, precision = 12, scale = 2, updatable = false)
    private BigDecimal unitPrice;

    @Column(name = "quantity", nullable = false, updatable = false)
    private int quantity;

    @Column(name = "line_total", nullable = false, precision = 12, scale = 2, updatable = false)
    private BigDecimal lineTotal;

    private OrderItem(
            UUID id,
            Order order,
            UUID mealTypeId,
            String mealTypeName,
            BigDecimal unitPrice,
            int quantity) {
        this.id = id;
        this.order = order;
        this.mealTypeId = mealTypeId;
        this.mealTypeName = mealTypeName;
        this.unitPrice = unitPrice.setScale(2, RoundingMode.UNNECESSARY);
        this.quantity = quantity;
        this.lineTotal =
                this.unitPrice
                        .multiply(BigDecimal.valueOf(quantity))
                        .setScale(2, RoundingMode.UNNECESSARY);
    }

    static OrderItem create(
            Order order, UUID mealTypeId, String mealTypeName, BigDecimal unitPrice, int quantity) {
        if (quantity < 1 || quantity > 100) {
            throw new IllegalArgumentException("Quantity must be between 1 and 100");
        }
        if (unitPrice == null || unitPrice.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("Unit price must be greater than zero");
        }
        return new OrderItem(
                UUID.randomUUID(),
                Objects.requireNonNull(order, "order must not be null"),
                Objects.requireNonNull(mealTypeId, "mealTypeId must not be null"),
                Objects.requireNonNull(mealTypeName, "mealTypeName must not be null"),
                unitPrice,
                quantity);
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof OrderItem other)) {
            return false;
        }
        return id != null && id.equals(other.id);
    }

    @Override
    public int hashCode() {
        return Objects.hashCode(id);
    }
}

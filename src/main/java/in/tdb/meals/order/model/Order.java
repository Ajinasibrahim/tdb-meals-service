package in.tdb.meals.order.model;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import jakarta.persistence.Table;

import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

@Entity
@Table(name = "orders")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Order {

    @Id
    @Column(name = "id", nullable = false, updatable = false)
    private UUID id;

    @Column(name = "centre_id", nullable = false, updatable = false)
    private UUID centreId;

    @Column(name = "pilgrim_name", nullable = false, length = 100, updatable = false)
    private String pilgrimName;

    @Column(name = "pilgrim_phone", nullable = false, length = 16, updatable = false)
    private String pilgrimPhone;

    @Column(name = "dining_hall", nullable = false, length = 100, updatable = false)
    private String diningHall;

    @Column(name = "meal_date", nullable = false, updatable = false)
    private LocalDate mealDate;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 20)
    private OrderStatus status;

    @Column(name = "total_amount", nullable = false, precision = 12, scale = 2, updatable = false)
    private BigDecimal totalAmount;

    @Column(
            name = "idempotency_key",
            nullable = false,
            length = 128,
            unique = true,
            updatable = false)
    private String idempotencyKey;

    @Column(name = "request_hash", nullable = false, length = 64, updatable = false)
    private String requestHash;

    @Column(name = "placed_at", nullable = false, updatable = false)
    private Instant placedAt;

    @Column(name = "placed_date_ist", nullable = false, updatable = false)
    private LocalDate placedDateIst;

    @Column(name = "cancelled_at")
    private Instant cancelledAt;

    @OneToMany(
            mappedBy = "order",
            cascade = CascadeType.ALL,
            orphanRemoval = true,
            fetch = FetchType.LAZY)
    @OrderBy("mealTypeName ASC, id ASC")
    private List<OrderItem> items = new ArrayList<>();

    private Order(
            UUID id,
            UUID centreId,
            String pilgrimName,
            String pilgrimPhone,
            String diningHall,
            LocalDate mealDate,
            String idempotencyKey,
            String requestHash,
            Instant placedAt,
            LocalDate placedDateIst) {
        this.id = id;
        this.centreId = centreId;
        this.pilgrimName = pilgrimName;
        this.pilgrimPhone = pilgrimPhone;
        this.diningHall = diningHall;
        this.mealDate = mealDate;
        this.status = OrderStatus.CONFIRMED;
        this.totalAmount = BigDecimal.ZERO.setScale(2, RoundingMode.UNNECESSARY);
        this.idempotencyKey = idempotencyKey;
        this.requestHash = requestHash;
        this.placedAt = placedAt;
        this.placedDateIst = placedDateIst;
    }

    public static Order create(
            UUID centreId,
            String pilgrimName,
            String pilgrimPhone,
            String diningHall,
            LocalDate mealDate,
            String idempotencyKey,
            String requestHash,
            Instant placedAt,
            ZoneId businessZone) {
        Objects.requireNonNull(placedAt, "placedAt must not be null");
        Objects.requireNonNull(businessZone, "businessZone must not be null");
        LocalDate placedDateIst = placedAt.atZone(businessZone).toLocalDate();
        return new Order(
                UUID.randomUUID(),
                Objects.requireNonNull(centreId, "centreId must not be null"),
                pilgrimName.trim(),
                pilgrimPhone,
                diningHall.trim(),
                Objects.requireNonNull(mealDate, "mealDate must not be null"),
                Objects.requireNonNull(idempotencyKey, "idempotencyKey must not be null"),
                Objects.requireNonNull(requestHash, "requestHash must not be null"),
                placedAt,
                placedDateIst);
    }

    public void addItem(UUID mealTypeId, String mealTypeName, BigDecimal unitPrice, int quantity) {
        OrderItem item = OrderItem.create(this, mealTypeId, mealTypeName, unitPrice, quantity);
        this.items.add(item);
        this.totalAmount =
                this.totalAmount.add(item.getLineTotal()).setScale(2, RoundingMode.UNNECESSARY);
    }

    public boolean cancel(Instant cancelledAt) {
        if (this.status == OrderStatus.CANCELLED) {
            return false;
        }
        this.status = OrderStatus.CANCELLED;
        this.cancelledAt = Objects.requireNonNull(cancelledAt, "cancelledAt must not be null");
        return true;
    }

    public List<OrderItem> getItems() {
        return Collections.unmodifiableList(items);
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof Order other)) {
            return false;
        }
        return id != null && id.equals(other.id);
    }

    @Override
    public int hashCode() {
        return Objects.hashCode(id);
    }
}

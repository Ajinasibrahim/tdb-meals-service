package in.tdb.meals.order.model;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.UUID;

class OrderEntityTest {

    @Test
    void addItem_twoLunchAndOneBreakfast_computesTotal160() {
        // arrange
        Instant placedAt = Instant.parse("2026-04-09T18:45:00Z"); // 2026-04-10 00:15 IST
        Order order =
                Order.create(
                        UUID.randomUUID(),
                        "Arjun Nair",
                        "+919876543210",
                        "Main Dining Hall",
                        LocalDate.of(2026, 4, 10),
                        "key-1",
                        "hash-1",
                        placedAt,
                        ZoneId.of("Asia/Kolkata"));

        // act
        order.addItem(UUID.randomUUID(), "Veg Lunch Thali", new BigDecimal("60.00"), 2);
        order.addItem(UUID.randomUUID(), "Breakfast", new BigDecimal("40.00"), 1);

        // assert
        assertThat(order.getTotalAmount()).isEqualByComparingTo("160.00");
        assertThat(order.getTotalAmount().scale()).isEqualTo(2);
        assertThat(order.getPlacedDateIst()).isEqualTo(LocalDate.of(2026, 4, 10));
        assertThat(order.getStatus()).isEqualTo(OrderStatus.CONFIRMED);
        assertThat(order.getItems()).hasSize(2);
    }
}

package in.tdb.meals.report;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import in.tdb.meals.meal.model.DailyMealQuota;
import in.tdb.meals.meal.model.DailyMealQuotaId;
import in.tdb.meals.meal.repository.DailyMealQuotaRepository;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.UUID;
import java.util.stream.StreamSupport;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@TestPropertySource(
        properties =
                "spring.datasource.url=jdbc:h2:mem:p4-cancel-report-test;DB_CLOSE_DELAY=-1;LOCK_TIMEOUT=5000")
class OrderCancellationAndReportApiTest {

    // 2026-04-09T18:45:00Z == 2026-04-10T00:15:00+05:30 (IST)
    private static final Instant IST_MIDNIGHT_PLUS_15 = Instant.parse("2026-04-09T18:45:00Z");
    private static final LocalDate IST_DATE = LocalDate.of(2026, 4, 10);
    private static final LocalDate UTC_PREVIOUS_DATE = LocalDate.of(2026, 4, 9);

    @TestConfiguration
    static class FixedIstClockConfig {
        @Bean
        @Primary
        Clock fixedTestClock() {
            return Clock.fixed(IST_MIDNIGHT_PLUS_15, ZoneId.of("Asia/Kolkata"));
        }
    }

    @Autowired private MockMvc mockMvc;
    @Autowired private ObjectMapper objectMapper;
    @Autowired private DailyMealQuotaRepository quotaRepository;

    @Test
    void cancelOrder_freesDailyLimitExcludesFromReportAndIsIdempotent() throws Exception {
        // arrange
        UUID centreId = createCentre("P4A-" + shortId(), "P4 Centre");
        UUID lunchId = createMealType(centreId, "Veg Lunch Thali", new BigDecimal("60.00"), 2);

        UUID orderOneId = placeOrder(centreId, lunchId, 2, IST_DATE);

        // Limit of 2 is now exhausted
        placeOrderAction(centreId, lunchId, 1, IST_DATE)
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("DAILY_LIMIT_EXCEEDED"));

        // act: cancel once, then cancel again (idempotent)
        mockMvc.perform(post("/api/v1/orders/{orderId}/cancel", orderOneId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.payload.status").value("CANCELLED"))
                .andExpect(jsonPath("$.payload.cancelledAt").isNotEmpty());

        mockMvc.perform(post("/api/v1/orders/{orderId}/cancel", orderOneId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.payload.status").value("CANCELLED"));

        // assert: quota is back to 0 and can be booked again
        DailyMealQuota afterCancel =
                quotaRepository.findById(new DailyMealQuotaId(lunchId, IST_DATE)).orElseThrow();
        assertThat(afterCancel.getBookedQty()).isZero();

        // Book 1 meal now that quota is free
        placeOrder(centreId, lunchId, 1, IST_DATE);

        // Cancelled order excluded from report; only the new order of 1 is counted
        mockMvc.perform(
                        get("/api/v1/centres/{centreId}/reports/daily-collection", centreId)
                                .param("date", IST_DATE.toString()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.payload.orderCount").value(1))
                .andExpect(jsonPath("$.payload.totalAmount").value(60.00))
                .andExpect(jsonPath("$.payload.mealTypes[0].totalQuantity").value(1))
                .andExpect(jsonPath("$.payload.mealTypes[0].totalAmount").value(60.00));
    }

    @Test
    void cancelOrder_secondCancelDoesNotUnderDecrementQuotaBookedByNewOrder() throws Exception {
        // arrange
        UUID centreId = createCentre("P4B-" + shortId(), "P4 Idempotency Centre");
        UUID thaliId = createMealType(centreId, "Special Thali", new BigDecimal("70.00"), 5);
        UUID firstOrderId = placeOrder(centreId, thaliId, 2, IST_DATE);

        // act
        mockMvc.perform(post("/api/v1/orders/{orderId}/cancel", firstOrderId))
                .andExpect(status().isOk());
        placeOrder(centreId, thaliId, 3, IST_DATE);
        // Repeat cancel must NOT touch the 3 booked by the new order
        mockMvc.perform(post("/api/v1/orders/{orderId}/cancel", firstOrderId))
                .andExpect(status().isOk());

        // assert
        DailyMealQuota stored =
                quotaRepository.findById(new DailyMealQuotaId(thaliId, IST_DATE)).orElseThrow();
        assertThat(stored.getBookedQty()).isEqualTo(3);
    }

    @Test
    void dailyCollectionReport_orderPlacedAt0015Ist_countsOnIstDateAndMatchesSumToPaisa()
            throws Exception {
        // arrange
        UUID centreId = createCentre("P4C-" + shortId(), "Finance Centre");
        UUID lunchId = createMealType(centreId, "Veg Lunch Thali", new BigDecimal("55.35"), 100);
        UUID breakfastId = createMealType(centreId, "Breakfast", new BigDecimal("40.15"), 100);

        String multiItemBody =
                """
                {
                  "centreId": "%s",
                  "pilgrimName": "Priya Nair",
                  "pilgrimPhone": "9876543210",
                  "diningHall": "Main Hall",
                  "mealDate": "%s",
                  "items": [
                    { "mealTypeId": "%s", "quantity": 3 },
                    { "mealTypeId": "%s", "quantity": 2 }
                  ]
                }
                """
                        .formatted(centreId, IST_DATE, lunchId, breakfastId);

        mockMvc.perform(
                        post("/api/v1/orders")
                                .header("Idempotency-Key", "ist-" + UUID.randomUUID())
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(multiItemBody))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.payload.placedDateIst").value(IST_DATE.toString()));

        // act / assert: UTC previous date has zero orders
        mockMvc.perform(
                        get("/api/v1/centres/{centreId}/reports/daily-collection", centreId)
                                .param("date", UTC_PREVIOUS_DATE.toString()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.payload.orderCount").value(0))
                .andExpect(jsonPath("$.payload.totalAmount").value(0.00))
                .andExpect(jsonPath("$.payload.mealTypes.length()").value(0));

        // act / assert: IST date counts the 00:15 IST order and total equals exact sum of meal
        // types
        // 3 * 55.35 = 166.05; 2 * 40.15 = 80.30; total = 246.35
        MvcResult reportResult =
                mockMvc.perform(
                                get("/api/v1/centres/{centreId}/reports/daily-collection", centreId)
                                        .param("date", IST_DATE.toString()))
                        .andExpect(status().isOk())
                        .andExpect(jsonPath("$.payload.timezone").value("Asia/Kolkata"))
                        .andExpect(jsonPath("$.payload.orderCount").value(1))
                        .andReturn();

        JsonNode payload =
                objectMapper
                        .readTree(reportResult.getResponse().getContentAsString())
                        .at("/payload");
        BigDecimal reportTotal = payload.get("totalAmount").decimalValue();
        BigDecimal mealTypeSum =
                StreamSupport.stream(payload.get("mealTypes").spliterator(), false)
                        .map(node -> node.get("totalAmount").decimalValue())
                        .reduce(BigDecimal.ZERO, BigDecimal::add);

        assertThat(reportTotal).isEqualByComparingTo("246.35");
        assertThat(reportTotal).isEqualByComparingTo(mealTypeSum);
    }

    @Test
    void cancelOrder_missingOrder_returnsNotFound() throws Exception {
        mockMvc.perform(post("/api/v1/orders/{orderId}/cancel", UUID.randomUUID()))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("RESOURCE_NOT_FOUND"));
    }

    private UUID createCentre(String code, String name) throws Exception {
        MvcResult result =
                mockMvc.perform(
                                post("/api/v1/centres")
                                        .contentType(MediaType.APPLICATION_JSON)
                                        .content(
                                                "{\"code\":\"%s\",\"name\":\"%s\"}"
                                                        .formatted(code, name)))
                        .andExpect(status().isCreated())
                        .andReturn();
        return UUID.fromString(
                objectMapper
                        .readTree(result.getResponse().getContentAsString())
                        .at("/payload/id")
                        .asText());
    }

    private UUID createMealType(UUID cId, String name, BigDecimal price, Integer dailyLimit)
            throws Exception {
        String body =
                """
                { "name": "%s", "price": %s, "active": true, "dailyLimit": %d }
                """
                        .formatted(name, price.toPlainString(), dailyLimit);
        MvcResult result =
                mockMvc.perform(
                                post("/api/v1/centres/{centreId}/meal-types", cId)
                                        .contentType(MediaType.APPLICATION_JSON)
                                        .content(body))
                        .andExpect(status().isCreated())
                        .andReturn();
        return UUID.fromString(
                objectMapper
                        .readTree(result.getResponse().getContentAsString())
                        .at("/payload/id")
                        .asText());
    }

    private UUID placeOrder(UUID cId, UUID mealTypeId, int qty, LocalDate mealDate)
            throws Exception {
        MvcResult result =
                placeOrderAction(cId, mealTypeId, qty, mealDate)
                        .andExpect(status().isCreated())
                        .andReturn();
        return UUID.fromString(
                objectMapper
                        .readTree(result.getResponse().getContentAsString())
                        .at("/payload/id")
                        .asText());
    }

    private org.springframework.test.web.servlet.ResultActions placeOrderAction(
            UUID cId, UUID mealTypeId, int qty, LocalDate mealDate) throws Exception {
        String body =
                """
                {
                  "centreId": "%s",
                  "pilgrimName": "Pilgrim",
                  "pilgrimPhone": "9876543210",
                  "diningHall": "Main Hall",
                  "mealDate": "%s",
                  "items": [
                    { "mealTypeId": "%s", "quantity": %d }
                  ]
                }
                """
                        .formatted(cId, mealDate, mealTypeId, qty);
        return mockMvc.perform(
                post("/api/v1/orders")
                        .header("Idempotency-Key", "p4-" + UUID.randomUUID())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body));
    }

    private String shortId() {
        return UUID.randomUUID().toString().substring(0, 6);
    }
}

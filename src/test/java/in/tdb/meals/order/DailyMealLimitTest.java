package in.tdb.meals.order;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.ObjectMapper;

import in.tdb.meals.meal.model.DailyMealQuota;
import in.tdb.meals.meal.model.DailyMealQuotaId;
import in.tdb.meals.meal.repository.DailyMealQuotaRepository;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@TestPropertySource(
        properties =
                "spring.datasource.url=jdbc:h2:mem:p3-daily-limits-test;DB_CLOSE_DELAY=-1;LOCK_TIMEOUT=10000")
class DailyMealLimitTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private ObjectMapper objectMapper;
    @Autowired private DailyMealQuotaRepository quotaRepository;
    @Autowired private Clock appClock;

    private UUID centreId;
    private LocalDate todayIst;

    @BeforeEach
    void setUp() throws Exception {
        todayIst = LocalDate.now(appClock);
        centreId = createCentre("P3-" + UUID.randomUUID().toString().substring(0, 6), "P3 Centre");
    }

    @Test
    void createOrder_limitFiveWithFourBooked_rejectsTwoAndAllowsOne() throws Exception {
        // arrange
        UUID thaliId = createMealType(centreId, "Veg Lunch Thali", new BigDecimal("60.00"), 5);
        placeOrder(centreId, thaliId, 4, todayIst).andExpect(status().isCreated());

        // act / assert: 2 exceeds remaining 1
        placeOrder(centreId, thaliId, 2, todayIst)
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("DAILY_LIMIT_EXCEEDED"));

        // act / assert: 1 uses the final slot
        placeOrder(centreId, thaliId, 1, todayIst).andExpect(status().isCreated());

        DailyMealQuota stored =
                quotaRepository.findById(new DailyMealQuotaId(thaliId, todayIst)).orElseThrow();
        assertThat(stored.getBookedQty()).isEqualTo(5);
    }

    @Test
    void createOrder_twentyConcurrentOrdersAgainstLimitFive_exactlyFiveSucceed() throws Exception {
        // arrange
        UUID thaliId = createMealType(centreId, "Special Thali", new BigDecimal("80.00"), 5);
        int totalRequests = 20;
        CountDownLatch ready = new CountDownLatch(totalRequests);
        CountDownLatch go = new CountDownLatch(1);
        ExecutorService executor = Executors.newFixedThreadPool(totalRequests);

        try {
            List<Callable<Integer>> tasks = new ArrayList<>();
            for (int i = 0; i < totalRequests; i++) {
                final int index = i;
                tasks.add(
                        () -> {
                            String body = orderBody(centreId, thaliId, 1, todayIst, index);
                            ready.countDown();
                            go.await();
                            return mockMvc.perform(
                                            post("/api/v1/orders")
                                                    .header(
                                                            "Idempotency-Key",
                                                            "conc-"
                                                                    + index
                                                                    + "-"
                                                                    + UUID.randomUUID())
                                                    .contentType(MediaType.APPLICATION_JSON)
                                                    .content(body))
                                    .andReturn()
                                    .getResponse()
                                    .getStatus();
                        });
            }

            List<Future<Integer>> futures = new ArrayList<>();
            for (Callable<Integer> task : tasks) {
                futures.add(executor.submit(task));
            }
            ready.await();
            go.countDown();

            List<Integer> statuses = new ArrayList<>();
            for (Future<Integer> future : futures) {
                statuses.add(future.get());
            }

            // assert
            long succeeded = statuses.stream().filter(s -> s == 201).count();
            long rejected = statuses.stream().filter(s -> s == 409).count();

            assertThat(succeeded).isEqualTo(5);
            assertThat(rejected).isEqualTo(15);

            DailyMealQuota stored =
                    quotaRepository.findById(new DailyMealQuotaId(thaliId, todayIst)).orElseThrow();
            assertThat(stored.getBookedQty()).isEqualTo(5);
        } finally {
            executor.shutdownNow();
        }
    }

    @Test
    void createOrder_mealTypeWithoutLimit_allowsUnlimitedOrders() throws Exception {
        // arrange
        UUID unlimitedId =
                createMealType(centreId, "Unlimited Rice", new BigDecimal("50.00"), null);

        // act / assert
        placeOrder(centreId, unlimitedId, 25, todayIst).andExpect(status().isCreated());
        placeOrder(centreId, unlimitedId, 25, todayIst).andExpect(status().isCreated());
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
        String limitField = dailyLimit == null ? "null" : dailyLimit.toString();
        String body =
                """
                { "name": "%s", "price": %s, "active": true, "dailyLimit": %s }
                """
                        .formatted(name, price.toPlainString(), limitField);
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

    private org.springframework.test.web.servlet.ResultActions placeOrder(
            UUID cId, UUID mealTypeId, int qty, LocalDate mealDate) throws Exception {
        return mockMvc.perform(
                post("/api/v1/orders")
                        .header("Idempotency-Key", "p3-" + UUID.randomUUID())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(orderBody(cId, mealTypeId, qty, mealDate, 0)));
    }

    private String orderBody(
            UUID cId, UUID mealTypeId, int qty, LocalDate mealDate, int phoneSuffix) {
        String phone = String.format("987654%04d", phoneSuffix);
        return """
                {
                  "centreId": "%s",
                  "pilgrimName": "Pilgrim",
                  "pilgrimPhone": "%s",
                  "diningHall": "Main Hall",
                  "mealDate": "%s",
                  "items": [
                    { "mealTypeId": "%s", "quantity": %d }
                  ]
                }
                """
                .formatted(cId, phone, mealDate, mealTypeId, qty);
    }
}

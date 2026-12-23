package in.tdb.meals.order;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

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
                "spring.datasource.url=jdbc:h2:mem:p1-orders-api-test;DB_CLOSE_DELAY=-1;LOCK_TIMEOUT=5000")
class MealsAndOrdersApiTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private ObjectMapper objectMapper;
    @Autowired private Clock appClock;

    private UUID centreId;
    private UUID lunchId;
    private UUID breakfastId;
    private UUID inactiveDinnerId;
    private LocalDate todayIst;

    @BeforeEach
    void setUp() throws Exception {
        todayIst = LocalDate.now(appClock);
        String uniqueCode = "CTR-" + UUID.randomUUID().toString().substring(0, 8);
        centreId = createCentre(uniqueCode, "Sannidhanam Pilgrim Centre");
        lunchId = createMealType(centreId, "Veg Lunch Thali", new BigDecimal("60.00"), true);
        breakfastId = createMealType(centreId, "Breakfast", new BigDecimal("40.00"), true);
        inactiveDinnerId = createMealType(centreId, "Dinner", new BigDecimal("80.00"), false);
    }

    @Test
    void createOrder_twoLunchAndOneBreakfast_returnsTotal160() throws Exception {
        // arrange
        String key = "order-" + UUID.randomUUID();
        String body =
                """
                {
                  "centreId": "%s",
                  "pilgrimName": "Meera Krishnan",
                  "pilgrimPhone": "9876543210",
                  "diningHall": "Annadanam Hall A",
                  "mealDate": "%s",
                  "items": [
                    { "mealTypeId": "%s", "quantity": 2 },
                    { "mealTypeId": "%s", "quantity": 1 }
                  ]
                }
                """
                        .formatted(centreId, todayIst, lunchId, breakfastId);

        // act / assert
        MvcResult createResult =
                mockMvc.perform(
                                post("/api/v1/orders")
                                        .header("Idempotency-Key", key)
                                        .contentType(MediaType.APPLICATION_JSON)
                                        .content(body))
                        .andExpect(status().isCreated())
                        .andExpect(jsonPath("$.payload.totalAmount").value(160.00))
                        .andExpect(jsonPath("$.payload.status").value("CONFIRMED"))
                        .andExpect(jsonPath("$.payload.pilgrimPhone").value("+919876543210"))
                        .andExpect(jsonPath("$.payload.items.length()").value(2))
                        .andReturn();

        String orderId =
                objectMapper
                        .readTree(createResult.getResponse().getContentAsString())
                        .at("/payload/id")
                        .asText();

        // Update meal price afterwards and ensure stored order total is unaffected
        mockMvc.perform(
                        patch(
                                        "/api/v1/centres/{centreId}/meal-types/{mealTypeId}",
                                        centreId,
                                        lunchId)
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("{\"price\": 75.00}"))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/v1/orders/{orderId}", orderId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.payload.id").value(orderId))
                .andExpect(jsonPath("$.payload.totalAmount").value(160.00));
    }

    @Test
    void createOrder_inactiveMealType_returnsUnprocessableEntity() throws Exception {
        // arrange
        String body =
                """
                {
                  "centreId": "%s",
                  "pilgrimName": "Ravi Menon",
                  "pilgrimPhone": "9876543211",
                  "diningHall": "Annadanam Hall B",
                  "mealDate": "%s",
                  "items": [
                    { "mealTypeId": "%s", "quantity": 1 }
                  ]
                }
                """
                        .formatted(centreId, todayIst, inactiveDinnerId);

        // act / assert
        mockMvc.perform(
                        post("/api/v1/orders")
                                .header("Idempotency-Key", "inactive-" + UUID.randomUUID())
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(body))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.status").value(422))
                .andExpect(jsonPath("$.code").value("MEAL_TYPE_INACTIVE"))
                .andExpect(jsonPath("$.requestId").isNotEmpty());
    }

    @Test
    void createOrder_invalidInput_returnsConsistentBadRequestError() throws Exception {
        // missing Idempotency-Key
        String validBody =
                """
                {
                  "centreId": "%s",
                  "pilgrimName": "Ravi Menon",
                  "pilgrimPhone": "9876543211",
                  "diningHall": "Main Hall",
                  "mealDate": "%s",
                  "items": [
                    { "mealTypeId": "%s", "quantity": 1 }
                  ]
                }
                """
                        .formatted(centreId, todayIst, lunchId);

        mockMvc.perform(
                        post("/api/v1/orders")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(validBody))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.code").value("BAD_REQUEST"))
                .andExpect(jsonPath("$.requestId").isNotEmpty());

        // invalid quantity & blank name
        String invalidBody =
                """
                {
                  "centreId": "%s",
                  "pilgrimName": "",
                  "pilgrimPhone": "9876543211",
                  "diningHall": "Main Hall",
                  "mealDate": "%s",
                  "items": [
                    { "mealTypeId": "%s", "quantity": 0 }
                  ]
                }
                """
                        .formatted(centreId, todayIst, lunchId);

        mockMvc.perform(
                        post("/api/v1/orders")
                                .header("Idempotency-Key", "invalid-" + UUID.randomUUID())
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(invalidBody))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.code").value("VALIDATION_FAILED"))
                .andExpect(jsonPath("$.details.pilgrimName").exists())
                .andExpect(jsonPath("$.requestId").isNotEmpty());
    }

    @Test
    void createOrder_duplicateMealTypeLines_returnsBadRequest() throws Exception {
        // arrange
        String body =
                """
                {
                  "centreId": "%s",
                  "pilgrimName": "Sita Devi",
                  "pilgrimPhone": "9876543212",
                  "diningHall": "Main Hall",
                  "mealDate": "%s",
                  "items": [
                    { "mealTypeId": "%s", "quantity": 1 },
                    { "mealTypeId": "%s", "quantity": 2 }
                  ]
                }
                """
                        .formatted(centreId, todayIst, lunchId, lunchId);

        // act / assert
        mockMvc.perform(
                        post("/api/v1/orders")
                                .header("Idempotency-Key", "dup-line-" + UUID.randomUUID())
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(body))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("BAD_REQUEST"));
    }

    @Test
    void createOrder_pastDate_returnsUnprocessableEntity() throws Exception {
        // arrange
        String body =
                """
                {
                  "centreId": "%s",
                  "pilgrimName": "Sita Devi",
                  "pilgrimPhone": "9876543212",
                  "diningHall": "Main Hall",
                  "mealDate": "%s",
                  "items": [
                    { "mealTypeId": "%s", "quantity": 1 }
                  ]
                }
                """
                        .formatted(centreId, todayIst.minusDays(1), lunchId);

        // act / assert
        mockMvc.perform(
                        post("/api/v1/orders")
                                .header("Idempotency-Key", "past-" + UUID.randomUUID())
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(body))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.code").value("MEAL_DATE_OUT_OF_RANGE"));
    }

    @Test
    void createOrder_sameIdempotencyKey_replaysSameOrderOrRejectsDifferentPayload()
            throws Exception {
        // arrange
        String key = "idem-" + UUID.randomUUID();
        String body =
                """
                {
                  "centreId": "%s",
                  "pilgrimName": "Anand Kumar",
                  "pilgrimPhone": "9876543213",
                  "diningHall": "North Hall",
                  "mealDate": "%s",
                  "items": [
                    { "mealTypeId": "%s", "quantity": 1 }
                  ]
                }
                """
                        .formatted(centreId, todayIst, breakfastId);

        String differentBody = body.replace("\"quantity\": 1", "\"quantity\": 3");

        // act
        MvcResult first =
                mockMvc.perform(
                                post("/api/v1/orders")
                                        .header("Idempotency-Key", key)
                                        .contentType(MediaType.APPLICATION_JSON)
                                        .content(body))
                        .andExpect(status().isCreated())
                        .andReturn();
        String firstId =
                objectMapper
                        .readTree(first.getResponse().getContentAsString())
                        .at("/payload/id")
                        .asText();

        // assert replay
        mockMvc.perform(
                        post("/api/v1/orders")
                                .header("Idempotency-Key", key)
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(body))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.payload.id").value(firstId));

        // assert mismatch
        mockMvc.perform(
                        post("/api/v1/orders")
                                .header("Idempotency-Key", key)
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(differentBody))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.code").value("IDEMPOTENCY_KEY_REUSED"));
    }

    @Test
    void createOrder_concurrentDuplicateIdempotencyKey_returnsSameOrder() throws Exception {
        // arrange
        String key = "conc-idem-" + UUID.randomUUID();
        String body =
                """
                {
                  "centreId": "%s",
                  "pilgrimName": "Vikram Rao",
                  "pilgrimPhone": "9876543214",
                  "diningHall": "South Hall",
                  "mealDate": "%s",
                  "items": [
                    { "mealTypeId": "%s", "quantity": 1 }
                  ]
                }
                """
                        .formatted(centreId, todayIst, lunchId);

        CountDownLatch ready = new CountDownLatch(2);
        CountDownLatch go = new CountDownLatch(1);
        ExecutorService executor = Executors.newFixedThreadPool(2);
        try {
            Callable<MvcResult> task =
                    () -> {
                        ready.countDown();
                        go.await();
                        return mockMvc.perform(
                                        post("/api/v1/orders")
                                                .header("Idempotency-Key", key)
                                                .contentType(MediaType.APPLICATION_JSON)
                                                .content(body))
                                .andReturn();
                    };
            List<Future<MvcResult>> futures = List.of(executor.submit(task), executor.submit(task));
            ready.await();
            go.countDown();

            MvcResult r1 = futures.get(0).get();
            MvcResult r2 = futures.get(1).get();

            // assert
            assertThat(r1.getResponse().getStatus()).isIn(200, 201);
            assertThat(r2.getResponse().getStatus()).isIn(200, 201);
            JsonNode j1 = objectMapper.readTree(r1.getResponse().getContentAsString());
            JsonNode j2 = objectMapper.readTree(r2.getResponse().getContentAsString());
            assertThat(j1.at("/payload/id").asText()).isEqualTo(j2.at("/payload/id").asText());
        } finally {
            executor.shutdownNow();
        }
    }

    @Test
    void getOrderById_missingOrder_returnsNotFound() throws Exception {
        mockMvc.perform(get("/api/v1/orders/{orderId}", UUID.randomUUID()))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.code").value("RESOURCE_NOT_FOUND"));
    }

    private UUID createCentre(String code, String name) throws Exception {
        String body =
                """
                { "code": "%s", "name": "%s" }
                """
                        .formatted(code, name);
        MvcResult result =
                mockMvc.perform(
                                post("/api/v1/centres")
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

    private UUID createMealType(UUID centreId, String name, BigDecimal price, boolean active)
            throws Exception {
        String body =
                """
                { "name": "%s", "price": %s, "active": %s }
                """
                        .formatted(name, price.toPlainString(), active);
        MvcResult result =
                mockMvc.perform(
                                post("/api/v1/centres/{centreId}/meal-types", centreId)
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
}

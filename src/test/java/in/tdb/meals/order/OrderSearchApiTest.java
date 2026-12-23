package in.tdb.meals.order;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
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
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.stream.StreamSupport;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@TestPropertySource(
        properties =
                "spring.datasource.url=jdbc:h2:mem:p2-order-search-test;DB_CLOSE_DELAY=-1;LOCK_TIMEOUT=5000")
class OrderSearchApiTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private ObjectMapper objectMapper;
    @Autowired private Clock appClock;

    private UUID centreId;
    private UUID otherCentreId;
    private UUID lunchId;
    private UUID otherLunchId;
    private LocalDate todayIst;

    @BeforeEach
    void setUp() throws Exception {
        todayIst = LocalDate.now(appClock);
        centreId = createCentre("P2C-" + shortId(), "Main Pilgrim Centre");
        otherCentreId = createCentre("P2O-" + shortId(), "Other Pilgrim Centre");
        lunchId = createMealType(centreId, "Veg Lunch Thali", new BigDecimal("60.00"));
        otherLunchId = createMealType(otherCentreId, "Veg Lunch Thali", new BigDecimal("60.00"));
    }

    @Test
    void searchOrders_byPhoneNumber_returnsOnlyMatchingPilgrimOrders() throws Exception {
        // arrange
        String targetPhone = "9876543210";
        UUID first = placeOrder(centreId, lunchId, "Lakshmi", targetPhone, todayIst);
        UUID second =
                placeOrder(centreId, lunchId, "Lakshmi", "+91 98765-43210", todayIst.plusDays(1));
        placeOrder(centreId, lunchId, "Other Pilgrim", "9876543299", todayIst);
        placeOrder(otherCentreId, otherLunchId, "Lakshmi", targetPhone, todayIst);

        // act
        MvcResult result =
                mockMvc.perform(
                                get("/api/v1/centres/{centreId}/orders", centreId)
                                        .param("phone", "98765 43210"))
                        .andExpect(status().isOk())
                        .andExpect(jsonPath("$.payload.totalElements").value(2))
                        .andReturn();

        // assert
        List<String> returnedIds = extractIds(result);
        assertThat(returnedIds).containsExactlyInAnyOrder(first.toString(), second.toString());
    }

    @Test
    void searchOrders_pageZeroAndPageOne_haveNoRepeatsOrGaps() throws Exception {
        // arrange
        Set<String> createdIds = new HashSet<>();
        for (int i = 0; i < 5; i++) {
            createdIds.add(
                    placeOrder(centreId, lunchId, "Pilgrim " + i, "987650000" + i, todayIst)
                            .toString());
        }

        // act
        MvcResult page0Result =
                mockMvc.perform(
                                get("/api/v1/centres/{centreId}/orders", centreId)
                                        .param("page", "0")
                                        .param("size", "2"))
                        .andExpect(status().isOk())
                        .andExpect(jsonPath("$.payload.page").value(0))
                        .andExpect(jsonPath("$.payload.size").value(2))
                        .andExpect(jsonPath("$.payload.totalElements").value(5))
                        .andExpect(jsonPath("$.payload.totalPages").value(3))
                        .andExpect(jsonPath("$.payload.hasNext").value(true))
                        .andExpect(jsonPath("$.payload.hasPrevious").value(false))
                        .andReturn();

        MvcResult page1Result =
                mockMvc.perform(
                                get("/api/v1/centres/{centreId}/orders", centreId)
                                        .param("page", "1")
                                        .param("size", "2"))
                        .andExpect(status().isOk())
                        .andExpect(jsonPath("$.payload.page").value(1))
                        .andExpect(jsonPath("$.payload.hasNext").value(true))
                        .andExpect(jsonPath("$.payload.hasPrevious").value(true))
                        .andReturn();

        MvcResult page2Result =
                mockMvc.perform(
                                get("/api/v1/centres/{centreId}/orders", centreId)
                                        .param("page", "2")
                                        .param("size", "2"))
                        .andExpect(status().isOk())
                        .andExpect(jsonPath("$.payload.page").value(2))
                        .andExpect(jsonPath("$.payload.hasNext").value(false))
                        .andExpect(jsonPath("$.payload.hasPrevious").value(true))
                        .andReturn();

        // assert
        List<String> ids0 = extractIds(page0Result);
        List<String> ids1 = extractIds(page1Result);
        List<String> ids2 = extractIds(page2Result);

        assertThat(ids0).hasSize(2);
        assertThat(ids1).hasSize(2);
        assertThat(ids2).hasSize(1);
        assertThat(ids0).doesNotContainAnyElementsOf(ids1);
        assertThat(ids0).doesNotContainAnyElementsOf(ids2);
        assertThat(ids1).doesNotContainAnyElementsOf(ids2);

        Set<String> union = new HashSet<>();
        union.addAll(ids0);
        union.addAll(ids1);
        union.addAll(ids2);
        assertThat(union).isEqualTo(createdIds);
    }

    @Test
    void searchOrders_byDateAndStatus_filtersAccurately() throws Exception {
        // arrange
        UUID todayOrder = placeOrder(centreId, lunchId, "Devika", "9876511111", todayIst);
        placeOrder(centreId, lunchId, "Devika", "9876511111", todayIst.plusDays(2));

        // act
        MvcResult result =
                mockMvc.perform(
                                get("/api/v1/centres/{centreId}/orders", centreId)
                                        .param("mealDate", todayIst.toString())
                                        .param("status", "CONFIRMED"))
                        .andExpect(status().isOk())
                        .andExpect(jsonPath("$.payload.totalElements").value(1))
                        .andExpect(jsonPath("$.payload.content[0].items.length()").value(1))
                        .andReturn();

        // assert
        assertThat(extractIds(result)).containsExactly(todayOrder.toString());
    }

    @Test
    void searchOrders_invalidPageSize_returnsBadRequest() throws Exception {
        mockMvc.perform(
                        get("/api/v1/centres/{centreId}/orders", centreId)
                                .param("page", "0")
                                .param("size", "500"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_FAILED"));
    }

    @Test
    void searchOrders_missingCentre_returnsNotFound() throws Exception {
        mockMvc.perform(get("/api/v1/centres/{centreId}/orders", UUID.randomUUID()))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("RESOURCE_NOT_FOUND"));
    }

    private List<String> extractIds(MvcResult result) throws Exception {
        JsonNode content =
                objectMapper
                        .readTree(result.getResponse().getContentAsString())
                        .at("/payload/content");
        return StreamSupport.stream(content.spliterator(), false)
                .map(node -> node.get("id").asText())
                .toList();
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

    private UUID createMealType(UUID cId, String name, BigDecimal price) throws Exception {
        MvcResult result =
                mockMvc.perform(
                                post("/api/v1/centres/{centreId}/meal-types", cId)
                                        .contentType(MediaType.APPLICATION_JSON)
                                        .content(
                                                "{\"name\":\"%s\",\"price\":%s,\"active\":true}"
                                                        .formatted(name, price.toPlainString())))
                        .andExpect(status().isCreated())
                        .andReturn();
        return UUID.fromString(
                objectMapper
                        .readTree(result.getResponse().getContentAsString())
                        .at("/payload/id")
                        .asText());
    }

    private UUID placeOrder(
            UUID cId, UUID mealTypeId, String pilgrimName, String phone, LocalDate mealDate)
            throws Exception {
        String body =
                """
                {
                  "centreId": "%s",
                  "pilgrimName": "%s",
                  "pilgrimPhone": "%s",
                  "diningHall": "Main Hall",
                  "mealDate": "%s",
                  "items": [
                    { "mealTypeId": "%s", "quantity": 1 }
                  ]
                }
                """
                        .formatted(cId, pilgrimName, phone, mealDate, mealTypeId);
        MvcResult result =
                mockMvc.perform(
                                post("/api/v1/orders")
                                        .header("Idempotency-Key", "p2-" + UUID.randomUUID())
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

    private String shortId() {
        return UUID.randomUUID().toString().substring(0, 6);
    }
}

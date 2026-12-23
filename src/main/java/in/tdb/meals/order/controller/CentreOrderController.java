package in.tdb.meals.order.controller;

import in.tdb.meals.common.PageResponse;
import in.tdb.meals.common.Response;
import in.tdb.meals.order.contract.OrderResponse;
import in.tdb.meals.order.model.OrderStatus;
import in.tdb.meals.order.service.OrderSearchService;

import lombok.RequiredArgsConstructor;

import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/centres/{centreId}/orders")
@RequiredArgsConstructor
public class CentreOrderController {

    private final OrderSearchService orderSearchService;

    @GetMapping
    public ResponseEntity<Response<PageResponse<OrderResponse>>> searchOrders(
            @PathVariable UUID centreId,
            @RequestParam(name = "mealDate", required = false)
                    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
                    LocalDate mealDate,
            @RequestParam(name = "status", required = false) OrderStatus status,
            @RequestParam(name = "phone", required = false) String phone,
            @RequestParam(name = "page", defaultValue = "0") int page,
            @RequestParam(name = "size", defaultValue = "20") int size) {
        PageResponse<OrderResponse> results =
                orderSearchService.searchOrders(centreId, mealDate, status, phone, page, size);
        return ResponseEntity.ok(Response.of(results, "Orders fetched"));
    }
}

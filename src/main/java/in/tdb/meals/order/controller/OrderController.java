package in.tdb.meals.order.controller;

import in.tdb.meals.common.Response;
import in.tdb.meals.order.contract.CreateOrderRequest;
import in.tdb.meals.order.contract.OrderResponse;
import in.tdb.meals.order.service.OrderCancellationService;
import in.tdb.meals.order.service.OrderService;
import in.tdb.meals.order.service.OrderTransactionExecutor.OrderCreationResult;

import jakarta.validation.Valid;

import lombok.RequiredArgsConstructor;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1/orders")
@RequiredArgsConstructor
public class OrderController {

    public static final String IDEMPOTENCY_KEY_HEADER = "Idempotency-Key";

    private final OrderService orderService;
    private final OrderCancellationService orderCancellationService;

    @PostMapping
    public ResponseEntity<Response<OrderResponse>> createOrder(
            @RequestHeader(name = IDEMPOTENCY_KEY_HEADER) String idempotencyKey,
            @Valid @RequestBody CreateOrderRequest request) {
        OrderCreationResult result = orderService.createOrder(request, idempotencyKey);
        if (result.created()) {
            return ResponseEntity.status(HttpStatus.CREATED)
                    .body(Response.of(result.order(), "Order placed"));
        }
        return ResponseEntity.ok(Response.of(result.order(), "Order retrieved by idempotency key"));
    }

    @GetMapping("/{orderId}")
    public ResponseEntity<Response<OrderResponse>> getOrderById(@PathVariable UUID orderId) {
        return ResponseEntity.ok(Response.of(orderService.getOrderById(orderId), "Order fetched"));
    }

    @PostMapping("/{orderId}/cancel")
    public ResponseEntity<Response<OrderResponse>> cancelOrder(@PathVariable UUID orderId) {
        return ResponseEntity.ok(
                Response.of(orderCancellationService.cancelOrder(orderId), "Order cancelled"));
    }
}

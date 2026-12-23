package in.tdb.meals.order.service;

import in.tdb.meals.order.contract.OrderItemResponse;
import in.tdb.meals.order.contract.OrderResponse;
import in.tdb.meals.order.model.Order;
import in.tdb.meals.order.model.OrderItem;

import java.util.List;

final class OrderMapper {

    private OrderMapper() {}

    static OrderResponse toResponse(Order order) {
        List<OrderItemResponse> itemResponses =
                order.getItems().stream().map(OrderMapper::toItemResponse).toList();
        return new OrderResponse(
                order.getId(),
                order.getCentreId(),
                order.getPilgrimName(),
                order.getPilgrimPhone(),
                order.getDiningHall(),
                order.getMealDate(),
                order.getStatus(),
                order.getTotalAmount(),
                order.getPlacedAt(),
                order.getPlacedDateIst(),
                order.getCancelledAt(),
                itemResponses);
    }

    private static OrderItemResponse toItemResponse(OrderItem item) {
        return new OrderItemResponse(
                item.getId(),
                item.getMealTypeId(),
                item.getMealTypeName(),
                item.getUnitPrice(),
                item.getQuantity(),
                item.getLineTotal());
    }
}

package in.tdb.meals.order.service;

import in.tdb.meals.centre.service.CentreService;
import in.tdb.meals.common.PageResponse;
import in.tdb.meals.common.PhoneNormalizer;
import in.tdb.meals.exception.ApiException;
import in.tdb.meals.exception.ErrorCode;
import in.tdb.meals.order.contract.OrderResponse;
import in.tdb.meals.order.model.Order;
import in.tdb.meals.order.model.OrderStatus;
import in.tdb.meals.order.repository.OrderRepository;

import lombok.RequiredArgsConstructor;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class OrderSearchService {

    private static final int MAX_PAGE_SIZE = 100;

    private final CentreService centreService;
    private final OrderRepository orderRepository;

    @Transactional(readOnly = true)
    public PageResponse<OrderResponse> searchOrders(
            UUID centreId,
            LocalDate mealDate,
            OrderStatus status,
            String rawPhone,
            int page,
            int size) {
        if (page < 0) {
            throw new ApiException(
                    ErrorCode.VALIDATION_FAILED,
                    "Page index must be 0 or greater",
                    Map.of("page", page));
        }
        if (size < 1 || size > MAX_PAGE_SIZE) {
            throw new ApiException(
                    ErrorCode.VALIDATION_FAILED,
                    "Page size must be between 1 and " + MAX_PAGE_SIZE,
                    Map.of("size", size));
        }

        centreService.getCentreEntity(centreId);

        String normalizedPhone =
                (rawPhone == null || rawPhone.isBlank())
                        ? null
                        : PhoneNormalizer.normalizeIndianMobile(rawPhone);

        Page<UUID> idPage =
                orderRepository.findIdsByFilters(
                        centreId, mealDate, status, normalizedPhone, PageRequest.of(page, size));

        List<UUID> ids = idPage.getContent();
        if (ids.isEmpty()) {
            return PageResponse.from(idPage, List.of());
        }

        Map<UUID, Order> ordersById =
                orderRepository.findWithItemsByIdIn(ids).stream()
                        .collect(Collectors.toMap(Order::getId, Function.identity()));

        List<OrderResponse> orderedResponses =
                ids.stream().map(ordersById::get).map(OrderMapper::toResponse).toList();

        return PageResponse.from(idPage, orderedResponses);
    }
}

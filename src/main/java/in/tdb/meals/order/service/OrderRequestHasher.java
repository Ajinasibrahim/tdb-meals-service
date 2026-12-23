package in.tdb.meals.order.service;

import in.tdb.meals.order.contract.CreateOrderRequest;
import in.tdb.meals.order.contract.OrderItemRequest;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.Comparator;
import java.util.HexFormat;
import java.util.stream.Collectors;

final class OrderRequestHasher {

    private OrderRequestHasher() {}

    static String sha256(CreateOrderRequest request, String normalizedPhone) {
        String sortedItems =
                request.items().stream()
                        .sorted(Comparator.comparing(item -> item.mealTypeId().toString()))
                        .map(OrderRequestHasher::formatItem)
                        .collect(Collectors.joining(","));
        String canonical =
                String.join(
                        "|",
                        request.centreId().toString(),
                        request.pilgrimName().trim(),
                        normalizedPhone,
                        request.diningHall().trim(),
                        request.mealDate().toString(),
                        sortedItems);
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hash = digest.digest(canonical.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(hash);
        } catch (NoSuchAlgorithmException ex) {
            throw new IllegalStateException("SHA-256 algorithm unavailable", ex);
        }
    }

    private static String formatItem(OrderItemRequest item) {
        return item.mealTypeId() + ":" + item.quantity();
    }
}

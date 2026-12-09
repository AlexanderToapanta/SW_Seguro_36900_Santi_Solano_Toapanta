package ec.secureshop.orders.dto;

import ec.secureshop.orders.domain.Order;
import ec.secureshop.orders.domain.OrderItem;
import ec.secureshop.orders.domain.OrderStatus;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

public record OrderResponse(UUID id, UUID userId, OrderStatus status, String observations,
    BigDecimal total, int version, LocalDateTime createdAt, LocalDateTime updatedAt,
    List<ItemResponse> items) {
  public record ItemResponse(UUID id, UUID productId, String productName, String productSku,
      BigDecimal unitPrice, int quantity, BigDecimal subtotal) {}
  public static OrderResponse from(Order order) {
    return new OrderResponse(order.getId(),order.getUserId(),order.getStatus(),order.getObservations(),
      order.getTotal(),order.getVersion(),order.getCreatedAt(),order.getUpdatedAt(),
      order.getItems().stream().map(OrderResponse::item).toList());
  }
  private static ItemResponse item(OrderItem i) {
    return new ItemResponse(i.getId(),i.getProductId(),i.getProductName(),i.getProductSku(),i.getUnitPrice(),i.getQuantity(),i.getSubtotal());
  }
}

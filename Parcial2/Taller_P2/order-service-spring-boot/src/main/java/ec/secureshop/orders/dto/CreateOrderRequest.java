package ec.secureshop.orders.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.util.List;
import java.util.UUID;

public record CreateOrderRequest(
    @NotNull UUID userId,
    @Size(max=500) String observations,
    @NotEmpty @Size(max=50) List<@Valid ItemRequest> items) {
  public record ItemRequest(@NotNull UUID productId, @NotNull @Positive Integer quantity) {}
}

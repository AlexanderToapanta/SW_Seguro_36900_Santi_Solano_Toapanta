package ec.secureshop.orders.repository;

import ec.secureshop.orders.domain.Order;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface OrderRepository extends JpaRepository<Order,UUID> {
  Optional<Order> findByIdAndDeletedAtIsNull(UUID id);
  List<Order> findAllByUserIdAndDeletedAtIsNullOrderByCreatedAtDesc(UUID userId);
  List<Order> findAllByDeletedAtIsNullOrderByCreatedAtDesc();
}

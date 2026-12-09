package ec.secureshop.orders.domain;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Entity @Table(name="orders")
public class Order {
  @Id @Column(columnDefinition="BINARY(16)") private UUID id;
  @Column(name="user_id", nullable=false, columnDefinition="BINARY(16)") private UUID userId;
  @Enumerated(EnumType.STRING) @Column(nullable=false, length=20) private OrderStatus status;
  @Column(length=500) private String observations;
  @Column(nullable=false, precision=12, scale=2) private BigDecimal total;
  @Version @Column(nullable=false) private int version;
  @Column(name="created_at", nullable=false) private LocalDateTime createdAt;
  @Column(name="updated_at", nullable=false) private LocalDateTime updatedAt;
  @Column(name="deleted_at") private LocalDateTime deletedAt;
  @OneToMany(mappedBy="order", cascade=CascadeType.ALL, orphanRemoval=true, fetch=FetchType.EAGER)
  private List<OrderItem> items = new ArrayList<>();
  protected Order() {}
  public Order(UUID userId, String observations) {
    this.id=UUID.randomUUID(); this.userId=userId; this.observations=observations;
    this.status=OrderStatus.PENDING; this.total=BigDecimal.ZERO;
    this.createdAt=LocalDateTime.now(); this.updatedAt=this.createdAt;
  }
  public void addItem(OrderItem item) { items.add(item); item.setOrder(this); }
  public void setTotal(BigDecimal total) { this.total=total; }
  public UUID getId(){return id;} public UUID getUserId(){return userId;} public OrderStatus getStatus(){return status;}
  public String getObservations(){return observations;} public BigDecimal getTotal(){return total;}
  public int getVersion(){return version;} public LocalDateTime getCreatedAt(){return createdAt;}
  public LocalDateTime getUpdatedAt(){return updatedAt;} public List<OrderItem> getItems(){return items;}
}

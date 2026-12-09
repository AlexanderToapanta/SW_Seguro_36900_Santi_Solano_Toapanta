package ec.secureshop.orders.domain;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.util.UUID;

@Entity @Table(name="order_items")
public class OrderItem {
  @Id @Column(columnDefinition="BINARY(16)") private UUID id;
  @ManyToOne(fetch=FetchType.LAZY, optional=false) @JoinColumn(name="order_id", nullable=false, columnDefinition="BINARY(16)") private Order order;
  @Column(name="product_id", nullable=false, columnDefinition="BINARY(16)") private UUID productId;
  @Column(name="product_name", nullable=false, length=150) private String productName;
  @Column(name="product_sku", nullable=false, length=50) private String productSku;
  @Column(name="unit_price", nullable=false, precision=12, scale=2) private BigDecimal unitPrice;
  @Column(nullable=false) private int quantity;
  @Column(nullable=false, precision=12, scale=2) private BigDecimal subtotal;
  protected OrderItem() {}
  public OrderItem(UUID productId,String name,String sku,BigDecimal price,int quantity){
    this.id=UUID.randomUUID();this.productId=productId;this.productName=name;this.productSku=sku;
    this.unitPrice=price;this.quantity=quantity;this.subtotal=price.multiply(BigDecimal.valueOf(quantity));
  }
  void setOrder(Order order){this.order=order;}
  public UUID getId(){return id;} public UUID getProductId(){return productId;} public String getProductName(){return productName;}
  public String getProductSku(){return productSku;} public BigDecimal getUnitPrice(){return unitPrice;}
  public int getQuantity(){return quantity;} public BigDecimal getSubtotal(){return subtotal;}
}

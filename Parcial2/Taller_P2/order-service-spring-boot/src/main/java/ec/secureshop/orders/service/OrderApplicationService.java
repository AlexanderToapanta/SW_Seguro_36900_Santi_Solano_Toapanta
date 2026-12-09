package ec.secureshop.orders.service;

import ec.secureshop.orders.api.ApiException;
import ec.secureshop.orders.client.RemoteServices;
import ec.secureshop.orders.client.RemoteServices.ProductSnapshot;
import ec.secureshop.orders.domain.*;
import ec.secureshop.orders.dto.CreateOrderRequest;
import ec.secureshop.orders.repository.OrderRepository;
import java.math.BigDecimal;
import java.util.*;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class OrderApplicationService {
  private final OrderRepository orders; private final RemoteServices remote;
  public OrderApplicationService(OrderRepository orders,RemoteServices remote){this.orders=orders;this.remote=remote;}

  @Transactional
  public Order create(CreateOrderRequest request,String token) {
    UUID caller=remote.authenticatedUser(token);
    if(!caller.equals(request.userId())) throw new ApiException(HttpStatus.FORBIDDEN,"Solo puede crear pedidos para su propio usuario");
    Order order=new Order(caller,request.observations());
    BigDecimal total=BigDecimal.ZERO;
    Set<UUID> seen=new HashSet<>();
    for(CreateOrderRequest.ItemRequest requested:request.items()) {
      if(!seen.add(requested.productId())) throw new ApiException(HttpStatus.BAD_REQUEST,"No repita productos; agrupe la cantidad en un solo detalle");
      ProductSnapshot product=remote.product(requested.productId(),token);
      if(!product.active()) throw new ApiException(HttpStatus.CONFLICT,"El producto "+product.name()+" está inactivo");
      if(product.stock()<requested.quantity()) throw new ApiException(HttpStatus.CONFLICT,"Stock insuficiente para "+product.name());
      OrderItem item=new OrderItem(product.id(),product.name(),product.sku(),product.price(),requested.quantity());
      order.addItem(item); total=total.add(item.getSubtotal());
    }
    order.setTotal(total); return orders.save(order);
  }
  @Transactional(readOnly=true)
  public List<Order> list(UUID userId,boolean staff){return staff?orders.findAllByDeletedAtIsNullOrderByCreatedAtDesc():orders.findAllByUserIdAndDeletedAtIsNullOrderByCreatedAtDesc(userId);}
  @Transactional(readOnly=true)
  public Order get(UUID id,UUID userId,boolean staff){
    Order order=orders.findByIdAndDeletedAtIsNull(id).orElseThrow(()->new ApiException(HttpStatus.NOT_FOUND,"Pedido no encontrado"));
    if(!staff&&!order.getUserId().equals(userId)) throw new ApiException(HttpStatus.FORBIDDEN,"No puede consultar pedidos de otro usuario");
    return order;
  }
}

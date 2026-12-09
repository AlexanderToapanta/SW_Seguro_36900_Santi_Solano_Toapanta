package ec.secureshop.orders.api;

import ec.secureshop.orders.client.RemoteServices;
import ec.secureshop.orders.domain.Order;
import ec.secureshop.orders.dto.*;
import ec.secureshop.orders.service.OrderApplicationService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import java.util.List;
import java.util.UUID;
import org.springframework.http.*;
import org.springframework.web.bind.annotation.*;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;


@SecurityRequirement(name = "BearerAuth")
@RestController @RequestMapping("/api/v1/orders")
public class OrderController {
  private final OrderApplicationService service; private final RemoteServices remote;
  public OrderController(OrderApplicationService service,RemoteServices remote){this.service=service;this.remote=remote;}
  @PostMapping public ResponseEntity<OrderResponse> create(@Valid @RequestBody CreateOrderRequest request,HttpServletRequest servlet) {
    Order saved=service.create(request,token(servlet)); return ResponseEntity.status(HttpStatus.CREATED).body(OrderResponse.from(saved));
  }
  @GetMapping public List<OrderResponse> list(HttpServletRequest servlet) {
    String token=token(servlet); UUID user=remote.authenticatedUser(token); boolean staff=isStaff(servlet);
    return service.list(user,staff).stream().map(OrderResponse::from).toList();
  }
  @GetMapping("/{id}") public OrderResponse get(@PathVariable UUID id,HttpServletRequest servlet) {
    String token=token(servlet); UUID user=remote.authenticatedUser(token);
    return OrderResponse.from(service.get(id,user,isStaff(servlet)));
  }
  private boolean isStaff(HttpServletRequest request) {
    Object roles=request.getAttribute("userRoles");
    return roles instanceof List<?> list && list.stream().map(Object::toString).map(String::toUpperCase).anyMatch(r->r.equals("ADMIN")||r.equals("OPERADOR"));
  }
  private String token(HttpServletRequest request) {
    String auth=request.getHeader("Authorization");
    if(auth==null||!auth.regionMatches(true,0,"Bearer ",0,7)) throw new ApiException(HttpStatus.UNAUTHORIZED,"Se requiere un token Bearer");
    return auth.substring(7).trim();
  }
}

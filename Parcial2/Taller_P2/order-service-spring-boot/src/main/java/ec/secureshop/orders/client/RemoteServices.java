package ec.secureshop.orders.client;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.*;
import org.springframework.stereotype.Component;
import org.springframework.web.client.*;
import ec.secureshop.orders.api.ApiException;

@Component
public class RemoteServices {
  private final RestTemplate http;
  @Value("${services.users.base-url}") private String usersUrl;
  @Value("${services.users.auth-me-path}") private String authMePath;
  @Value("${services.products.base-url}") private String productsUrl;
  @Value("${services.products.product-path}") private String productPath;
  public RemoteServices(RestTemplate http){this.http=http;}

  @SuppressWarnings("unchecked")
  public UUID authenticatedUser(String token) {
    try {
      Map<String,Object> data=http.exchange(usersUrl+authMePath,HttpMethod.GET,withBearer(token),Map.class).getBody();
      if(data==null || data.get("userId")==null) throw new ApiException(HttpStatus.BAD_GATEWAY,"Respuesta inválida de User Service");
      return UUID.fromString(data.get("userId").toString());
    } catch(HttpStatusCodeException e) { throw translate(e,"User Service"); }
      catch(ResourceAccessException e) { throw new ApiException(HttpStatus.SERVICE_UNAVAILABLE,"User Service no disponible"); }
      catch(IllegalArgumentException e) { throw new ApiException(HttpStatus.BAD_GATEWAY,"Respuesta inválida de User Service"); }
  }

  @SuppressWarnings("unchecked")
  public ProductSnapshot product(UUID id,String token) {
    try {
      String path=productPath.replace("{id}",id.toString());
      Map<String,Object> data=http.exchange(productsUrl+path,HttpMethod.GET,withBearer(token),Map.class).getBody();
      if(data==null) throw new ApiException(HttpStatus.BAD_GATEWAY,"Respuesta inválida de Product Service");
      boolean active=Boolean.TRUE.equals(data.get("estado"));
      int stock=((Number)data.get("stock")).intValue();
      return new ProductSnapshot(UUID.fromString(data.get("id").toString()),data.get("nombre").toString(),
        data.get("sku").toString(),new BigDecimal(data.get("precio_venta").toString()),stock,active);
    } catch(HttpStatusCodeException e) { throw translate(e,"Product Service"); }
      catch(ResourceAccessException e) { throw new ApiException(HttpStatus.SERVICE_UNAVAILABLE,"Product Service no disponible"); }
      catch(RuntimeException e) { if(e instanceof ApiException a) throw a; throw new ApiException(HttpStatus.BAD_GATEWAY,"Respuesta inválida de Product Service"); }
  }
  private HttpEntity<Void> withBearer(String token) {
    HttpHeaders headers=new HttpHeaders(); headers.setBearerAuth(token); return new HttpEntity<>(headers);
  }
  private ApiException translate(HttpStatusCodeException e,String service) {
    if(e.getStatusCode().value()==401) return new ApiException(HttpStatus.UNAUTHORIZED,"Token inválido o sesión expirada");
    if(e.getStatusCode().value()==403) return new ApiException(HttpStatus.FORBIDDEN,"Acceso denegado por "+service);
    if(e.getStatusCode().is5xxServerError() || e.getStatusCode().value()==429) return new ApiException(HttpStatus.SERVICE_UNAVAILABLE,service+" temporalmente no disponible");
    if(e.getStatusCode().value()==404) return new ApiException(HttpStatus.NOT_FOUND,"Referencia no encontrada en "+service);
    return new ApiException(HttpStatus.BAD_GATEWAY,"Respuesta inesperada de "+service);
  }
  public record ProductSnapshot(UUID id,String name,String sku,BigDecimal price,int stock,boolean active){}
}

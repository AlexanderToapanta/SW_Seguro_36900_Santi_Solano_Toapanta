package ec.secureshop.orders.api;

import java.time.Instant;
import java.util.Map;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestControllerAdvice
public class ApiExceptionHandler {
  @ExceptionHandler(ApiException.class)
  ResponseEntity<Map<String,Object>> api(ApiException ex){return ResponseEntity.status(ex.getStatus()).body(Map.of("statusCode",ex.getStatus().value(),"message",ex.getMessage(),"timestamp",Instant.now().toString()));}
  @ExceptionHandler(MethodArgumentNotValidException.class)
  ResponseEntity<Map<String,Object>> validation(MethodArgumentNotValidException ex){return ResponseEntity.badRequest().body(Map.of("statusCode",400,"message","Solicitud inválida: revise usuario, productos y cantidades","timestamp",Instant.now().toString()));}
}

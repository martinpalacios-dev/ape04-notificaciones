package ec.edu.uta.notificaciones.exception;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import ec.edu.uta.notificaciones.dto.NotificacionResponse;

@RestControllerAdvice
public class ApiExceptionHandler {

    // Validaciones del servicio: 400 en lugar de 500
    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<NotificacionResponse> invalida(IllegalArgumentException e) {
        return ResponseEntity.badRequest()
                .body(new NotificacionResponse(false, "RECHAZADA", e.getMessage()));
    }
}
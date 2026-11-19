package ec.edu.uta.notificaciones.controller;

import java.util.List;

import ec.edu.uta.notificaciones.dto.NotificacionDto;
import ec.edu.uta.notificaciones.dto.NotificacionRequest;
import ec.edu.uta.notificaciones.dto.NotificacionResponse;
import ec.edu.uta.notificaciones.service.NotificacionService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/notificaciones")
public class NotificacionController {

    private final NotificacionService notificacionService;

    public NotificacionController(NotificacionService notificacionService) {
        this.notificacionService = notificacionService;
    }

    @PostMapping
    public ResponseEntity<NotificacionResponse> crear(
            @RequestBody NotificacionRequest request) {

        NotificacionResponse response =
                notificacionService.procesar(request);

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(response);
    }

    // Sin parámetros: las últimas 50 (más nueva primero).
    // Con ?desdeId=N: solo las nuevas (id > N) en orden ascendente,
    // pensado para el sondeo de JavaFX cada 3-5 s.
    @GetMapping
    public List<NotificacionDto> listar(
            @RequestParam(defaultValue = "50") int limit,
            @RequestParam(required = false) Long desdeId) {

        return notificacionService.listar(limit, desdeId);
    }
}
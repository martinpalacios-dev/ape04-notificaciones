package ec.edu.uta.notificaciones.service;

import java.io.IOException;
import java.util.List;
import java.util.Set;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import ec.edu.uta.notificaciones.dto.NotificacionDto;
import ec.edu.uta.notificaciones.dto.NotificacionRequest;
import ec.edu.uta.notificaciones.dto.NotificacionResponse;
import ec.edu.uta.notificaciones.model.Notificacion;
import ec.edu.uta.notificaciones.repository.NotificacionRepository;

@Service
public class NotificacionService {

    private static final Logger log = LoggerFactory.getLogger(NotificacionService.class);

    private static final Set<String> TIPOS_PERMITIDOS =
            Set.of("REGISTRO", "ACTUALIZACION", "ELIMINACION", "VENTA");

    /** Mensaje malformado: no sirve reintentarlo. */
    public static class EventoInvalidoException extends RuntimeException {
        public EventoInvalidoException(String detalle) {
            super(detalle);
        }
    }

    private final NotificacionRepository repo;
    private final ObjectMapper mapper;

    public NotificacionService(NotificacionRepository repo, ObjectMapper mapper) {
        this.repo = repo;
        this.mapper = mapper;
    }

    // ---------- POST /api/notificaciones (desde Java vehículos) ----------
    @Transactional
    public NotificacionResponse procesar(NotificacionRequest request) {

        if (request.getVehiculoId() == null || request.getVehiculoId() <= 0) {
            throw new IllegalArgumentException("vehiculoId debe estar presente y ser válido");
        }

        if (request.getDestinatario() == null ||
                request.getDestinatario().trim().isEmpty()) {
            throw new IllegalArgumentException("El destinatario no puede estar vacío");
        }

        if (request.getMensaje() == null ||
                request.getMensaje().trim().isEmpty()) {
            throw new IllegalArgumentException("El mensaje no puede estar vacío");
        }

        if (request.getTipo() == null ||
                !TIPOS_PERMITIDOS.contains(request.getTipo().toUpperCase())) {
            throw new IllegalArgumentException("Tipo de notificación no válido");
        }

        Notificacion n = new Notificacion();
        n.vehiculoId = request.getVehiculoId();
        n.tipo = request.getTipo().toUpperCase();
        n.mensaje = request.getMensaje().trim();
        n.destinatario = request.getDestinatario().trim();
        n.origen = "HTTP";
        repo.save(n);

        log.info("Notificación HTTP registrada id={} vehiculo={} tipo={}",
                n.id, n.vehiculoId, n.tipo);

        return new NotificacionResponse(
                true,
                "REGISTRADA",
                "Notificación registrada correctamente");
    }

    // ---------- Evento de RabbitMQ ----------
    @Transactional
    public void registrarEventoVenta(byte[] cuerpo) {

        JsonNode n;

        try {
            n = mapper.readTree(cuerpo);
        } catch (IOException e) {
            throw new EventoInvalidoException("JSON ilegible");
        }

        String eventoId = n.path("eventoId").asText("");
        long ventaId = n.path("ventaId").asLong(0);
        int vehiculoId = n.path("vehiculoId").asInt(0);

        if (eventoId.isBlank() || ventaId <= 0 || vehiculoId <= 0
                || !"VENTA_COMPLETADA".equals(n.path("tipo").asText())) {
            throw new EventoInvalidoException("Evento de venta incompleto");
        }

        if (repo.existsByEventoId(eventoId)) {
            log.info("Evento duplicado ignorado eventoId={}", eventoId);
            return;
        }

        Notificacion x = new Notificacion();
        x.eventoId = eventoId;
        x.ventaId = ventaId;
        x.vehiculoId = vehiculoId;
        x.tipo = "VENTA";
        x.mensaje = "Venta " + ventaId + " completada (vehículo " + vehiculoId + ")";
        x.origen = "RABBITMQ";
        repo.save(x);

        log.info("Evento procesado eventoId={} ventaId={} vehiculoId={}",
                eventoId, ventaId, vehiculoId);
    }

    // ---------- GET /api/notificaciones (para JavaFX) ----------
    @Transactional(readOnly = true)
    public List<NotificacionDto> listar(int limit, Long desdeId) {

        var pagina = PageRequest.of(0, Math.min(Math.max(limit, 1), 200));

        List<Notificacion> filas = desdeId == null
                ? repo.findAllByOrderByIdDesc(pagina)
                : repo.findByIdGreaterThanOrderByIdAsc(desdeId, pagina);

        return filas.stream().map(NotificacionDto::de).toList();
    }
}
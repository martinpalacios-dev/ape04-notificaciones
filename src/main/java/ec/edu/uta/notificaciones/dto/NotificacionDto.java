package ec.edu.uta.notificaciones.dto;

import java.time.LocalDateTime;

import ec.edu.uta.notificaciones.model.Notificacion;

public record NotificacionDto(
        Long id,
        String eventoId,
        Long ventaId,
        Integer vehiculoId,
        String tipo,
        String mensaje,
        LocalDateTime fechaUtc) {

    public static NotificacionDto de(Notificacion n) {
        return new NotificacionDto(n.id, n.eventoId, n.ventaId,
                n.vehiculoId, n.tipo, n.mensaje, n.fechaUtc);
    }
}
package ec.edu.uta.notificaciones.model;

import java.time.LocalDateTime;
import java.time.ZoneOffset;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

@Entity
@Table(name = "notificaciones",
       uniqueConstraints = @UniqueConstraint(
               name = "uq_notificacion_evento", columnNames = "evento_id"))
public class Notificacion {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    public Long id;

    // Solo viene en eventos de RabbitMQ; el índice único evita duplicados
    @Column(name = "evento_id", length = 36)
    public String eventoId;

    @Column(name = "venta_id")
    public Long ventaId;

    @Column(name = "vehiculo_id", nullable = false)
    public Integer vehiculoId;

    @Column(nullable = false, length = 20)
    public String tipo;

    @Column(nullable = false, length = 250)
    public String mensaje;

    @Column(length = 200)
    public String destinatario;

    // HTTP (desde Java vehículos) o RABBITMQ (desde ventas)
    @Column(nullable = false, length = 10)
    public String origen;

    @Column(name = "fecha_utc", nullable = false)
    public LocalDateTime fechaUtc = LocalDateTime.now(ZoneOffset.UTC);

    public Notificacion() {}
}
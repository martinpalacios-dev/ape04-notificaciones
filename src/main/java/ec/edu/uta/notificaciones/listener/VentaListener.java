package ec.edu.uta.notificaciones.listener;

import java.io.IOException;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

import com.rabbitmq.client.Channel;

import ec.edu.uta.notificaciones.service.NotificacionService;

@Component
public class VentaListener {

    private static final Logger log = LoggerFactory.getLogger(VentaListener.class);

    private final NotificacionService service;

    public VentaListener(NotificacionService service) {
        this.service = service;
    }

    @RabbitListener(queues = "${app.rabbit.queue}")
    public void consumir(Message mensaje, Channel canal) throws IOException {

        long tag = mensaje.getMessageProperties().getDeliveryTag();

        try {

            service.registrarEventoVenta(mensaje.getBody());

            // Ack solo después de guardar en la base
            canal.basicAck(tag, false);

        } catch (NotificacionService.EventoInvalidoException e) {

            log.warn("Evento descartado: {}", e.getMessage());
            canal.basicReject(tag, false);          // malformado: no se reencola

        } catch (Exception e) {

            log.error("Fallo temporal, se reencola: {}", e.getMessage());
            pausa();
            canal.basicNack(tag, false, true);      // se vuelve a intentar
        }
    }

    private void pausa() {
        try {
            Thread.sleep(2000);
        } catch (InterruptedException i) {
            Thread.currentThread().interrupt();
        }
    }
}
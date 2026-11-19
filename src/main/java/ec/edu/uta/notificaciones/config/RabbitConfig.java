package ec.edu.uta.notificaciones.config;

import org.springframework.amqp.core.Queue;
import org.springframework.amqp.core.QueueBuilder;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class RabbitConfig {

    // Misma cola durable que declara el publicador de Python
    @Bean
    public Queue colaVentas(@Value("${app.rabbit.queue}") String nombre) {
        return QueueBuilder.durable(nombre).build();
    }
}
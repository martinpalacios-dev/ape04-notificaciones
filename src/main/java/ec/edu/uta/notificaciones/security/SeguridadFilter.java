package ec.edu.uta.notificaciones.security;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.filter.OncePerRequestFilter;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

/**
 * POST /api/notificaciones  -> solo servicios (X-Notificacion-Key).
 * GET  /api/notificaciones  -> usuario con JWT válido; la identidad se
 *                              valida contra Java vehículos (/api/identidad).
 */
@Component
public class SeguridadFilter extends OncePerRequestFilter {

    private final String key;
    private final RestClient java;

    public SeguridadFilter(
            @Value("${app.notificacion-key}") String key,
            @Value("${servicios.vehiculos.url}") String javaUrl) {

        if (key.length() < 32) {
            throw new IllegalStateException("Clave de servicio corta");
        }

        this.key = key;

        SimpleClientHttpRequestFactory fabrica = new SimpleClientHttpRequestFactory();
        fabrica.setConnectTimeout(2000);
        fabrica.setReadTimeout(3000);

        this.java = RestClient.builder()
                .baseUrl(javaUrl)
                .requestFactory(fabrica)
                .build();
    }

    @Override
    protected void doFilterInternal(HttpServletRequest req,
                                    HttpServletResponse res,
                                    FilterChain chain)
            throws ServletException, IOException {

        if (!req.getRequestURI().startsWith("/api/notificaciones")) {
            chain.doFilter(req, res);
            return;
        }

        String metodo = req.getMethod();

        if ("POST".equals(metodo)) {

            String enviado = req.getHeader("X-Notificacion-Key");

            if (enviado == null || !MessageDigest.isEqual(
                    key.getBytes(StandardCharsets.UTF_8),
                    enviado.getBytes(StandardCharsets.UTF_8))) {
                error(res, 401, "Servicio no autorizado");
                return;
            }

        } else if ("GET".equals(metodo)) {

            String auth = req.getHeader(HttpHeaders.AUTHORIZATION);

            if (auth == null || !auth.startsWith("Bearer ")) {
                error(res, 401, "No autenticado");
                return;
            }

            int estado = validarIdentidad(auth);

            if (estado == 401 || estado == 403) {
                error(res, estado, estado == 401 ? "No autenticado" : "Sin permiso");
                return;
            }

            if (estado != 200) {
                error(res, 503, "Identidad no disponible");
                return;
            }

        } else {
            error(res, 405, "Método no permitido");
            return;
        }

        chain.doFilter(req, res);
    }

    private int validarIdentidad(String authorization) {
        try {
            return java.get()
                    .uri("/api/identidad")
                    .header(HttpHeaders.AUTHORIZATION, authorization)
                    .exchange((rq, rs) -> rs.getStatusCode().value());
        } catch (RestClientException e) {
            return 503;
        }
    }

    private void error(HttpServletResponse res, int status, String titulo)
            throws IOException {
        res.setStatus(status);
        res.setContentType("application/problem+json");
        res.getWriter().write(
                "{\"title\":\"" + titulo + "\",\"status\":" + status + "}");
    }
}
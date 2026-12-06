package cl.induztek.gateway_service;

import org.springframework.cloud.gateway.route.RouteLocator;
import org.springframework.cloud.gateway.route.builder.RouteLocatorBuilder;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class GatewayConfig {

    @Bean
    RouteLocator rutasInduztek(RouteLocatorBuilder builder) {
        return builder.routes()
                .route("equipos-tipos", ruta -> ruta
                        .path("/api/tipos-equipo")
                        .uri("lb://equipos-service"))
                .route("equipos", ruta -> ruta
                        .path("/api/equipos/**", "/api/instalaciones/**", "/api/instrumentos/**")
                        .uri("lb://equipos-service"))
                .route("protocolos", ruta -> ruta
                        .path("/api/protocolos/**", "/api/tipos-prueba/**", "/api/tipos-equipo/**")
                        .uri("lb://protocolos-service"))
                .route("roles", ruta -> ruta
                        .path("/api/roles/**")
                        .uri("lb://roles-service"))
                .route("usuarios", ruta -> ruta
                        .path("/api/usuarios/**")
                        .uri("lb://usuarios-service"))
                .route("solicitudes", ruta -> ruta
                        .path("/api/solicitudes/**")
                        .uri("lb://solicitudes-service"))
                .route("visitas", ruta -> ruta
                        .path("/api/visitas/**")
                        .uri("lb://tareas-service"))
                .build();
    }
}

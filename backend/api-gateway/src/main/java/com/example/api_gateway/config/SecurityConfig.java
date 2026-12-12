package com.example.api_gateway.config;

import java.nio.charset.StandardCharsets;

import javax.crypto.spec.SecretKeySpec;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.reactive.EnableWebFluxSecurity;
import org.springframework.security.config.web.server.ServerHttpSecurity;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.NimbusReactiveJwtDecoder;
import org.springframework.security.oauth2.jwt.ReactiveJwtDecoder;
import org.springframework.security.oauth2.server.resource.authentication.ReactiveJwtAuthenticationConverter;
import org.springframework.security.web.server.SecurityWebFilterChain;

import reactor.core.publisher.Flux;

@Configuration
@EnableWebFluxSecurity
public class SecurityConfig {

    @Value("${spring.security.oauth2.resourceserver.jwt.secret-key}")
    private String secret;

    // Rutas del microservicio de contenidos
    private static final String[] RUTAS_CONTENIDOS = {
            "/asignaturas/**", "/unidades/**", "/objetivos/**", "/contenidos/**"
    };

    // Rutas del microservicio de actividades
    private static final String[] RUTAS_ACTIVIDADES = {
            "/desafios/**", "/pruebas/**", "/preguntas/**"
    };

    // Rutas del microservicio de progreso
    private static final String[] RUTAS_PROGRESO = {
            "/asignaciones/**", "/progreso/**", "/informes/**", "/observaciones/**", "/intentos/**"
    };

    @Bean
    public SecurityWebFilterChain securityWebFilterChain(ServerHttpSecurity http) {
        return http
                .csrf(csrf -> csrf.disable())
                .authorizeExchange(exchanges -> exchanges
                        .pathMatchers("/auth/**").permitAll()
                        .pathMatchers("/admin/**").hasRole("UTP")
                        // Consultar contenidos: cualquier perfil
                        .pathMatchers("/admin/**").hasRole("UTP")
                        // Los cambios de estado solo entran por admin-service
                        // (POST /admin/aprobaciones), que los deja en el historial.
                        // Llamar el PATCH directo se saltaría ese registro.
                        // admin-service habla con contenidos por la red interna,
                        // sin pasar por aquí, así que esto no lo bloquea.
                        .pathMatchers(HttpMethod.PATCH, "/unidades/*/estado", "/objetivos/*/estado")
                        .denyAll()
                        .pathMatchers(HttpMethod.GET, RUTAS_CONTENIDOS)
                        .hasAnyRole("UTP", "DOCENTE", "ESTUDIANTE")
                        // Crear, editar o borrar contenidos: solo UTP
                        .pathMatchers(RUTAS_CONTENIDOS).hasRole("UTP")
                        // Consultar actividades: cualquier perfil
                        .pathMatchers(HttpMethod.GET, RUTAS_ACTIVIDADES)
                        .hasAnyRole("UTP", "DOCENTE", "ESTUDIANTE")
                        // Crear, editar o borrar actividades: solo UTP
                        .pathMatchers(RUTAS_ACTIVIDADES).hasRole("UTP")

                        // ---- Progreso ----
                        // IMPORTANTE: Spring revisa las reglas en orden y usa la PRIMERA
                        // que calza. Por eso las reglas específicas (observaciones,
                        // intentos, informes) van ANTES de la regla general de GET.
                        // Observaciones (ver y crear): solo docente
                        .pathMatchers("/observaciones/**").hasRole("DOCENTE")
                        // Revisión de respuestas de un intento: solo estudiante
                        .pathMatchers(HttpMethod.GET, "/intentos/**").hasRole("ESTUDIANTE")
                        // Informes: solo docente
                        .pathMatchers(HttpMethod.GET, "/informes/**").hasRole("DOCENTE")
                        // Rendir un intento: solo estudiante
                        .pathMatchers(HttpMethod.POST, "/asignaciones/*/intentos").hasRole("ESTUDIANTE")
                        // Consultar asignaciones y avance: cualquier perfil
                        .pathMatchers(HttpMethod.GET, RUTAS_PROGRESO)
                        .hasAnyRole("UTP", "DOCENTE", "ESTUDIANTE")
                        // Crear, editar o borrar asignaciones: solo docente
                        .pathMatchers(RUTAS_PROGRESO).hasRole("DOCENTE")
                        .anyExchange().authenticated()
                )
                .oauth2ResourceServer(oauth2 -> oauth2
                        .jwt(jwt -> jwt.jwtAuthenticationConverter(convertidorDeRoles()))
                )
                .build();
    }

    // Lee el claim "role" del token y lo convierte en ROLE_UTP, ROLE_DOCENTE, etc.
    private ReactiveJwtAuthenticationConverter convertidorDeRoles() {
        ReactiveJwtAuthenticationConverter convertidor = new ReactiveJwtAuthenticationConverter();
        convertidor.setJwtGrantedAuthoritiesConverter(jwt -> {
            String rol = jwt.getClaimAsString("role");
            if (rol == null || rol.isBlank()) {
                return Flux.<GrantedAuthority>empty();
            }
            return Flux.<GrantedAuthority>just(new SimpleGrantedAuthority("ROLE_" + rol));
        });
        return convertidor;
    }

    @Bean
    public ReactiveJwtDecoder jwtDecoder() {
        SecretKeySpec key = new SecretKeySpec(
                secret.getBytes(StandardCharsets.UTF_8),
                "HmacSHA256"
        );
        return NimbusReactiveJwtDecoder.withSecretKey(key).build();
    }
}
package com.megagym.security;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;

/**
 * Configuración de Spring Security.
 *
 * Spring Security funciona como una cadena de filtros (SecurityFilterChain) que se ejecuta ANTES de
 * llegar a cualquier controller, parecido a los middlewares/guards de NestJS. Cada request pasa por
 * los filtros en orden: CORS, CSRF, autenticación, autorización, etc. Este archivo define qué
 * filtros se activan y qué rutas requieren estar logueado.
 */
@Configuration
public class SecurityConfig {

    /**
     * TEMPORAL (paso 1 de la Etapa 4): deja pasar todas las requests, como hasta ahora.
     * En el paso 2 se cierra la API: todo requiere un JWT válido salvo el login, el health y Swagger.
     */
    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        http
                // CSRF protege a las apps que usan cookies de sesión. Esta API va a usar un token en el
                // header Authorization (que el navegador no manda solo), así que no aplica.
                .csrf(AbstractHttpConfigurer::disable)
                .authorizeHttpRequests(auth -> auth.anyRequest().permitAll());
        return http.build();
    }

    /**
     * Cómo se guardan las contraseñas: hash BCrypt.
     *
     * BCrypt es lento a propósito (2^10 rondas por defecto) y le agrega una "sal" aleatoria a cada
     * hash, así que dos contraseñas iguales dan hashes distintos. Es el mismo algoritmo del paquete
     * bcrypt de Node. passwordEncoder.encode("clave") calcula el hash y matches("clave", hash) lo verifica.
     */
    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }
}

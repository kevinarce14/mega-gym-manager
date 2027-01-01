package com.megagym.security;

import java.time.Duration;
import java.util.List;

import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtValidators;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;
import org.springframework.web.servlet.HandlerExceptionResolver;

import com.megagym.user.Role;

/**
 * Configuración de Spring Security.
 *
 * Spring Security funciona como una cadena de filtros (SecurityFilterChain) que se ejecuta ANTES de
 * llegar a cualquier controller, parecido a los middlewares/guards de NestJS. Cada request pasa por
 * los filtros en orden: CORS, CSRF, autenticación, autorización, etc. Este archivo define qué
 * filtros se activan y qué rutas requieren estar logueado.
 *
 * Esquema de la API:
 * 1. POST /api/auth/login con usuario y contraseña -> devuelve un JWT.
 * 2. El frontend manda ese JWT en cada request: header "Authorization: Bearer <token>".
 * 3. El filtro del Resource Server valida firma, emisor y vencimiento, y que el usuario siga activo (si no, 401).
 * 4. Según el rol del usuario se decide si puede usar ese endpoint (si no, 403).
 *
 * @EnableConfigurationProperties registra JwtProperties y CorsProperties junto con esta clase. Así, los tests que
 * importan solo SecurityConfig (los @WebMvcTest) también tienen la configuración del JWT.
 */
@Configuration
@EnableConfigurationProperties({ JwtProperties.class, CorsProperties.class })
public class SecurityConfig {

    /** Rutas que se usan sin iniciar sesión. Todo lo demás requiere un JWT válido. */
    private static final String[] PUBLIC_DOCS = { "/swagger-ui.html", "/swagger-ui/**", "/v3/api-docs/**" };

    private static final String[] ANY_ROLE = { Role.ADMIN.name(), Role.EMPLOYEE.name() };

    // Cada * vale por un solo tramo de la ruta: "/api/members/*" incluye /api/members/7, pero no
    // /api/members/7/reminders.
    private static final String[] EMPLOYEE_GET = {
            "/api/auth/me", "/api/dashboard",
            "/api/members", "/api/members/*", "/api/members/*/photo", "/api/members/*/photo-consents",
            "/api/photo-notice",
            "/api/members/*/fees", "/api/members/*/fees/preview",
            "/api/prices", "/api/day-passes/price", "/api/drinks" };

    private static final String[] EMPLOYEE_POST = {
            "/api/members", "/api/members/*/reactivate",
            "/api/members/*/photo-consents", "/api/members/*/consent-links",
            "/api/members/*/fees", "/api/fees/*/payments",
            "/api/day-passes", "/api/drink-sales" };

    private static final String[] EMPLOYEE_PUT = { "/api/members/*", "/api/members/*/photo" };

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http,
            UserDetailsService userDetailsService,
            @Qualifier("handlerExceptionResolver") HandlerExceptionResolver exceptionResolver) throws Exception {
        var errorHandler = new ProblemDetailSecurityHandler(exceptionResolver);

        http
                // Activa el filtro de CORS con el bean corsConfigurationSource() de más abajo.
                // Va primero: las "preflight" (OPTIONS) del navegador no traen token y no deben dar 401.
                .cors(Customizer.withDefaults())
                // CSRF protege a las apps que usan cookies de sesión. Esta API usa un token en el header
                // Authorization (que el navegador no manda solo), así que no aplica.
                .csrf(AbstractHttpConfigurer::disable)
                // STATELESS: el servidor no guarda sesiones (ni cookie JSESSIONID). Cada request se
                // autentica sola con su token. Ideal para Render, que reinicia la app seguido.
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                // Las reglas se evalúan en orden: gana la primera que coincide.
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers(HttpMethod.POST, "/api/auth/login", "/api/auth/google").permitAll()
                        .requestMatchers(HttpMethod.GET, "/api/health", "/api/health/live").permitAll()
                        // El socio acepta el uso de su foto desde su teléfono: lo protege el código del enlace.
                        .requestMatchers("/api/public/**").permitAll()
                        .requestMatchers(PUBLIC_DOCS).permitAll()
                        // /error: adonde Spring redirige internamente los errores; si no fuera público,
                        // un error cualquiera terminaría convertido en un 401.
                        .requestMatchers("/error").permitAll()
                        // Lo que también pueden hacer los empleados (sección 5.9 de CLAUDE.md).
                        .requestMatchers(HttpMethod.GET, EMPLOYEE_GET).hasAnyRole(ANY_ROLE)
                        .requestMatchers(HttpMethod.POST, EMPLOYEE_POST).hasAnyRole(ANY_ROLE)
                        .requestMatchers(HttpMethod.PUT, EMPLOYEE_PUT).hasAnyRole(ANY_ROLE)
                        .requestMatchers(HttpMethod.DELETE, "/api/members/*/photo").hasAnyRole(ANY_ROLE)
                        // Todo lo demás es del dueño. Si se agrega un endpoint y nadie piensa en los
                        // permisos, queda cerrado para los empleados en lugar de abierto.
                        .anyRequest().hasRole(Role.ADMIN.name()))
                // Activa el filtro que lee "Authorization: Bearer ..." y valida el JWT con el JwtDecoder.
                .oauth2ResourceServer(resourceServer -> resourceServer
                        .jwt(jwt -> jwt.jwtAuthenticationConverter(new ActiveUserConverter(userDetailsService)))
                        .authenticationEntryPoint(errorHandler))
                .exceptionHandling(exceptions -> exceptions
                        .authenticationEntryPoint(errorHandler)
                        .accessDeniedHandler(errorHandler));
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

    /** Firma los tokens en el login (lo usa JwtTokenService). */
    @Bean
    public JwtEncoder jwtEncoder(JwtProperties properties) {
        return NimbusJwtEncoder.withSecretKey(properties.secretKey()).algorithm(MacAlgorithm.HS256).build();
    }

    /**
     * Verifica los tokens que llegan en cada request. Al definir este bean, Spring Boot no intenta
     * configurar un servidor de identidad externo (Google, Auth0, etc.): los tokens los emitimos nosotros.
     *
     * Valida la firma (con la misma clave), que el emisor sea "mega-gym" y el vencimiento
     * (con 60 segundos de tolerancia por diferencias de reloj).
     */
    @Bean
    public JwtDecoder jwtDecoder(JwtProperties properties) {
        NimbusJwtDecoder decoder = NimbusJwtDecoder.withSecretKey(properties.secretKey())
                .macAlgorithm(MacAlgorithm.HS256)
                .build();
        decoder.setJwtValidator(JwtValidators.createDefaultWithIssuer(JwtTokenService.ISSUER));
        return decoder;
    }

    /**
     * CORS: qué páginas web pueden llamar a la API desde el navegador.
     *
     * El navegador bloquea por defecto que una página (https://megagym.vercel.app) lea respuestas de
     * otro dominio (https://megagym-api.onrender.com). Antes de un POST o PUT manda una consulta
     * "preflight" (OPTIONS) preguntando si está permitido; esta configuración le responde que sí, solo
     * para los orígenes de CORS_ALLOWED_ORIGINS. Es el equivalente a app.enableCors({ origin }) de NestJS.
     *
     * CORS no reemplaza al login: lo controla el navegador, y una herramienta como curl lo ignora.
     * Lo que evita es que una página ajena use la API desde el navegador de alguien.
     */
    @Bean
    public CorsConfigurationSource corsConfigurationSource(CorsProperties properties) {
        var config = new CorsConfiguration();
        config.setAllowedOrigins(properties.allowedOrigins());
        config.setAllowedMethods(List.of("GET", "POST", "PUT", "DELETE", "OPTIONS"));
        config.setAllowedHeaders(List.of(HttpHeaders.AUTHORIZATION, HttpHeaders.CONTENT_TYPE));
        // Headers de la respuesta que el frontend puede leer (además de los básicos).
        config.setExposedHeaders(List.of(HttpHeaders.LOCATION, HttpHeaders.RETRY_AFTER));
        // Sin cookies: el token va en un header, así que no hace falta permitir credenciales.
        config.setAllowCredentials(false);
        // El navegador recuerda la respuesta del preflight durante una hora.
        config.setMaxAge(Duration.ofHours(1));

        var source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/api/**", config);
        return source;
    }
}

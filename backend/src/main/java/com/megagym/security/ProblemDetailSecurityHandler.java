package com.megagym.security;

import org.springframework.http.HttpHeaders;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.security.web.access.AccessDeniedHandler;
import org.springframework.web.servlet.HandlerExceptionResolver;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

/**
 * Qué responde la API cuando Spring Security corta una request.
 *
 * Problema: los filtros de seguridad corren ANTES de Spring MVC, así que sus errores no pasan por
 * GlobalExceptionHandler (@RestControllerAdvice) y por defecto se responde un 401 con el cuerpo vacío.
 *
 * Solución: este handler le pasa la excepción al HandlerExceptionResolver de Spring MVC, que sí busca
 * el @ExceptionHandler correspondiente. Así los errores de seguridad salen con el mismo formato
 * Problem Details y en español, como el resto de la API.
 *
 * - AuthenticationEntryPoint: "no sé quién sos" -> 401 (sin token, token vencido o falsificado).
 * - AccessDeniedHandler: "sé quién sos, pero no podés" -> 403 (para cuando haya roles con menos permisos).
 */
public class ProblemDetailSecurityHandler implements AuthenticationEntryPoint, AccessDeniedHandler {

    private final HandlerExceptionResolver resolver;

    public ProblemDetailSecurityHandler(HandlerExceptionResolver resolver) {
        this.resolver = resolver;
    }

    @Override
    public void commence(HttpServletRequest request, HttpServletResponse response,
            AuthenticationException exception) {
        // El estándar HTTP pide que un 401 indique cómo autenticarse.
        response.setHeader(HttpHeaders.WWW_AUTHENTICATE, "Bearer");
        resolver.resolveException(request, response, null, exception);
    }

    @Override
    public void handle(HttpServletRequest request, HttpServletResponse response,
            AccessDeniedException exception) {
        resolver.resolveException(request, response, null, exception);
    }
}

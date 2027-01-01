package com.megagym.common.exception;

import java.util.LinkedHashMap;
import java.util.Map;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.TypeMismatchException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.InsufficientAuthenticationException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.oauth2.server.resource.InvalidBearerTokenException;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.multipart.MaxUploadSizeExceededException;
import org.springframework.web.multipart.support.MissingServletRequestPartException;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;
import org.springframework.web.servlet.resource.NoResourceFoundException;

import com.megagym.auth.GoogleAccountNotAllowedException;
import com.megagym.auth.GoogleLoginUnavailableException;
import com.megagym.auth.InvalidGoogleTokenException;
import com.megagym.auth.TooManyLoginAttemptsException;
import com.megagym.member.InactiveMemberException;

/**
 * Manejo global de errores: convierte las excepciones en respuestas HTTP con formato
 * Problem Details (RFC 9457) y mensajes en español.
 *
 * Ejemplo de respuesta:
 * { "type": "about:blank", "title": "Recurso no encontrado", "status": 404,
 *   "detail": "No existe un socio activo con id 99.", "instance": "/api/members/99" }
 *
 * Extiende ResponseEntityExceptionHandler, que ya resuelve los errores propios de Spring MVC
 * (método no permitido, JSON mal formado, etc.) con el código HTTP correcto. Acá se
 * redefinen los más comunes para traducirlos y se agregan las excepciones de negocio.
 */
@RestControllerAdvice
public class GlobalExceptionHandler extends ResponseEntityExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    // ------------------------------------------------------------ excepciones de negocio

    @ExceptionHandler(ResourceNotFoundException.class)
    public ProblemDetail handleNotFound(ResourceNotFoundException ex) {
        return problem(HttpStatus.NOT_FOUND, "Recurso no encontrado", ex.getMessage());
    }

    @ExceptionHandler(DuplicateResourceException.class)
    public ProblemDetail handleDuplicate(DuplicateResourceException ex) {
        return problem(HttpStatus.CONFLICT, "Dato duplicado", ex.getMessage());
    }

    /** El DNI es de un socio dado de baja: agrega su id para que el frontend ofrezca reactivarlo. */
    @ExceptionHandler(InactiveMemberException.class)
    public ProblemDetail handleInactiveMember(InactiveMemberException ex) {
        ProblemDetail problem = problem(HttpStatus.CONFLICT, "Socio dado de baja", ex.getMessage());
        problem.setProperty("inactiveMemberId", ex.getMemberId());
        return problem;
    }

    @ExceptionHandler(BusinessRuleException.class)
    public ProblemDetail handleBusinessRule(BusinessRuleException ex) {
        return problem(HttpStatus.BAD_REQUEST, "Dato inválido", ex.getMessage());
    }

    // ------------------------------------------------------------------- seguridad (401 / 403)
    // Llegan desde el login (AuthService) o desde los filtros de Spring Security, a través de
    // ProblemDetailSecurityHandler. Gana el @ExceptionHandler de la clase más específica.

    /** Token vencido, mal formado o con firma inválida. */
    @ExceptionHandler(InvalidBearerTokenException.class)
    public ProblemDetail handleInvalidToken(InvalidBearerTokenException ex) {
        return problem(HttpStatus.UNAUTHORIZED, "Sesión vencida",
                "Tu sesión venció o no es válida. Iniciá sesión de nuevo.");
    }

    /** Request sin token a una ruta protegida. */
    @ExceptionHandler(InsufficientAuthenticationException.class)
    public ProblemDetail handleMissingToken(InsufficientAuthenticationException ex) {
        return problem(HttpStatus.UNAUTHORIZED, "Sesión requerida",
                "Tenés que iniciar sesión para usar esta función.");
    }

    /**
     * Login fallido. Mismo mensaje si el usuario no existe, si la contraseña está mal o si está
     * deshabilitado: así no se puede averiguar qué usuarios existen.
     */
    @ExceptionHandler(AuthenticationException.class)
    public ProblemDetail handleAuthentication(AuthenticationException ex) {
        return problem(HttpStatus.UNAUTHORIZED, "No se pudo iniciar sesión", "Usuario o contraseña incorrectos.");
    }

    /** El motivo exacto queda en el log: a quien lo intenta no le sirve, y a un atacante sí. */
    @ExceptionHandler(InvalidGoogleTokenException.class)
    public ProblemDetail handleInvalidGoogleToken(InvalidGoogleTokenException ex) {
        log.warn(ex.getMessage());
        return problem(HttpStatus.UNAUTHORIZED, "No se pudo iniciar sesión",
                "No pudimos verificar tu cuenta de Google. Probá de nuevo.");
    }

    @ExceptionHandler(GoogleAccountNotAllowedException.class)
    public ProblemDetail handleGoogleAccountNotAllowed(GoogleAccountNotAllowedException ex) {
        return problem(HttpStatus.FORBIDDEN, "Cuenta no habilitada", ex.getMessage());
    }

    @ExceptionHandler(GoogleLoginUnavailableException.class)
    public ProblemDetail handleGoogleLoginUnavailable(GoogleLoginUnavailableException ex) {
        log.warn("Inicio con Google no disponible: {}", ex.getMessage(), ex.getCause());
        return problem(HttpStatus.SERVICE_UNAVAILABLE, "Google no disponible", ex.getMessage());
    }

    /** 429 Too Many Requests, con el header Retry-After (segundos que faltan) que define el estándar HTTP. */
    @ExceptionHandler(TooManyLoginAttemptsException.class)
    public ResponseEntity<ProblemDetail> handleTooManyLoginAttempts(TooManyLoginAttemptsException ex) {
        return ResponseEntity.status(HttpStatus.TOO_MANY_REQUESTS)
                .header(HttpHeaders.RETRY_AFTER, String.valueOf(ex.getRetryAfter().toSeconds()))
                .body(problem(HttpStatus.TOO_MANY_REQUESTS, "Usuario bloqueado", ex.getMessage()));
    }

    @ExceptionHandler(AccessDeniedException.class)
    public ProblemDetail handleAccessDenied(AccessDeniedException ex) {
        return problem(HttpStatus.FORBIDDEN, "Acceso denegado", "No tenés permiso para realizar esta acción.");
    }

    /** Respaldo de la base: por ejemplo, dos altas simultáneas con el mismo DNI. */
    @ExceptionHandler(DataIntegrityViolationException.class)
    public ProblemDetail handleDataIntegrity(DataIntegrityViolationException ex) {
        log.warn("Violación de integridad en la base de datos", ex);
        return problem(HttpStatus.CONFLICT, "Dato duplicado o inválido",
                "La operación no se pudo completar porque entra en conflicto con datos existentes.");
    }

    /** Cualquier error no previsto: se registra completo en el log y al cliente se le da un mensaje genérico. */
    @ExceptionHandler(Exception.class)
    public ProblemDetail handleUnexpected(Exception ex) {
        log.error("Error inesperado", ex);
        return problem(HttpStatus.INTERNAL_SERVER_ERROR, "Error inesperado",
                "Ocurrió un error inesperado. Intentá de nuevo en unos minutos.");
    }

    // ------------------------------------------------------- errores de Spring MVC traducidos

    /** Falló @Valid: devuelve el mensaje de cada campo en "errors". */
    @Override
    protected ResponseEntity<Object> handleMethodArgumentNotValid(
            MethodArgumentNotValidException ex, HttpHeaders headers, HttpStatusCode status, WebRequest request) {
        Map<String, String> errors = new LinkedHashMap<>();
        ex.getBindingResult().getFieldErrors()
                .forEach(error -> errors.putIfAbsent(error.getField(), error.getDefaultMessage()));

        ProblemDetail body = problem(HttpStatus.BAD_REQUEST, "Datos inválidos", "Revisá los campos marcados.");
        body.setProperty("errors", errors);
        return ResponseEntity.badRequest().body(body);
    }

    /** El cuerpo no es JSON válido o tiene un valor con formato incorrecto (por ejemplo, una fecha). */
    @Override
    protected ResponseEntity<Object> handleHttpMessageNotReadable(
            HttpMessageNotReadableException ex, HttpHeaders headers, HttpStatusCode status, WebRequest request) {
        log.warn("Cuerpo de la solicitud ilegible: {}", ex.getMostSpecificCause().getMessage());
        return ResponseEntity.badRequest().body(problem(HttpStatus.BAD_REQUEST, "Formato inválido",
                "El cuerpo de la solicitud no es válido. Revisá el formato de los datos (las fechas van como AAAA-MM-DD)."));
    }

    /** Un parámetro de la URL tiene un tipo incorrecto, por ejemplo /api/members/abc. */
    @Override
    protected ResponseEntity<Object> handleTypeMismatch(
            TypeMismatchException ex, HttpHeaders headers, HttpStatusCode status, WebRequest request) {
        return ResponseEntity.badRequest().body(problem(HttpStatus.BAD_REQUEST, "Parámetro inválido",
                "El valor \"" + ex.getValue() + "\" no es válido para el parámetro \"" + ex.getPropertyName() + "\"."));
    }

    /** Falta el archivo en un envío multipart (la foto del socio). */
    @Override
    protected ResponseEntity<Object> handleMissingServletRequestPart(
            MissingServletRequestPartException ex, HttpHeaders headers, HttpStatusCode status, WebRequest request) {
        return ResponseEntity.badRequest().body(problem(HttpStatus.BAD_REQUEST, "Falta un archivo",
                "Falta el archivo \"" + ex.getRequestPartName() + "\" en la solicitud."));
    }

    /** El archivo supera el máximo de Spring (1 MB por defecto): se corta antes de llegar al controller. */
    @Override
    protected ResponseEntity<Object> handleMaxUploadSizeExceededException(
            MaxUploadSizeExceededException ex, HttpHeaders headers, HttpStatusCode status, WebRequest request) {
        return ResponseEntity.status(status).body(problem(HttpStatus.valueOf(status.value()), "Archivo demasiado pesado",
                "El archivo es demasiado pesado."));
    }

    @Override
    protected ResponseEntity<Object> handleNoResourceFoundException(
            NoResourceFoundException ex, HttpHeaders headers, HttpStatusCode status, WebRequest request) {
        return ResponseEntity.status(HttpStatus.NOT_FOUND).body(problem(HttpStatus.NOT_FOUND, "Ruta inexistente",
                "La ruta /" + ex.getResourcePath() + " no existe."));
    }

    @Override
    protected ResponseEntity<Object> handleHttpRequestMethodNotSupported(
            HttpRequestMethodNotSupportedException ex, HttpHeaders headers, HttpStatusCode status, WebRequest request) {
        return ResponseEntity.status(HttpStatus.METHOD_NOT_ALLOWED).headers(headers).body(problem(
                HttpStatus.METHOD_NOT_ALLOWED, "Método no permitido",
                "El método " + ex.getMethod() + " no está permitido en esta ruta."));
    }

    // ----------------------------------------------------------------------- auxiliar

    private static ProblemDetail problem(HttpStatus status, String title, String detail) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(status, detail);
        problem.setTitle(title);
        return problem;
    }
}

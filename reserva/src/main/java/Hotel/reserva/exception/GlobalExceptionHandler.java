package Hotel.reserva.exception;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.validation.FieldError;
import org.springframework.web.HttpMediaTypeNotSupportedException;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.servlet.resource.NoResourceFoundException;

import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.HashMap;
import java.util.Map;

@RestControllerAdvice
public class GlobalExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    private static final String VALIDACION_FALLIDA = "Validacion Fallida";
    private static final String VALID_002 = "VALID-002";

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ApiError> handleValidationExceptions(MethodArgumentNotValidException ex, WebRequest request) {
        Map<String, String> errors = new HashMap<>();
        ex.getBindingResult().getAllErrors().forEach(error -> {
            String fieldName = ((FieldError) error).getField();
            String errorMessage = error.getDefaultMessage();
            errors.put(fieldName, errorMessage);
        });

        log.warn("Fallo de validacion en reserva: {} [URI: {}]", errors, request.getDescription(false));

        ApiError apiError = new ApiError(
                LocalDateTime.now(ZoneId.systemDefault()),
                HttpStatus.BAD_REQUEST.value(),
                VALIDACION_FALLIDA,
                "VALID-001",
                "Uno o más campos de la reserva no cumplen con los requisitos",
                errors,
                request.getDescription(false).replace("uri=", "")
        );

        return new ResponseEntity<>(apiError, HttpStatus.BAD_REQUEST);
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<ApiError> handleJsonIlegible(HttpMessageNotReadableException ex, WebRequest request) {
        log.warn("JSON ilegible: {} [URI: {}]", ex.getMessage(), request.getDescription(false));

        ApiError apiError = new ApiError(
                LocalDateTime.now(ZoneId.systemDefault()),
                HttpStatus.BAD_REQUEST.value(),
                VALIDACION_FALLIDA,
                VALID_002,
                "El cuerpo de la petición no es un JSON válido",
                null,
                request.getDescription(false).replace("uri=", "")
        );

        return new ResponseEntity<>(apiError, HttpStatus.BAD_REQUEST);
    }

    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ResponseEntity<ApiError> handleTypeMismatch(MethodArgumentTypeMismatchException ex, WebRequest request) {
        log.warn("Parametro invalido: {} [URI: {}]", ex.getName(), request.getDescription(false));

        ApiError apiError = new ApiError(
                LocalDateTime.now(ZoneId.systemDefault()),
                HttpStatus.BAD_REQUEST.value(),
                VALIDACION_FALLIDA,
                VALID_002,
                "Valor '" + ex.getValue() + "' con formato inválido",
                null,
                request.getDescription(false).replace("uri=", "")
        );

        return new ResponseEntity<>(apiError, HttpStatus.BAD_REQUEST);
    }

    @ExceptionHandler(HttpMediaTypeNotSupportedException.class)
    public ResponseEntity<ApiError> handleMediaTypeNoSoportado(HttpMediaTypeNotSupportedException ex, WebRequest request) {
        log.warn("Tipo de contenido no soportado: {} [URI: {}]", ex.getContentType(), request.getDescription(false));

        ApiError apiError = new ApiError(
                LocalDateTime.now(ZoneId.systemDefault()),
                HttpStatus.UNSUPPORTED_MEDIA_TYPE.value(),
                VALIDACION_FALLIDA,
                VALID_002,
                "Tipo de contenido no soportado (usa application/json)",
                null,
                request.getDescription(false).replace("uri=", "")
        );

        return new ResponseEntity<>(apiError, HttpStatus.UNSUPPORTED_MEDIA_TYPE);
    }

    @ExceptionHandler(EntidadNoEncontradaException.class)
    public ResponseEntity<ApiError> handleNotFound(EntidadNoEncontradaException ex, WebRequest request) {
        log.error("Recurso no encontrado [{}]: {} [URI: {}]", ex.getCode(), ex.getMessage(), request.getDescription(false));

        ApiError apiError = new ApiError(
                LocalDateTime.now(ZoneId.systemDefault()),
                HttpStatus.NOT_FOUND.value(),
                "No Encontrado",
                ex.getCode(),
                ex.getMessage(),
                null,
                request.getDescription(false).replace("uri=", "")
        );

        return new ResponseEntity<>(apiError, HttpStatus.NOT_FOUND);
    }

    @ExceptionHandler(BusinessRuleException.class)
    public ResponseEntity<ApiError> handleBusinessRule(BusinessRuleException ex, WebRequest request) {
        log.warn("Regla de negocio [{}]: {} [URI: {}]", ex.getCode(), ex.getMessage(), request.getDescription(false));

        ApiError apiError = new ApiError(
                LocalDateTime.now(ZoneId.systemDefault()),
                ex.getHttpStatus().value(),
                "Regla de Negocio",
                ex.getCode(),
                ex.getMessage(),
                null,
                request.getDescription(false).replace("uri=", "")
        );

        return new ResponseEntity<>(apiError, ex.getHttpStatus());
    }

    @ExceptionHandler(AccessDeniedException.class)
    public ResponseEntity<ApiError> handleAccessDenied(AccessDeniedException ex, WebRequest request) {
        log.warn("Acceso denegado [URI: {}]", request.getDescription(false));

        ApiError apiError = new ApiError(
                LocalDateTime.now(ZoneId.systemDefault()),
                HttpStatus.FORBIDDEN.value(),
                "Acceso Denegado",
                "AUTH-003",
                "No tiene permisos para realizar esta operación",
                null,
                request.getDescription(false).replace("uri=", "")
        );

        return new ResponseEntity<>(apiError, HttpStatus.FORBIDDEN);
    }

    @ExceptionHandler(NoResourceFoundException.class)
    public ResponseEntity<ApiError> handleRutaNoEncontrada(NoResourceFoundException ex, WebRequest request) {
        log.warn("Ruta no encontrada [URI: {}]", request.getDescription(false));

        ApiError apiError = new ApiError(
                LocalDateTime.now(ZoneId.systemDefault()),
                HttpStatus.NOT_FOUND.value(),
                "No Encontrado",
                "SYS-002",
                "La ruta solicitada no existe",
                null,
                request.getDescription(false).replace("uri=", "")
        );

        return new ResponseEntity<>(apiError, HttpStatus.NOT_FOUND);
    }

    @ExceptionHandler(HttpRequestMethodNotSupportedException.class)
    public ResponseEntity<ApiError> handleMetodoNoPermitido(HttpRequestMethodNotSupportedException ex, WebRequest request) {
        log.warn("Metodo no permitido [URI: {}]", request.getDescription(false));

        ApiError apiError = new ApiError(
                LocalDateTime.now(ZoneId.systemDefault()),
                HttpStatus.METHOD_NOT_ALLOWED.value(),
                "Metodo No Permitido",
                "SYS-003",
                "El método " + ex.getMethod() + " no está permitido en esta ruta",
                null,
                request.getDescription(false).replace("uri=", "")
        );

        return new ResponseEntity<>(apiError, HttpStatus.METHOD_NOT_ALLOWED);
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ApiError> handleAll(Exception ex, WebRequest request) {
        log.error("Error no controlado en reserva: {} [URI: {}]", ex.getMessage(), request.getDescription(false), ex);

        ApiError apiError = new ApiError(
                LocalDateTime.now(ZoneId.systemDefault()),
                HttpStatus.INTERNAL_SERVER_ERROR.value(),
                "Error Interno",
                "SYS-001",
                "Ocurrió un error inesperado en el sistema",
                null,
                request.getDescription(false).replace("uri=", "")
        );

        return new ResponseEntity<>(apiError, HttpStatus.INTERNAL_SERVER_ERROR);
    }
}

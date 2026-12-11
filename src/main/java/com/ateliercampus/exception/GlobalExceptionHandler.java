package com.ateliercampus.exception;

import com.ateliercampus.dto.ErreurApi;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.ConstraintViolationException;
import java.util.LinkedHashMap;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.CannotAcquireLockException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.dao.PessimisticLockingFailureException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.servlet.resource.NoResourceFoundException;

/**
 * Gestion centralisée des erreurs REST : un format unique, des statuts HTTP
 * explicites et aucune fuite de stack trace ou de détail interne.
 */
@RestControllerAdvice
public class GlobalExceptionHandler {

    private static final Logger LOG = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    @ExceptionHandler(ApiException.class)
    public ResponseEntity<ErreurApi> erreurMetier(ApiException ex, HttpServletRequest request) {
        return ResponseEntity.status(ex.getStatut()).body(ErreurApi.of(
                ex.getStatut().value(),
                ex.getStatut().getReasonPhrase(),
                ex.getMessage(),
                request.getRequestURI()
        ));
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ErreurApi> validation(MethodArgumentNotValidException ex, HttpServletRequest request) {
        Map<String, String> details = new LinkedHashMap<>();
        ex.getBindingResult().getFieldErrors().forEach(erreur ->
                details.putIfAbsent(erreur.getField(), erreur.getDefaultMessage()));
        return ResponseEntity.badRequest().body(ErreurApi.of(
                400, "Bad Request", "Données invalides", request.getRequestURI(), details));
    }

    @ExceptionHandler({
            ConstraintViolationException.class,
            HttpMessageNotReadableException.class,
            MissingServletRequestParameterException.class,
            MethodArgumentTypeMismatchException.class,
            IllegalArgumentException.class
    })
    public ResponseEntity<ErreurApi> requeteInvalide(Exception ex, HttpServletRequest request) {
        String message = ex instanceof HttpMessageNotReadableException
                ? "Corps de requête illisible ou date invalide"
                : "Requête incorrecte";
        return ResponseEntity.badRequest().body(ErreurApi.of(
                400, "Bad Request", message, request.getRequestURI()));
    }

    @ExceptionHandler(AuthenticationException.class)
    public ResponseEntity<ErreurApi> authentificationRefusee(AuthenticationException ex,
                                                             HttpServletRequest request) {
        return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(ErreurApi.of(
                401, "Unauthorized", "Email ou mot de passe incorrect", request.getRequestURI()));
    }

    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<ErreurApi> conflitBase(DataIntegrityViolationException ex, HttpServletRequest request) {
        LOG.warn("Contrainte de base violée sur {} : {}", request.getRequestURI(), ex.getMostSpecificCause().getMessage());
        return ResponseEntity.status(HttpStatus.CONFLICT).body(ErreurApi.of(
                409, "Conflict", "Opération en conflit avec l'état actuel des données",
                request.getRequestURI()));
    }

    @ExceptionHandler({CannotAcquireLockException.class, PessimisticLockingFailureException.class})
    public ResponseEntity<ErreurApi> verrou(Exception ex, HttpServletRequest request) {
        LOG.warn("Verrou indisponible sur {} : {}", request.getRequestURI(), ex.getMessage());
        return ResponseEntity.status(HttpStatus.CONFLICT).body(ErreurApi.of(
                409, "Conflict", "L'atelier est momentanément verrouillé, veuillez réessayer",
                request.getRequestURI()));
    }

    @ExceptionHandler(NoResourceFoundException.class)
    public ResponseEntity<ErreurApi> ressourceAbsente(NoResourceFoundException ex, HttpServletRequest request) {
        return ResponseEntity.status(HttpStatus.NOT_FOUND).body(ErreurApi.of(
                404, "Not Found", "Ressource introuvable", request.getRequestURI()));
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ErreurApi> erreurInterne(Exception ex, HttpServletRequest request) {
        LOG.error("Erreur non gérée sur {}", request.getRequestURI(), ex);
        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(ErreurApi.of(
                500, "Internal Server Error", "Une erreur interne est survenue",
                request.getRequestURI()));
    }
}

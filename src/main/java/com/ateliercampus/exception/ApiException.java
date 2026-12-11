package com.ateliercampus.exception;

import org.springframework.http.HttpStatus;

/**
 * Exception métier portant le statut HTTP à retourner.
 * Elle est traduite par le gestionnaire centralisé GlobalExceptionHandler.
 */
public class ApiException extends RuntimeException {

    private final HttpStatus statut;

    public ApiException(HttpStatus statut, String message) {
        super(message);
        this.statut = statut;
    }

    public HttpStatus getStatut() {
        return statut;
    }

    public static ApiException introuvable(String message) {
        return new ApiException(HttpStatus.NOT_FOUND, message);
    }

    public static ApiException conflit(String message) {
        return new ApiException(HttpStatus.CONFLICT, message);
    }

    public static ApiException interdit(String message) {
        return new ApiException(HttpStatus.FORBIDDEN, message);
    }

    public static ApiException requeteInvalide(String message) {
        return new ApiException(HttpStatus.BAD_REQUEST, message);
    }
}

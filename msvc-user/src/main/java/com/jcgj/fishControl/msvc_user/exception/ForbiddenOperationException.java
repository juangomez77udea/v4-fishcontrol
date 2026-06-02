package com.jcgj.fishControl.msvc_user.exception;

/**
 * Se lanza cuando un administrador intenta realizar una operación
 * que le está explícitamente prohibida por regla de negocio,
 * como eliminarse su propio rol ADMIN.
 * Mapeado a 403 Forbidden en GlobalExceptionHandler.
 */
public class ForbiddenOperationException extends RuntimeException {

    public ForbiddenOperationException(String message) {
        super(message);
    }
}

package com.jcgj.fishControl.msvc_user.exception;

/**
 * Se lanza cuando se intenta asignar un rol que no pertenece
 * al conjunto de roles permitidos en el sistema.
 * Mapeado a 422 Unprocessable Entity en GlobalExceptionHandler.
 */
public class InvalidRoleException extends RuntimeException {

    public InvalidRoleException(String role) {
        super("Rol no permitido: '" + role + "'. Los roles válidos son: admin, user");
    }
}

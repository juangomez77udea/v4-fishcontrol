package com.jcgj.fishControl.msvc_user.exception;

public class UserNotFoundException extends RuntimeException {

    public UserNotFoundException(String message) {
        super(message);
    }

    public UserNotFoundException(Long id) {
        super("Usuario no encontrado con id: " + id);
    }

    public UserNotFoundException(String field, String value) {
        super("Usuario no encontrado con " + field + ": " + value);
    }
}
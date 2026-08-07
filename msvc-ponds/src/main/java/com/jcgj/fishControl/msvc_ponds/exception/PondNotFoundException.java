package com.jcgj.fishControl.msvc_ponds.exception;

public class PondNotFoundException extends RuntimeException {
    public PondNotFoundException(String message) {
        super(message);
    }
}

package com.jcgj.fishControl.msvc_supplies.exception;

public class SupplyCategoryNotFoundException extends RuntimeException {

    public SupplyCategoryNotFoundException(Long id) {
        super("Categoría no encontrada con id: " + id);
    }
}

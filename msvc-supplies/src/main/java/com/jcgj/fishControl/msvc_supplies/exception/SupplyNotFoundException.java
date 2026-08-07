package com.jcgj.fishControl.msvc_supplies.exception;

public class SupplyNotFoundException extends RuntimeException {

    public SupplyNotFoundException(Long id) {
        super("Insumo no encontrado con id: " + id);
    }
}

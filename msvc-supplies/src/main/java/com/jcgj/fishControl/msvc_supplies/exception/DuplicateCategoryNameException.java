package com.jcgj.fishControl.msvc_supplies.exception;

public class DuplicateCategoryNameException extends RuntimeException {

    public DuplicateCategoryNameException(String name) {
        super("Ya existe una categoría con el nombre: " + name);
    }
}

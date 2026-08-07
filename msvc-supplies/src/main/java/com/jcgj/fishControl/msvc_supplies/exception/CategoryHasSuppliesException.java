package com.jcgj.fishControl.msvc_supplies.exception;

public class CategoryHasSuppliesException extends RuntimeException {

    public CategoryHasSuppliesException(Long id) {
        super("No se puede eliminar la categoría " + id + " porque tiene insumos asociados");
    }
}

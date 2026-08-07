package com.jcgj.fishControl.msvc_supplies.exception;

public class InsufficientStockException extends RuntimeException {

    public InsufficientStockException() {
        super("Stock insuficiente para realizar la operación");
    }
}

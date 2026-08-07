package com.jcgj.fishControl.msvc_batches.exception;

public class BatchAlreadyClosedException extends RuntimeException {
    public BatchAlreadyClosedException(String message) {
        super(message);
    }
}

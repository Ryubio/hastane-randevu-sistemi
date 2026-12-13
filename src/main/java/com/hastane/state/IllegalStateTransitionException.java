package com.hastane.state;

/** Randevunun mevcut durumunda izin verilmeyen bir işlem denendiğinde fırlatılır. */
public class IllegalStateTransitionException extends RuntimeException {
    public IllegalStateTransitionException(String message) {
        super(message);
    }
}

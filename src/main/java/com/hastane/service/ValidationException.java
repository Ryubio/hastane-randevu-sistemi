package com.hastane.service;

/** İş kuralı veya girdi doğrulaması ihlal edildiğinde fırlatılır; mesajı kullanıcıya gösterilir. */
public class ValidationException extends RuntimeException {
    public ValidationException(String message) {
        super(message);
    }
}

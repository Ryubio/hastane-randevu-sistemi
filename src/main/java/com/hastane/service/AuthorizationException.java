package com.hastane.service;

/** Kullanıcının rolü veya kimliği işlemi yapmaya yetmediğinde fırlatılır. */
public class AuthorizationException extends RuntimeException {
    public AuthorizationException(String message) {
        super(message);
    }
}

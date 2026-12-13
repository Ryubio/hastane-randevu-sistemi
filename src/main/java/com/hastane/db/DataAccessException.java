package com.hastane.db;

/** JDBC kaynaklı hataları kontrolsüz (unchecked) istisnaya çevirir. */
public class DataAccessException extends RuntimeException {
    public DataAccessException(String message, Throwable cause) {
        super(message, cause);
    }
}

package com.hastane.service;

import java.util.regex.Pattern;

/** Ortak girdi doğrulama kuralları. */
public final class Validator {

    private static final Pattern EMAIL = Pattern.compile("^[\\w.+-]+@[\\w-]+(\\.[\\w-]+)+$");
    private static final Pattern PHONE = Pattern.compile("^0?5\\d{9}$|^0?[2-4]\\d{9}$");
    private static final Pattern USERNAME = Pattern.compile("^[a-zA-Z0-9._]{3,30}$");
    private static final Pattern NAME = Pattern.compile("^[\\p{L} .'-]{2,50}$");

    private Validator() {
    }

    public static String required(String value, String field) {
        if (value == null || value.isBlank()) {
            throw new ValidationException(field + " alanı boş bırakılamaz.");
        }
        return value.trim();
    }

    public static String name(String value, String field) {
        String v = required(value, field);
        if (!NAME.matcher(v).matches()) {
            throw new ValidationException(field + " yalnızca harf içermeli ve 2-50 karakter olmalıdır.");
        }
        return v;
    }

    public static String username(String value) {
        String v = required(value, "Kullanıcı adı");
        if (!USERNAME.matcher(v).matches()) {
            throw new ValidationException("Kullanıcı adı 3-30 karakter olmalı; harf, rakam, nokta ve alt çizgi içerebilir.");
        }
        return v;
    }

    public static String email(String value, boolean required) {
        if (value == null || value.isBlank()) {
            if (required) {
                throw new ValidationException("E-posta alanı boş bırakılamaz.");
            }
            return null;
        }
        String v = value.trim();
        if (!EMAIL.matcher(v).matches()) {
            throw new ValidationException("Geçerli bir e-posta adresi giriniz (ör. ad@ornek.com).");
        }
        return v;
    }

    public static String phone(String value) {
        String v = required(value, "Telefon").replaceAll("[\\s()-]", "");
        if (!PHONE.matcher(v).matches()) {
            throw new ValidationException("Telefon numarası 10 veya 11 haneli olmalıdır (ör. 05321234567).");
        }
        return v.startsWith("0") ? v : "0" + v;
    }

    public static void password(String value) {
        if (value == null || value.length() < 6) {
            throw new ValidationException("Şifre en az 6 karakter olmalıdır.");
        }
        if (!value.matches(".*\\d.*") || !value.matches(".*\\p{L}.*")) {
            throw new ValidationException("Şifre en az bir harf ve bir rakam içermelidir.");
        }
    }

    public static int minutes(Integer value, String field) {
        if (value == null || value < 5 || value > 120) {
            throw new ValidationException(field + " 5 ile 120 dakika arasında olmalıdır.");
        }
        return value;
    }
}

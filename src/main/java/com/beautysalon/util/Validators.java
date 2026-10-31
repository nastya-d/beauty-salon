package com.beautysalon.util;

import java.util.regex.Pattern;

public final class Validators {

    private Validators() {}

    public static final Pattern EMAIL = Pattern.compile("^[^@\\s]+@[^@\\s]+\\.[^@\\s]{2,}$");
    public static final Pattern PHONE = Pattern.compile("\\+?\\d{10,15}");
    public static final Pattern LOGIN = Pattern.compile("[A-Za-z0-9_.]{3,30}");

    public static String cleanPhone(String p) {
        return p == null ? "" : p.replaceAll("[\\s()\\-]", "");
    }

    // null = всё в порядке, иначе текст ошибки. Поле необязательное.
    public static String checkEmail(String email) {
        if (email == null || email.isBlank()) return null;
        String e = email.trim();
        if (e.length() > 254) return "Email слишком длинный";
        if (e.chars().filter(c -> c == '@').count() != 1)
            return "Email должен содержать ровно один символ @";
        if (!EMAIL.matcher(e).matches())
            return "Email: должно быть имя, затем @, затем домен с точкой, например name@mail.ru (без пробелов)";
        return null;
    }

    // Поле необязательное
    public static String checkPhone(String phone) {
        if (phone == null || phone.isBlank()) return null;
        if (!PHONE.matcher(cleanPhone(phone)).matches())
            return "Телефон: 10–15 цифр, можно с + в начале";
        return null;
    }

    public static String checkFullName(String name) {
        if (name == null || name.isBlank()) return "Укажите ФИО";
        if (name.trim().length() > 100) return "ФИО слишком длинное";
        return null;
    }

    public static String checkLogin(String login) {
        if (login == null || login.isBlank()) return "Укажите логин";
        if (!LOGIN.matcher(login.trim()).matches())
            return "Логин: 3–30 символов, латинские буквы, цифры, точка или подчёркивание";
        return null;
    }

    public static String checkPassword(String password) {
        if (password == null || password.length() < 6) return "Пароль: минимум 6 символов";
        if (password.length() > 72) return "Пароль: максимум 72 символа";
        return null;
    }
}
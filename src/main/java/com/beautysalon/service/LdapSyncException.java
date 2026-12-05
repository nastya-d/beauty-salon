package com.beautysalon.service;

// ошибка записи в LDAP; сообщение можно показать пользователю
public class LdapSyncException extends RuntimeException {
    public LdapSyncException(String message, Throwable cause) {
        super(message, cause);
    }
}
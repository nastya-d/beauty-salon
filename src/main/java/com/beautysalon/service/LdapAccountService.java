package com.beautysalon.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.ldap.NameNotFoundException;
import org.springframework.ldap.core.LdapTemplate;
import org.springframework.security.ldap.DefaultSpringSecurityContextSource;
import org.springframework.stereotype.Service;

import javax.naming.directory.Attribute;
import javax.naming.directory.Attributes;
import javax.naming.directory.BasicAttribute;
import javax.naming.directory.BasicAttributes;
import javax.naming.directory.DirContext;
import javax.naming.directory.ModificationItem;

// записывает пароли пользователей в OpenLDAP, чтобы LDAP и таблица users совпадали
@Service
public class LdapAccountService {

    private final boolean enabled;
    private final LdapTemplate ldap; // null, если LDAP выключен (например, запуск без Docker)

    public LdapAccountService(@Value("${app.ldap.enabled:true}") boolean enabled,
                              @Value("${app.ldap.url:ldap://localhost:389/dc=beautysalon,dc=local}") String url,
                              @Value("${app.ldap.manager-dn:cn=admin,dc=beautysalon,dc=local}") String managerDn,
                              @Value("${app.ldap.manager-password:admin_password}") String managerPassword) {
        this.enabled = enabled;
        if (enabled) {
            DefaultSpringSecurityContextSource source = new DefaultSpringSecurityContextSource(url);
            source.setUserDn(managerDn);
            source.setPassword(managerPassword);
            try {
                source.afterPropertiesSet();
            } catch (Exception e) {
                throw new IllegalStateException("Не удалось настроить подключение к LDAP", e);
            }
            this.ldap = new LdapTemplate(source);
        } else {
            this.ldap = null;
        }
    }

    // меняет пароль существующей записи или создаёт запись, если её ещё нет
    public void setPassword(String login, String fullName, String rawPassword) {
        if (!enabled) {
            return;
        }
        String dn = dnOf(login);
        try {
            if (exists(dn)) {
                ModificationItem[] mods = {
                        new ModificationItem(DirContext.REPLACE_ATTRIBUTE,
                                new BasicAttribute("userPassword", rawPassword))
                };
                ldap.modifyAttributes(dn, mods);
            } else {
                String name = (fullName == null || fullName.isBlank()) ? login : fullName.trim();
                Attributes attrs = new BasicAttributes(true);
                Attribute objectClass = new BasicAttribute("objectClass");
                objectClass.add("top");
                objectClass.add("person");
                objectClass.add("organizationalPerson");
                objectClass.add("inetOrgPerson");
                attrs.put(objectClass);
                attrs.put("uid", login);
                attrs.put("cn", name);
                attrs.put("sn", name.split("\\s+")[0]);
                attrs.put("userPassword", rawPassword);
                ldap.bind(dn, null, attrs);
            }
        } catch (RuntimeException e) {
            throw new LdapSyncException("Пароль не изменён: LDAP недоступен или отклонил запись ("
                    + e.getMessage() + ")", e);
        }
    }

    private boolean exists(String dn) {
        try {
            ldap.lookupContext(dn);
            return true;
        } catch (NameNotFoundException e) {
            return false;
        }
    }

    // логин проверяется Validators.checkLogin (только латиница, цифры, точка и подчёркивание),
    // поэтому его можно вставлять в DN без экранирования
    private String dnOf(String login) {
        return "uid=" + login + ",ou=people";
    }
}
package com.beautysalon.service;

import com.beautysalon.entity.User;
import com.beautysalon.repository.UserRepository;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

@Service
public class AuthService {

    private final UserRepository userRepository;
    private final PasswordEncoder encoder;
    private final LdapAccountService ldapAccounts;

    public AuthService(UserRepository userRepository,
                       PasswordEncoder encoder,
                       LdapAccountService ldapAccounts) {
        this.userRepository = userRepository;
        this.encoder = encoder;
        this.ldapAccounts = ldapAccounts;
    }

    public boolean matches(User u, String raw) {
        return raw != null && encoder.matches(raw, u.getPasswordHash());
    }

    // единая точка смены пароля: сначала LDAP, потом MySQL.
    // Если LDAP не ответил, исключение выбрасывается до сохранения, и пароль не меняется нигде.
    public void setPassword(User u, String raw) {
        ldapAccounts.setPassword(u.getLogin(), u.getFullName(), raw);
        u.setPasswordHash(encoder.encode(raw));
        userRepository.save(u);
    }
}
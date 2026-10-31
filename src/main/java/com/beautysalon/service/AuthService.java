package com.beautysalon.service;

import com.beautysalon.entity.User;
import com.beautysalon.repository.UserRepository;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.util.Optional;

@Service
public class AuthService {

    private final UserRepository userRepository;
    private final PasswordEncoder encoder = new BCryptPasswordEncoder();

    public AuthService(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    // вход: только активные пользователи с верным паролем
    public Optional<User> login(String login, String password) {
        Optional<User> found = userRepository.findByLogin(login).filter(User::getActive);
        if (found.isEmpty() || !matches(found.get(), password)) {
            return Optional.empty();
        }
        return found;
    }

    public boolean matches(User u, String raw) {
        if (raw == null) return false;
        String stored = u.getPasswordHash();
        // хеш BCrypt начинается с "$2"
        if (stored.startsWith("$2")) {
            return encoder.matches(raw, stored);
        }
        // старый формат — пароль хранился открытым текстом: переводим на хеш после успешного входа
        if (stored.equals(raw)) {
            setPassword(u, raw);
            return true;
        }
        return false;
    }

    public void setPassword(User u, String raw) {
        u.setPasswordHash(encoder.encode(raw));
        userRepository.save(u);
    }
}
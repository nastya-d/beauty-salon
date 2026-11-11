package com.beautysalon.service;

import com.beautysalon.entity.User;
import com.beautysalon.repository.UserRepository;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

@Component
public class PasswordMigration implements ApplicationRunner {

    private final UserRepository userRepository;
    private final PasswordEncoder encoder;

    public PasswordMigration(UserRepository userRepository, PasswordEncoder encoder) {
        this.userRepository = userRepository;
        this.encoder = encoder;
    }

    @Override
    public void run(ApplicationArguments args) {
        // хеш BCrypt всегда начинается с "$2"; всё остальное — открытый пароль
        userRepository.findAll().stream()
                .filter(u -> !u.getPasswordHash().startsWith("$2"))
                .forEach(u -> {
                    u.setPasswordHash(encoder.encode(u.getPasswordHash()));
                    userRepository.save(u);
                });
    }
}

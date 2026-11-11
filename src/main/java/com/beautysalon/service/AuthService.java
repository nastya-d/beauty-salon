package com.beautysalon.service;

import com.beautysalon.entity.User;
import com.beautysalon.repository.UserRepository;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

@Service
public class AuthService {

    private final UserRepository userRepository;
    private final PasswordEncoder encoder;

    public AuthService(UserRepository userRepository, PasswordEncoder encoder) {
        this.userRepository = userRepository;
        this.encoder = encoder;
    }

    public boolean matches(User u, String raw) {
        return raw != null && encoder.matches(raw, u.getPasswordHash());
    }

    public void setPassword(User u, String raw) {
        u.setPasswordHash(encoder.encode(raw));
        userRepository.save(u);
    }
}
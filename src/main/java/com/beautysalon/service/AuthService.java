package com.beautysalon.service;

import com.beautysalon.entity.User;
import com.beautysalon.repository.UserRepository;
import org.springframework.stereotype.Service;

import java.util.Optional;

@Service
public class AuthService {

    private final UserRepository userRepository;

    public AuthService(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    // возвращает пользователя, если логин/пароль верны; иначе — пустую "коробочку"
    public Optional<User> login(String login, String password) {
        return userRepository.findByLogin(login)
                .filter(u -> u.getPasswordHash().equals(password));
    }
}
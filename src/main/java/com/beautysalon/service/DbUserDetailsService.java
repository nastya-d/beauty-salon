package com.beautysalon.service;

import com.beautysalon.repository.UserRepository;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

@Service
public class DbUserDetailsService implements UserDetailsService {

    private final UserRepository userRepository;

    public DbUserDetailsService(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    @Override
    public UserDetails loadUserByUsername(String login) throws UsernameNotFoundException {
        com.beautysalon.entity.User u = userRepository.findByLogin(login)
                .orElseThrow(() -> new UsernameNotFoundException("Пользователь не найден"));
        // роль DIRECTOR превращается в authority ROLE_DIRECTOR
        return org.springframework.security.core.userdetails.User.withUsername(u.getLogin())
                .password(u.getPasswordHash())
                .roles(u.getRole().name())
                .disabled(!u.getActive())   // отключённый пользователь не может войти
                .build();
    }
}
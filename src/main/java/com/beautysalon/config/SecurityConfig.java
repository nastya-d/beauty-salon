package com.beautysalon.config;

import com.beautysalon.entity.User;
import com.beautysalon.repository.UserRepository;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;

@Configuration
@EnableWebSecurity
@EnableMethodSecurity            // включает @PreAuthorize на методах контроллеров
public class SecurityConfig {

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http,
                                                   UserRepository userRepository) throws Exception {
        http
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers("/login", "/css/**", "/error").permitAll()
                        .requestMatchers("/reports/**", "/api/reports/**", "/users/**", "/staff/**")
                        .hasRole("DIRECTOR")
                        .anyRequest().authenticated())
                .formLogin(form -> form
                        .loginPage("/login")
                        .loginProcessingUrl("/login")
                        .usernameParameter("login")
                        .passwordParameter("password")
                        .successHandler((request, response, authentication) -> {
                            // кладём пользователя в сессию: шапка и профиль читают session.currentUser
                            User u = userRepository.findByLogin(authentication.getName()).orElseThrow();
                            request.getSession().setAttribute("currentUser", u);
                            response.sendRedirect("/");
                        })
                        .failureUrl("/login?error")
                        .permitAll())
                .logout(logout -> logout
                        .logoutUrl("/logout")
                        .logoutSuccessUrl("/login?logout")
                        .permitAll())
                // чужой раздел — не 403, а перенаправление, как было раньше
                .exceptionHandling(ex -> ex
                        .accessDeniedHandler((request, response, accessDenied) ->
                                response.sendRedirect("/clients")));
        return http.build();
    }
}

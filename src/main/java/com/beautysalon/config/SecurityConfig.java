package com.beautysalon.config;

import com.beautysalon.entity.User;
import com.beautysalon.repository.UserRepository;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.core.session.SessionRegistry;
import org.springframework.security.core.session.SessionRegistryImpl;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.session.HttpSessionEventPublisher;

@Configuration
@EnableWebSecurity
@EnableMethodSecurity
public class SecurityConfig {

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    // реестр активных сессий: по нему директор может завершить сессию отключённого пользователя
    @Bean
    public SessionRegistry sessionRegistry() {
        return new SessionRegistryImpl();
    }

    @Bean
    public static HttpSessionEventPublisher httpSessionEventPublisher() {
        return new HttpSessionEventPublisher();
    }

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http,
                                                   UserRepository userRepository) throws Exception {
        http
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers("/login", "/css/**", "/error").permitAll()

                        // директор: деньги и кадры
                        .requestMatchers("/users/**", "/staff/**", "/reports/**", "/api/reports/**",
                                "/expenses/**", "/tables/**", "/payments/**").hasRole("DIRECTOR")

                        // выплата и удаление зарплат — только директор
                        .requestMatchers(HttpMethod.POST, "/salaries/*/pay", "/salaries/*/delete")
                        .hasRole("DIRECTOR")

                        // расчёт и просмотр зарплат — оба
                        .requestMatchers("/salaries/**").hasAnyRole("ADMIN", "DIRECTOR")

                        // клиенты, записи, оплаты, услуги, мастера — администратор
                        .requestMatchers("/clients/**", "/appointments/**", "/services/**", "/masters/**")
                        .hasRole("ADMIN")

                        .anyRequest().authenticated())
                .formLogin(form -> form
                        .loginPage("/login")
                        .loginProcessingUrl("/login")
                        .usernameParameter("login")
                        .passwordParameter("password")
                        .successHandler((request, response, authentication) -> {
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
                .sessionManagement(session -> session
                        .maximumSessions(-1)
                        .sessionRegistry(sessionRegistry()))
                // раньше редирект шёл на /clients, а директор туда больше не имеет доступа — получился бы цикл
                .exceptionHandling(ex -> ex
                        .accessDeniedHandler((request, response, accessDenied) ->
                                response.sendRedirect("/")));
        return http.build();
    }
}
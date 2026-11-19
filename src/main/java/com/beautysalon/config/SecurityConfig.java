package com.beautysalon.config;

import com.beautysalon.entity.User;
import com.beautysalon.repository.UserRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.authentication.AuthenticationProvider;
import org.springframework.security.authentication.AuthenticationServiceException;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.DisabledException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.authentication.dao.DaoAuthenticationProvider;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.session.SessionRegistry;
import org.springframework.security.core.session.SessionRegistryImpl;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.ldap.DefaultSpringSecurityContextSource;
import org.springframework.security.ldap.authentication.BindAuthenticator;
import org.springframework.security.ldap.authentication.LdapAuthenticationProvider;
import org.springframework.security.ldap.userdetails.LdapAuthoritiesPopulator;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.session.HttpSessionEventPublisher;

import java.util.List;

@Configuration
@EnableWebSecurity
@EnableMethodSecurity
public class SecurityConfig {

    private static final Logger log = LoggerFactory.getLogger(SecurityConfig.class);

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    public SessionRegistry sessionRegistry() {
        return new SessionRegistryImpl();
    }

    @Bean
    public static HttpSessionEventPublisher httpSessionEventPublisher() {
        return new HttpSessionEventPublisher();
    }

    @Bean
    public SecurityFilterChain securityFilterChain(
            HttpSecurity http,
            UserRepository userRepository,
            ObjectProvider<UserDetailsService> userDetailsServices,
            @Value("${app.ldap.enabled:true}") boolean ldapEnabled,
            @Value("${app.ldap.url:ldap://localhost:389/dc=beautysalon,dc=local}") String ldapUrl,
            @Value("${app.ldap.manager-dn:cn=admin,dc=beautysalon,dc=local}") String ldapManagerDn,
            @Value("${app.ldap.manager-password:admin_password}") String ldapManagerPassword) throws Exception {

        // 1. LDAP-провайдер (подтверждает пароль в OpenLDAP, а роль и активность берёт из MySQL)
        AuthenticationProvider ldapProvider = createSafeLdapProvider(
                userRepository, ldapEnabled, ldapUrl, ldapManagerDn, ldapManagerPassword);

        // 2. Резервный провайдер по БД MySQL (для локальных пользователей и работы без LDAP)
        UserDetailsService uds = userDetailsServices.getIfAvailable(() ->
                login -> { throw new UsernameNotFoundException("Пользователь не найден"); });
        DaoAuthenticationProvider daoProvider = new DaoAuthenticationProvider(uds);
        daoProvider.setPasswordEncoder(passwordEncoder());

        http
                .authenticationProvider(ldapProvider)
                .authenticationProvider(daoProvider)
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers("/login", "/css/**", "/error").permitAll()

                        // директор: деньги, таблицы, сотрудники и правка оплат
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
                .exceptionHandling(ex -> ex
                        .accessDeniedHandler((request, response, accessDenied) ->
                                response.sendRedirect("/")));

        return http.build();
    }

    private AuthenticationProvider createSafeLdapProvider(UserRepository userRepository,
                                                          boolean ldapEnabled,
                                                          String ldapUrl,
                                                          String ldapManagerDn,
                                                          String ldapManagerPassword) {
        LdapAuthenticationProvider delegate;
        if (ldapEnabled) {
            DefaultSpringSecurityContextSource contextSource = new DefaultSpringSecurityContextSource(ldapUrl);
            contextSource.setUserDn(ldapManagerDn);
            contextSource.setPassword(ldapManagerPassword);
            contextSource.afterPropertiesSet();

            BindAuthenticator authenticator = new BindAuthenticator(contextSource);
            authenticator.setUserDnPatterns(new String[]{"uid={0},ou=people"});

            LdapAuthoritiesPopulator authoritiesPopulator = (userData, username) -> {
                User u = userRepository.findByLogin(username)
                        .orElseThrow(() -> new UsernameNotFoundException("Пользователь не найден в БД"));
                if (!Boolean.TRUE.equals(u.getActive())) {
                    throw new DisabledException("Учётная запись отключена");
                }
                return List.of(new SimpleGrantedAuthority("ROLE_" + u.getRole().name()));
            };

            delegate = new LdapAuthenticationProvider(authenticator, authoritiesPopulator);
        } else {
            delegate = null;
        }

        return new AuthenticationProvider() {
            @Override
            public Authentication authenticate(Authentication authentication) throws AuthenticationException {
                if (delegate == null) {
                    return null;
                }
                String login = authentication.getName();
                // отключённого в MySQL пользователя не пускаем даже при верном LDAP-пароле
                User dbUser = userRepository.findByLogin(login).orElse(null);
                if (dbUser != null && !Boolean.TRUE.equals(dbUser.getActive())) {
                    throw new DisabledException("Учётная запись отключена");
                }
                try {
                    return delegate.authenticate(authentication);
                } catch (DisabledException e) {
                    throw e;
                } catch (BadCredentialsException | UsernameNotFoundException e) {
                    log.warn("LDAP не принял {}: {}", login, e.getMessage());
                    return null;
                } catch (AuthenticationServiceException e) {
                    log.warn("LDAP недоступен: {}", e.getMessage());
                    return null;
                }
            }

            @Override
            public boolean supports(Class<?> authentication) {
                return UsernamePasswordAuthenticationToken.class.isAssignableFrom(authentication);
            }
        };
    }
}
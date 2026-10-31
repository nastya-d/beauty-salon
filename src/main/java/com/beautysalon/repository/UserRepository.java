package com.beautysalon.repository;

import com.beautysalon.entity.User;
import com.beautysalon.enums.Role;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface UserRepository extends JpaRepository<User, Long> {

    Optional<User> findByLogin(String login);

    long countByRoleAndIsActiveTrue(Role role);
}
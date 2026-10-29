package com.beautysalon.repository;

import com.beautysalon.entity.Client;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ClientRepository extends JpaRepository<Client, Long> {
    List<Client> findByIsActiveTrue();
    List<Client> findAllByOrderByIdDesc();
    List<Client> findByFullNameContainingIgnoreCaseAndIsActiveTrue(String name);
}
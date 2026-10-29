package com.beautysalon.repository;

import com.beautysalon.entity.ProcedureType;
import com.beautysalon.entity.SalonService;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ServiceRepository extends JpaRepository<SalonService, Long> {
    List<SalonService> findByIsActiveTrue();
    List<SalonService> findAllByOrderByIdDesc();
    List<SalonService> findByNameContainingIgnoreCase(String name);
}
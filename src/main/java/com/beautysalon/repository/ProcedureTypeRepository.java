package com.beautysalon.repository;

import com.beautysalon.entity.ProcedureType;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface ProcedureTypeRepository extends JpaRepository<ProcedureType, Long> {
    Optional<ProcedureType> findByName(String name);
}
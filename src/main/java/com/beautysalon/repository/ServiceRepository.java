package com.beautysalon.repository;

import com.beautysalon.entity.SalonService;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ServiceRepository extends JpaRepository<SalonService, Long> {
}
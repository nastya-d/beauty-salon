package com.beautysalon.repository;

import com.beautysalon.entity.Master;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface MasterRepository extends JpaRepository<Master, Long> {
    List<Master> findByIsActiveTrue();
    List<Master> findAllByOrderByIdDesc();
    List<Master> findByFullNameContainingIgnoreCase(String name);
}
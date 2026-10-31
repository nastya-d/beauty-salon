package com.beautysalon.repository;

import com.beautysalon.entity.Staff;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface StaffRepository extends JpaRepository<Staff, Long> {

    List<Staff> findByIsActiveTrue();

    List<Staff> findAllByOrderByIdDesc();
}

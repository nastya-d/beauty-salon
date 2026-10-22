package com.beautysalon.repository;

import com.beautysalon.entity.Master;
import com.beautysalon.entity.Salary;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;
import java.util.Optional;

public interface SalaryRepository extends JpaRepository<Salary, Long> {
    Optional<Salary> findByMasterAndPeriod(Master master, String period);

    List<Salary> findAllByOrderByPeriodDesc();

    @Query("SELECT s.master.fullName, SUM(s.total) FROM Salary s GROUP BY s.master.fullName")
    List<Object[]> totalByMaster();
}

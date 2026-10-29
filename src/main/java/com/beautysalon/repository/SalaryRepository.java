package com.beautysalon.repository;

import com.beautysalon.entity.Master;
import com.beautysalon.entity.Salary;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface SalaryRepository extends JpaRepository<Salary, Long> {
        List<Salary> findAllByOrderByPeriodDesc();
    List<Salary> findAllByOrderByIdDesc();
    List<Salary> findByPeriodContaining(String name);

    @Query("SELECT s.master.fullName, SUM(s.total) FROM Salary s GROUP BY s.master.fullName")
    List<Object[]> totalByMaster();

    @Query("SELECT s.master.fullName, SUM(s.total) FROM Salary s WHERE s.period = :period " +
            "GROUP BY s.master.fullName")
    List<Object[]> totalByMasterPeriod(@Param("period") String period);

    @Query("SELECT s.master.fullName, SUM(s.total) FROM Salary s " +
            "WHERE s.period >= :fromPeriod AND s.period <= :toPeriod " +
            "GROUP BY s.master.fullName ORDER BY SUM(s.total) DESC")
    List<Object[]> totalByMasterBetween(@Param("fromPeriod") String fromPeriod,
                                        @Param("toPeriod") String toPeriod);

    Optional<Salary> findFirstByMasterAndPeriodAndPaidAtIsNull(Master master, String period);
    boolean existsByMasterAndPeriodAndPaidAtIsNotNull(Master master, String period);
}

package com.beautysalon.repository;

import com.beautysalon.entity.Master;
import com.beautysalon.entity.Salary;
import com.beautysalon.entity.Staff;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

public interface SalaryRepository extends JpaRepository<Salary, Long> {

    List<Salary> findAllByOrderByPeriodDesc();
    List<Salary> findAllByOrderByIdDesc();
    List<Salary> findByPeriodContaining(String name);

    @Query("SELECT COALESCE(m.fullName, st.fullName), SUM(s.total) FROM Salary s " +
            "LEFT JOIN s.master m LEFT JOIN s.staff st " +
            "GROUP BY COALESCE(m.fullName, st.fullName)")
    List<Object[]> totalByMaster();

    @Query("SELECT COALESCE(m.fullName, st.fullName), SUM(s.total) FROM Salary s " +
            "LEFT JOIN s.master m LEFT JOIN s.staff st " +
            "WHERE s.period = :period GROUP BY COALESCE(m.fullName, st.fullName)")
    List<Object[]> totalByMasterPeriod(@Param("period") String period);

    @Query("SELECT COALESCE(m.fullName, st.fullName), SUM(s.total) FROM Salary s " +
            "LEFT JOIN s.master m LEFT JOIN s.staff st " +
            "WHERE s.period >= :fromPeriod AND s.period <= :toPeriod " +
            "GROUP BY COALESCE(m.fullName, st.fullName) ORDER BY SUM(s.total) DESC")
    List<Object[]> totalByMasterBetween(@Param("fromPeriod") String fromPeriod,
                                        @Param("toPeriod") String toPeriod);

    @Query("SELECT SUM(s.total) FROM Salary s WHERE s.period >= :fromPeriod AND s.period <= :toPeriod")
    BigDecimal sumTotalBetween(@Param("fromPeriod") String fromPeriod,
                               @Param("toPeriod") String toPeriod);

    @Query("SELECT s.period, SUM(s.paidAmount) FROM Salary s " +
            "WHERE s.paidAmount > 0 GROUP BY s.period ORDER BY s.period DESC")
    List<Object[]> sumPaidByPeriod();

    @Query("SELECT COALESCE(SUM(s.paidAmount), 0) FROM Salary s WHERE s.period >= :fromPeriod AND s.period <= :toPeriod")
    BigDecimal sumPaidBetween(@Param("fromPeriod") String fromPeriod,
                              @Param("toPeriod") String toPeriod);

    @Query("SELECT COALESCE(SUM(s.ndflAmount), 0) FROM Salary s " +
            "WHERE s.paidAmount > 0 AND s.period >= :fromPeriod AND s.period <= :toPeriod")
    BigDecimal sumNdflBetween(@Param("fromPeriod") String fromPeriod,
                              @Param("toPeriod") String toPeriod);

    Optional<Salary> findByMasterAndPeriod(Master master, String period);
    Optional<Salary> findByStaffAndPeriod(Staff staff, String period);
}
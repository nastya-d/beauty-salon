package com.beautysalon.repository;

import com.beautysalon.entity.Payment;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.List;

public interface PaymentRepository extends JpaRepository<Payment, Long> {
    @Query("SELECT YEAR(p.paidAt), MONTH(p.paidAt), SUM(p.amount) " +
            "FROM Payment p GROUP BY YEAR(p.paidAt), MONTH(p.paidAt) " +
            "ORDER BY YEAR(p.paidAt), MONTH(p.paidAt)")
    List<Object[]> sumAmountByMonth();

    @Query("SELECT YEAR(p.paidAt), MONTH(p.paidAt), SUM(p.amount) " +
            "FROM Payment p WHERE p.paidAt >= :from AND p.paidAt < :to " +
            "GROUP BY YEAR(p.paidAt), MONTH(p.paidAt) " +
            "ORDER BY YEAR(p.paidAt), MONTH(p.paidAt)")
    List<Object[]> sumAmountByMonthBetween(@Param("from") LocalDateTime from,
                                           @Param("to") LocalDateTime to);
}
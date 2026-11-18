package com.beautysalon.repository;

import com.beautysalon.entity.Expense;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public interface ExpenseRepository extends JpaRepository<Expense, Long> {
    List<Expense> findAllByOrderByExpDateDesc();
    List<Expense> findAllByOrderByIdDesc();
    List<Expense> findByCategoryContainingIgnoreCase(String name);

    boolean existsByRecurringIdAndRecurringPeriod(Long recurringId, String recurringPeriod);

    @Query("SELECT DISTINCT e.category FROM Expense e ORDER BY e.category")
    List<String> findDistinctCategories();

    @Query("SELECT COALESCE(SUM(e.amount), 0) FROM Expense e WHERE e.expDate >= :from AND e.expDate < :to")
    BigDecimal sumAmountBetween(@Param("from") LocalDate from, @Param("to") LocalDate to);

    @Query("SELECT e.category, SUM(e.amount) FROM Expense e GROUP BY e.category")
    List<Object[]> sumAmountByCategory();

    @Query("SELECT e.category, SUM(e.amount) FROM Expense e " +
            "WHERE e.expDate >= :from AND e.expDate < :to GROUP BY e.category")
    List<Object[]> sumAmountByCategoryBetween(@Param("from") LocalDate from, @Param("to") LocalDate to);
}
package com.beautysalon.repository;

import com.beautysalon.entity.Expense;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ExpenseRepository extends JpaRepository<Expense, Long> {

    List<Expense> findAllByOrderByExpDateDesc();   // свежие сверху
}

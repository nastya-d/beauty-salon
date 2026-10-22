package com.beautysalon.controller;

import com.beautysalon.repository.ExpenseRepository;
import com.beautysalon.repository.PaymentRepository;
import com.beautysalon.repository.SalaryRepository;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController   // = @Controller, где каждый метод отдаёт данные, а не HTML
public class ReportApiController {

    private final PaymentRepository paymentRepository;
    private final ExpenseRepository expenseRepository;
    private final SalaryRepository salaryRepository;

    public ReportApiController(PaymentRepository paymentRepository,
                               ExpenseRepository expenseRepository,
                               SalaryRepository salaryRepository) {
        this.paymentRepository = paymentRepository;
        this.expenseRepository = expenseRepository;
        this.salaryRepository = salaryRepository;
    }

    @GetMapping("/api/reports/income-by-month")
    public List<Object[]> incomeByMonth() {
        return paymentRepository.sumAmountByMonth();
    }

    @GetMapping("/api/reports/expenses-by-category")
    public List<Object[]> expensesByCategory() {
        return expenseRepository.sumAmountByCategory();
    }

    @GetMapping("/api/reports/salaries-by-master")
    public List<Object[]> salariesByMaster() {
        return salaryRepository.totalByMaster();
    }
}
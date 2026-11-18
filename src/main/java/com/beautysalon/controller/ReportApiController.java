package com.beautysalon.controller;

import com.beautysalon.repository.ExpenseRepository;
import com.beautysalon.repository.PaymentRepository;
import com.beautysalon.repository.SalaryRepository;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.List;

@RestController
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

    // доход: всегда последние 6 месяцев, фильтр не влияет
    @GetMapping("/api/reports/income-by-month")
    public List<Object[]> incomeByMonth() {
        YearMonth now = YearMonth.now();
        LocalDateTime from = now.minusMonths(5).atDay(1).atStartOfDay();
        LocalDateTime to = now.plusMonths(1).atDay(1).atStartOfDay();
        return paymentRepository.sumAmountByMonthBetween(from, to);
    }

    // расходы: категории из expenses + зарплаты мастеров одной строкой
    @GetMapping("/api/reports/expenses-by-category")
    public List<Object[]> expensesByCategory(@RequestParam(required = false) String month) {
        YearMonth now = YearMonth.now();
        YearMonth first;
        YearMonth last;
        if (month == null || month.isBlank()) {
            first = now.minusMonths(5);
            last = now;
        } else {
            first = YearMonth.parse(month);
            last = first;
        }

        List<Object[]> rows = new ArrayList<>(
                expenseRepository.sumAmountByCategoryBetween(first.atDay(1), last.plusMonths(1).atDay(1)));

        BigDecimal salaries = salaryRepository.sumPaidBetween(first.toString(), last.toString());
        if (salaries != null && salaries.signum() > 0) {
            rows.add(new Object[]{"Зарплаты (выплачено)", salaries});
        }
        return rows;
    }

    // зарплаты: без месяца — за 6 месяцев, с месяцем — за выбранный
    @GetMapping("/api/reports/salaries-by-master")
    public List<Object[]> salariesByMaster(@RequestParam(required = false) String month) {
        YearMonth now = YearMonth.now();
        if (month == null || month.isBlank()) {
            return salaryRepository.totalByMasterBetween(now.minusMonths(5).toString(), now.toString());
        }
        return salaryRepository.totalByMasterBetween(month, month);
    }
}
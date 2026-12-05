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
import java.time.format.DateTimeParseException;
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

    // доход: всегда последние 6 месяцев
    @GetMapping("/api/reports/income-by-month")
    public List<Object[]> incomeByMonth() {
        YearMonth now = YearMonth.now();
        LocalDateTime from = now.minusMonths(5).atDay(1).atStartOfDay();
        LocalDateTime to = now.plusMonths(1).atDay(1).atStartOfDay();
        return paymentRepository.sumAmountByMonthBetween(from, to);
    }

    // расходы: категории из expenses + выплаченные зарплаты + НДФЛ 13% + НДС 22%
    @GetMapping("/api/reports/expenses-by-category")
    public List<Object[]> expensesByCategory(@RequestParam(required = false) String month) {
        YearMonth[] range = range(month);
        YearMonth first = range[0];
        YearMonth last = range[1];

        List<Object[]> rows = new ArrayList<>(
                expenseRepository.sumAmountByCategoryBetween(first.atDay(1), last.plusMonths(1).atDay(1)));

        BigDecimal salaries = salaryRepository.sumPaidBetween(first.toString(), last.toString());
        if (salaries != null && salaries.signum() > 0) {
            rows.add(new Object[]{"Зарплаты (на руки)", salaries});
        }
        BigDecimal ndfl = salaryRepository.sumNdflBetween(first.toString(), last.toString());
        if (ndfl != null && ndfl.signum() > 0) {
            rows.add(new Object[]{"НДФЛ (13%)", ndfl});
        }
        BigDecimal vat = paymentRepository.sumVatBetween(
                first.atDay(1).atStartOfDay(),
                last.plusMonths(1).atDay(1).atStartOfDay());
        if (vat != null && vat.signum() > 0) {
            rows.add(new Object[]{"НДС (22%)", vat});
        }
        return rows;
    }

    // начисленные зарплаты по сотрудникам: без месяца за 6 месяцев, с месяцем за выбранный
    @GetMapping("/api/reports/salaries-by-master")
    public List<Object[]> salariesByMaster(@RequestParam(required = false) String month) {
        YearMonth[] range = range(month);
        return salaryRepository.totalByMasterBetween(range[0].toString(), range[1].toString());
    }

    // возвращает {первый месяц, последний месяц}; при пустом или некорректном месяце — 6 месяцев
    private YearMonth[] range(String month) {
        YearMonth parsed = parseMonth(month);
        if (parsed == null) {
            YearMonth now = YearMonth.now();
            return new YearMonth[]{now.minusMonths(5), now};
        }
        return new YearMonth[]{parsed, parsed};
    }

    private YearMonth parseMonth(String month) {
        if (month == null || month.isBlank()) return null;
        try {
            return YearMonth.parse(month.trim());
        } catch (DateTimeParseException e) {
            return null;
        }
    }
}
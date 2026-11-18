package com.beautysalon.controller;

import com.beautysalon.enums.AppointmentStatus;
import com.beautysalon.repository.ExpenseRepository;
import com.beautysalon.repository.PaymentRepository;
import com.beautysalon.repository.SalaryRepository;
import com.beautysalon.service.RecurringExpenseService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.util.Comparator;
import java.util.List;

@Controller
public class ReportController {

    private final PaymentRepository paymentRepository;
    private final ExpenseRepository expenseRepository;
    private final SalaryRepository salaryRepository;
    private final RecurringExpenseService recurringService;

    public ReportController(PaymentRepository paymentRepository,
                            ExpenseRepository expenseRepository,
                            SalaryRepository salaryRepository,
                            RecurringExpenseService recurringService) {
        this.paymentRepository = paymentRepository;
        this.expenseRepository = expenseRepository;
        this.salaryRepository = salaryRepository;
        this.recurringService = recurringService;
    }

    @GetMapping("/reports")
    public String dashboard(@RequestParam(required = false) String month,
                            @RequestParam(defaultValue = "best") String sort,
                            Model model) {
        recurringService.generateDueExpenses();

        String normalizedSort = "worst".equalsIgnoreCase(sort) ? "worst" : "best";
        model.addAttribute("month", month);
        model.addAttribute("sort", normalizedSort);

        YearMonth now = YearMonth.now();
        YearMonth first;
        YearMonth last;
        List<Object[]> masters;
        List<Object[]> services;

        if (month == null || month.isBlank()) {
            first = now.minusMonths(5);
            last = now;
            masters = paymentRepository.topMasters(AppointmentStatus.cancelled);
            services = paymentRepository.topServices(AppointmentStatus.cancelled);
            model.addAttribute("periodLabel", "за последние 6 месяцев");
        } else {
            first = YearMonth.parse(month);
            last = first;
            LocalDateTime from = first.atDay(1).atStartOfDay();
            LocalDateTime to = last.plusMonths(1).atDay(1).atStartOfDay();
            masters = paymentRepository.topMastersBetween(AppointmentStatus.cancelled, from, to);
            services = paymentRepository.topServicesBetween(AppointmentStatus.cancelled, from, to);
            model.addAttribute("periodLabel", "за " + month);
        }

        // сводка по выручке, расходам и налогам за выбранный период
        LocalDateTime fromDt = first.atDay(1).atStartOfDay();
        LocalDateTime toDt = last.plusMonths(1).atDay(1).atStartOfDay();

        BigDecimal grossIncome = nz(paymentRepository.sumAmountBetween(fromDt, toDt));
        BigDecimal vatTotal = nz(paymentRepository.sumVatBetween(fromDt, toDt));
        BigDecimal netRevenue = grossIncome.subtract(vatTotal);

        BigDecimal expensesOnly = nz(expenseRepository.sumAmountBetween(first.atDay(1), last.plusMonths(1).atDay(1)));
        BigDecimal salariesPaid = nz(salaryRepository.sumPaidBetween(first.toString(), last.toString()));
        BigDecimal ndflTotal = nz(salaryRepository.sumNdflBetween(first.toString(), last.toString()));

        BigDecimal taxesTotal = vatTotal.add(ndflTotal);
        BigDecimal totalOutflow = expensesOnly.add(salariesPaid).add(taxesTotal);
        BigDecimal netProfit = grossIncome.subtract(totalOutflow);

        model.addAttribute("grossIncome", grossIncome);
        model.addAttribute("vatTotal", vatTotal);
        model.addAttribute("netRevenue", netRevenue);
        model.addAttribute("expensesOnly", expensesOnly);
        model.addAttribute("salariesPaid", salariesPaid);
        model.addAttribute("ndflTotal", ndflTotal);
        model.addAttribute("taxesTotal", taxesTotal);
        model.addAttribute("netProfit", netProfit);

        Comparator<Object[]> byRevenue = Comparator.comparing(r -> (BigDecimal) r[1]);
        if ("best".equals(normalizedSort)) {
            byRevenue = byRevenue.reversed();
        }

        model.addAttribute("topMasters", masters.stream().sorted(byRevenue).limit(5).toList());
        model.addAttribute("topServices", services.stream().sorted(byRevenue).limit(5).toList());
        return "reports";
    }

    private BigDecimal nz(BigDecimal v) {
        return v == null ? BigDecimal.ZERO : v;
    }
}
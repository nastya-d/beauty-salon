package com.beautysalon.controller;

import com.beautysalon.enums.AppointmentStatus;
import com.beautysalon.repository.ExpenseRepository;
import com.beautysalon.repository.PaymentRepository;
import com.beautysalon.repository.SalaryRepository;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.time.format.DateTimeParseException;
import java.time.format.TextStyle;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

@Controller
public class ReportController {

    private final PaymentRepository paymentRepository;
    private final ExpenseRepository expenseRepository;
    private final SalaryRepository salaryRepository;

    public ReportController(PaymentRepository paymentRepository,
                            ExpenseRepository expenseRepository,
                            SalaryRepository salaryRepository) {
        this.paymentRepository = paymentRepository;
        this.expenseRepository = expenseRepository;
        this.salaryRepository = salaryRepository;
    }

    @GetMapping("/reports")
    public String dashboard(@RequestParam(required = false) String month,
                            @RequestParam(defaultValue = "best") String sort,
                            Model model) {
        String normalizedSort = "worst".equalsIgnoreCase(sort) ? "worst" : "best";
        model.addAttribute("sort", normalizedSort);

        // период: выбранный месяц или последние 6 месяцев (если месяц пустой или некорректный)
        YearMonth parsed = parseMonth(month);
        YearMonth first;
        YearMonth last;
        if (parsed == null) {
            YearMonth now = YearMonth.now();
            first = now.minusMonths(5);
            last = now;
            model.addAttribute("month", "");
            model.addAttribute("periodLabel", "за последние 6 месяцев");
        } else {
            first = parsed;
            last = parsed;
            model.addAttribute("month", parsed.toString());
            model.addAttribute("periodLabel", "за " + formatMonth(parsed));
        }

        LocalDateTime fromDt = first.atDay(1).atStartOfDay();
        LocalDateTime toDt = last.plusMonths(1).atDay(1).atStartOfDay();
        String fromPeriod = first.toString();
        String toPeriod = last.toString();

        // топ мастеров и услуг за тот же период, что и сводка
        List<Object[]> masters = paymentRepository.topMastersBetween(AppointmentStatus.cancelled, fromDt, toDt);
        List<Object[]> services = paymentRepository.topServicesBetween(AppointmentStatus.cancelled, fromDt, toDt);

        BigDecimal grossIncome = nz(paymentRepository.sumAmountBetween(fromDt, toDt));
        BigDecimal vatTotal = nz(paymentRepository.sumVatBetween(fromDt, toDt));
        BigDecimal netRevenue = grossIncome.subtract(vatTotal);

        BigDecimal expensesOnly = nz(expenseRepository.sumAmountBetween(first.atDay(1), last.plusMonths(1).atDay(1)));
        BigDecimal salariesPaid = nz(salaryRepository.sumPaidBetween(fromPeriod, toPeriod));
        BigDecimal ndflTotal = nz(salaryRepository.sumNdflBetween(fromPeriod, toPeriod));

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

    private YearMonth parseMonth(String month) {
        if (month == null || month.isBlank()) return null;
        try {
            return YearMonth.parse(month.trim());
        } catch (DateTimeParseException e) {
            return null;
        }
    }

    // «ноябрь 2026» вместо «2026-11»
    private String formatMonth(YearMonth ym) {
        Locale ru = Locale.of("ru");
        String name = ym.getMonth().getDisplayName(TextStyle.FULL_STANDALONE, ru);
        return name.substring(0, 1).toUpperCase(ru) + name.substring(1) + " " + ym.getYear();
    }

    private BigDecimal nz(BigDecimal v) {
        return v == null ? BigDecimal.ZERO : v;
    }
}
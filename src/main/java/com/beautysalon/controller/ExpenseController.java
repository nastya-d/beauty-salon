package com.beautysalon.controller;

import com.beautysalon.entity.Expense;
import com.beautysalon.repository.ExpenseRepository;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.time.LocalDate;

@Controller
public class ExpenseController {

    private final ExpenseRepository expenseRepository;

    public ExpenseController(ExpenseRepository expenseRepository) {
        this.expenseRepository = expenseRepository;
    }

    @GetMapping("/expenses")
    public String list(Model model) {
        model.addAttribute("expenses", expenseRepository.findAllByOrderByExpDateDesc());
        return "expenses";
    }

    @GetMapping("/expenses/new")
    public String form() {
        return "expenses-form";
    }

    @PostMapping("/expenses")
    public String create(@RequestParam String category,
                         @RequestParam BigDecimal amount,
                         @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate expDate,
                         @RequestParam(required = false) String comment,
                         Model model) {
        // ромб из BPMN №7: проверка корректности данных
        if (category.isBlank() || amount.compareTo(BigDecimal.ZERO) <= 0) {
            model.addAttribute("error",
                    "Проверьте данные: категория обязательна, сумма должна быть больше нуля");
            return "expenses-form";
        }

        Expense expense = new Expense();
        expense.setCategory(category);
        expense.setAmount(amount);
        expense.setExpDate(expDate);
        expense.setComment(comment == null || comment.isBlank() ? null : comment);
        expenseRepository.save(expense);

        return "redirect:/expenses";
    }
}
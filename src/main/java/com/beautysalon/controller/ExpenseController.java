package com.beautysalon.controller;

import com.beautysalon.entity.Expense;
import com.beautysalon.repository.ExpenseRepository;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

@Controller
public class ExpenseController {

    private final ExpenseRepository expenseRepository;

    public ExpenseController(ExpenseRepository expenseRepository) {
        this.expenseRepository = expenseRepository;
    }

    @GetMapping("/expenses")
    public String expensesPage(@RequestParam(required = false) String search, Model model) {
        List<Expense> expenses = (search == null || search.isBlank())
                ? expenseRepository.findAll()
                : expenseRepository.findByCategoryContainingIgnoreCase(search);
        model.addAttribute("expenses", expenseRepository.findAllByOrderByIdDesc());
        model.addAttribute("search", search);
        return "expenses";
    }

    @GetMapping("/expenses/new")
    public String form() {
        return "expense-form";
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
            return "expense-form";
        }

        Expense expense = new Expense();
        expense.setCategory(category);
        expense.setAmount(amount);
        expense.setExpDate(expDate);
        expense.setComment(comment == null || comment.isBlank() ? null : comment);
        expenseRepository.save(expense);

        return "redirect:/expenses";
    }

    @GetMapping("/expenses/{id}/edit")
    public String editExpenseForm(@PathVariable Long id, Model model) {
        model.addAttribute("expense", expenseRepository.findById(id).orElseThrow());
        return "expense-form";
    }

    @PostMapping("/expenses/{id}/edit")
    public String updateExpense(@PathVariable Long id, @RequestParam String category,
                                @RequestParam BigDecimal amount,
                                @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate expDate,
                                @RequestParam(required = false) String comment) {
        Expense e = expenseRepository.findById(id).orElseThrow();
        e.setCategory(category); e.setAmount(amount); e.setExpDate(expDate);
        e.setComment(comment == null || comment.isBlank() ? null : comment);
        expenseRepository.save(e);
        return "redirect:/expenses";
    }

    @PostMapping("/expenses/{id}/delete")
    public String deleteExpense(@PathVariable Long id) {
        expenseRepository.deleteById(id);
        return "redirect:/expenses";
    }
}
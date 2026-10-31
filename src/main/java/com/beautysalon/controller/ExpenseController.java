package com.beautysalon.controller;

import com.beautysalon.entity.Expense;
import com.beautysalon.repository.ExpenseRepository;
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
    public String expensesPage(Model model) {
        model.addAttribute("expenses", expenseRepository.findAllByOrderByExpDateDesc());
        return "expenses";
    }

    @GetMapping("/expenses/new")
    public String newForm(Model model) {
        model.addAttribute("expense", new Expense());
        return "expense-form";
    }

    @PostMapping("/expenses")
    public String create(@RequestParam String category,
                         @RequestParam String amount,
                         @RequestParam String expDate,
                         @RequestParam(required = false) String comment,
                         Model model) {
        Expense e = new Expense();
        fillFromForm(e, category, amount, expDate, comment);
        String error = validate(category, amount, expDate);
        if (error != null) {
            model.addAttribute("expense", e);
            model.addAttribute("error", error);
            return "expense-form";
        }
        e.setAmount(parseAmount(amount));
        e.setExpDate(parseDate(expDate));
        expenseRepository.save(e);
        return "redirect:/expenses";
    }

    @GetMapping("/expenses/{id}/edit")
    public String editForm(@PathVariable Long id, Model model) {
        model.addAttribute("expense", expenseRepository.findById(id).orElseThrow());
        return "expense-form";
    }

    @PostMapping("/expenses/{id}/edit")
    public String update(@PathVariable Long id,
                         @RequestParam String category,
                         @RequestParam String amount,
                         @RequestParam String expDate,
                         @RequestParam(required = false) String comment,
                         Model model) {
        Expense e = new Expense();
        e.setId(id);
        fillFromForm(e, category, amount, expDate, comment);
        String error = validate(category, amount, expDate);
        if (error != null) {
            model.addAttribute("expense", e);
            model.addAttribute("error", error);
            return "expense-form";
        }
        Expense existing = expenseRepository.findById(id).orElseThrow();
        existing.setCategory(category.trim());
        existing.setAmount(parseAmount(amount));
        existing.setExpDate(parseDate(expDate));
        existing.setComment(blankToNull(comment));
        expenseRepository.save(existing);
        return "redirect:/expenses";
    }

    @PostMapping("/expenses/{id}/delete")
    public String deleteExpense(@PathVariable Long id) {
        expenseRepository.deleteById(id);
        return "redirect:/expenses";
    }

    private String validate(String category, String amount, String expDate) {
        if (category == null || category.isBlank()) return "Укажите категорию";
        BigDecimal sum = parseAmount(amount);
        if (sum == null || sum.compareTo(BigDecimal.ZERO) <= 0) return "Сумма должна быть больше нуля";
        LocalDate d = parseDate(expDate);
        if (d == null) return "Укажите корректную дату";
        if (d.isAfter(LocalDate.now()) || d.isBefore(LocalDate.of(2000, 1, 1)))
            return "Дата расхода должна быть между 2000 годом и сегодняшним днём";
        return null;
    }

    // заполняем объект тем, что ввёл пользователь, чтобы форма не теряла данные при ошибке
    private void fillFromForm(Expense e, String category, String amount, String expDate, String comment) {
        e.setCategory(category == null ? null : category.trim());
        e.setAmount(parseAmount(amount));
        e.setExpDate(parseDate(expDate));
        e.setComment(blankToNull(comment));
    }

    private BigDecimal parseAmount(String s) {
        try {
            return new BigDecimal(s.trim().replace(',', '.'));
        } catch (Exception ex) {
            return null;
        }
    }

    private LocalDate parseDate(String s) {
        try {
            return LocalDate.parse(s.trim());
        } catch (Exception ex) {
            return null;
        }
    }

    private String blankToNull(String s) {
        return (s == null || s.isBlank()) ? null : s.trim();
    }
}
package com.beautysalon.controller;

import com.beautysalon.entity.Salary;
import com.beautysalon.repository.MasterRepository;
import com.beautysalon.repository.SalaryRepository;
import com.beautysalon.repository.StaffRepository;
import com.beautysalon.service.SalaryService;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

@Controller
public class SalaryController {

    private final SalaryRepository salaryRepository;
    private final MasterRepository masterRepository;
    private final StaffRepository staffRepository;
    private final SalaryService salaryService;

    public SalaryController(SalaryRepository salaryRepository,
                            MasterRepository masterRepository,
                            StaffRepository staffRepository,
                            SalaryService salaryService) {
        this.salaryRepository = salaryRepository;
        this.masterRepository = masterRepository;
        this.staffRepository = staffRepository;
        this.salaryService = salaryService;
    }

    @GetMapping("/salaries")
    public String salariesPage(Model model) {
        List<Salary> list = new ArrayList<>(salaryRepository.findAllByOrderByIdDesc());
        list.sort(Comparator.comparing(s -> s.getPaidAt() != null));
        model.addAttribute("salaries", list);
        return "salaries";
    }

    @GetMapping("/salaries/new")
    public String form(Model model) {
        fillForm(model);
        return "salary-form";
    }

    // person = "m:<id мастера>" или "s:<id сотрудника>"
    @PostMapping("/salaries/calculate")
    public String calculate(@RequestParam String person,
                            @RequestParam String period,
                            @RequestParam(required = false) String bonusPercent,
                            Model model) {
        String error;
        try {
            YearMonth.parse(period);
            if (person.startsWith("m:")) {
                salaryService.calculateMaster(period, Long.parseLong(person.substring(2)));
            } else if (person.startsWith("s:")) {
                salaryService.calculateStaff(period, Long.parseLong(person.substring(2)),
                        parsePercent(bonusPercent));
            } else {
                throw new IllegalArgumentException("Выберите сотрудника");
            }
            return "redirect:/salaries";
        } catch (DateTimeParseException e) {
            error = "Укажите месяц";
        } catch (IllegalStateException | IllegalArgumentException e) {
            error = e.getMessage();
        }
        model.addAttribute("error", error);
        fillForm(model);
        return "salary-form";
    }

    @PreAuthorize("hasRole('DIRECTOR')")
    @PostMapping("/salaries/{id}/pay")
    public String pay(@PathVariable Long id) {
        Salary salary = salaryRepository.findById(id).orElseThrow();
        if (salary.getPaidAt() == null) {
            salary.setPaidAt(LocalDateTime.now());
            salaryRepository.save(salary);
        }
        return "redirect:/salaries";
    }

    @PostMapping("/salaries/{id}/recalculate")
    public String recalculate(@PathVariable Long id, RedirectAttributes ra) {
        try {
            salaryService.recalculate(id);
        } catch (IllegalStateException e) {
            ra.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/salaries";
    }

    @PostMapping("/salaries/{id}/delete")
    public String deleteSalary(@PathVariable Long id) {
        Salary s = salaryRepository.findById(id).orElseThrow();
        if (s.getPaidAt() == null) {
            salaryRepository.delete(s);
        }
        return "redirect:/salaries";
    }

    private BigDecimal parsePercent(String s) {
        if (s == null || s.isBlank()) {
            throw new IllegalArgumentException("Укажите процент премии");
        }
        BigDecimal v = new BigDecimal(s.trim().replace(',', '.'));
        if (v.signum() < 0 || v.compareTo(BigDecimal.valueOf(500)) > 0) {
            throw new IllegalArgumentException("Процент премии: от 0 до 500");
        }
        return v;
    }

    private void fillForm(Model model) {
        model.addAttribute("masters", masterRepository.findAll());
        model.addAttribute("staff", staffRepository.findByIsActiveTrue());
    }
}
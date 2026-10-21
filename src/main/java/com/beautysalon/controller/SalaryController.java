package com.beautysalon.controller;

import com.beautysalon.entity.Salary;
import com.beautysalon.repository.MasterRepository;
import com.beautysalon.repository.SalaryRepository;
import com.beautysalon.service.SalaryService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.time.LocalDateTime;

@Controller
public class SalaryController {

    private final SalaryRepository salaryRepository;
    private final MasterRepository masterRepository;
    private final SalaryService salaryService;

    public SalaryController(SalaryRepository salaryRepository,
                            MasterRepository masterRepository,
                            SalaryService salaryService) {
        this.salaryRepository = salaryRepository;
        this.masterRepository = masterRepository;
        this.salaryService = salaryService;
    }

    @GetMapping("/salaries")
    public String list(Model model) {
        model.addAttribute("salaries", salaryRepository.findAllByOrderByPeriodDesc());
        return "salaries";
    }

    @GetMapping("/salaries/new")
    public String form(Model model) {
        model.addAttribute("masters", masterRepository.findAll());
        return "salary-form";
    }

    @PostMapping("/salaries/calculate")
    public String calculate(@RequestParam Long masterId,
                            @RequestParam String period,
                            Model model) {
        try {
            salaryService.calculate(period, masterId);
            return "redirect:/salaries";
        } catch (IllegalStateException e) {
            model.addAttribute("error", e.getMessage());
            model.addAttribute("masters", masterRepository.findAll());
            return "salary-form";
        }
    }

    @PostMapping("/salaries/{id}/pay")   // BPMN №6: выплата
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
}
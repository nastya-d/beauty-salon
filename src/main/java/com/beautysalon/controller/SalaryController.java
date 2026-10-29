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
import java.util.Comparator;
import java.util.List;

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
    public String salariesPage(Model model) {
        List<Salary> list = salaryRepository.findAllByOrderByIdDesc();
        list.sort(Comparator.comparing(s -> s.getPaidAt() != null));
        model.addAttribute("salaries", list);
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

    @PostMapping("/salaries/{id}/delete")
    public String deleteSalary(@PathVariable Long id) {
        Salary s = salaryRepository.findById(id).orElseThrow();
        if (s.getPaidAt() == null) {
            salaryRepository.delete(s);
        }
        return "redirect:/salaries";
    }
}
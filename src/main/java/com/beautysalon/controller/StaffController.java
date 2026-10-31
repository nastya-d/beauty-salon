package com.beautysalon.controller;

import com.beautysalon.entity.Staff;
import com.beautysalon.entity.User;
import com.beautysalon.repository.StaffRepository;
import com.beautysalon.repository.UserRepository;
import com.beautysalon.util.Validators;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;

@Controller
@RequestMapping("/staff")
public class StaffController {

    private final StaffRepository staffRepository;
    private final UserRepository userRepository;

    public StaffController(StaffRepository staffRepository, UserRepository userRepository) {
        this.staffRepository = staffRepository;
        this.userRepository = userRepository;
    }

    @GetMapping
    public String list(Model model) {
        model.addAttribute("staff", staffRepository.findAllByOrderByIdDesc());
        return "staff";
    }

    @GetMapping("/new")
    public String newForm(Model model) {
        Staff s = new Staff();
        s.setHiredDate(LocalDate.now());
        model.addAttribute("formStaff", s);
        fillUsers(model);
        return "staff-form";
    }

    @PostMapping
    public String create(@RequestParam String fullName,
                         @RequestParam String jobTitle,
                         @RequestParam String baseSalary,
                         @RequestParam(required = false) String phone,
                         @RequestParam(required = false) String email,
                         @RequestParam String hiredDate,
                         @RequestParam(required = false) Long userId,
                         Model model) {
        Staff s = new Staff();
        String error = fill(s, fullName, jobTitle, baseSalary, phone, email, hiredDate, userId);
        if (error != null) {
            model.addAttribute("error", error);
            model.addAttribute("formStaff", s);
            fillUsers(model);
            return "staff-form";
        }
        s.setActive(true);
        staffRepository.save(s);
        return "redirect:/staff";
    }

    @GetMapping("/{id}/edit")
    public String editForm(@PathVariable Long id, Model model) {
        model.addAttribute("formStaff", staffRepository.findById(id).orElseThrow());
        fillUsers(model);
        return "staff-form";
    }

    @PostMapping("/{id}/edit")
    public String update(@PathVariable Long id,
                         @RequestParam String fullName,
                         @RequestParam String jobTitle,
                         @RequestParam String baseSalary,
                         @RequestParam(required = false) String phone,
                         @RequestParam(required = false) String email,
                         @RequestParam String hiredDate,
                         @RequestParam(required = false) Long userId,
                         @RequestParam(defaultValue = "false") boolean active,
                         Model model) {
        Staff shown = new Staff();
        shown.setId(id);
        String error = fill(shown, fullName, jobTitle, baseSalary, phone, email, hiredDate, userId);
        shown.setActive(active);
        if (error != null) {
            model.addAttribute("error", error);
            model.addAttribute("formStaff", shown);
            fillUsers(model);
            return "staff-form";
        }
        Staff s = staffRepository.findById(id).orElseThrow();
        s.setFullName(shown.getFullName());
        s.setJobTitle(shown.getJobTitle());
        s.setBaseSalary(shown.getBaseSalary());
        s.setPhone(shown.getPhone());
        s.setEmail(shown.getEmail());
        s.setHiredDate(shown.getHiredDate());
        s.setUser(shown.getUser());
        s.setActive(active);
        staffRepository.save(s);
        return "redirect:/staff";
    }

    // заполняет объект из формы; возвращает текст ошибки или null
    private String fill(Staff s, String fullName, String jobTitle, String baseSalary,
                        String phone, String email, String hiredDate, Long userId) {
        s.setFullName(blankToNull(fullName));
        s.setJobTitle(blankToNull(jobTitle));
        s.setPhone(blankToNull(phone));
        s.setEmail(blankToNull(email));
        s.setUser(userId == null ? null : userRepository.findById(userId).orElse(null));

        if (s.getFullName() == null) return "Укажите ФИО";
        if (s.getJobTitle() == null) return "Укажите должность";

        Integer base = parseInt(baseSalary);
        if (base == null || base < 0) return "Оклад: целое неотрицательное число";
        s.setBaseSalary(base);

        LocalDate d = parseDate(hiredDate);
        if (d == null) return "Укажите дату найма";
        s.setHiredDate(d);

        String phoneError = Validators.checkPhone(phone);
        if (phoneError != null) return phoneError;
        return Validators.checkEmail(email);
    }

    private void fillUsers(Model model) {
        model.addAttribute("users", userRepository.findAll());
    }

    private Integer parseInt(String s) {
        try {
            return Integer.parseInt(s.trim());
        } catch (Exception e) {
            return null;
        }
    }

    private LocalDate parseDate(String s) {
        try {
            return LocalDate.parse(s.trim());
        } catch (Exception e) {
            return null;
        }
    }

    private String blankToNull(String s) {
        return (s == null || s.isBlank()) ? null : s.trim();
    }
}

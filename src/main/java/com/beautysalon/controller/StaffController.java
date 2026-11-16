package com.beautysalon.controller;

import com.beautysalon.entity.Master;
import com.beautysalon.entity.Staff;
import com.beautysalon.repository.StaffRepository;
import com.beautysalon.repository.UserRepository;
import com.beautysalon.service.MasterSyncService;
import com.beautysalon.util.Validators;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.Optional;

@Controller
@RequestMapping("/staff")
public class StaffController {

    private final StaffRepository staffRepository;
    private final UserRepository userRepository;
    private final MasterSyncService masterSync;

    public StaffController(StaffRepository staffRepository, UserRepository userRepository,
                           MasterSyncService masterSync) {
        this.staffRepository = staffRepository;
        this.userRepository = userRepository;
        this.masterSync = masterSync;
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
        fillForm(model, false, null);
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
                         @RequestParam(defaultValue = "false") boolean asMaster,
                         @RequestParam(required = false) String specialization,
                         Model model) {
        Staff s = new Staff();
        String error = fill(s, fullName, jobTitle, baseSalary, phone, email, hiredDate, userId);
        if (error == null) error = checkMaster(asMaster, s, specialization);
        if (error != null) {
            model.addAttribute("error", error);
            model.addAttribute("formStaff", s);
            fillForm(model, asMaster, specialization);
            return "staff-form";
        }
        s.setActive(true);
        staffRepository.save(s);
        masterSync.sync(s, asMaster, specialization);
        return "redirect:/staff";
    }

    @GetMapping("/{id}/edit")
    public String editForm(@PathVariable Long id, Model model) {
        Staff s = staffRepository.findById(id).orElseThrow();
        Optional<Master> m = masterSync.findByStaff(id);
        model.addAttribute("formStaff", s);
        boolean isMaster = m.isPresent() && Boolean.TRUE.equals(m.get().getActive());
        fillForm(model, isMaster, m.map(Master::getSpecialization).orElse(null));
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
                         @RequestParam(defaultValue = "false") boolean asMaster,
                         @RequestParam(required = false) String specialization,
                         Model model) {
        Staff shown = new Staff();
        shown.setId(id);
        String error = fill(shown, fullName, jobTitle, baseSalary, phone, email, hiredDate, userId);
        if (error == null) error = checkMaster(asMaster, shown, specialization);
        shown.setActive(active);
        if (error != null) {
            model.addAttribute("error", error);
            model.addAttribute("formStaff", shown);
            fillForm(model, asMaster, specialization);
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
        masterSync.sync(s, asMaster, specialization);
        return "redirect:/staff";
    }

    private void fillForm(Model model, boolean isMaster, String specialization) {
        model.addAttribute("users", userRepository.findAll());
        model.addAttribute("isMaster", isMaster);
        model.addAttribute("specialization", specialization);
        model.addAttribute("procedureTypes", masterSync.procedureTypeNames());
    }

    private String checkMaster(boolean asMaster, Staff s, String specialization) {
        if (!asMaster) return null;
        if (s.getPhone() == null) return "Для мастера укажите телефон";
        if (blankToNull(specialization) == null) return "Для мастера укажите профиль (специализацию)";
        return null;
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
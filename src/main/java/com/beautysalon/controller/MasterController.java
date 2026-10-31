package com.beautysalon.controller;

import com.beautysalon.entity.Master;
import com.beautysalon.entity.ProcedureType;
import com.beautysalon.repository.MasterRepository;
import com.beautysalon.repository.ProcedureTypeRepository;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.regex.Pattern;

@Controller
public class MasterController {

    private static final Pattern PHONE = Pattern.compile("\\+?\\d{10,15}");

    private final MasterRepository masterRepository;
    private final ProcedureTypeRepository procedureTypeRepository;

    public MasterController(MasterRepository masterRepository,
                            ProcedureTypeRepository procedureTypeRepository) {
        this.masterRepository = masterRepository;
        this.procedureTypeRepository = procedureTypeRepository;
    }

    @GetMapping("/masters")
    public String mastersPage(Model model) {
        List<Master> active = masterRepository.findAllByOrderByIdDesc().stream()
                .filter(Master::getActive)
                .toList();
        model.addAttribute("masters", active);
        return "masters";
    }

    @GetMapping("/masters/new")
    public String newForm(Model model) {
        model.addAttribute("master", new Master());
        return "master-form";
    }

    @PostMapping("/masters")
    public String create(@ModelAttribute("master") Master master, BindingResult br, Model model) {
        String error = validate(master, br);
        if (error != null) {
            model.addAttribute("error", error);
            return "master-form";
        }
        normalize(master);
        ensureProcedureType(master.getSpecialization());
        masterRepository.save(master);
        return "redirect:/masters";
    }

    @GetMapping("/masters/{id}/edit")
    public String editForm(@PathVariable Long id, Model model) {
        model.addAttribute("master", masterRepository.findById(id).orElseThrow());
        return "master-form";
    }

    @PostMapping("/masters/{id}/edit")
    public String update(@PathVariable Long id, @ModelAttribute("master") Master form,
                         BindingResult br, Model model) {
        form.setId(id);
        String error = validate(form, br);
        if (error != null) {
            model.addAttribute("error", error);
            return "master-form";
        }
        normalize(form);
        Master existing = masterRepository.findById(id).orElseThrow();
        existing.setFullName(form.getFullName());
        existing.setPhone(form.getPhone());
        existing.setSpecialization(form.getSpecialization());
        existing.setHiredDate(form.getHiredDate());
        existing.setBaseSalary(form.getBaseSalary());
        ensureProcedureType(form.getSpecialization());
        masterRepository.save(existing);
        return "redirect:/masters";
    }

    @PostMapping("/masters/{id}/delete")
    public String deactivate(@PathVariable Long id) {
        Master m = masterRepository.findById(id).orElseThrow();
        m.setActive(false);
        masterRepository.save(m);
        return "redirect:/masters";
    }

    private String validate(Master m, BindingResult br) {
        if (br.hasErrors()) return "Проверьте формат полей: оклад — целое число, дата — ДД.ММ.ГГГГ";
        if (m.getFullName() == null || m.getFullName().isBlank()) return "Укажите ФИО";
        if (m.getPhone() == null || !PHONE.matcher(cleanPhone(m.getPhone())).matches())
            return "Телефон: 10–15 цифр, можно с + в начале";
        if (m.getSpecialization() == null || m.getSpecialization().isBlank())
            return "Укажите профиль (специализацию)";
        if (m.getHiredDate() == null) return "Укажите дату трудоустройства";
        if (m.getHiredDate().isAfter(LocalDate.now()) || m.getHiredDate().isBefore(LocalDate.of(1990, 1, 1)))
            return "Дата трудоустройства должна быть между 1990 годом и сегодняшним днём";
        if (m.getBaseSalary() == null || m.getBaseSalary() < 0)
            return "Оклад: целое неотрицательное число";
        return null;
    }

    private void normalize(Master m) {
        m.setFullName(m.getFullName().trim());
        m.setPhone(cleanPhone(m.getPhone()));
        m.setSpecialization(m.getSpecialization().trim());
    }

    // если типа процедуры с таким названием ещё нет, создаём его со ставкой 15 %
    private void ensureProcedureType(String name) {
        if (procedureTypeRepository.findByName(name).isEmpty()) {
            ProcedureType type = new ProcedureType();
            type.setName(name.trim());
            type.setPercentRate(new BigDecimal("15.00"));
            procedureTypeRepository.save(type);
        }
    }

    private String cleanPhone(String p) {
        return p == null ? "" : p.replaceAll("[\\s()\\-]", "");
    }
}
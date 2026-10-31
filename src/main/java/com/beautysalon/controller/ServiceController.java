package com.beautysalon.controller;

import com.beautysalon.entity.ProcedureType;
import com.beautysalon.entity.SalonService;
import com.beautysalon.repository.ProcedureTypeRepository;
import com.beautysalon.repository.ServiceRepository;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.Comparator;

@Controller
public class ServiceController {

    private final ServiceRepository serviceRepository;
    private final ProcedureTypeRepository procedureTypeRepository;

    public ServiceController(ServiceRepository serviceRepository,
                             ProcedureTypeRepository procedureTypeRepository) {
        this.serviceRepository = serviceRepository;
        this.procedureTypeRepository = procedureTypeRepository;
    }

    @GetMapping("/services")
    public String servicesPage(Model model) {
        model.addAttribute("services", serviceRepository.findByIsActiveTrue().stream()
                .sorted(Comparator.comparing(SalonService::getId).reversed())
                .toList());
        return "services";
    }

    @GetMapping("/services/new")
    public String newForm(Model model) {
        model.addAttribute("service", new SalonService());
        fillTypes(model);
        return "service-form";
    }

    @PostMapping("/services")
    public String create(@ModelAttribute("service") SalonService service, BindingResult br, Model model) {
        String error = validate(service, br);
        if (error != null) {
            model.addAttribute("error", error);
            fillTypes(model);
            return "service-form";
        }
        ProcedureType type = procedureTypeRepository.findById(service.getType().getId()).orElseThrow();
        service.setType(type);
        service.setName(service.getName().trim());
        if (service.getCategory() == null || service.getCategory().isBlank()) {
            service.setCategory(type.getName());
        }
        serviceRepository.save(service);
        return "redirect:/services";
    }

    @GetMapping("/services/{id}/edit")
    public String editForm(@PathVariable Long id, Model model) {
        model.addAttribute("service", serviceRepository.findById(id).orElseThrow());
        fillTypes(model);
        return "service-form";
    }

    @PostMapping("/services/{id}/edit")
    public String update(@PathVariable Long id, @ModelAttribute("service") SalonService form,
                         BindingResult br, Model model) {
        form.setId(id);
        String error = validate(form, br);
        if (error != null) {
            model.addAttribute("error", error);
            fillTypes(model);
            return "service-form";
        }
        ProcedureType type = procedureTypeRepository.findById(form.getType().getId()).orElseThrow();
        SalonService existing = serviceRepository.findById(id).orElseThrow();
        existing.setName(form.getName().trim());
        existing.setPrice(form.getPrice());
        existing.setDurationMin(form.getDurationMin());
        existing.setType(type);
        if (existing.getCategory() == null || existing.getCategory().isBlank()) {
            existing.setCategory(type.getName());
        }
        serviceRepository.save(existing);
        return "redirect:/services";
    }

    @PostMapping("/services/{id}/delete")
    public String deactivate(@PathVariable Long id) {
        SalonService s = serviceRepository.findById(id).orElseThrow();
        s.setActive(false);
        serviceRepository.save(s);
        return "redirect:/services";
    }

    private String validate(SalonService s, BindingResult br) {
        if (br.hasErrors()) return "Проверьте формат полей: цена и длительность — числа";
        if (s.getName() == null || s.getName().isBlank()) return "Укажите название услуги";
        if (s.getPrice() == null || s.getPrice().compareTo(BigDecimal.ZERO) <= 0)
            return "Цена должна быть больше нуля";
        if (s.getDurationMin() == null || s.getDurationMin() <= 0)
            return "Длительность должна быть больше нуля";
        if (s.getType() == null || s.getType().getId() == null) return "Выберите тип процедуры";
        return null;
    }

    private void fillTypes(Model model) {
        model.addAttribute("types", procedureTypeRepository.findAll());
    }
}
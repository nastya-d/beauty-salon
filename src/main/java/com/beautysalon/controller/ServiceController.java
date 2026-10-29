package com.beautysalon.controller;

import com.beautysalon.entity.SalonService;
import com.beautysalon.repository.ServiceRepository;
import com.beautysalon.repository.ProcedureTypeRepository;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@Controller
public class ServiceController {

    private final ServiceRepository serviceRepository;
    private final ProcedureTypeRepository procedureTypeRepository;

    public ServiceController(ServiceRepository servicesRepository, ProcedureTypeRepository procedureTypeRepository) {
        this.serviceRepository = servicesRepository;
        this.procedureTypeRepository = procedureTypeRepository;
    }

    @GetMapping("/services")
    public String servicesPage(@RequestParam(required = false) String search, Model model) {
        List<SalonService> services = (search == null || search.isBlank())
                ? serviceRepository.findByIsActiveTrue()
                : serviceRepository.findByNameContainingIgnoreCase(search);
        model.addAttribute("services", serviceRepository.findAllByOrderByIdDesc());
        model.addAttribute("search", search);
        return "services";
    }

    @GetMapping("/services/new")
    public String newServiceForm(Model model) {
        model.addAttribute("service", new SalonService());
        model.addAttribute("types", procedureTypeRepository.findAll());  // ← новый репозиторий
        return "service-form";
    }

    @PostMapping("/services")
    public String createService(@ModelAttribute SalonService service) {
        // если категория не заполнена вручную — берём название выбранного типа
        if (service.getCategory() == null || service.getCategory().isBlank()) {
            procedureTypeRepository.findById(service.getType().getId())
                    .ifPresent(type -> service.setCategory(type.getName()));
        }
        serviceRepository.save(service);
        return "redirect:/services";
    }

    @GetMapping("/services/{id}/edit")
    public String editServiceForm(@PathVariable Long id, Model model) {
        model.addAttribute("service", serviceRepository.findById(id).orElseThrow());
        model.addAttribute("types", procedureTypeRepository.findAll());
        return "service-form";
    }
    @PostMapping("/services/{id}/edit")
    public String updateService(@PathVariable Long id, @ModelAttribute SalonService form) {
        if (form.getCategory() == null || form.getCategory().isBlank()) {
            procedureTypeRepository.findById(form.getType().getId())
                    .ifPresent(type -> form.setCategory(type.getName()));
        }
        serviceRepository.save(form);
        return "redirect:/services";
    }

    @PostMapping("/services/{id}/delete")
    public String deactivateService(@PathVariable Long id) {
        SalonService c = serviceRepository.findById(id).orElseThrow();
        c.setActive(false);
        serviceRepository.save(c);
        return "redirect:/services";
    }
}

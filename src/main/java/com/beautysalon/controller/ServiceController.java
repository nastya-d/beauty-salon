package com.beautysalon.controller;

import com.beautysalon.entity.SalonService;
import com.beautysalon.repository.ServiceRepository;
import com.beautysalon.repository.ProcedureTypeRepository;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;

@Controller
public class ServiceController {

    private final ServiceRepository serviceRepository;
    private final ProcedureTypeRepository procedureTypeRepository;

    public ServiceController(ServiceRepository servicesRepository, ProcedureTypeRepository procedureTypeRepository) {
        this.serviceRepository = servicesRepository;
        this.procedureTypeRepository = procedureTypeRepository;
    }

    @GetMapping("/services")
    public String servicesPage(Model model) {
        model.addAttribute("services", serviceRepository.findAll());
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
}

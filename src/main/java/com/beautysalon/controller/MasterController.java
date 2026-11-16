package com.beautysalon.controller;

import com.beautysalon.entity.Master;
import com.beautysalon.repository.MasterRepository;
import com.beautysalon.service.MasterSyncService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@Controller
public class MasterController {

    private final MasterRepository masterRepository;
    private final MasterSyncService masterSync;

    public MasterController(MasterRepository masterRepository, MasterSyncService masterSync) {
        this.masterRepository = masterRepository;
        this.masterSync = masterSync;
    }

    @GetMapping("/masters")
    public String mastersPage(Model model) {
        List<Master> active = masterRepository.findAllByOrderByIdDesc().stream()
                .filter(Master::getActive)
                .toList();
        model.addAttribute("masters", active);
        return "masters";
    }

    @GetMapping("/masters/{id}/edit")
    public String editForm(@PathVariable Long id, Model model) {
        model.addAttribute("master", masterRepository.findById(id).orElseThrow());
        model.addAttribute("procedureTypes", masterSync.procedureTypeNames());
        return "master-form";
    }

    // администратор меняет только профиль; имя, телефон, оклад и активность ведутся в «Сотрудниках»
    @PostMapping("/masters/{id}/edit")
    public String update(@PathVariable Long id,
                         @RequestParam String specialization,
                         Model model) {
        Master m = masterRepository.findById(id).orElseThrow();
        String name = specialization == null ? "" : specialization.trim();
        if (name.isBlank()) {
            model.addAttribute("error", "Укажите профиль (специализацию)");
            model.addAttribute("master", m);
            model.addAttribute("procedureTypes", masterSync.procedureTypeNames());
            return "master-form";
        }
        m.setSpecialization(name);
        masterSync.ensureProcedureType(name);
        masterRepository.save(m);
        return "redirect:/masters";
    }
}
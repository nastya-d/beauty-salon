package com.beautysalon.controller;

import com.beautysalon.entity.Master;
import com.beautysalon.entity.ProcedureType;
import com.beautysalon.repository.MasterRepository;
import com.beautysalon.repository.ProcedureTypeRepository;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;

import java.math.BigDecimal;

@Controller
public class MasterController {

    private final MasterRepository masterRepository;
    private final ProcedureTypeRepository procedureTypeRepository;

    public MasterController(MasterRepository masterRepository, ProcedureTypeRepository procedureTypeRepository) {
        this.masterRepository = masterRepository;
        this.procedureTypeRepository = procedureTypeRepository;
    }

    @GetMapping("/masters")
    public String mastersPage(Model model) {
        model.addAttribute("masters", masterRepository.findAll());
        return "masters";
    }

    @GetMapping("/masters/new")
    public String newClientForm(Model model) {
        model.addAttribute("master", new Master());   // пустой объект для формы
        return "master-form";
    }

    @PostMapping("/masters")
    public String createMaster(@ModelAttribute Master master) {
        // если типа с таким именем ещё нет — создаём его автоматически
        if (procedureTypeRepository.findByName(master.getSpecialization()).isEmpty()) {
            ProcedureType newType = new ProcedureType();
            newType.setName(master.getSpecialization());
            newType.setPercentRate(new BigDecimal("15.00"));  // ставка по умолчанию
            procedureTypeRepository.save(newType);
        }
        masterRepository.save(master);
        return "redirect:/masters";
    }
}
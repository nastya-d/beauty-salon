package com.beautysalon.controller;

import com.beautysalon.entity.Master;
import com.beautysalon.entity.ProcedureType;
import com.beautysalon.repository.MasterRepository;
import com.beautysalon.repository.ProcedureTypeRepository;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.List;

@Controller
public class MasterController {

    private final MasterRepository masterRepository;
    private final ProcedureTypeRepository procedureTypeRepository;

    public MasterController(MasterRepository masterRepository, ProcedureTypeRepository procedureTypeRepository) {
        this.masterRepository = masterRepository;
        this.procedureTypeRepository = procedureTypeRepository;
    }

    @GetMapping("/masters")
    public String mastersPage(@RequestParam(required = false) String search, Model model) {
        List<Master> masters = (search == null || search.isBlank())
                ? masterRepository.findByIsActiveTrue()
                : masterRepository.findByFullNameContainingIgnoreCase(search);
        model.addAttribute("masters", masterRepository.findAllByOrderByIdDesc());
        model.addAttribute("search", search);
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

    @GetMapping("/masters/{id}/edit")
    public String editMasterForm(@PathVariable Long id, Model model) {
        model.addAttribute("master", masterRepository.findById(id).orElseThrow());
        return "master-form";
    }

    @PostMapping("/masters/{id}/edit")
    public String updateMaster(@PathVariable Long id, @ModelAttribute Master form) {
        form.setId(id);
        masterRepository.save(form);
        return "redirect:/masters";
    }

    @PostMapping("/masters/{id}/delete")
    public String deactivateMaster(@PathVariable Long id) {
        Master c = masterRepository.findById(id).orElseThrow();
        c.setActive(false);
        masterRepository.save(c);
        return "redirect:/masters";
    }
}
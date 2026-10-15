package com.beautysalon.controller;

import com.beautysalon.repository.MasterRepository;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
public class MasterController {

    private final MasterRepository masterRepository;

    public MasterController(MasterRepository masterRepository) {
        this.masterRepository = masterRepository;
    }

    @GetMapping("/masters")
    public String mastersPage(Model model) {
        model.addAttribute("masters", masterRepository.findAll());
        return "masters";
    }
}
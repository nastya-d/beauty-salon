package com.beautysalon.controller;

import com.beautysalon.repository.ClientRepository;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
public class ClientController {

    private final ClientRepository clientRepository;

    public ClientController(ClientRepository clientRepository) {
        this.clientRepository = clientRepository;
    }

    @GetMapping("/clients")   // отвечает на адрес http://localhost:8080/clients
    public String clientsPage(Model model) {
        model.addAttribute("clients", clientRepository.findAll());
        return "clients";     // имя HTML-шаблона
    }
}

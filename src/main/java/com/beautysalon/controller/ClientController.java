package com.beautysalon.controller;

import com.beautysalon.entity.Client;
import com.beautysalon.repository.ClientRepository;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;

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

    @GetMapping("/clients/new")
    public String newClientForm(Model model) {
        model.addAttribute("client", new Client());   // пустой объект для формы
        return "client-form";
    }

    @PostMapping("/clients")
    public String createClient(@ModelAttribute Client client) {
        clientRepository.save(client);                // ORM делает INSERT!
        return "redirect:/clients";                   // вернуться к списку
    }
}

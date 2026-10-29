package com.beautysalon.controller;

import com.beautysalon.entity.Client;
import com.beautysalon.repository.ClientRepository;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@Controller
public class ClientController {

    private final ClientRepository clientRepository;

    public ClientController(ClientRepository clientRepository) {
        this.clientRepository = clientRepository;
    }

    @GetMapping("/clients")
    public String clientsPage(@RequestParam(required = false) String search, Model model) {
        List<Client> clients = (search == null || search.isBlank())
                ? clientRepository.findByIsActiveTrue()
                : clientRepository.findByFullNameContainingIgnoreCaseAndIsActiveTrue(search);
        model.addAttribute("clients",  clientRepository.findAllByOrderByIdDesc());
        model.addAttribute("search", search);
        return "clients";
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

    @GetMapping("/clients/{id}/edit")
    public String editClientForm(@PathVariable Long id, Model model) {
        model.addAttribute("client", clientRepository.findById(id).orElseThrow());
        return "client-form";
    }

    @PostMapping("/clients/{id}/edit")
    public String updateClient(@PathVariable Long id, @ModelAttribute Client form) {
        form.setId(id);
        clientRepository.save(form);
        return "redirect:/clients";
    }

    @PostMapping("/clients/{id}/delete")
    public String deactivateClient(@PathVariable Long id) {
        Client c = clientRepository.findById(id).orElseThrow();
        c.setActive(false);
        clientRepository.save(c);
        return "redirect:/clients";
    }
}

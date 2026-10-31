package com.beautysalon.controller;

import com.beautysalon.entity.Client;
import com.beautysalon.repository.ClientRepository;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;
import java.util.regex.Pattern;

@Controller
public class ClientController {

    private static final Pattern PHONE = Pattern.compile("\\+?\\d{10,15}");
    private static final Pattern EMAIL = Pattern.compile("^[^@\\s]+@[^@\\s]+\\.[^@\\s]{2,}$");

    private final ClientRepository clientRepository;

    public ClientController(ClientRepository clientRepository) {
        this.clientRepository = clientRepository;
    }

    @GetMapping("/clients")
    public String clientsPage(Model model) {
        List<Client> active = clientRepository.findAllByOrderByIdDesc().stream()
                .filter(Client::getActive)
                .toList();
        model.addAttribute("clients", active);
        return "clients";
    }

    @GetMapping("/clients/new")
    public String newForm(Model model) {
        model.addAttribute("client", new Client());
        return "client-form";
    }

    @PostMapping("/clients")
    public String create(@ModelAttribute("client") Client client, BindingResult br, Model model) {
        String error = validate(client, br);
        if (error != null) {
            model.addAttribute("error", error);
            return "client-form";
        }
        normalize(client);
        clientRepository.save(client);
        return "redirect:/clients";
    }

    @GetMapping("/clients/{id}/edit")
    public String editForm(@PathVariable Long id, Model model) {
        model.addAttribute("client", clientRepository.findById(id).orElseThrow());
        return "client-form";
    }

    @PostMapping("/clients/{id}/edit")
    public String update(@PathVariable Long id, @ModelAttribute("client") Client form,
                         BindingResult br, Model model) {
        form.setId(id);
        String error = validate(form, br);
        if (error != null) {
            model.addAttribute("error", error);
            return "client-form";
        }
        normalize(form);
        Client existing = clientRepository.findById(id).orElseThrow();
        existing.setFullName(form.getFullName());
        existing.setPhone(form.getPhone());
        existing.setEmail(form.getEmail());
        existing.setBirthDate(form.getBirthDate());
        existing.setNotes(form.getNotes());
        clientRepository.save(existing);
        return "redirect:/clients";
    }

    @PostMapping("/clients/{id}/delete")
    public String deactivate(@PathVariable Long id) {
        Client c = clientRepository.findById(id).orElseThrow();
        c.setActive(false);
        clientRepository.save(c);
        return "redirect:/clients";
    }

    private String validate(Client c, BindingResult br) {
        if (br.hasErrors()) return "Проверьте формат полей, например дату рождения";
        if (c.getFullName() == null || c.getFullName().isBlank()) return "Укажите ФИО";
        if (c.getPhone() == null || !PHONE.matcher(cleanPhone(c.getPhone())).matches())
            return "Телефон: 10–15 цифр, можно с + в начале";
        if (c.getEmail() != null && !c.getEmail().isBlank()
                && !EMAIL.matcher(c.getEmail().trim()).matches())
            return "Некорректный email";
        LocalDate bd = c.getBirthDate();
        if (bd != null && (bd.isBefore(LocalDate.of(1900, 1, 1)) || bd.isAfter(LocalDate.now())))
            return "Дата рождения должна быть между 1900 годом и сегодняшним днём";
        return null;
    }

    private void normalize(Client c) {
        c.setFullName(c.getFullName().trim());
        c.setPhone(cleanPhone(c.getPhone()));
        c.setEmail(blankToNull(c.getEmail()));
        c.setNotes(blankToNull(c.getNotes()));
    }

    private String cleanPhone(String p) {
        return p == null ? "" : p.replaceAll("[\\s()\\-]", "");
    }

    private String blankToNull(String s) {
        return (s == null || s.isBlank()) ? null : s.trim();
    }
}
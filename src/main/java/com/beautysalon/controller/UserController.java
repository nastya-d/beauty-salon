package com.beautysalon.controller;

import com.beautysalon.entity.User;
import com.beautysalon.enums.Role;
import com.beautysalon.repository.UserRepository;
import com.beautysalon.service.AuthService;
import com.beautysalon.service.SessionService;
import com.beautysalon.util.Validators;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import com.beautysalon.service.LdapSyncException;

import java.util.Comparator;

@Controller
@RequestMapping("/users")
public class UserController {

    private final UserRepository userRepository;
    private final AuthService authService;
    private final SessionService sessionService;

    public UserController(UserRepository userRepository, AuthService authService,
                          SessionService sessionService) {
        this.userRepository = userRepository;
        this.authService = authService;
        this.sessionService = sessionService;
    }
    @GetMapping
    public String list(Model model) {
        model.addAttribute("users", userRepository.findAll().stream()
                .sorted(Comparator.comparing(User::getId))
                .toList());
        return "users";
    }

    @GetMapping("/new")
    public String newForm(Model model) {
        model.addAttribute("formUser", new User());
        model.addAttribute("roles", Role.values());
        return "user-form";
    }

    @PostMapping
    public String create(@RequestParam String login,
                         @RequestParam String password,
                         @RequestParam String fullName,
                         @RequestParam Role role,
                         @RequestParam(required = false) String phone,
                         @RequestParam(required = false) String email,
                         Model model) {
        User u = new User();
        u.setLogin(login == null ? null : login.trim());
        u.setFullName(fullName == null ? null : fullName.trim());
        u.setRole(role);
        u.setPhone(blankToNull(phone));
        u.setEmail(blankToNull(email));

        String error = Validators.checkLogin(login);
        if (error == null && userRepository.findByLogin(login.trim()).isPresent())
            error = "Такой логин уже занят";
        if (error == null) error = Validators.checkFullName(fullName);
        if (error == null) error = Validators.checkPassword(password);
        if (error == null) error = Validators.checkPhone(phone);
        if (error == null) error = Validators.checkEmail(email);

        if (error != null) {
            model.addAttribute("error", error);
            model.addAttribute("formUser", u);
            model.addAttribute("roles", Role.values());
            return "user-form";
        }
        u.setActive(true);
        try {
            authService.setPassword(u, password);   // пишет в LDAP и в MySQL
        } catch (LdapSyncException e) {
            model.addAttribute("error", e.getMessage());
            model.addAttribute("formUser", u);
            model.addAttribute("roles", Role.values());
            return "user-form";
        }
        return "redirect:/users";
    }

    @GetMapping("/{id}/edit")
    public String editForm(@PathVariable Long id, Model model) {
        model.addAttribute("formUser", userRepository.findById(id).orElseThrow());
        model.addAttribute("roles", Role.values());
        return "user-form";
    }

    @PostMapping("/{id}/edit")
    public String update(@PathVariable Long id,
                         @RequestParam String fullName,
                         @RequestParam Role role,
                         @RequestParam(required = false) String phone,
                         @RequestParam(required = false) String email,
                         @RequestParam(required = false) String newPassword,
                         @RequestParam(defaultValue = "false") boolean active,
                         Model model) {
        User u = userRepository.findById(id).orElseThrow();

        String error = Validators.checkFullName(fullName);
        if (error == null) error = Validators.checkPhone(phone);
        if (error == null) error = Validators.checkEmail(email);
        boolean changePassword = newPassword != null && !newPassword.isBlank();
        if (error == null && changePassword) error = Validators.checkPassword(newPassword);
        if (error == null && isLastActiveDirector(u) && (role != Role.DIRECTOR || !active))
            error = "Нельзя отключить или понизить последнего активного директора";

        if (error != null) {
            User shown = new User();
            shown.setId(id);
            shown.setLogin(u.getLogin());
            shown.setFullName(fullName);
            shown.setRole(role);
            shown.setPhone(phone);
            shown.setEmail(email);
            shown.setActive(active);
            model.addAttribute("error", error);
            model.addAttribute("formUser", shown);
            model.addAttribute("roles", Role.values());
            return "user-form";
        }

        u.setFullName(fullName.trim());
        u.setRole(role);
        u.setPhone(blankToNull(phone));
        u.setEmail(blankToNull(email));
        u.setActive(active);
        userRepository.save(u);
        if (!active) {
            sessionService.expireSessionsOf(u.getLogin());
        }
        if (changePassword) {
            try {
                authService.setPassword(u, newPassword);
            } catch (LdapSyncException e) {
                model.addAttribute("error", e.getMessage() + " Остальные данные сохранены.");
                model.addAttribute("formUser", u);
                model.addAttribute("roles", Role.values());
                return "user-form";
            }
        }
        return "redirect:/users";
    }

    private boolean isLastActiveDirector(User u) {
        return u.getRole() == Role.DIRECTOR
                && u.getActive()
                && userRepository.countByRoleAndIsActiveTrue(Role.DIRECTOR) <= 1;
    }

    private String blankToNull(String s) {
        return (s == null || s.isBlank()) ? null : s.trim();
    }
}
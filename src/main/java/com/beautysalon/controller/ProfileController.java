package com.beautysalon.controller;

import com.beautysalon.entity.User;
import com.beautysalon.repository.UserRepository;
import com.beautysalon.service.AuthService;
import com.beautysalon.service.LdapSyncException;
import com.beautysalon.util.Validators;
import jakarta.servlet.http.HttpSession;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
public class ProfileController {

    private final UserRepository userRepository;
    private final AuthService authService;

    public ProfileController(UserRepository userRepository, AuthService authService) {
        this.userRepository = userRepository;
        this.authService = authService;
    }

    @GetMapping("/profile")
    public String profile(HttpSession session, Model model) {
        model.addAttribute("user", currentUser(session));
        return "profile";
    }

    @PostMapping("/profile")
    public String saveProfile(@RequestParam String fullName,
                              @RequestParam(required = false) String phone,
                              @RequestParam(required = false) String email,
                              HttpSession session, RedirectAttributes ra, Model model) {
        String error = Validators.checkFullName(fullName);
        if (error == null) error = Validators.checkPhone(phone);
        if (error == null) error = Validators.checkEmail(email);
        if (error != null) {
            model.addAttribute("user", currentUser(session));
            model.addAttribute("error", error);
            model.addAttribute("formFullName", fullName);
            model.addAttribute("formPhone", phone);
            model.addAttribute("formEmail", email);
            return "profile";
        }
        User u = userRepository.findById(currentUser(session).getId()).orElseThrow();
        u.setFullName(fullName.trim());
        u.setPhone(blankToNull(Validators.cleanPhone(phone)));
        u.setEmail(blankToNull(email));
        userRepository.save(u);
        session.setAttribute("currentUser", u);
        ra.addFlashAttribute("ok", "Данные сохранены");
        return "redirect:/profile";
    }

    @PostMapping("/profile/password")
    public String changePassword(@RequestParam String oldPassword,
                                 @RequestParam String newPassword,
                                 @RequestParam String newPassword2,
                                 HttpSession session, RedirectAttributes ra) {
        User u = userRepository.findById(currentUser(session).getId()).orElseThrow();
        String error;
        if (!authService.matches(u, oldPassword)) {
            error = "Текущий пароль введён неверно";
        } else if (!newPassword.equals(newPassword2)) {
            error = "Новые пароли не совпадают";
        } else {
            error = Validators.checkPassword(newPassword);
        }
        if (error == null) {
            try {
                authService.setPassword(u, newPassword);   // пишет в LDAP и в MySQL
            } catch (LdapSyncException e) {
                error = e.getMessage();
            }
        }
        if (error != null) {
            ra.addFlashAttribute("passwordError", error);
            return "redirect:/profile#password";
        }
        session.setAttribute("currentUser", u);
        ra.addFlashAttribute("passwordOk", "Пароль изменён");
        return "redirect:/profile";
    }

    private User currentUser(HttpSession session) {
        return (User) session.getAttribute("currentUser");
    }

    private String blankToNull(String s) {
        return (s == null || s.isBlank()) ? null : s.trim();
    }
}
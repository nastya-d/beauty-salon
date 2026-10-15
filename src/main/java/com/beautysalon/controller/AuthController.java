package com.beautysalon.controller;

import com.beautysalon.entity.User;
import com.beautysalon.service.AuthService;
import jakarta.servlet.http.HttpSession;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;

@Controller
public class AuthController {

    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    @GetMapping("/login")
    public String loginPage() {
        return "login";
    }

    @PostMapping("/login")
    public String doLogin(@RequestParam String login,
                          @RequestParam String password,
                          HttpSession session,
                          Model model) {
        var result = authService.login(login, password);
        if (result.isEmpty()) {
            model.addAttribute("error", "Неверный логин или пароль");
            return "login";
        }
        User user = result.get();
        session.setAttribute("currentUser", user);   // запоминаем, кто вошёл
        // позже: директор уйдёт на дашборд, админ — на записи
        return "redirect:/clients";
    }

    @GetMapping("/logout")
    public String logout(HttpSession session) {
        session.invalidate();   // закрыть сессию = выйти
        return "redirect:/login";
    }

    @GetMapping("/reports")
    public String reportsStub() {
        return "reports";
    }
}
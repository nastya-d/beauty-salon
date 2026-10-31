package com.beautysalon.config;

import com.beautysalon.entity.User;
import com.beautysalon.enums.Role;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

@Component
public class AuthInterceptor implements HandlerInterceptor {

    @Override
    public boolean preHandle(HttpServletRequest request,
                             HttpServletResponse response,
                             Object handler) throws Exception {
        String path = request.getRequestURI();
        HttpSession session = request.getSession();

        // 1. Страница входа и служебные адреса — без проверки
        if (path.equals("/login") || path.startsWith("/css") || path.startsWith("/error")) {
            return true;
        }

        // 2. Не вошёл — отправляем на страницу входа
        User user = (User) session.getAttribute("currentUser");
        if (user == null) {
            response.sendRedirect("/login");
            return false;
        }
        if (!user.getActive()) {
            session.invalidate();
            response.sendRedirect("/login");
            return false;
        }

        // 3. Разделы только для директора (дашборд, управление пользователями)
        boolean directorOnly = path.startsWith("/reports") || path.startsWith("/users")
                || path.startsWith("/api/reports") || path.startsWith("/staff");
        if (directorOnly && user.getRole() != Role.DIRECTOR) {
            response.sendRedirect("/clients");   // админу туда нельзя
            return false;
        }

        return true;   // всё ок, пропускаем запрос к контроллеру
    }
}
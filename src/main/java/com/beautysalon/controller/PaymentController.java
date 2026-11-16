package com.beautysalon.controller;

import com.beautysalon.entity.Appointment;
import com.beautysalon.enums.AppointmentStatus;
import com.beautysalon.enums.PaymentMethod;
import com.beautysalon.repository.AppointmentRepository;
import com.beautysalon.service.PaymentService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;

@Controller
public class PaymentController {

    private final AppointmentRepository appointmentRepository;
    private final PaymentService paymentService;

    public PaymentController(AppointmentRepository appointmentRepository,
                             PaymentService paymentService) {
        this.appointmentRepository = appointmentRepository;
        this.paymentService = paymentService;
    }

    @GetMapping("/appointments/{id}/pay")
    public String payForm(@PathVariable Long id, Model model) {
        Appointment appointment = appointmentRepository.findById(id).orElseThrow();

        // второй ромб BPMN: проверяем ДО показа формы
        if (appointment.getStatus() != AppointmentStatus.booked || paymentService.isPaid(id)) {
            return "redirect:/appointments";
        }

        model.addAttribute("appointment", appointment);
        return "payment-form";
    }

    @PostMapping("/appointments/{id}/pay")
    public String doPay(@PathVariable Long id,
                        @RequestParam BigDecimal amount,
                        @RequestParam PaymentMethod method,
                        Model model) {
        try {
            paymentService.pay(id, amount, method);
            return "redirect:/appointments";
        } catch (IllegalStateException e) {
            model.addAttribute("error", e.getMessage());
            model.addAttribute("appointment", appointmentRepository.findById(id).orElseThrow());
            return "payment-form";
        }
    }

    @PostMapping("/appointments/{id}/complete")
    public String complete(@PathVariable Long id) {
        try {
            paymentService.markCompleted(id);
        } catch (IllegalStateException e) {
            // кнопка показывается только там, где действие разрешено; если нет — просто возвращаемся
        }
        return "redirect:/appointments";
    }
}
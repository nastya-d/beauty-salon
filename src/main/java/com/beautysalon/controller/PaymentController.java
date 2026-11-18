package com.beautysalon.controller;

import com.beautysalon.entity.Appointment;
import com.beautysalon.entity.Payment;
import com.beautysalon.enums.AppointmentStatus;
import com.beautysalon.enums.PaymentMethod;
import com.beautysalon.repository.AppointmentRepository;
import com.beautysalon.repository.PaymentRepository;
import com.beautysalon.service.PaymentService;
import com.beautysalon.util.Discounts;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Controller
public class PaymentController {

    private final AppointmentRepository appointmentRepository;
    private final PaymentRepository paymentRepository;
    private final PaymentService paymentService;

    public PaymentController(AppointmentRepository appointmentRepository,
                             PaymentRepository paymentRepository,
                             PaymentService paymentService) {
        this.appointmentRepository = appointmentRepository;
        this.paymentRepository = paymentRepository;
        this.paymentService = paymentService;
    }

    // ---------- оплата визита администратором ----------

    @GetMapping("/appointments/{id}/pay")
    public String payForm(@PathVariable Long id, Model model) {
        Appointment appointment = appointmentRepository.findById(id).orElseThrow();
        if (appointment.getStatus() != AppointmentStatus.booked || paymentService.isPaid(id)) {
            return "redirect:/appointments";
        }
        boolean birthday = Discounts.isBirthdayWindow(
                appointment.getClient().getBirthDate(),
                appointment.getApptDatetime().toLocalDate());

        model.addAttribute("editMode", false);
        model.addAttribute("appointment", appointment);
        model.addAttribute("birthdayEligible", birthday);
        model.addAttribute("birthdayDiscount", paymentService.getBirthdayDiscount());
        model.addAttribute("vatRate", paymentService.getVatRate());
        model.addAttribute("initialDiscountPercent", birthday ? paymentService.getBirthdayDiscount() : BigDecimal.ZERO);
        model.addAttribute("initialDiscountReason", birthday ? "День рождения (±3 дня)" : "");
        return "payment-form";
    }

    @PostMapping("/appointments/{id}/pay")
    public String doPay(@PathVariable Long id,
                        @RequestParam BigDecimal amount,
                        @RequestParam(defaultValue = "0") BigDecimal discountPercent,
                        @RequestParam(required = false) String discountReason,
                        @RequestParam PaymentMethod method,
                        Model model) {
        try {
            paymentService.pay(id, amount, discountPercent, discountReason, method);
            return "redirect:/appointments";
        } catch (IllegalStateException e) {
            Appointment appointment = appointmentRepository.findById(id).orElseThrow();
            boolean birthday = Discounts.isBirthdayWindow(
                    appointment.getClient().getBirthDate(),
                    appointment.getApptDatetime().toLocalDate());
            model.addAttribute("error", e.getMessage());
            model.addAttribute("editMode", false);
            model.addAttribute("appointment", appointment);
            model.addAttribute("birthdayEligible", birthday);
            model.addAttribute("birthdayDiscount", paymentService.getBirthdayDiscount());
            model.addAttribute("vatRate", paymentService.getVatRate());
            model.addAttribute("initialDiscountPercent", discountPercent);
            model.addAttribute("initialDiscountReason", discountReason);
            return "payment-form";
        }
    }

    @PostMapping("/appointments/{id}/complete")
    public String complete(@PathVariable Long id) {
        try {
            paymentService.markCompleted(id);
        } catch (IllegalStateException ignored) {
        }
        return "redirect:/appointments";
    }

    // ---------- управление оплатами для директора ----------

    @PreAuthorize("hasRole('DIRECTOR')")
    @GetMapping("/payments")
    public String paymentsList(Model model) {
        List<Payment> payments = paymentRepository.findAllByOrderByIdDesc();
        Map<Long, Appointment> apptMap = new HashMap<>();
        appointmentRepository.findAll().forEach(a -> apptMap.put(a.getId(), a));
        model.addAttribute("payments", payments);
        model.addAttribute("apptMap", apptMap);
        return "payments";
    }

    @PreAuthorize("hasRole('DIRECTOR')")
    @GetMapping("/payments/{id}/edit")
    public String editPaymentForm(@PathVariable Long id, Model model) {
        Payment payment = paymentRepository.findById(id).orElseThrow();
        Appointment appointment = appointmentRepository.findById(payment.getAppointmentId()).orElseThrow();
        boolean birthday = Discounts.isBirthdayWindow(
                appointment.getClient().getBirthDate(),
                appointment.getApptDatetime().toLocalDate());

        model.addAttribute("editMode", true);
        model.addAttribute("payment", payment);
        model.addAttribute("appointment", appointment);
        model.addAttribute("birthdayEligible", birthday);
        model.addAttribute("birthdayDiscount", paymentService.getBirthdayDiscount());
        model.addAttribute("vatRate", paymentService.getVatRate());
        model.addAttribute("initialDiscountPercent", payment.getDiscountPercent());
        model.addAttribute("initialDiscountReason", payment.getDiscountReason());
        return "payment-form";
    }

    @PreAuthorize("hasRole('DIRECTOR')")
    @PostMapping("/payments/{id}/edit")
    public String doEditPayment(@PathVariable Long id,
                                @RequestParam BigDecimal amount,
                                @RequestParam(defaultValue = "0") BigDecimal discountPercent,
                                @RequestParam(required = false) String discountReason,
                                @RequestParam PaymentMethod method,
                                Model model) {
        try {
            paymentService.updatePayment(id, amount, discountPercent, discountReason, method);
            return "redirect:/payments";
        } catch (IllegalStateException e) {
            Payment payment = paymentRepository.findById(id).orElseThrow();
            Appointment appointment = appointmentRepository.findById(payment.getAppointmentId()).orElseThrow();
            model.addAttribute("error", e.getMessage());
            model.addAttribute("editMode", true);
            model.addAttribute("payment", payment);
            model.addAttribute("appointment", appointment);
            model.addAttribute("birthdayEligible", false);
            model.addAttribute("birthdayDiscount", paymentService.getBirthdayDiscount());
            model.addAttribute("vatRate", paymentService.getVatRate());
            model.addAttribute("initialDiscountPercent", discountPercent);
            model.addAttribute("initialDiscountReason", discountReason);
            return "payment-form";
        }
    }

    @PreAuthorize("hasRole('DIRECTOR')")
    @PostMapping("/payments/{id}/cancel")
    public String cancelPayment(@PathVariable Long id,
                                @RequestParam(defaultValue = "/payments") String back) {
        paymentService.cancelPayment(id);
        return "redirect:" + ("appointments".equals(back) ? "/tables/appointments" : "/payments");
    }
}
package com.beautysalon.controller;

import com.beautysalon.enums.AppointmentStatus;
import com.beautysalon.repository.AppointmentRepository;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

import java.util.List;

@Controller
public class ReportController {

    private final AppointmentRepository appointmentRepository;

    public ReportController(AppointmentRepository appointmentRepository) {
        this.appointmentRepository = appointmentRepository;
    }

    @GetMapping("/reports")
    public String dashboard(Model model) {
        List<Object[]> masters = appointmentRepository
                .revenueByMaster(AppointmentStatus.completed);
        List<Object[]> services = appointmentRepository
                .revenueByService(AppointmentStatus.completed);
        model.addAttribute("topMasters", masters.stream().limit(5).toList());
        model.addAttribute("topServices", services.stream().limit(5).toList());
        return "reports";
    }
}
package com.beautysalon.controller;

import com.beautysalon.enums.AppointmentStatus;
import com.beautysalon.repository.AppointmentRepository;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.time.LocalDateTime;
import java.time.YearMonth;
import java.util.List;

@Controller
public class ReportController {

    private final AppointmentRepository appointmentRepository;

    public ReportController(AppointmentRepository appointmentRepository) {
        this.appointmentRepository = appointmentRepository;
    }

    @GetMapping("/reports")
    public String dashboard(@RequestParam(required = false) String month, Model model) {
        model.addAttribute("month", month);
        List<Object[]> masters;
        List<Object[]> services;
        if (month == null || month.isBlank()) {
            masters = appointmentRepository.revenueByMaster(AppointmentStatus.completed);
            services = appointmentRepository.revenueByService(AppointmentStatus.completed);
        } else {
            YearMonth ym = YearMonth.parse(month);
            LocalDateTime from = ym.atDay(1).atStartOfDay();
            LocalDateTime to = ym.plusMonths(1).atDay(1).atStartOfDay();
            masters = appointmentRepository.revenueByMasterBetween(AppointmentStatus.completed, from, to);
            services = appointmentRepository.revenueByServiceBetween(AppointmentStatus.completed, from, to);
        }
        model.addAttribute("topMasters", masters.stream().limit(5).toList());
        model.addAttribute("topServices", services.stream().limit(5).toList());
        return "reports";
    }
}
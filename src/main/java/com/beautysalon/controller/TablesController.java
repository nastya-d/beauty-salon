package com.beautysalon.controller;

import com.beautysalon.entity.Appointment;
import com.beautysalon.entity.Master;
import com.beautysalon.entity.SalonService;
import com.beautysalon.repository.AppointmentRepository;
import com.beautysalon.repository.ClientRepository;
import com.beautysalon.repository.MasterRepository;
import com.beautysalon.repository.PaymentRepository;
import com.beautysalon.repository.ServiceRepository;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

// вкладка «Таблицы» для директора: только просмотр, без кнопок изменения
@Controller
@RequestMapping("/tables")
@PreAuthorize("hasRole('DIRECTOR')")
public class TablesController {

    private final ClientRepository clientRepository;
    private final MasterRepository masterRepository;
    private final ServiceRepository serviceRepository;
    private final AppointmentRepository appointmentRepository;
    private final PaymentRepository paymentRepository;

    public TablesController(ClientRepository clientRepository,
                            MasterRepository masterRepository,
                            ServiceRepository serviceRepository,
                            AppointmentRepository appointmentRepository,
                            PaymentRepository paymentRepository) {
        this.clientRepository = clientRepository;
        this.masterRepository = masterRepository;
        this.serviceRepository = serviceRepository;
        this.appointmentRepository = appointmentRepository;
        this.paymentRepository = paymentRepository;
    }

    @GetMapping
    public String index() {
        return "redirect:/tables/clients";
    }

    @GetMapping("/clients")
    public String clients(Model model) {
        model.addAttribute("clients", clientRepository.findAll());
        model.addAttribute("readOnly", true);
        return "clients";
    }

    @GetMapping("/masters")
    public String masters(Model model) {
        model.addAttribute("masters", masterRepository.findAllByOrderByIdDesc().stream()
                .filter(Master::getActive)
                .toList());
        model.addAttribute("readOnly", true);
        return "masters";
    }

    @GetMapping("/services")
    public String services(Model model) {
        model.addAttribute("services", serviceRepository.findByIsActiveTrue().stream()
                .sorted(Comparator.comparing(SalonService::getId).reversed())
                .toList());
        model.addAttribute("readOnly", true);
        return "services";
    }

    @GetMapping("/appointments")
    public String appointments(Model model) {
        // записи в работе сверху, как у администратора
        List<Appointment> list = new ArrayList<>(appointmentRepository.findAllByOrderByApptDatetimeDesc());
        list.sort(Comparator.comparing(a -> !a.getStatus().name().equals("booked")));

        Map<Long, BigDecimal> paid = new HashMap<>();
        for (Object[] row : paymentRepository.paidSumByAppointment()) {
            paid.put((Long) row[0], (BigDecimal) row[1]);
        }
        model.addAttribute("appointments", list);
        model.addAttribute("paid", paid);
        model.addAttribute("readOnly", true);
        return "appointments";
    }
}
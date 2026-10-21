package com.beautysalon.controller;

import com.beautysalon.entity.*;
import com.beautysalon.enums.AppointmentStatus;
import com.beautysalon.repository.*;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.List;

@Controller
public class AppointmentController {

    private final AppointmentRepository appointmentRepository;
    private final ClientRepository clientRepository;
    private final MasterRepository masterRepository;
    private final ServiceRepository serviceRepository;

    public AppointmentController(AppointmentRepository appointmentRepository,
                                 ClientRepository clientRepository,
                                 MasterRepository masterRepository,
                                 ServiceRepository serviceRepository) {
        this.appointmentRepository = appointmentRepository;
        this.clientRepository = clientRepository;
        this.masterRepository = masterRepository;
        this.serviceRepository = serviceRepository;
    }

    @GetMapping("/appointments")
    public String list(Model model) {
        model.addAttribute("appointments", appointmentRepository.findAll());
        return "appointments";
    }

    @GetMapping("/appointments/new")
    public String form(Model model) {
        fillFormData(model);
        return "appointment-form";
    }

    @PostMapping("/appointments")
    public String create(@RequestParam Long clientId,
                         @RequestParam Long masterId,
                         @RequestParam Long serviceId,
                         @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME)
                         LocalDateTime apptDatetime,
                         Model model) {
        Client client = clientRepository.findById(clientId).orElseThrow();
        Master master = masterRepository.findById(masterId).orElseThrow();
        SalonService service = serviceRepository.findById(serviceId).orElseThrow();

        // --- проверка занятости мастера (ромб "Мастер занят?" из BPMN) ---
        LocalDateTime dayStart = apptDatetime.toLocalDate().atStartOfDay();
        List<Appointment> booked = appointmentRepository
                .findByMasterAndStatusAndApptDatetimeBetween(
                        master, AppointmentStatus.booked, dayStart, dayStart.plusDays(1));

        LocalDateTime newEnd = apptDatetime.plusMinutes(service.getDurationMin());
        boolean busy = booked.stream().anyMatch(a -> {
            LocalDateTime aEnd = a.getApptDatetime().plusMinutes(a.getService().getDurationMin());
            // интервалы пересекаются, если начало каждого раньше конца другого
            return apptDatetime.isBefore(aEnd) && a.getApptDatetime().isBefore(newEnd);
        });

        if (busy) {
            model.addAttribute("error", "Мастер занят в выбранное время. Выберите другой слот.");
            fillFormData(model);
            return "appointment-form";   // вернулись к форме, как в BPMN: "предложить другое время"
        }

        Appointment appointment = new Appointment();
        appointment.setClient(client);
        appointment.setMaster(master);
        appointment.setService(service);
        appointment.setApptDatetime(apptDatetime);
        appointment.setStatus(AppointmentStatus.booked);
        appointment.setPriceFact(service.getPrice());   // фиксируем цену на момент записи
        appointmentRepository.save(appointment);

        return "redirect:/appointments";
    }

    // чтобы не дублировать: три справочника для выпадающих списков
    private void fillFormData(Model model) {
        model.addAttribute("clients", clientRepository.findAll());
        model.addAttribute("masters", masterRepository.findAll());
        model.addAttribute("services", serviceRepository.findAll());
    }
}
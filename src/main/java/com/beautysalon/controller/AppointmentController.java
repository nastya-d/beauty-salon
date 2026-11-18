package com.beautysalon.controller;

import com.beautysalon.entity.*;
import com.beautysalon.enums.AppointmentStatus;
import com.beautysalon.repository.AppointmentRepository;
import com.beautysalon.repository.ClientRepository;
import com.beautysalon.repository.MasterRepository;
import com.beautysalon.repository.PaymentRepository;
import com.beautysalon.repository.ServiceRepository;
import com.beautysalon.util.AppointmentStates;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Controller
public class AppointmentController {

    private final AppointmentRepository appointmentRepository;
    private final ClientRepository clientRepository;
    private final MasterRepository masterRepository;
    private final ServiceRepository serviceRepository;
    private final PaymentRepository paymentRepository;

    public AppointmentController(AppointmentRepository appointmentRepository,
                                 ClientRepository clientRepository,
                                 MasterRepository masterRepository,
                                 ServiceRepository serviceRepository,
                                 PaymentRepository paymentRepository) {
        this.appointmentRepository = appointmentRepository;
        this.clientRepository = clientRepository;
        this.masterRepository = masterRepository;
        this.serviceRepository = serviceRepository;
        this.paymentRepository = paymentRepository;
    }

    @GetMapping("/appointments")
    public String appointmentsPage(Model model) {
        List<Appointment> list = new ArrayList<>(appointmentRepository.findAllByOrderByApptDatetimeDesc());
        list.sort(Comparator.comparing(a -> a.getStatus() != AppointmentStatus.booked));

        Map<Long, BigDecimal> paid = new HashMap<>();
        for (Object[] row : paymentRepository.paidSumByAppointment()) {
            paid.put((Long) row[0], (BigDecimal) row[1]);
        }

        Map<Long, Payment> payments = new HashMap<>();
        for (Payment p : paymentRepository.findAll()) {
            payments.put(p.getAppointmentId(), p);
        }
        model.addAttribute("payments", payments);

        LocalDateTime now = LocalDateTime.now();
        Map<Long, String> states = new HashMap<>();
        for (Appointment a : list) {
            states.put(a.getId(), AppointmentStates.of(a, paid.containsKey(a.getId()), now));
        }

        model.addAttribute("appointments", list);
        model.addAttribute("paid", paid);
        model.addAttribute("states", states);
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
                         @RequestParam String apptDatetime,
                         Model model) {
        LocalDateTime dt = parseDateTime(apptDatetime);
        String error = validateDateTime(dt);
        Client client = clientRepository.findById(clientId).orElseThrow();
        Master master = masterRepository.findById(masterId).orElseThrow();
        SalonService service = serviceRepository.findById(serviceId).orElseThrow();

        if (error == null && isBusy(master, dt, service, null)) {
            error = "Мастер занят в выбранное время. Выберите другой слот.";
        }
        if (error != null) {
            model.addAttribute("error", error);
            fillFormData(model);
            return "appointment-form";
        }

        Appointment a = new Appointment();
        a.setClient(client);
        a.setMaster(master);
        a.setService(service);
        a.setApptDatetime(dt);
        a.setStatus(AppointmentStatus.booked);
        a.setPriceFact(service.getPrice());
        appointmentRepository.save(a);
        return "redirect:/appointments";
    }

    @GetMapping("/appointments/{id}/cancel")
    public String cancelForm(@PathVariable Long id, Model model) {
        Appointment appointment = appointmentRepository.findById(id).orElseThrow();
        if (appointment.getStatus() != AppointmentStatus.booked) {
            return "redirect:/appointments";
        }
        model.addAttribute("appointment", appointment);
        return "appointment-cancel";
    }

    @PostMapping("/appointments/{id}/cancel")
    public String doCancel(@PathVariable Long id, @RequestParam String reason) {
        Appointment appointment = appointmentRepository.findById(id).orElseThrow();
        appointment.setStatus(AppointmentStatus.cancelled);
        appointment.setCancelReason(reason);
        appointmentRepository.save(appointment);
        return "redirect:/appointments";
    }

    // перенос: клиент не меняется, меняются дата/время, мастер и услуга
    @GetMapping("/appointments/{id}/edit")
    public String editForm(@PathVariable Long id, Model model) {
        model.addAttribute("appointment", appointmentRepository.findById(id).orElseThrow());
        model.addAttribute("masters", masterRepository.findAll());
        model.addAttribute("services", serviceRepository.findAll());
        return "appointment-edit";
    }

    @PostMapping("/appointments/{id}/edit")
    public String doEdit(@PathVariable Long id,
                         @RequestParam Long masterId,
                         @RequestParam Long serviceId,
                         @RequestParam String apptDatetime,
                         RedirectAttributes redirect) {
        Appointment a = appointmentRepository.findById(id).orElseThrow();
        LocalDateTime dt = parseDateTime(apptDatetime);
        String error = validateDateTime(dt);
        Master master = masterRepository.findById(masterId).orElseThrow();
        SalonService service = serviceRepository.findById(serviceId).orElseThrow();

        if (error == null && isBusy(master, dt, service, id)) {
            error = "Мастер занят в это время";
        }
        if (error != null) {
            redirect.addFlashAttribute("error", error);
            return "redirect:/appointments/" + id + "/edit";
        }

        a.setMaster(master);
        a.setService(service);
        a.setApptDatetime(dt);
        a.setPriceFact(service.getPrice());
        appointmentRepository.save(a);
        return "redirect:/appointments";
    }

    // проверка занятости мастера: интервалы [начало, конец) пересекаются
    private boolean isBusy(Master master, LocalDateTime start, SalonService service, Long excludeId) {
        LocalDateTime dayStart = start.toLocalDate().atStartOfDay();
        List<Appointment> day = appointmentRepository.findByMasterAndStatusAndApptDatetimeBetween(
                master, AppointmentStatus.booked, dayStart, dayStart.plusDays(1));
        LocalDateTime newEnd = start.plusMinutes(service.getDurationMin());
        return day.stream()
                .filter(o -> excludeId == null || !o.getId().equals(excludeId))
                .anyMatch(o -> {
                    LocalDateTime oEnd = o.getApptDatetime().plusMinutes(o.getService().getDurationMin());
                    return start.isBefore(oEnd) && o.getApptDatetime().isBefore(newEnd);
                });
    }

    private LocalDateTime parseDateTime(String s) {
        try {
            return LocalDateTime.parse(s.trim());
        } catch (DateTimeParseException | NullPointerException e) {
            return null;
        }
    }

    private String validateDateTime(LocalDateTime dt) {
        if (dt == null) return "Укажите корректную дату и время";
        if (dt.getYear() < 2020 || dt.getYear() > 2100) return "Год должен быть между 2020 и 2100";
        return null;
    }

    private void fillFormData(Model model) {
        model.addAttribute("clients", clientRepository.findAll());
        model.addAttribute("masters", masterRepository.findAll());
        model.addAttribute("services", serviceRepository.findAll());
    }
}
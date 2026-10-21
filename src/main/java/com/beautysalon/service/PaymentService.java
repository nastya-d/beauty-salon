package com.beautysalon.service;

import com.beautysalon.entity.Appointment;
import com.beautysalon.entity.Payment;
import com.beautysalon.enums.AppointmentStatus;
import com.beautysalon.enums.PaymentMethod;
import com.beautysalon.repository.AppointmentRepository;
import com.beautysalon.repository.PaymentRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;

@Service
public class PaymentService {

    private final AppointmentRepository appointmentRepository;
    private final PaymentRepository paymentRepository;

    public PaymentService(AppointmentRepository appointmentRepository,
                          PaymentRepository paymentRepository) {
        this.appointmentRepository = appointmentRepository;
        this.paymentRepository = paymentRepository;
    }

    @Transactional   // обе операции — как единое целое
    public void pay(Long appointmentId, BigDecimal amount, PaymentMethod method) {
        Appointment appointment = appointmentRepository.findById(appointmentId)
                .orElseThrow(() -> new IllegalArgumentException("Визит не найден"));

        if (appointment.getStatus() != AppointmentStatus.booked) {
            throw new IllegalStateException("Визит уже оплачен или отменён");
        }

        Payment payment = new Payment();
        payment.setAppointmentId(appointmentId);
        payment.setAmount(amount);
        payment.setMethod(method);
        paymentRepository.save(payment);              // INSERT в payments

        appointment.setStatus(AppointmentStatus.completed);
        appointmentRepository.save(appointment);      // UPDATE appointments
    }
}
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
import java.time.LocalDateTime;

@Service
public class PaymentService {

    private final AppointmentRepository appointmentRepository;
    private final PaymentRepository paymentRepository;

    public PaymentService(AppointmentRepository appointmentRepository,
                          PaymentRepository paymentRepository) {
        this.appointmentRepository = appointmentRepository;
        this.paymentRepository = paymentRepository;
    }

    public boolean isPaid(Long appointmentId) {
        return paymentRepository.existsByAppointmentId(appointmentId);
    }

    // оплата НЕ меняет статус визита: отметка «Выполнено» — отдельное действие
    @Transactional
    public void pay(Long appointmentId, BigDecimal amount, PaymentMethod method) {
        Appointment appointment = appointmentRepository.findById(appointmentId)
                .orElseThrow(() -> new IllegalArgumentException("Визит не найден"));

        if (appointment.getStatus() != AppointmentStatus.booked) {
            throw new IllegalStateException("Визит отменён или уже выполнен");
        }
        if (paymentRepository.existsByAppointmentId(appointmentId)) {
            throw new IllegalStateException("Визит уже оплачен");
        }

        Payment payment = new Payment();
        payment.setAppointmentId(appointmentId);
        payment.setAmount(amount);
        payment.setMethod(method);
        paymentRepository.save(payment);
    }

    // «Выполнено»: только для оплаченного визита, который уже наступил
    @Transactional
    public void markCompleted(Long appointmentId) {
        Appointment appointment = appointmentRepository.findById(appointmentId)
                .orElseThrow(() -> new IllegalArgumentException("Визит не найден"));

        if (appointment.getStatus() != AppointmentStatus.booked) {
            throw new IllegalStateException("Отметить можно только забронированный визит");
        }
        if (!paymentRepository.existsByAppointmentId(appointmentId)) {
            throw new IllegalStateException("Выполнено можно отметить только после оплаты");
        }
        if (appointment.getApptDatetime().isAfter(LocalDateTime.now())) {
            throw new IllegalStateException("Визит ещё не состоялся");
        }
        appointment.setStatus(AppointmentStatus.completed);
        appointmentRepository.save(appointment);
    }
}
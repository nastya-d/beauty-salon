package com.beautysalon.service;

import com.beautysalon.entity.Appointment;
import com.beautysalon.entity.Payment;
import com.beautysalon.enums.AppointmentStatus;
import com.beautysalon.enums.PaymentMethod;
import com.beautysalon.repository.AppointmentRepository;
import com.beautysalon.repository.PaymentRepository;
import com.beautysalon.util.Discounts;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;

@Service
public class PaymentService {

    private static final BigDecimal HUNDRED = BigDecimal.valueOf(100);

    private final AppointmentRepository appointmentRepository;
    private final PaymentRepository paymentRepository;
    private final BigDecimal vatRate;
    private final BigDecimal birthdayDiscount;

    public PaymentService(AppointmentRepository appointmentRepository,
                          PaymentRepository paymentRepository,
                          @Value("${app.vat-rate:22.00}") BigDecimal vatRate,
                          @Value("${app.birthday-discount:10.00}") BigDecimal birthdayDiscount) {
        this.appointmentRepository = appointmentRepository;
        this.paymentRepository = paymentRepository;
        this.vatRate = vatRate;
        this.birthdayDiscount = birthdayDiscount;
    }

    public BigDecimal getVatRate() {
        return vatRate;
    }

    public BigDecimal getBirthdayDiscount() {
        return birthdayDiscount;
    }

    public boolean isPaid(Long appointmentId) {
        return paymentRepository.existsByAppointmentId(appointmentId);
    }

    // проведение оплаты администратором
    @Transactional
    public void pay(Long appointmentId,
                    BigDecimal amount,
                    BigDecimal discountPercent,
                    String discountReason,
                    PaymentMethod method) {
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
        applyPaymentAmounts(payment, appointment.getPriceFact(), amount, discountPercent, discountReason, method);
        paymentRepository.save(payment);
    }

    // исправление оплаты директором (сумма, скидка, способ оплаты, НДС)
    @Transactional
    public void updatePayment(Long paymentId,
                              BigDecimal amount,
                              BigDecimal discountPercent,
                              String discountReason,
                              PaymentMethod method) {
        Payment payment = paymentRepository.findById(paymentId)
                .orElseThrow(() -> new IllegalArgumentException("Оплата не найдена"));
        Appointment appointment = appointmentRepository.findById(payment.getAppointmentId())
                .orElseThrow(() -> new IllegalArgumentException("Визит не найден"));

        applyPaymentAmounts(payment, appointment.getPriceFact(), amount, discountPercent, discountReason, method);
        paymentRepository.save(payment);
    }

    // отмена оплаты директором: удаляет оплату и при необходимости откатывает статус визита из completed в booked
    @Transactional
    public void cancelPayment(Long paymentId) {
        Payment payment = paymentRepository.findById(paymentId)
                .orElseThrow(() -> new IllegalArgumentException("Оплата не найдена"));
        Appointment appointment = appointmentRepository.findById(payment.getAppointmentId())
                .orElse(null);

        if (appointment != null && appointment.getStatus() == AppointmentStatus.completed) {
            appointment.setStatus(AppointmentStatus.booked);
            appointmentRepository.save(appointment);
        }
        paymentRepository.delete(payment);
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

    private void applyPaymentAmounts(Payment payment,
                                     BigDecimal basePrice,
                                     BigDecimal manualAmount,
                                     BigDecimal discountPercent,
                                     String discountReason,
                                     PaymentMethod method) {
        BigDecimal pct = discountPercent == null ? BigDecimal.ZERO : discountPercent;
        if (pct.signum() < 0 || pct.compareTo(HUNDRED) > 0) {
            throw new IllegalStateException("Скидка должна быть от 0 до 100%");
        }

        BigDecimal discAmount;
        BigDecimal finalAmount;

        if (manualAmount != null && pct.signum() == 0) {
            if (manualAmount.signum() < 0) {
                throw new IllegalStateException("Сумма не может быть отрицательной");
            }
            finalAmount = manualAmount.setScale(2, RoundingMode.HALF_UP);
            discAmount = basePrice.compareTo(finalAmount) > 0
                    ? basePrice.subtract(finalAmount)
                    : BigDecimal.ZERO;
        } else {
            discAmount = basePrice.multiply(pct).divide(HUNDRED, 2, RoundingMode.HALF_UP);
            finalAmount = basePrice.subtract(discAmount);
            if (manualAmount != null && manualAmount.compareTo(finalAmount) != 0 && manualAmount.signum() >= 0) {
                // если директор или админ скорректировал итоговую сумму вручную
                finalAmount = manualAmount.setScale(2, RoundingMode.HALF_UP);
                discAmount = basePrice.compareTo(finalAmount) > 0
                        ? basePrice.subtract(finalAmount)
                        : BigDecimal.ZERO;
            }
        }

        payment.setAmount(finalAmount);
        payment.setDiscountPercent(pct.setScale(2, RoundingMode.HALF_UP));
        payment.setDiscountAmount(discAmount.setScale(2, RoundingMode.HALF_UP));
        payment.setDiscountReason(pct.signum() > 0 && (discountReason == null || discountReason.isBlank())
                ? "Скидка"
                : (discountReason == null || discountReason.isBlank() ? null : discountReason.trim()));
        payment.setVatRate(vatRate);
        payment.setVatAmount(Discounts.calcVatIncluded(finalAmount, vatRate));
        payment.setMethod(method);
    }
}
package com.beautysalon.util;

import com.beautysalon.entity.Appointment;

import java.time.LocalDateTime;

// вычисляемый статус для показа: зависит от даты и наличия оплаты, в базе не хранится
public final class AppointmentStates {

    private AppointmentStates() {}

    public static String of(Appointment a, boolean paid, LocalDateTime now) {
        String s = a.getStatus().name();
        if (!"booked".equals(s)) return s;            // completed или cancelled
        boolean past = a.getApptDatetime().isBefore(now);
        if (paid) return past ? "paid" : "prepaid";   // оплачено, визит прошёл / ещё впереди
        return past ? "unpaid" : "booked";            // не оплачено (прошло) / забронировано (впереди)
    }
}
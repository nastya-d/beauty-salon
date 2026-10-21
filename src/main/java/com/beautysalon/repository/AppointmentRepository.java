package com.beautysalon.repository;

import com.beautysalon.entity.Appointment;
import com.beautysalon.entity.Master;
import com.beautysalon.enums.AppointmentStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDateTime;
import java.util.List;

public interface AppointmentRepository extends JpaRepository<Appointment, Long> {

    // Spring Data сам построит: WHERE master_id=? AND status=? AND appt_datetime BETWEEN ? AND ?
    List<Appointment> findByMasterAndStatusAndApptDatetimeBetween(
            Master master, AppointmentStatus status, LocalDateTime from, LocalDateTime to);
}
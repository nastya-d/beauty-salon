package com.beautysalon.repository;

import com.beautysalon.entity.Payment;
import com.beautysalon.enums.AppointmentStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface PaymentRepository extends JpaRepository<Payment, Long> {

    boolean existsByAppointmentId(Long appointmentId);

    Optional<Payment> findFirstByAppointmentIdOrderByIdDesc(Long appointmentId);

    List<Payment> findAllByOrderByIdDesc();

    @Query("SELECT COALESCE(SUM(p.amount), 0) FROM Payment p WHERE p.paidAt >= :from AND p.paidAt < :to")
    BigDecimal sumAmountBetween(@Param("from") LocalDateTime from,
                                @Param("to") LocalDateTime to);

    @Query("SELECT COALESCE(SUM(p.vatAmount), 0) FROM Payment p WHERE p.paidAt >= :from AND p.paidAt < :to")
    BigDecimal sumVatBetween(@Param("from") LocalDateTime from,
                             @Param("to") LocalDateTime to);

    @Query("SELECT YEAR(p.paidAt), MONTH(p.paidAt), SUM(p.amount) " +
            "FROM Payment p GROUP BY YEAR(p.paidAt), MONTH(p.paidAt) " +
            "ORDER BY YEAR(p.paidAt), MONTH(p.paidAt)")
    List<Object[]> sumAmountByMonth();

    @Query("SELECT YEAR(p.paidAt), MONTH(p.paidAt), SUM(p.amount) " +
            "FROM Payment p WHERE p.paidAt >= :from AND p.paidAt < :to " +
            "GROUP BY YEAR(p.paidAt), MONTH(p.paidAt) " +
            "ORDER BY YEAR(p.paidAt), MONTH(p.paidAt)")
    List<Object[]> sumAmountByMonthBetween(@Param("from") LocalDateTime from,
                                           @Param("to") LocalDateTime to);

    @Query("SELECT p.appointmentId, SUM(p.amount) FROM Payment p GROUP BY p.appointmentId")
    List<Object[]> paidSumByAppointment();

    @Query("SELECT a.master.fullName, SUM(p.amount) FROM Payment p JOIN Appointment a ON p.appointmentId = a.id " +
            "WHERE a.status <> :status GROUP BY a.master.fullName ORDER BY SUM(p.amount) DESC")
    List<Object[]> topMasters(@Param("status") AppointmentStatus status);

    @Query("SELECT a.service.name, SUM(p.amount) FROM Payment p JOIN Appointment a ON p.appointmentId = a.id " +
            "WHERE a.status <> :status GROUP BY a.service.name ORDER BY SUM(p.amount) DESC")
    List<Object[]> topServices(@Param("status") AppointmentStatus status);

    @Query("SELECT a.master.fullName, SUM(p.amount) FROM Payment p JOIN Appointment a ON p.appointmentId = a.id " +
            "WHERE a.status <> :status AND p.paidAt >= :from AND p.paidAt < :to " +
            "GROUP BY a.master.fullName ORDER BY SUM(p.amount) DESC")
    List<Object[]> topMastersBetween(@Param("status") AppointmentStatus status,
                                     @Param("from") LocalDateTime from,
                                     @Param("to") LocalDateTime to);

    @Query("SELECT a.service.name, SUM(p.amount) FROM Payment p JOIN Appointment a ON p.appointmentId = a.id " +
            "WHERE a.status <> :status AND p.paidAt >= :from AND p.paidAt < :to " +
            "GROUP BY a.service.name ORDER BY SUM(p.amount) DESC")
    List<Object[]> topServicesBetween(@Param("status") AppointmentStatus status,
                                      @Param("from") LocalDateTime from,
                                      @Param("to") LocalDateTime to);
}
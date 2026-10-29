package com.beautysalon.repository;

import com.beautysalon.entity.Appointment;
import com.beautysalon.entity.Master;
import com.beautysalon.entity.Salary;
import com.beautysalon.enums.AppointmentStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

public interface AppointmentRepository extends JpaRepository<Appointment, Long> {
    List<Appointment> findByClient_FullNameContainingIgnoreCase(String name);
    List<Appointment> findAllByOrderByApptDatetimeDesc();
    List<Appointment> findAllByOrderByIdDesc();
    // Spring Data сам построит: WHERE master_id=? AND status=? AND appt_datetime BETWEEN ? AND ?
    List<Appointment> findByMasterAndStatusAndApptDatetimeBetween(
            Master master, AppointmentStatus status, LocalDateTime from, LocalDateTime to);

    @Query("SELECT SUM(a.priceFact * pt.percentRate / 100) " +
            "FROM Appointment a JOIN a.service s JOIN s.type pt " +
            "WHERE a.master = :master AND a.status = :status " +
            "AND a.apptDatetime >= :from AND a.apptDatetime < :to")
    BigDecimal sumPercentForMaster(@Param("master") Master master,
                                   @Param("status") AppointmentStatus status,
                                   @Param("from") LocalDateTime from,
                                   @Param("to") LocalDateTime to);

    @Query("SELECT a.master.fullName, SUM(a.priceFact) FROM Appointment a " +
            "WHERE a.status = :status GROUP BY a.master.fullName ORDER BY SUM(a.priceFact) DESC")
    List<Object[]> revenueByMaster(@Param("status") AppointmentStatus status);

    @Query("SELECT a.service.name, SUM(a.priceFact) FROM Appointment a " +
            "WHERE a.status = :status GROUP BY a.service.name ORDER BY SUM(a.priceFact) DESC")
    List<Object[]> revenueByService(@Param("status") AppointmentStatus status);

    @Query("SELECT a.master.fullName, SUM(a.priceFact) FROM Appointment a " +
            "WHERE a.status = :status AND a.apptDatetime >= :from AND a.apptDatetime < :to " +
            "GROUP BY a.master.fullName ORDER BY SUM(a.priceFact) DESC")
    List<Object[]> revenueByMasterBetween(@Param("status") AppointmentStatus status,
                                          @Param("from") LocalDateTime from, @Param("to") LocalDateTime to);

    @Query("SELECT a.service.name, SUM(a.priceFact) FROM Appointment a " +
            "WHERE a.status = :status AND a.apptDatetime >= :from AND a.apptDatetime < :to " +
            "GROUP BY a.service.name ORDER BY SUM(a.priceFact) DESC")
    List<Object[]> revenueByServiceBetween(@Param("status") AppointmentStatus status,
                                           @Param("from") LocalDateTime from, @Param("to") LocalDateTime to);
    @Query("SELECT SUM(a.priceFact * pt.percentRate / 100) " +
            "FROM Appointment a JOIN a.service s JOIN s.type pt " +
            "WHERE a.master = :master AND a.status = :status AND a.salary IS NULL " +
            "AND a.apptDatetime >= :from AND a.apptDatetime < :to")
    BigDecimal sumUnpaidPercentForMaster(@Param("master") Master master,
                                         @Param("status") AppointmentStatus status,
                                         @Param("from") LocalDateTime from,
                                         @Param("to") LocalDateTime to);

    List<Appointment> findByMasterAndStatusAndSalaryIsNullAndApptDatetimeBetween(
            Master master, AppointmentStatus status, LocalDateTime from, LocalDateTime to);

    List<Appointment> findBySalary(Salary salary);
}
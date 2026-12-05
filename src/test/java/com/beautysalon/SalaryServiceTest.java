package com.beautysalon;

import com.beautysalon.entity.*;
import com.beautysalon.enums.AppointmentStatus;
import com.beautysalon.repository.AppointmentRepository;
import com.beautysalon.repository.MasterRepository;
import com.beautysalon.repository.PaymentRepository;
import com.beautysalon.repository.SalaryRepository;
import com.beautysalon.repository.StaffRepository;
import com.beautysalon.service.SalaryService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class SalaryServiceTest {

    @Mock SalaryRepository salaryRepository;
    @Mock AppointmentRepository appointmentRepository;
    @Mock MasterRepository masterRepository;
    @Mock StaffRepository staffRepository;
    @Mock PaymentRepository paymentRepository;
    @InjectMocks SalaryService salaryService;

    // сравнение денег по значению, без учёта количества знаков после запятой
    private static void assertMoney(String expected, BigDecimal actual) {
        assertEquals(0, new BigDecimal(expected).compareTo(actual),
                () -> "ожидалось " + expected + ", получено " + actual);
    }

    private Staff staffWithSalary(int base) {
        Staff s = new Staff();
        s.setId(7L);
        s.setBaseSalary(base);
        return s;
    }

    // оклад 20000 + премия 10% = 22000; НДФЛ 13% = 2860; на руки = 19140
    @Test
    void staffSalaryIsTaxedWithNdfl13Percent() {
        Staff staff = staffWithSalary(20000);
        when(staffRepository.findById(7L)).thenReturn(Optional.of(staff));
        when(salaryRepository.findByStaffAndPeriod(staff, "2026-11")).thenReturn(Optional.empty());
        when(salaryRepository.save(any(Salary.class))).thenAnswer(inv -> inv.getArgument(0));

        Salary s = salaryService.calculateStaff("2026-11", 7L, new BigDecimal("10"));

        assertMoney("2000.00", s.getPercentAmount());
        assertMoney("22000.00", s.getTotal());
        assertMoney("2860.00", s.getNdflAmount());
        assertMoney("19140.00", s.getNetAmount());
    }

    // процент мастера берётся от оплаты визита по ставке типа процедуры: 15% от 1000 = 150
    @Test
    void masterGetsPercentOfCompletedVisitByProcedureRate() {
        Master master = new Master();
        master.setId(5L);
        master.setBaseSalary(20000);

        ProcedureType type = new ProcedureType();
        type.setPercentRate(new BigDecimal("15"));
        SalonService service = new SalonService();
        service.setType(type);

        Appointment visit = new Appointment();
        visit.setId(9L);
        visit.setService(service);
        visit.setStatus(AppointmentStatus.completed);
        visit.setPriceFact(new BigDecimal("1000.00"));

        Payment payment = new Payment();
        payment.setAmount(new BigDecimal("1000.00"));

        when(masterRepository.findById(5L)).thenReturn(Optional.of(master));
        when(salaryRepository.findByMasterAndPeriod(master, "2026-11")).thenReturn(Optional.empty());
        when(salaryRepository.save(any(Salary.class))).thenAnswer(inv -> inv.getArgument(0));
        when(appointmentRepository.findByMasterAndStatusAndSalaryIsNullAndApptDatetimeBetween(
                eq(master), eq(AppointmentStatus.completed),
                any(LocalDateTime.class), any(LocalDateTime.class)))
                .thenReturn(List.of(visit));
        when(appointmentRepository.findBySalary(any(Salary.class))).thenReturn(List.of(visit));
        when(paymentRepository.findFirstByAppointmentIdOrderByIdDesc(9L)).thenReturn(Optional.of(payment));

        Salary s = salaryService.calculateMaster("2026-11", 5L);

        assertMoney("150.00", s.getPercentAmount());
        assertMoney("20150.00", s.getTotal());
    }

    // выплата ставит на руки в paidAmount и фиксирует дату выплаты
    @Test
    void payingSetsPaidAmountToNetAndPaidAt() {
        Salary s = new Salary();
        s.setId(1L);
        s.setNetAmount(new BigDecimal("19140.00"));
        s.setPaidAmount(BigDecimal.ZERO);
        when(salaryRepository.findById(1L)).thenReturn(Optional.of(s));

        salaryService.pay(1L);

        assertMoney("19140.00", s.getPaidAmount());
        assertNotNull(s.getPaidAt());
        verify(salaryRepository).save(s);
    }

    // если выплачено полностью, повторная выплата ничего не меняет
    @Test
    void payingAgainDoesNothingWhenNothingIsPending() {
        Salary s = new Salary();
        s.setId(1L);
        s.setNetAmount(new BigDecimal("100.00"));
        s.setPaidAmount(new BigDecimal("100.00"));
        when(salaryRepository.findById(1L)).thenReturn(Optional.of(s));

        salaryService.pay(1L);

        verify(salaryRepository, never()).save(any(Salary.class));
    }

    // начисление с выплатой удалять нельзя
    @Test
    void cannotDeleteSalaryThatWasAlreadyPaid() {
        Salary s = new Salary();
        s.setId(2L);
        s.setPaidAmount(new BigDecimal("100.00"));
        when(salaryRepository.findById(2L)).thenReturn(Optional.of(s));

        assertThrows(IllegalStateException.class, () -> salaryService.deleteUnpaid(2L));
        verify(salaryRepository, never()).delete(any(Salary.class));
    }

    // перерасчёт не может опустить сумму на руки ниже уже выплаченной
    @Test
    void recalculationCannotDropNetBelowAlreadyPaidAmount() {
        Staff staff = staffWithSalary(20000);
        Salary s = new Salary();
        s.setId(3L);
        s.setStaff(staff);
        s.setBaseAmount(new BigDecimal("20000.00"));
        s.setBonusPercent(BigDecimal.ZERO);
        s.setPaidAmount(new BigDecimal("30000.00"));
        when(salaryRepository.findById(3L)).thenReturn(Optional.of(s));

        assertThrows(IllegalStateException.class, () -> salaryService.recalculate(3L));
        verify(salaryRepository, never()).save(any(Salary.class));
    }
}
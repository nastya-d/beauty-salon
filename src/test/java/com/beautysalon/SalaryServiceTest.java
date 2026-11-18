package com.beautysalon;

import com.beautysalon.entity.*;
import com.beautysalon.enums.AppointmentStatus;
import com.beautysalon.repository.AppointmentRepository;
import com.beautysalon.repository.MasterRepository;
import com.beautysalon.repository.SalaryRepository;
import com.beautysalon.repository.StaffRepository;
import com.beautysalon.service.SalaryService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class SalaryServiceTest {

    @Mock SalaryRepository salaryRepository;
    @Mock AppointmentRepository appointmentRepository;
    @Mock MasterRepository masterRepository;
    @Mock StaffRepository staffRepository;
    @InjectMocks SalaryService service;

    private Staff administrator() {
        Staff s = new Staff();
        s.setId(1L);
        s.setFullName("Иванова Анна");
        s.setJobTitle("Администратор");
        s.setBaseSalary(30000);
        s.setHiredDate(LocalDate.of(2025, 1, 1));
        return s;
    }

    private Master master() {
        Master m = new Master();
        m.setId(2L);
        m.setFullName("Петрова Мария");
        m.setBaseSalary(20000);
        return m;
    }

    private Appointment completedVisit(Master m, BigDecimal price, BigDecimal percentRate) {
        ProcedureType pt = new ProcedureType();
        pt.setPercentRate(percentRate);

        SalonService srv = new SalonService();
        srv.setType(pt);

        Appointment a = new Appointment();
        a.setMaster(m);
        a.setService(srv);
        a.setStatus(AppointmentStatus.completed);
        a.setPriceFact(price);
        return a;
    }

    @BeforeEach
    void saveReturnsItsArgument() {
        lenient().when(salaryRepository.save(any(Salary.class))).thenAnswer(i -> i.getArgument(0));
    }

    @Test
    void staffSalaryCalculatesPremiumAndNdfl13Percent() {
        when(staffRepository.findById(1L)).thenReturn(Optional.of(administrator()));
        when(salaryRepository.findByStaffAndPeriod(any(), eq("2026-10"))).thenReturn(Optional.empty());

        Salary s = service.calculateStaff("2026-10", 1L, new BigDecimal("20"));

        assertEquals(0, new BigDecimal("6000.00").compareTo(s.getPercentAmount()));
        assertEquals(0, new BigDecimal("36000.00").compareTo(s.getTotal()));
        assertEquals(0, new BigDecimal("4680.00").compareTo(s.getNdflAmount()));
        assertEquals(0, new BigDecimal("31320.00").compareTo(s.getNetAmount()));
        assertEquals(0, new BigDecimal("31320.00").compareTo(s.getPendingAmount()));
    }

    @Test
    void existingRowIsUpdatedNotDuplicatedAndShowsPendingAfterPayment() {
        Staff staff = administrator();
        when(staffRepository.findById(1L)).thenReturn(Optional.of(staff));

        Salary existing = new Salary();
        existing.setId(10L);
        existing.setStaff(staff);
        existing.setPeriod("2026-10");
        existing.setBaseAmount(new BigDecimal("30000.00"));
        existing.setBonusPercent(new BigDecimal("10"));
        existing.setTotal(new BigDecimal("33000.00"));
        existing.setNdflAmount(new BigDecimal("4290.00"));
        existing.setNetAmount(new BigDecimal("28710.00"));
        existing.setPaidAmount(new BigDecimal("28710.00"));
        when(salaryRepository.findByStaffAndPeriod(staff, "2026-10")).thenReturn(Optional.of(existing));

        // повышаем премию до 20% — доплата в ту же строку
        Salary s = service.calculateStaff("2026-10", 1L, new BigDecimal("20"));

        assertSame(existing, s);
        assertEquals(0, new BigDecimal("36000.00").compareTo(s.getTotal()));
        assertEquals(0, new BigDecimal("31320.00").compareTo(s.getNetAmount()));
        assertEquals(0, new BigDecimal("28710.00").compareTo(s.getPaidAmount()));
        assertEquals(0, new BigDecimal("2610.00").compareTo(s.getPendingAmount()));
        verify(salaryRepository, times(1)).save(existing);
    }

    @Test
    void cannotLowerAccruedBelowAlreadyPaid() {
        Staff staff = administrator();
        when(staffRepository.findById(1L)).thenReturn(Optional.of(staff));

        Salary existing = new Salary();
        existing.setStaff(staff);
        existing.setPeriod("2026-10");
        existing.setBaseAmount(new BigDecimal("30000.00"));
        existing.setPaidAmount(new BigDecimal("30000.00"));
        when(salaryRepository.findByStaffAndPeriod(staff, "2026-10")).thenReturn(Optional.of(existing));

        // премия 0% -> на руки 26100 < уже выплаченных 30000
        assertThrows(IllegalStateException.class,
                () -> service.calculateStaff("2026-10", 1L, BigDecimal.ZERO));
    }

    @Test
    void masterVisitsAfterPaymentAreAddedToSameRow() {
        Master m = master();
        when(masterRepository.findById(2L)).thenReturn(Optional.of(m));

        Salary existing = new Salary();
        existing.setId(5L);
        existing.setMaster(m);
        existing.setPeriod("2026-11");
        existing.setBaseAmount(new BigDecimal("20000.00"));
        existing.setPercentAmount(new BigDecimal("1000.00"));
        existing.setTotal(new BigDecimal("21000.00"));
        existing.setNdflAmount(new BigDecimal("2730.00"));
        existing.setNetAmount(new BigDecimal("18270.00"));
        existing.setPaidAmount(new BigDecimal("18270.00"));

        Appointment oldVisit = completedVisit(m, new BigDecimal("5000.00"), new BigDecimal("20"));
        Appointment newVisit = completedVisit(m, new BigDecimal("10000.00"), new BigDecimal("20"));

        when(salaryRepository.findByMasterAndPeriod(m, "2026-11")).thenReturn(Optional.of(existing));
        when(appointmentRepository.findByMasterAndStatusAndSalaryIsNullAndApptDatetimeBetween(
                eq(m), eq(AppointmentStatus.completed), any(), any()))
                .thenReturn(List.of(newVisit));
        when(appointmentRepository.findBySalary(existing)).thenReturn(List.of(oldVisit, newVisit));

        Salary updated = service.calculateMaster("2026-11", 2L);

        assertEquals(existing, newVisit.getSalary());
        assertEquals(0, new BigDecimal("3000.00").compareTo(updated.getPercentAmount()));
        assertEquals(0, new BigDecimal("23000.00").compareTo(updated.getTotal()));
        assertEquals(0, new BigDecimal("2990.00").compareTo(updated.getNdflAmount()));
        assertEquals(0, new BigDecimal("20010.00").compareTo(updated.getNetAmount()));
        // 20010 - 18270 = 1740 к доплате
        assertEquals(0, new BigDecimal("1740.00").compareTo(updated.getPendingAmount()));
    }

    @Test
    void missingBonusIsRejected() {
        when(staffRepository.findById(1L)).thenReturn(Optional.of(administrator()));

        assertThrows(IllegalArgumentException.class,
                () -> service.calculateStaff("2026-10", 1L, null));
    }

    @Test
    void deleteUnpaidRejectsPartiallyPaidAndUnlinksVisits() {
        Salary paid = new Salary();
        paid.setId(1L);
        paid.setPaidAmount(new BigDecimal("1000.00"));
        when(salaryRepository.findById(1L)).thenReturn(Optional.of(paid));

        assertThrows(IllegalStateException.class, () -> service.deleteUnpaid(1L));
        verify(salaryRepository, never()).delete(any());

        Salary unpaid = new Salary();
        unpaid.setId(2L);
        unpaid.setPaidAmount(BigDecimal.ZERO);
        Appointment a = new Appointment();
        a.setSalary(unpaid);
        when(salaryRepository.findById(2L)).thenReturn(Optional.of(unpaid));
        when(appointmentRepository.findBySalary(unpaid)).thenReturn(List.of(a));

        service.deleteUnpaid(2L);

        assertNull(a.getSalary());
        verify(appointmentRepository).saveAll(List.of(a));
        verify(salaryRepository).delete(unpaid);
    }
}
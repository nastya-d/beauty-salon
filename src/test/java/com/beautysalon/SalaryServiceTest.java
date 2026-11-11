package com.beautysalon;

import com.beautysalon.entity.Salary;
import com.beautysalon.entity.Staff;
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
    @InjectMocks
    SalaryService service;

    private Staff administrator() {
        Staff s = new Staff();
        s.setId(1L);
        s.setFullName("Иванова Анна");
        s.setJobTitle("Администратор");
        s.setBaseSalary(30000);
        s.setHiredDate(LocalDate.of(2025, 1, 1));
        return s;
    }

    @BeforeEach
    void saveReturnsItsArgument() {
        lenient().when(salaryRepository.save(any(Salary.class))).thenAnswer(i -> i.getArgument(0));
    }

    @Test
    void premiumIsPercentOfBaseSalary() {
        when(staffRepository.findById(1L)).thenReturn(Optional.of(administrator()));

        Salary s = service.calculateStaff("2026-10", 1L, new BigDecimal("20"));

        assertEquals(0, new BigDecimal("6000.00").compareTo(s.getPercentAmount()));
        assertEquals(0, new BigDecimal("36000.00").compareTo(s.getTotal()));
    }

    @Test
    void baseSalaryIsZeroWhenMonthAlreadyPaid() {
        Staff staff = administrator();
        when(staffRepository.findById(1L)).thenReturn(Optional.of(staff));
        when(salaryRepository.existsByStaffAndPeriodAndPaidAtIsNotNull(staff, "2026-10")).thenReturn(true);

        Salary s = service.calculateStaff("2026-10", 1L, new BigDecimal("20"));

        assertEquals(0, BigDecimal.ZERO.compareTo(s.getBaseAmount()));
        assertEquals(0, new BigDecimal("6000.00").compareTo(s.getTotal()));
    }

    @Test
    void openRecordIsUpdatedNotDuplicated() {
        Staff staff = administrator();
        when(staffRepository.findById(1L)).thenReturn(Optional.of(staff));

        Salary open = new Salary();
        open.setStaff(staff);
        open.setPeriod("2026-10");
        open.setBaseAmount(new BigDecimal("30000"));
        open.setBonusPercent(new BigDecimal("10"));
        when(salaryRepository.findFirstByStaffAndPeriodAndPaidAtIsNull(staff, "2026-10"))
                .thenReturn(Optional.of(open));

        Salary s = service.calculateStaff("2026-10", 1L, new BigDecimal("20"));

        assertSame(open, s);
        assertEquals(0, new BigDecimal("6000.00").compareTo(s.getPercentAmount()));
        verify(salaryRepository, times(1)).save(any(Salary.class));
    }

    @Test
    void missingBonusIsRejected() {
        when(staffRepository.findById(1L)).thenReturn(Optional.of(administrator()));

        assertThrows(IllegalArgumentException.class,
                () -> service.calculateStaff("2026-10", 1L, null));
    }
}
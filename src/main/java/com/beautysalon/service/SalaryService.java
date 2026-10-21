package com.beautysalon.service;

import com.beautysalon.entity.Master;
import com.beautysalon.entity.Salary;
import com.beautysalon.enums.AppointmentStatus;
import com.beautysalon.repository.AppointmentRepository;
import com.beautysalon.repository.MasterRepository;
import com.beautysalon.repository.SalaryRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.YearMonth;

@Service
public class SalaryService {

    private final SalaryRepository salaryRepository;
    private final AppointmentRepository appointmentRepository;
    private final MasterRepository masterRepository;

    public SalaryService(SalaryRepository salaryRepository,
                         AppointmentRepository appointmentRepository,
                         MasterRepository masterRepository) {
        this.salaryRepository = salaryRepository;
        this.appointmentRepository = appointmentRepository;
        this.masterRepository = masterRepository;
    }

    public Salary calculate(String period, Long masterId) {
        Master master = masterRepository.findById(masterId).orElseThrow();

        // защита от двойного начисления (UNIQUE в БД + проверка здесь)
        if (salaryRepository.findByMasterAndPeriod(master, period).isPresent()) {
            throw new IllegalStateException("Зарплата за " + period + " уже начислена");
        }

        // период '2026-09' → с 1 сентября 00:00 до 1 октября 00:00
        YearMonth ym = YearMonth.parse(period);
        LocalDateTime from = ym.atDay(1).atStartOfDay();
        LocalDateTime to = ym.plusMonths(1).atDay(1).atStartOfDay();

        // процент = сумма (цена визита × ставка типа / 100) по завершённым визитам
        BigDecimal percent = appointmentRepository.sumPercentForMaster(
                master, AppointmentStatus.completed, from, to);
        if (percent == null) {
            percent = BigDecimal.ZERO;   // визитов не было — процент 0
        }

        Salary salary = new Salary();
        salary.setMaster(master);
        salary.setPeriod(period);
        salary.setBaseAmount(master.getBaseSalary());
        salary.setPercentAmount(percent);
        salary.setTotal(master.getBaseSalary().add(percent));
        salary.setPaidAt(null);          // начислена, но не выплачена
        return salaryRepository.save(salary);
    }

    @Transactional
    public void recalculate(Long salaryId) {
        Salary salary = salaryRepository.findById(salaryId).orElseThrow();

        if (salary.getPaidAt() != null) {
            throw new IllegalStateException("Выплаченная зарплата не подлежит перерасчёту");
        }

        YearMonth ym = YearMonth.parse(salary.getPeriod());
        LocalDateTime from = ym.atDay(1).atStartOfDay();
        LocalDateTime to = ym.plusMonths(1).atDay(1).atStartOfDay();

        BigDecimal percent = appointmentRepository.sumPercentForMaster(
                salary.getMaster(), AppointmentStatus.completed, from, to);
        if (percent == null) {
            percent = BigDecimal.ZERO;
        }

        salary.setPercentAmount(percent);
        salary.setTotal(salary.getBaseAmount().add(percent));
        salaryRepository.save(salary);
    }
}
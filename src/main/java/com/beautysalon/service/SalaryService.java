package com.beautysalon.service;

import com.beautysalon.entity.Appointment;
import com.beautysalon.entity.Master;
import com.beautysalon.entity.Salary;
import com.beautysalon.enums.AppointmentStatus;
import com.beautysalon.repository.AppointmentRepository;
import com.beautysalon.repository.MasterRepository;
import com.beautysalon.repository.SalaryRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.util.List;
import java.util.Optional;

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

    @Transactional
    public Salary calculate(String period, Long masterId) {
        Master master = masterRepository.findById(masterId).orElseThrow();

        // если есть невыплаченное начисление за этот период, пересчитываем его
        Optional<Salary> open = salaryRepository.findFirstByMasterAndPeriodAndPaidAtIsNull(master, period);
        if (open.isPresent()) {
            recalculate(open.get().getId());
            return open.get();
        }

        // оклад начисляем только один раз за период
        boolean basePaid = salaryRepository.existsByMasterAndPeriodAndPaidAtIsNotNull(master, period);
        BigDecimal base = basePaid ? BigDecimal.ZERO : master.getBaseSalary();

        Salary salary = new Salary();
        salary.setMaster(master);
        salary.setPeriod(period);
        salary.setBaseAmount(base);
        salary.setPercentAmount(BigDecimal.ZERO);
        salary.setTotal(base);
        salary.setPaidAt(null);
        salaryRepository.save(salary);

        attachVisits(salary);
        return salary;
    }

    @Transactional
    public void recalculate(Long salaryId) {
        Salary salary = salaryRepository.findById(salaryId).orElseThrow();

        if (salary.getPaidAt() != null) {
            throw new IllegalStateException("Выплаченная зарплата не подлежит перерасчёту");
        }

        // отвязываем визиты этого начисления, затем считаем заново
        List<Appointment> own = appointmentRepository.findBySalary(salary);
        own.forEach(a -> a.setSalary(null));
        appointmentRepository.saveAll(own);
        appointmentRepository.flush();

        attachVisits(salary);
    }

    // берём завершённые визиты месяца, которые ещё не вошли ни в одну выплату,
    // привязываем их к начислению и считаем процент по ним
    private void attachVisits(Salary salary) {
        YearMonth ym = YearMonth.parse(salary.getPeriod());
        LocalDateTime from = ym.atDay(1).atStartOfDay();
        LocalDateTime to = ym.plusMonths(1).atDay(1).atStartOfDay();

        List<Appointment> free = appointmentRepository
                .findByMasterAndStatusAndSalaryIsNullAndApptDatetimeBetween(
                        salary.getMaster(), AppointmentStatus.completed, from, to);

        BigDecimal percent = BigDecimal.ZERO;
        for (Appointment a : free) {
            BigDecimal rate = a.getService().getType().getPercentRate();
            BigDecimal part = a.getPriceFact()
                    .multiply(rate)
                    .divide(BigDecimal.valueOf(100), 2, RoundingMode.HALF_UP);
            percent = percent.add(part);
            a.setSalary(salary);
        }
        appointmentRepository.saveAll(free);

        salary.setPercentAmount(percent);
        salary.setTotal(salary.getBaseAmount().add(percent));
        salaryRepository.save(salary);
    }
}
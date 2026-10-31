package com.beautysalon.service;

import com.beautysalon.entity.Appointment;
import com.beautysalon.entity.Master;
import com.beautysalon.entity.Salary;
import com.beautysalon.entity.Staff;
import com.beautysalon.enums.AppointmentStatus;
import com.beautysalon.repository.AppointmentRepository;
import com.beautysalon.repository.MasterRepository;
import com.beautysalon.repository.SalaryRepository;
import com.beautysalon.repository.StaffRepository;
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

    private static final BigDecimal HUNDRED = BigDecimal.valueOf(100);

    private final SalaryRepository salaryRepository;
    private final AppointmentRepository appointmentRepository;
    private final MasterRepository masterRepository;
    private final StaffRepository staffRepository;

    public SalaryService(SalaryRepository salaryRepository,
                         AppointmentRepository appointmentRepository,
                         MasterRepository masterRepository,
                         StaffRepository staffRepository) {
        this.salaryRepository = salaryRepository;
        this.appointmentRepository = appointmentRepository;
        this.masterRepository = masterRepository;
        this.staffRepository = staffRepository;
    }

    // ---------- мастер: оклад + процент от завершённых визитов ----------
    @Transactional
    public Salary calculateMaster(String period, Long masterId) {
        Master master = masterRepository.findById(masterId).orElseThrow();

        Optional<Salary> open = salaryRepository.findFirstByMasterAndPeriodAndPaidAtIsNull(master, period);
        if (open.isPresent()) {
            recalculate(open.get().getId());
            return open.get();
        }

        boolean basePaid = salaryRepository.existsByMasterAndPeriodAndPaidAtIsNotNull(master, period);
        BigDecimal base = basePaid ? BigDecimal.ZERO : BigDecimal.valueOf(master.getBaseSalary());

        Salary s = new Salary();
        s.setMaster(master);
        s.setPeriod(period);
        s.setBaseAmount(base);
        s.setPercentAmount(BigDecimal.ZERO);
        s.setTotal(base);
        salaryRepository.save(s);

        attachVisits(s);
        return s;
    }

    // ---------- сотрудник: оклад + премия (процент от оклада, задаётся при расчёте) ----------
    @Transactional
    public Salary calculateStaff(String period, Long staffId, BigDecimal bonusPercent) {
        Staff staff = staffRepository.findById(staffId).orElseThrow();
        if (bonusPercent == null) {
            throw new IllegalArgumentException("Укажите процент премии");
        }

        Optional<Salary> open = salaryRepository.findFirstByStaffAndPeriodAndPaidAtIsNull(staff, period);
        Salary s;
        if (open.isPresent()) {
            s = open.get();
            s.setBonusPercent(bonusPercent);
        } else {
            boolean basePaid = salaryRepository.existsByStaffAndPeriodAndPaidAtIsNotNull(staff, period);
            s = new Salary();
            s.setStaff(staff);
            s.setPeriod(period);
            s.setBonusPercent(bonusPercent);
            s.setBaseAmount(basePaid ? BigDecimal.ZERO : BigDecimal.valueOf(staff.getBaseSalary()));
        }
        applyStaffPremium(s);
        return salaryRepository.save(s);
    }

    @Transactional
    public void recalculate(Long salaryId) {
        Salary s = salaryRepository.findById(salaryId).orElseThrow();
        if (s.getPaidAt() != null) {
            throw new IllegalStateException("Выплаченная зарплата не подлежит перерасчёту");
        }

        if (s.getStaff() != null) {
            applyStaffPremium(s);
            salaryRepository.save(s);
            return;
        }

        List<Appointment> own = appointmentRepository.findBySalary(s);
        own.forEach(a -> a.setSalary(null));
        appointmentRepository.saveAll(own);
        appointmentRepository.flush();
        attachVisits(s);
    }

    // премия = оклад сотрудника × процент / 100
    private void applyStaffPremium(Salary s) {
        BigDecimal fullBase = BigDecimal.valueOf(s.getStaff().getBaseSalary());
        BigDecimal premium = fullBase.multiply(s.getBonusPercent())
                .divide(HUNDRED, 2, RoundingMode.HALF_UP);
        s.setPercentAmount(premium);
        s.setTotal(s.getBaseAmount().add(premium));
    }

    // берём завершённые визиты месяца, которые ещё не вошли ни в одну выплату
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
            BigDecimal part = a.getPriceFact().multiply(rate).divide(HUNDRED, 2, RoundingMode.HALF_UP);
            percent = percent.add(part);
            a.setSalary(salary);
        }
        appointmentRepository.saveAll(free);

        salary.setPercentAmount(percent);
        salary.setTotal(salary.getBaseAmount().add(percent));
        salaryRepository.save(salary);
    }
}
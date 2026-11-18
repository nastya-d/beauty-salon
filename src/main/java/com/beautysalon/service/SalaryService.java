package com.beautysalon.service;

import com.beautysalon.entity.*;
import com.beautysalon.enums.AppointmentStatus;
import com.beautysalon.repository.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.util.List;

@Service
public class SalaryService {

    private static final BigDecimal HUNDRED = BigDecimal.valueOf(100);
    public static final BigDecimal NDFL_RATE = new BigDecimal("0.13");

    private final SalaryRepository salaryRepository;
    private final AppointmentRepository appointmentRepository;
    private final MasterRepository masterRepository;
    private final StaffRepository staffRepository;
    private final PaymentRepository paymentRepository;

    public SalaryService(SalaryRepository salaryRepository,
                         AppointmentRepository appointmentRepository,
                         MasterRepository masterRepository,
                         StaffRepository staffRepository, PaymentRepository paymentRepository) {
        this.salaryRepository = salaryRepository;
        this.appointmentRepository = appointmentRepository;
        this.masterRepository = masterRepository;
        this.staffRepository = staffRepository;
        this.paymentRepository = paymentRepository;
    }

    // ---------- мастер: одна строка на месяц, оклад + процент от завершённых визитов ----------
    @Transactional
    public Salary calculateMaster(String period, Long masterId) {
        Master master = masterRepository.findById(masterId).orElseThrow();

        Salary s = salaryRepository.findByMasterAndPeriod(master, period).orElseGet(() -> {
            Salary created = new Salary();
            created.setMaster(master);
            created.setPeriod(period);
            created.setBaseAmount(BigDecimal.valueOf(master.getBaseSalary()));
            created.setPaidAmount(BigDecimal.ZERO);
            return salaryRepository.save(created);
        });

        // если выплат ещё не было, подтягиваем актуальный оклад мастера
        if (s.getPaidAmount().signum() == 0) {
            s.setBaseAmount(BigDecimal.valueOf(master.getBaseSalary()));
        }

        recalculateMasterVisits(s);
        return s;
    }

    // ---------- сотрудник: одна строка на месяц, оклад + премия в % ----------
    @Transactional
    public Salary calculateStaff(String period, Long staffId, BigDecimal bonusPercent) {
        Staff staff = staffRepository.findById(staffId).orElseThrow();
        if (bonusPercent == null) {
            throw new IllegalArgumentException("Укажите процент премии");
        }

        Salary s = salaryRepository.findByStaffAndPeriod(staff, period).orElseGet(() -> {
            Salary created = new Salary();
            created.setStaff(staff);
            created.setPeriod(period);
            created.setBaseAmount(BigDecimal.valueOf(staff.getBaseSalary()));
            created.setPaidAmount(BigDecimal.ZERO);
            return created;
        });

        if (s.getPaidAmount().signum() == 0) {
            s.setBaseAmount(BigDecimal.valueOf(staff.getBaseSalary()));
        }

        s.setBonusPercent(bonusPercent);
        applyStaffPremium(s);
        recalculateTotals(s);
        return salaryRepository.save(s);
    }

    // перерасчёт работает в том числе после выплаты — доначисляет новые визиты в ту же строку
    @Transactional
    public void recalculate(Long salaryId) {
        Salary s = salaryRepository.findById(salaryId).orElseThrow();

        if (s.getStaff() != null) {
            if (s.getPaidAmount().signum() == 0) {
                s.setBaseAmount(BigDecimal.valueOf(s.getStaff().getBaseSalary()));
            }
            applyStaffPremium(s);
            recalculateTotals(s);
            salaryRepository.save(s);
            return;
        }

        if (s.getPaidAmount().signum() == 0) {
            s.setBaseAmount(BigDecimal.valueOf(s.getMaster().getBaseSalary()));
        }
        recalculateMasterVisits(s);
    }

    // выплата или доплата остатка директором
    @Transactional
    public void pay(Long salaryId) {
        Salary s = salaryRepository.findById(salaryId).orElseThrow();
        if (s.getPendingAmount().signum() > 0) {
            s.setPaidAmount(s.getNetAmount());
            s.setPaidAt(LocalDateTime.now());
            salaryRepository.save(s);
        }
    }

    // удаление разрешено только если ещё не было ни одной выплаты
    @Transactional
    public void deleteUnpaid(Long salaryId) {
        Salary s = salaryRepository.findById(salaryId).orElseThrow();
        if (s.getPaidAmount().signum() > 0) {
            throw new IllegalStateException("Нельзя удалить начисление, по которому уже произведена выплата");
        }
        List<Appointment> linked = appointmentRepository.findBySalary(s);
        if (!linked.isEmpty()) {
            linked.forEach(a -> a.setSalary(null));
            appointmentRepository.saveAll(linked);
        }
        salaryRepository.delete(s);
    }

    private void applyStaffPremium(Salary s) {
        BigDecimal bonusPct = s.getBonusPercent() == null ? BigDecimal.ZERO : s.getBonusPercent();
        BigDecimal premium = s.getBaseAmount().multiply(bonusPct)
                .divide(HUNDRED, 2, RoundingMode.HALF_UP);
        s.setPercentAmount(premium);
    }

    private void recalculateMasterVisits(Salary s) {
        YearMonth ym = YearMonth.parse(s.getPeriod());
        LocalDateTime from = ym.atDay(1).atStartOfDay();
        LocalDateTime to = ym.plusMonths(1).atDay(1).atStartOfDay();

        // привязываем новые завершённые визиты месяца к этой строке зарплаты
        List<Appointment> free = appointmentRepository
                .findByMasterAndStatusAndSalaryIsNullAndApptDatetimeBetween(
                        s.getMaster(), AppointmentStatus.completed, from, to);
        if (!free.isEmpty()) {
            free.forEach(a -> a.setSalary(s));
            appointmentRepository.saveAll(free);
        }

        // суммируем процент по всем завершённым визитам, привязанным к этой строке
        List<Appointment> allVisits = appointmentRepository.findBySalary(s);
        BigDecimal percent = BigDecimal.ZERO;
        for (Appointment a : allVisits) {
            if (a.getStatus() == AppointmentStatus.completed) {
                BigDecimal baseForPercent = paymentRepository.findFirstByAppointmentIdOrderByIdDesc(a.getId())
                        .map(Payment::getAmount)
                        .orElse(a.getPriceFact());
                BigDecimal rate = a.getService().getType().getPercentRate();
                BigDecimal part = baseForPercent.multiply(rate)
                        .divide(HUNDRED, 2, RoundingMode.HALF_UP);
                percent = percent.add(part);
            }
        }
        s.setPercentAmount(percent);
        recalculateTotals(s);
        salaryRepository.save(s);
    }

    private void recalculateTotals(Salary s) {
        BigDecimal accrued = s.getBaseAmount().add(s.getPercentAmount())
                .setScale(2, RoundingMode.HALF_UP);
        BigDecimal ndfl = accrued.multiply(NDFL_RATE)
                .setScale(2, RoundingMode.HALF_UP);
        BigDecimal net = accrued.subtract(ndfl);

        BigDecimal paid = s.getPaidAmount() == null ? BigDecimal.ZERO : s.getPaidAmount();
        if (net.compareTo(paid) < 0) {
            throw new IllegalStateException(
                    "Сумма на руки (" + net + ") не может стать меньше уже выплаченной (" + paid + ")");
        }
        s.setTotal(accrued);
        s.setNdflAmount(ndfl);
        s.setNetAmount(net);
    }
}
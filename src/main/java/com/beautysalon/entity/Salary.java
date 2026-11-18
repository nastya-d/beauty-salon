package com.beautysalon.entity;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.YearMonth;

@Entity
@Table(name = "salaries")
public class Salary {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // ровно одно из двух: мастер или сотрудник
    @ManyToOne
    @JoinColumn(name = "master_id")
    private Master master;

    @ManyToOne
    @JoinColumn(name = "staff_id")
    private Staff staff;

    @Column(nullable = false, length = 7)
    private String period;

    @Column(name = "base_amount", nullable = false)
    private BigDecimal baseAmount = BigDecimal.ZERO;

    // для мастера — процент от услуг, для сотрудника — премия
    @Column(name = "percent_amount", nullable = false)
    private BigDecimal percentAmount = BigDecimal.ZERO;

    // процент премии от оклада (только для сотрудников)
    @Column(name = "bonus_percent")
    private BigDecimal bonusPercent;

    // всего начислено до НДФЛ (baseAmount + percentAmount)
    @Column(nullable = false)
    private BigDecimal total = BigDecimal.ZERO;

    // НДФЛ 13% от начисленной суммы
    @Column(name = "ndfl_amount", nullable = false)
    private BigDecimal ndflAmount = BigDecimal.ZERO;

    // к выплате на руки за весь месяц (total - ndflAmount)
    @Column(name = "net_amount", nullable = false)
    private BigDecimal netAmount = BigDecimal.ZERO;

    // уже выплачено на руки
    @Column(name = "paid_amount", nullable = false)
    private BigDecimal paidAmount = BigDecimal.ZERO;

    @Column(name = "paid_at")
    private LocalDateTime paidAt;

    private static final String[] MONTHS_RU = {
            "Январь", "Февраль", "Март", "Апрель", "Май", "Июнь",
            "Июль", "Август", "Сентябрь", "Октябрь", "Ноябрь", "Декабрь"
    };

    @Transient
    public String getPeriodFormatted() {
        if (period == null || !period.contains("-")) return period;
        try {
            YearMonth ym = YearMonth.parse(period);
            return MONTHS_RU[ym.getMonthValue() - 1] + " " + ym.getYear();
        } catch (Exception e) {
            return period;
        }
    }

    // остаток к доплате на руки (не хранится в БД)
    @Transient
    public BigDecimal getPendingAmount() {
        BigDecimal net = netAmount == null ? BigDecimal.ZERO : netAmount;
        BigDecimal paid = paidAmount == null ? BigDecimal.ZERO : paidAmount;
        BigDecimal diff = net.subtract(paid);
        return diff.signum() > 0 ? diff : BigDecimal.ZERO;
    }

    @Transient
    public boolean isHasPending() {
        return getPendingAmount().signum() > 0;
    }

    @Transient
    public boolean isPartiallyPaid() {
        return paidAmount != null && paidAmount.signum() > 0 && isHasPending();
    }

    @Transient
    public boolean isFullyPaid() {
        return paidAmount != null && paidAmount.signum() > 0 && !isHasPending();
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public Master getMaster() { return master; }
    public void setMaster(Master master) { this.master = master; }

    public Staff getStaff() { return staff; }
    public void setStaff(Staff staff) { this.staff = staff; }

    public String getPeriod() { return period; }
    public void setPeriod(String period) { this.period = period; }

    public BigDecimal getBaseAmount() { return baseAmount; }
    public void setBaseAmount(BigDecimal baseAmount) { this.baseAmount = baseAmount; }

    public BigDecimal getPercentAmount() { return percentAmount; }
    public void setPercentAmount(BigDecimal percentAmount) { this.percentAmount = percentAmount; }

    public BigDecimal getBonusPercent() { return bonusPercent; }
    public void setBonusPercent(BigDecimal bonusPercent) { this.bonusPercent = bonusPercent; }

    public BigDecimal getTotal() { return total; }
    public void setTotal(BigDecimal total) { this.total = total; }

    public BigDecimal getNdflAmount() { return ndflAmount; }
    public void setNdflAmount(BigDecimal ndflAmount) { this.ndflAmount = ndflAmount; }

    public BigDecimal getNetAmount() { return netAmount; }
    public void setNetAmount(BigDecimal netAmount) { this.netAmount = netAmount; }

    public BigDecimal getPaidAmount() { return paidAmount; }
    public void setPaidAmount(BigDecimal paidAmount) { this.paidAmount = paidAmount; }

    public LocalDateTime getPaidAt() { return paidAt; }
    public void setPaidAt(LocalDateTime paidAt) { this.paidAt = paidAt; }
}
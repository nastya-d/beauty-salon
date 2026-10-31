package com.beautysalon.entity;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;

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
    private BigDecimal baseAmount;

    // для мастера — процент от услуг, для сотрудника — премия
    @Column(name = "percent_amount", nullable = false)
    private BigDecimal percentAmount;

    // процент премии от оклада (только для сотрудников)
    @Column(name = "bonus_percent")
    private BigDecimal bonusPercent;

    @Column(nullable = false)
    private BigDecimal total;

    @Column(name = "paid_at")
    private LocalDateTime paidAt;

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

    public LocalDateTime getPaidAt() { return paidAt; }
    public void setPaidAt(LocalDateTime paidAt) { this.paidAt = paidAt; }
}
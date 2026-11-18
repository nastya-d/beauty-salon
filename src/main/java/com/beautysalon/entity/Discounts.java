package com.beautysalon.util;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;

public final class Discounts {

    private static final BigDecimal HUNDRED = BigDecimal.valueOf(100);

    private Discounts() {}

    // попадает ли дата визита в окно ±3 дня от дня рождения клиента
    public static boolean isBirthdayWindow(LocalDate birthDate, LocalDate visitDate) {
        if (birthDate == null || visitDate == null) return false;
        int year = visitDate.getYear();
        for (int y = year - 1; y <= year + 1; y++) {
            LocalDate bdInYear = birthDate.withYear(y);
            if (Math.abs(ChronoUnit.DAYS.between(visitDate, bdInYear)) <= 3) {
                return true;
            }
        }
        return false;
    }

    // выделенный НДС "в том числе": сумма * ставка / (100 + ставка)
    public static BigDecimal calcVatIncluded(BigDecimal amount, BigDecimal vatRate) {
        if (amount == null || vatRate == null || amount.signum() <= 0 || vatRate.signum() <= 0) {
            return BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
        }
        return amount.multiply(vatRate)
                .divide(HUNDRED.add(vatRate), 2, RoundingMode.HALF_UP);
    }
}
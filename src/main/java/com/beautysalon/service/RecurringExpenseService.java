package com.beautysalon.service;

import com.beautysalon.entity.Expense;
import com.beautysalon.entity.RecurringExpense;
import com.beautysalon.repository.ExpenseRepository;
import com.beautysalon.repository.RecurringExpenseRepository;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;

@Service
public class RecurringExpenseService implements ApplicationRunner {

    private final RecurringExpenseRepository recurringRepo;
    private final ExpenseRepository expenseRepo;

    public RecurringExpenseService(RecurringExpenseRepository recurringRepo,
                                   ExpenseRepository expenseRepo) {
        this.recurringRepo = recurringRepo;
        this.expenseRepo = expenseRepo;
    }

    @Override
    public void run(ApplicationArguments args) {
        generateDueExpenses();
    }

    // каждый день в 00:05
    @Scheduled(cron = "0 5 0 * * *")
    @Transactional
    public void generateDueExpenses() {
        LocalDate today = LocalDate.now();
        YearMonth currentMonth = YearMonth.from(today);
        List<RecurringExpense> templates = recurringRepo.findByIsActiveTrue();

        for (RecurringExpense t : templates) {
            YearMonth ym = YearMonth.parse(t.getStartMonth());
            while (!ym.isAfter(currentMonth)) {
                int day = Math.min(t.getDayOfMonth(), ym.lengthOfMonth());
                LocalDate expDate = ym.atDay(day);
                String period = ym.toString();

                if (!expDate.isAfter(today)
                        && !expenseRepo.existsByRecurringIdAndRecurringPeriod(t.getId(), period)) {
                    Expense e = new Expense();
                    e.setCategory(t.getCategory());
                    e.setAmount(t.getAmount());
                    e.setExpDate(expDate);
                    e.setComment(t.getComment() == null ? "Регулярный платёж" : t.getComment());
                    e.setRecurringId(t.getId());
                    e.setRecurringPeriod(period);
                    expenseRepo.save(e);
                }
                ym = ym.plusMonths(1);
            }
        }
    }
}
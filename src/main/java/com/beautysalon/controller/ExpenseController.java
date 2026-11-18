package com.beautysalon.controller;

import com.beautysalon.entity.Expense;
import com.beautysalon.entity.RecurringExpense;
import com.beautysalon.repository.ExpenseRepository;
import com.beautysalon.repository.RecurringExpenseRepository;
import com.beautysalon.repository.SalaryRepository;
import com.beautysalon.service.RecurringExpenseService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.*;

@Controller
public class ExpenseController {

    private static final List<String> BASE_CATEGORIES = List.of(
            "Аренда", "Материалы", "Коммуналка", "Интернет и связь",
            "Реклама", "Оборудование", "Хозтовары", "Прочее"
    );

    private static final String[] MONTHS_RU = {
            "Январь", "Февраль", "Март", "Апрель", "Май", "Июнь",
            "Июль", "Август", "Сентябрь", "Октябрь", "Ноябрь", "Декабрь"
    };

    public record ExpenseRow(
            String period,
            String periodFormatted,
            Long id,
            Long recurringId,
            LocalDate expDate,
            String category,
            String categoryClass,
            BigDecimal amount,
            String comment,
            boolean computedSalary,
            boolean recurring,
            boolean planned
    ) {}

    private final ExpenseRepository expenseRepository;
    private final RecurringExpenseRepository recurringRepository;
    private final SalaryRepository salaryRepository;
    private final RecurringExpenseService recurringService;

    public ExpenseController(ExpenseRepository expenseRepository,
                             RecurringExpenseRepository recurringRepository,
                             SalaryRepository salaryRepository,
                             RecurringExpenseService recurringService) {
        this.expenseRepository = expenseRepository;
        this.recurringRepository = recurringRepository;
        this.salaryRepository = salaryRepository;
        this.recurringService = recurringService;
    }

    @GetMapping("/expenses")
    public String expensesPage(Model model) {
        recurringService.generateDueExpenses();

        List<Expense> expenses = expenseRepository.findAllByOrderByExpDateDesc();
        List<RecurringExpense> activeTemplates = recurringRepository.findByIsActiveTrue();

        Map<String, BigDecimal> paidSalaries = new HashMap<>();
        for (Object[] row : salaryRepository.sumPaidByPeriod()) {
            paidSalaries.put((String) row[0], (BigDecimal) row[1]);
        }

        // активные шаблоны, у которых дата списания в текущем месяце ещё не наступила,
        // тоже показываем в таблице как запланированные на этот месяц
        YearMonth currentMonth = YearMonth.now();
        String currentPeriod = currentMonth.toString();
        List<ExpenseRow> plannedForCurrent = new ArrayList<>();
        for (RecurringExpense t : activeTemplates) {
            YearMonth start = YearMonth.parse(t.getStartMonth());
            if (!start.isAfter(currentMonth)
                    && !expenseRepository.existsByRecurringIdAndRecurringPeriod(t.getId(), currentPeriod)) {
                LocalDate plannedDate = currentMonth.atDay(Math.min(t.getDayOfMonth(), currentMonth.lengthOfMonth()));
                plannedForCurrent.add(new ExpenseRow(
                        currentPeriod, formatPeriod(currentPeriod), null, t.getId(),
                        plannedDate, t.getCategory(), categoryCss(t.getCategory()),
                        t.getAmount(), t.getComment(), false, true, true));
            }
        }

        TreeSet<String> periods = new TreeSet<>(Comparator.reverseOrder());
        expenses.forEach(e -> periods.add(YearMonth.from(e.getExpDate()).toString()));
        periods.addAll(paidSalaries.keySet());
        if (!plannedForCurrent.isEmpty()) {
            periods.add(currentPeriod);
        }

        List<ExpenseRow> rows = new ArrayList<>();
        for (String period : periods) {
            String periodTitle = formatPeriod(period);

            // запланированные на текущий месяц регулярные расходы
            if (period.equals(currentPeriod)) {
                plannedForCurrent.sort(Comparator.comparing(ExpenseRow::expDate).reversed());
                rows.addAll(plannedForCurrent);
            }

            // обычные и уже созданные регулярные расходы
            for (Expense e : expenses) {
                if (YearMonth.from(e.getExpDate()).toString().equals(period)) {
                    rows.add(new ExpenseRow(
                            period, periodTitle, e.getId(), e.getRecurringId(),
                            e.getExpDate(), e.getCategory(), categoryCss(e.getCategory()),
                            e.getAmount(), e.getComment(),
                            false, e.getRecurringId() != null, false));
                }
            }

            // вычисляемая строка выплаченных зарплат за месяц
            BigDecimal salSum = paidSalaries.get(period);
            if (salSum != null && salSum.signum() > 0) {
                rows.add(new ExpenseRow(
                        period, periodTitle, null, null, null,
                        "Зарплаты сотрудников", "cat-salary", salSum,
                        "Выплачено по ведомости (на руки)",
                        true, false, false));
            }
        }

        model.addAttribute("rows", rows);
        return "expenses";
    }

    @GetMapping("/expenses/new")
    public String newForm(Model model) {
        Expense e = new Expense();
        e.setExpDate(LocalDate.now());
        fillFormModel(model, e, false, null);
        return "expense-form";
    }

    @PostMapping("/expenses")
    public String create(@RequestParam String category,
                         @RequestParam String amount,
                         @RequestParam String expDate,
                         @RequestParam(required = false) String comment,
                         @RequestParam(defaultValue = "false") boolean recurring,
                         Model model) {
        Expense e = new Expense();
        fillFromForm(e, category, amount, expDate, comment);
        String error = validate(category, amount, expDate, recurring);
        if (error != null) {
            fillFormModel(model, e, recurring, null);
            model.addAttribute("error", error);
            return "expense-form";
        }

        if (recurring) {
            RecurringExpense tpl = new RecurringExpense();
            tpl.setCategory(e.getCategory());
            tpl.setAmount(e.getAmount());
            tpl.setDayOfMonth(e.getExpDate().getDayOfMonth());
            tpl.setStartMonth(YearMonth.from(e.getExpDate()).toString());
            tpl.setComment(e.getComment());
            tpl.setActive(true);
            recurringRepository.save(tpl);
            recurringService.generateDueExpenses();
        } else {
            expenseRepository.save(e);
        }
        return "redirect:/expenses";
    }

    @GetMapping("/expenses/{id}/edit")
    public String editForm(@PathVariable Long id, Model model) {
        Expense e = expenseRepository.findById(id).orElseThrow();
        boolean isRecurring = e.getRecurringId() != null && recurringRepository.findById(e.getRecurringId())
                .map(r -> Boolean.TRUE.equals(r.getActive()))
                .orElse(false);
        fillFormModel(model, e, isRecurring, null);
        return "expense-form";
    }

    @PostMapping("/expenses/{id}/edit")
    public String update(@PathVariable Long id,
                         @RequestParam String category,
                         @RequestParam String amount,
                         @RequestParam String expDate,
                         @RequestParam(required = false) String comment,
                         @RequestParam(defaultValue = "false") boolean recurring,
                         Model model) {
        Expense shown = new Expense();
        shown.setId(id);
        fillFromForm(shown, category, amount, expDate, comment);
        String error = validate(category, amount, expDate, recurring);
        if (error != null) {
            fillFormModel(model, shown, recurring, null);
            model.addAttribute("error", error);
            return "expense-form";
        }

        Expense existing = expenseRepository.findById(id).orElseThrow();
        existing.setCategory(shown.getCategory());
        existing.setAmount(shown.getAmount());
        existing.setExpDate(shown.getExpDate());
        existing.setComment(shown.getComment());

        if (recurring) {
            RecurringExpense tpl = existing.getRecurringId() != null
                    ? recurringRepository.findById(existing.getRecurringId()).orElseGet(RecurringExpense::new)
                    : new RecurringExpense();
            tpl.setCategory(shown.getCategory());
            tpl.setAmount(shown.getAmount());
            tpl.setDayOfMonth(shown.getExpDate().getDayOfMonth());
            if (tpl.getStartMonth() == null) {
                tpl.setStartMonth(YearMonth.from(shown.getExpDate()).toString());
            }
            tpl.setComment(shown.getComment());
            tpl.setActive(true);
            recurringRepository.save(tpl);

            existing.setRecurringId(tpl.getId());
            if (existing.getRecurringPeriod() == null) {
                existing.setRecurringPeriod(YearMonth.from(shown.getExpDate()).toString());
            }
        } else if (existing.getRecurringId() != null) {
            recurringRepository.findById(existing.getRecurringId()).ifPresent(tpl -> {
                tpl.setActive(false);
                recurringRepository.save(tpl);
            });
        }

        expenseRepository.save(existing);
        return "redirect:/expenses";
    }

    @PostMapping("/expenses/{id}/delete")
    public String deleteExpense(@PathVariable Long id) {
        expenseRepository.deleteById(id);
        return "redirect:/expenses";
    }

    // редактирование и удаление запланированного (ещё не наступившего в текущем месяце) авторасхода
    @GetMapping("/expenses/recurring/{id}/edit")
    public String editPlanned(@PathVariable Long id, Model model) {
        RecurringExpense tpl = recurringRepository.findById(id).orElseThrow();
        YearMonth now = YearMonth.now();
        Expense fake = new Expense();
        fake.setCategory(tpl.getCategory());
        fake.setAmount(tpl.getAmount());
        fake.setExpDate(now.atDay(Math.min(tpl.getDayOfMonth(), now.lengthOfMonth())));
        fake.setComment(tpl.getComment());
        fillFormModel(model, fake, Boolean.TRUE.equals(tpl.getActive()), id);
        return "expense-form";
    }

    @PostMapping("/expenses/recurring/{id}/edit")
    public String updatePlanned(@PathVariable Long id,
                                @RequestParam String category,
                                @RequestParam String amount,
                                @RequestParam String expDate,
                                @RequestParam(required = false) String comment,
                                @RequestParam(defaultValue = "false") boolean recurring,
                                Model model) {
        Expense shown = new Expense();
        fillFromForm(shown, category, amount, expDate, comment);
        String error = validate(category, amount, expDate, recurring);
        if (error != null) {
            fillFormModel(model, shown, recurring, id);
            model.addAttribute("error", error);
            return "expense-form";
        }
        RecurringExpense tpl = recurringRepository.findById(id).orElseThrow();
        tpl.setCategory(shown.getCategory());
        tpl.setAmount(shown.getAmount());
        tpl.setDayOfMonth(shown.getExpDate().getDayOfMonth());
        tpl.setComment(shown.getComment());
        tpl.setActive(recurring);
        recurringRepository.save(tpl);
        recurringService.generateDueExpenses();
        return "redirect:/expenses";
    }

    @PostMapping("/expenses/recurring/{id}/delete")
    public String deleteRecurring(@PathVariable Long id) {
        recurringRepository.deleteById(id);
        return "redirect:/expenses";
    }

    private void fillFormModel(Model model, Expense expense, boolean recurring, Long templateId) {
        model.addAttribute("expense", expense);
        model.addAttribute("recurring", recurring);
        model.addAttribute("templateId", templateId);
        model.addAttribute("categories", allCategories());
    }

    private List<String> allCategories() {
        LinkedHashSet<String> set = new LinkedHashSet<>(BASE_CATEGORIES);
        set.addAll(expenseRepository.findDistinctCategories());
        return new ArrayList<>(set);
    }

    private String categoryCss(String category) {
        if (category == null) return "cat-other";
        return switch (category.trim().toLowerCase()) {
            case "аренда" -> "cat-rent";
            case "материалы" -> "cat-materials";
            case "коммуналка" -> "cat-utilities";
            case "интернет и связь" -> "cat-internet";
            case "реклама" -> "cat-ads";
            case "оборудование" -> "cat-equipment";
            case "хозтовары" -> "cat-household";
            default -> "cat-other";
        };
    }

    private String formatPeriod(String period) {
        try {
            YearMonth ym = YearMonth.parse(period);
            return MONTHS_RU[ym.getMonthValue() - 1] + " " + ym.getYear();
        } catch (Exception e) {
            return period;
        }
    }

    private String validate(String category, String amount, String expDate, boolean recurring) {
        if (category == null || category.isBlank()) return "Укажите категорию";
        BigDecimal sum = parseAmount(amount);
        if (sum == null || sum.compareTo(BigDecimal.ZERO) <= 0) return "Сумма должна быть больше нуля";
        LocalDate d = parseDate(expDate);
        if (d == null) return "Укажите корректную дату";
        if (d.isBefore(LocalDate.of(2000, 1, 1))) return "Дата расхода не может быть раньше 2000 года";
        // для обычного разового расхода не даём ставить дату в будущем; для регулярного можно запланировать день в текущем месяце
        if (!recurring && d.isAfter(LocalDate.now())) {
            return "Дата разового расхода не может быть в будущем";
        }
        return null;
    }

    private void fillFromForm(Expense e, String category, String amount, String expDate, String comment) {
        e.setCategory(category == null ? null : category.trim());
        e.setAmount(parseAmount(amount));
        e.setExpDate(parseDate(expDate));
        e.setComment(blankToNull(comment));
    }

    private BigDecimal parseAmount(String s) {
        try {
            return new BigDecimal(s.trim().replace(',', '.'));
        } catch (Exception ex) {
            return null;
        }
    }

    private LocalDate parseDate(String s) {
        try {
            return LocalDate.parse(s.trim());
        } catch (Exception ex) {
            return null;
        }
    }

    private String blankToNull(String s) {
        return (s == null || s.isBlank()) ? null : s.trim();
    }
}
-- 1. Сначала посмотри, что попадёт под удаление (проверка)
SELECT id, appt_datetime, status, price_fact, salary_id FROM appointments WHERE YEAR(appt_datetime) > 2030;
SELECT id, period, total, paid_amount FROM salaries WHERE period > '2030-12';
SELECT id, exp_date, category, amount FROM expenses WHERE YEAR(exp_date) > 2030;

-- 2. Удаляем оплаты по этим записям
DELETE FROM payments
WHERE YEAR(paid_at) > 2030
   OR appointment_id IN (SELECT id FROM appointments WHERE YEAR(appt_datetime) > 2030);

-- 3. Отвязываем записи от зарплат > 2030 года
UPDATE appointments
SET salary_id = NULL
WHERE salary_id IN (SELECT id FROM salaries WHERE period > '2030-12');

-- 4. Удаляем сами тестовые записи, зарплаты и расходы
DELETE FROM appointments WHERE YEAR(appt_datetime) > 2030;
DELETE FROM salaries     WHERE period > '2030-12';
DELETE FROM expenses     WHERE YEAR(exp_date) > 2030;
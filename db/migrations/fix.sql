-- 1. Добавляем поля НДФЛ (13%), суммы "на руки" и фактически выплаченной суммы
ALTER TABLE salaries
    ADD COLUMN ndfl_amount DECIMAL(10, 2) NOT NULL DEFAULT 0.00 AFTER total,
    ADD COLUMN net_amount  DECIMAL(10, 2) NOT NULL DEFAULT 0.00 AFTER ndfl_amount,
    ADD COLUMN paid_amount DECIMAL(10, 2) NOT NULL DEFAULT 0.00 AFTER net_amount;

-- 2. Заполняем новые поля для существующих записей
UPDATE salaries
SET ndfl_amount = ROUND(total * 0.13, 2),
    net_amount  = total - ROUND(total * 0.13, 2),
    paid_amount = CASE
                      WHEN paid_at IS NOT NULL THEN total - ROUND(total * 0.13, 2)
                      ELSE 0.00
        END;

-- 3. Если в БД уже накопилось больше одной строки на мастера/сотрудника в месяц —
--    безопасно объединяем их в одну строку с минимальным id
DROP TEMPORARY TABLE IF EXISTS tmp_salary_merge;
CREATE TEMPORARY TABLE tmp_salary_merge AS
SELECT MIN(id)             AS keep_id,
       master_id,
       staff_id,
       period,
       SUM(base_amount)    AS sum_base,
       SUM(percent_amount) AS sum_percent,
       MAX(bonus_percent)  AS max_bonus,
       SUM(total)          AS sum_total,
       SUM(paid_amount)    AS sum_paid,
       MAX(paid_at)        AS max_paid_at
FROM salaries
GROUP BY master_id, staff_id, period
HAVING COUNT(*) > 1;

-- Перевешиваем визиты с дубликатов на основную строку
UPDATE appointments a
    JOIN salaries s ON a.salary_id = s.id
    JOIN tmp_salary_merge t
    ON ((s.master_id IS NOT NULL AND s.master_id = t.master_id)
        OR (s.staff_id  IS NOT NULL AND s.staff_id  = t.staff_id))
        AND s.period = t.period
SET a.salary_id = t.keep_id
WHERE s.id <> t.keep_id;

-- Обновляем основную строку
UPDATE salaries s
    JOIN tmp_salary_merge t ON s.id = t.keep_id
SET s.base_amount    = t.sum_base,
    s.percent_amount = t.sum_percent,
    s.bonus_percent  = t.max_bonus,
    s.total          = t.sum_total,
    s.ndfl_amount    = ROUND(t.sum_total * 0.13, 2),
    s.net_amount     = t.sum_total - ROUND(t.sum_total * 0.13, 2),
    s.paid_amount    = t.sum_paid,
    s.paid_at        = t.max_paid_at;

-- Удаляем объединённые дубликаты
DELETE s FROM salaries s
                  JOIN tmp_salary_merge t
                       ON ((s.master_id IS NOT NULL AND s.master_id = t.master_id)
                           OR (s.staff_id  IS NOT NULL AND s.staff_id  = t.staff_id))
                           AND s.period = t.period
WHERE s.id <> t.keep_id;

DROP TEMPORARY TABLE IF EXISTS tmp_salary_merge;

-- 4. Гарантируем на уровне БД: одна запись на человека в месяц
ALTER TABLE salaries
    ADD UNIQUE KEY uq_salaries_master_period (master_id, period),
    ADD UNIQUE KEY uq_salaries_staff_period (staff_id, period);
-- db/migrations/fix.sql
-- Идемпотентная миграция: каждый шаг проверяет, нужен ли он, поэтому
-- безопасно запускать повторно и на частично изменённой базе.

DELIMITER //

DROP PROCEDURE IF EXISTS mig_add_col//
CREATE PROCEDURE mig_add_col(IN p_table VARCHAR(64), IN p_col VARCHAR(64), IN p_def TEXT)
BEGIN
    IF NOT EXISTS (SELECT 1 FROM information_schema.COLUMNS
                   WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = p_table AND COLUMN_NAME = p_col) THEN
        SET @mig_ddl = CONCAT('ALTER TABLE `', p_table, '` ADD COLUMN `', p_col, '` ', p_def);
        PREPARE mig_stmt FROM @mig_ddl;
        EXECUTE mig_stmt;
        DEALLOCATE PREPARE mig_stmt;
    END IF;
END//

DROP PROCEDURE IF EXISTS mig_add_key//
CREATE PROCEDURE mig_add_key(IN p_table VARCHAR(64), IN p_name VARCHAR(64), IN p_ddl TEXT)
BEGIN
    IF NOT EXISTS (SELECT 1 FROM information_schema.STATISTICS
                   WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = p_table AND INDEX_NAME = p_name) THEN
        SET @mig_ddl = CONCAT('ALTER TABLE `', p_table, '` ADD ', p_ddl);
        PREPARE mig_stmt FROM @mig_ddl;
        EXECUTE mig_stmt;
        DEALLOCATE PREPARE mig_stmt;
    END IF;
END//

DROP PROCEDURE IF EXISTS mig_add_fk//
CREATE PROCEDURE mig_add_fk(IN p_table VARCHAR(64), IN p_name VARCHAR(64), IN p_ddl TEXT)
BEGIN
    IF NOT EXISTS (SELECT 1 FROM information_schema.TABLE_CONSTRAINTS
                   WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = p_table
                     AND CONSTRAINT_NAME = p_name AND CONSTRAINT_TYPE = 'FOREIGN KEY') THEN
        SET @mig_ddl = CONCAT('ALTER TABLE `', p_table, '` ADD ', p_ddl);
        PREPARE mig_stmt FROM @mig_ddl;
        EXECUTE mig_stmt;
        DEALLOCATE PREPARE mig_stmt;
    END IF;
END//

DELIMITER ;

-- ШАГ 1. Таблица регулярных расходов
CREATE TABLE IF NOT EXISTS `recurring_expenses` (
                                                    `id` bigint NOT NULL AUTO_INCREMENT,
                                                    `category` varchar(100) COLLATE utf8mb4_unicode_ci NOT NULL,
                                                    `amount` decimal(10,2) NOT NULL,
                                                    `day_of_month` int NOT NULL DEFAULT 1,
                                                    `start_month` char(7) COLLATE utf8mb4_unicode_ci NOT NULL,
                                                    `comment` varchar(255) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
                                                    `is_active` tinyint(1) NOT NULL DEFAULT 1,
                                                    PRIMARY KEY (`id`),
                                                    CONSTRAINT `recurring_chk_amount` CHECK (`amount` > 0)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- ШАГ 2. expenses
CALL mig_add_col('expenses', 'recurring_id', 'bigint NULL');
CALL mig_add_col('expenses', 'recurring_period', 'char(7) NULL');
CALL mig_add_key('expenses', 'uq_exp_recurring_period',
                 'UNIQUE KEY `uq_exp_recurring_period` (`recurring_id`, `recurring_period`)');
CALL mig_add_fk('expenses', 'fk_exp_recurring',
                'CONSTRAINT `fk_exp_recurring` FOREIGN KEY (`recurring_id`) REFERENCES `recurring_expenses` (`id`) ON DELETE SET NULL');

-- ШАГ 3. masters
CALL mig_add_col('masters', 'staff_id', 'bigint NULL');
CALL mig_add_key('masters', 'fk_master_staff', 'KEY `fk_master_staff` (`staff_id`)');
CALL mig_add_fk('masters', 'fk_master_staff',
                'CONSTRAINT `fk_master_staff` FOREIGN KEY (`staff_id`) REFERENCES `staff` (`id`)');

-- ШАГ 4. payments
CALL mig_add_col('payments', 'discount_percent', 'decimal(5,2) NOT NULL DEFAULT 0.00');
CALL mig_add_col('payments', 'discount_amount', 'decimal(10,2) NOT NULL DEFAULT 0.00');
CALL mig_add_col('payments', 'discount_reason', 'varchar(100) NULL');
CALL mig_add_col('payments', 'vat_rate', 'decimal(5,2) NOT NULL DEFAULT 22.00');
CALL mig_add_col('payments', 'vat_amount', 'decimal(10,2) NOT NULL DEFAULT 0.00');

-- Заполняем НДС только у строк, где он ещё не посчитан (vat_amount = 0)
UPDATE `payments`
SET `vat_amount` = ROUND(`amount` * `vat_rate` / (100 + `vat_rate`), 2)
WHERE `vat_amount` = 0 AND `amount` > 0;

-- ШАГ 5. salaries
CALL mig_add_col('salaries', 'ndfl_amount', 'decimal(10,2) NOT NULL DEFAULT 0.00');
CALL mig_add_col('salaries', 'net_amount', 'decimal(10,2) NOT NULL DEFAULT 0.00');
CALL mig_add_col('salaries', 'paid_amount', 'decimal(10,2) NOT NULL DEFAULT 0.00');
CALL mig_add_key('salaries', 'uq_salary_master_period',
                 'UNIQUE KEY `uq_salary_master_period` (`master_id`, `period`)');
CALL mig_add_key('salaries', 'uq_salary_staff_period',
                 'UNIQUE KEY `uq_salary_staff_period` (`staff_id`, `period`)');

-- Заполняем только строки, где расчёт ещё не сделан (net_amount = 0)
UPDATE `salaries` SET
                      `ndfl_amount` = ROUND(`total` * 0.13, 2),
                      `net_amount`  = `total` - ROUND(`total` * 0.13, 2),
                      `paid_amount` = IF(`paid_at` IS NULL, 0, `total` - ROUND(`total` * 0.13, 2))
WHERE `net_amount` = 0 AND `total` > 0;

DROP PROCEDURE IF EXISTS mig_add_col;
DROP PROCEDURE IF EXISTS mig_add_key;
DROP PROCEDURE IF EXISTS mig_add_fk;
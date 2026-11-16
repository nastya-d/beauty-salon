SET NAMES utf8mb4;
UPDATE staff
SET job_title = 'Мастер'
WHERE id IN (SELECT staff_id FROM masters WHERE staff_id IS NOT NULL);
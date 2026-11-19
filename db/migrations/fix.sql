INSERT IGNORE INTO users (login, password_hash, role, full_name, is_active)
VALUES
    ('ivanova', 'ivanova123', 'ADMIN',    'Иванова Анна',    TRUE),
    ('petrova', 'petrova123', 'DIRECTOR', 'Петрова Мария',   TRUE);

INSERT INTO staff (full_name, job_title, base_salary, hired_date, is_active, user_id)
SELECT u.full_name, 'Администратор', 35000, '2026-01-01', TRUE, u.id
FROM users u
WHERE u.login = 'ivanova'
  AND NOT EXISTS (SELECT 1 FROM staff s WHERE s.user_id = u.id);
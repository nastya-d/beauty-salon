ALTER TABLE masters
    ADD COLUMN staff_id BIGINT NULL,
    ADD UNIQUE KEY uq_masters_staff (staff_id),
    ADD CONSTRAINT fk_masters_staff FOREIGN KEY (staff_id) REFERENCES staff (id);
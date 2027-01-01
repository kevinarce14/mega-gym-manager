-- Quién registró cada cosa (sección 5.9 de CLAUDE.md).
-- NULL en lo anterior a esta versión, porque ese dato no se guardaba, y en los datos de la demo.
-- Sin ON DELETE: la base no deja borrar a un usuario que registró algo. Para sacarle el acceso se lo desactiva.

ALTER TABLE payments    ADD COLUMN created_by BIGINT REFERENCES users (id);
ALTER TABLE day_passes  ADD COLUMN created_by BIGINT REFERENCES users (id);
ALTER TABLE drink_sales ADD COLUMN created_by BIGINT REFERENCES users (id);
ALTER TABLE members     ADD COLUMN created_by BIGINT REFERENCES users (id);

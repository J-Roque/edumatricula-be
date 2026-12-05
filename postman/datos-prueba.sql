-- Usuarios de prueba para Postman (solo desarrollo local).
-- La cuenta de secretaría la crea la API al arrancar; aquí se agregan un estudiante y un docente.
--
-- Contraseñas (cifradas con BCrypt):
--   estudiante@edumatricula.local  ->  Estudiante2026!
--   docente@edumatricula.local     ->  Docente2026!
--
-- Ejecutar con la API arrancada al menos una vez (para que exista la tabla usuario):
--   docker exec -i edumatricula-postgres psql -U edumatricula -d edumatricula < postman/datos-prueba.sql

INSERT INTO usuario (correo, contrasena, rol, activo) VALUES
	('estudiante@edumatricula.local', '$2a$10$VJfnnOPl6.6F28e2irw5GOxABEluxZLDUi94Jw98Y7Z1vXxgu.ebi', 'ESTUDIANTE', true),
	('docente@edumatricula.local', '$2a$10$oMEWyba5QMKn/dDXcCvpfu.Wh/QLny4iFAH6UpWVYkit7t4LBGYhu', 'DOCENTE', true)
ON CONFLICT (correo) DO NOTHING;

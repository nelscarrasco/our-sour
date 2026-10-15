-- =============================================================================
--  Our Sour · MICROSERVICIOS · auth-service
--  data-auth.sql  ·  seed SINTETICO del esquema oursour_auth
-- -----------------------------------------------------------------------------
--  Anexo seccion 5: prohibido usar datos reales. Todo ficticio.
--
--  Credenciales de prueba (hash BCrypt, coste 10 — tomadas del seed de Nelson):
--    admin@oursour.cl      / Admin123!   -> ROLE_ADMIN
--    valentina@demo.cl     / Demo123!    -> ROLE_USER
--    matias@demo.cl        / Demo123!    -> ROLE_USER
--
--  IDs FIJOS Y COORDINADOS CON order-service:
--    usuario 1 = admin, 2 = Valentina, 3 = Matias.
--    order-service referencia usuario_id 2 y 3 como identificadores OPACOS
--    (sin FK, porque viven en otro servicio). Si cambias estos IDs, avisa a order.
-- =============================================================================

-- 1. ROLES
INSERT INTO rol (id, nombre) VALUES
  (1, 'ROLE_USER'),
  (2, 'ROLE_ADMIN');

-- 2. USUARIOS
-- Las cuentas admin se crean SOLO aqui: el endpoint de registro asigna siempre ROLE_USER.
INSERT INTO usuario (id, email, password_hash, nombre, activo) VALUES
  (1, 'admin@oursour.cl',  '$2a$10$/x8wDbQQ42GGcsrEz1AqR.4OVg1.UB8qsVjv6kULAlWaCN7uaBAMC', 'Equipo Comercial', TRUE),
  (2, 'valentina@demo.cl', '$2a$10$xfLjr0WzQ3AAg7l37RO2mOEr2th1L7KCRzri2onP0mtiJUe0K9V9u', 'Valentina Rojas',  TRUE),
  (3, 'matias@demo.cl',    '$2a$10$xfLjr0WzQ3AAg7l37RO2mOEr2th1L7KCRzri2onP0mtiJUe0K9V9u', 'Matias Soto',      TRUE);

INSERT INTO usuario_rol (usuario_id, rol_id) VALUES
  (1, 2),
  (2, 1),
  (3, 1);

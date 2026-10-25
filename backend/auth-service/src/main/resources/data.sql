-- datos de prueba
-- usuarios: admin@oursour.cl (Admin123!), valentina@demo.cl y matias@demo.cl (Demo123!)
-- los ids 2 y 3 son los que usa order-service, mejor no cambiarlos

-- roles
INSERT INTO rol (id, nombre) VALUES
  (1, 'ROLE_USER'),
  (2, 'ROLE_ADMIN');

-- usuarios
INSERT INTO usuario (id, email, password_hash, nombre, activo) VALUES
  (1, 'admin@oursour.cl',  '$2a$10$/x8wDbQQ42GGcsrEz1AqR.4OVg1.UB8qsVjv6kULAlWaCN7uaBAMC', 'Equipo Comercial', TRUE),
  (2, 'valentina@demo.cl', '$2a$10$xfLjr0WzQ3AAg7l37RO2mOEr2th1L7KCRzri2onP0mtiJUe0K9V9u', 'Valentina Rojas',  TRUE),
  (3, 'matias@demo.cl',    '$2a$10$xfLjr0WzQ3AAg7l37RO2mOEr2th1L7KCRzri2onP0mtiJUe0K9V9u', 'Matias Soto',      TRUE);

INSERT INTO usuario_rol (usuario_id, rol_id) VALUES
  (1, 2),
  (2, 1),
  (3, 1);

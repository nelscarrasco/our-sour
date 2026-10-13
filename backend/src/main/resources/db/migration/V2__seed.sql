INSERT INTO rol (id, nombre, activo) VALUES
    (1, 'ROLE_ADMIN', 1),
    (2, 'ROLE_USER', 1);

INSERT INTO usuario (id, email, password_hash, nombre, activo) VALUES
    (1, 'admin@oursour.cl', '$2a$10$3R2hG8Qw4drlr6XxK/7Yf.t2k4uCk6hTLU6mUk4xxM7x42fWmYZ3K', 'Administrador', 1),
    (2, 'ana@correo.cl', '$2a$10$2Qqzj8aM1GNlHB5P6cROkO7L7F4ATfVfQT5sqw/y8WlO3TLH6icly', 'Ana', 1),
    (3, 'diego@correo.cl', '$2a$10$9C0Q7lCuVyf2T9Qyl9MwweD8lAlyEj7vDD4qRVh0dbod8uQe7l9vW', 'Diego', 1);

INSERT INTO usuario_rol (usuario_id, rol_id) VALUES
    (1, 1),
    (1, 2),
    (2, 2),
    (3, 2);

INSERT INTO ingrediente (id, nombre, categoria, activo) VALUES
    (1, 'Pisco', 'DESTILADO', 1),
    (2, 'Jugo de limón', 'JUGO', 1),
    (3, 'Azúcar', 'OTRO', 1),
    (4, 'Hielo', 'OTRO', 1),
    (5, 'Menta', 'OTRO', 1),
    (6, 'Frutilla', 'FRUTA', 1),
    (7, 'Ron blanco', 'DESTILADO', 1),
    (8, 'Soda', 'JUGO', 1);

INSERT INTO producto (id, sku, nombre, descripcion, precio_unitario, stock_simulado, ingrediente_id, activo) VALUES
    (1, 'OS-PIS-700', 'Pisco Our Sour 700 ml', 'Destilado para coctelería.', 8990.00, 35, 1, 1),
    (2, 'OS-LIM-250', 'Jugo de limón Our Sour 250 ml', 'Jugo natural de limón.', 3490.00, 40, 2, 1),
    (3, 'OS-AZU-500', 'Azúcar fina Our Sour 500 g', 'Azúcar refinada para preparaciones.', 1990.00, 60, 3, 1),
    (4, 'OS-MEN-030', 'Menta fresca Our Sour', 'Hierbas frescas seleccionadas.', 1490.00, 25, 5, 1),
    (5, 'OS-RON-700', 'Ron blanco Our Sour 700 ml', 'Ron blanco premium.', 9990.00, 20, 7, 1);

INSERT INTO receta (id, titulo, descripcion, preparacion, con_alcohol, imagen_url, producto_id, activo) VALUES
    (1, 'Pisco Sour', 'Clásico chileno con limón y espuma.', 'Agita pisco, limón y azúcar con hielo. Cuela y sirve.', 1, NULL, 1, 1),
    (2, 'Mojito', 'Refrescante con menta y ron.', 'Maja menta con azúcar, agrega ron, limón y hielo. Completa con soda.', 1, NULL, 5, 1),
    (3, 'Limonada de frutilla', 'Bebida sin alcohol para compartir.', 'Licúa frutilla con limón, agua y hielo. Endulza a gusto.', 0, NULL, 2, 1);

INSERT INTO receta_ingrediente (id, receta_id, ingrediente_id, cantidad, unidad, opcional, orden_preparacion) VALUES
    (1, 1, 1, 60.00, 'ML', 0, 1),
    (2, 1, 2, 30.00, 'ML', 0, 2),
    (3, 1, 3, 10.00, 'G', 0, 3),
    (4, 1, 4, 4.00, 'UNIDAD', 1, 4),
    (5, 2, 7, 50.00, 'ML', 0, 1),
    (6, 2, 2, 20.00, 'ML', 0, 2),
    (7, 2, 5, 3.00, 'RAMITA', 0, 3),
    (8, 2, 8, 120.00, 'ML', 1, 4),
    (9, 3, 2, 40.00, 'ML', 0, 1),
    (10, 3, 6, 80.00, 'G', 0, 2),
    (11, 3, 4, 6.00, 'UNIDAD', 1, 3);

INSERT INTO pedido (id, usuario_id, estado, total, creado_en, actualizado_en, activo) VALUES
    (1, 2, 'ABIERTO', 3490.00, '2026-10-11 10:00:00', '2026-10-11 10:05:00', 1),
    (2, 2, 'SOLICITADO', 10980.00, '2026-10-10 18:20:00', '2026-10-10 18:30:00', 1),
    (3, 3, 'COMPLETADO', 9990.00, '2026-10-09 13:15:00', '2026-10-09 14:00:00', 1);

INSERT INTO item_pedido (id, pedido_id, producto_id, cantidad, precio_unitario, subtotal) VALUES
    (1, 1, 2, 1, 3490.00, 3490.00),
    (2, 2, 1, 1, 8990.00, 8990.00),
    (3, 2, 3, 1, 1990.00, 1990.00),
    (4, 3, 5, 1, 9990.00, 9990.00);

INSERT INTO consulta_ingrediente (id, ingrediente_ids_json, incluir_casi_preparables, max_faltantes, creado_en) VALUES
    (1, '[1,2,3,4]', 1, 2, '2026-10-10 09:00:00'),
    (2, '[2,5,7]', 1, 1, '2026-10-10 09:30:00'),
    (3, '[]', 1, 2, '2026-10-11 08:45:00');

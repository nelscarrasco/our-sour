-- datos de ejemplo para el historial y el panel admin

-- pedidos
INSERT INTO pedido (id, usuario_id, usuario_email, estado, total, creado_en) VALUES
  (1, 2, 'valentina@demo.cl', 'SOLICITADO',     13270.00, DATE_SUB(NOW(), INTERVAL 6 DAY)),
  (2, 2, 'valentina@demo.cl', 'ABIERTO',        11780.00, DATE_SUB(NOW(), INTERVAL 1 DAY)),
  (3, 3, 'matias@demo.cl',    'EN_PREPARACION', 13770.00, DATE_SUB(NOW(), INTERVAL 3 DAY));

-- items
INSERT INTO item_pedido (id, pedido_id, producto_id, nombre_producto, sku, cantidad, precio_unitario) VALUES
  (1, 1, 1,  'Mix Sour Clásico 500 ml',       'OS-MIX-001', 2, 4990.00),
  (2, 1, 5,  'Jarabe de Goma Premium 250 ml', 'OS-SYR-001', 1, 3290.00),
  (3, 2, 2,  'Mix Maracuyá 500 ml',           'OS-MIX-002', 1, 5290.00),
  (4, 2, 11, 'Jigger Medidor Doble',          'OS-ACC-003', 1, 6490.00),
  (5, 3, 4,  'Mix Mojito 500 ml',             'OS-MIX-004', 1, 4990.00),
  (6, 3, 7,  'Jugo de Arándano Premium 1 L',  'OS-JUG-001', 2, 4390.00);

-- =============================================================================
--  Our Sour · MICROSERVICIOS · order-service
--  data-order.sql  ·  seed SINTETICO del esquema oursour_order
-- -----------------------------------------------------------------------------
--  Anexo seccion 5: datos ficticios.
--
--  COORDINACION DE IDs OPACOS (no hay FK que los verifique, deben coincidir a mano):
--    usuario_id 2 = valentina@demo.cl, 3 = matias@demo.cl  (existen en oursour_auth)
--    producto_id 1,2,4,5,7,11 existen en oursour_catalog
--
--  COLUMNAS REPLICADAS: nombre_producto, sku y precio_unitario se copian del
--  seed de catalog (data-catalog.sql). Si Nelson cambia un nombre/sku/precio alli,
--  actualiza estas filas para que el historial de la demo sea coherente.
--  Mapeo usado (producto_id -> nombre / sku / precio):
--    1  -> Mix Sour Clásico 500 ml      / OS-MIX-001 / 4990.00
--    2  -> Mix Maracuyá 500 ml          / OS-MIX-002 / 5290.00
--    4  -> Mix Mojito 500 ml            / OS-MIX-004 / 4990.00
--    5  -> Jarabe de Goma Premium 250ml / OS-SYR-001 / 3290.00
--    7  -> Jugo de Arándano Premium 1 L / OS-JUG-001 / 4390.00
--    11 -> Jigger Medidor Doble         / OS-ACC-003 / 6490.00
--
--  Un carrito ABIERTO (usuario 2), un SOLICITADO y uno EN_PREPARACION, para que
--  el historial y el panel admin no arranquen vacios. Como maximo UN ABIERTO por
--  usuario (lo valida PedidoService).
--  Orden impuesto por FK interna: pedido > item_pedido.
-- =============================================================================

-- 1. PEDIDOS (usuario_email replicado del JWT) -------------------------------
INSERT INTO pedido (id, usuario_id, usuario_email, estado, total, creado_en) VALUES
  (1, 2, 'valentina@demo.cl', 'SOLICITADO',     13270.00, DATE_SUB(NOW(), INTERVAL 6 DAY)),
  (2, 2, 'valentina@demo.cl', 'ABIERTO',        11780.00, DATE_SUB(NOW(), INTERVAL 1 DAY)),
  (3, 3, 'matias@demo.cl',    'EN_PREPARACION', 13770.00, DATE_SUB(NOW(), INTERVAL 3 DAY));

-- 2. ITEMS (nombre_producto y sku replicados de catalog) ---------------------
INSERT INTO item_pedido (id, pedido_id, producto_id, nombre_producto, sku, cantidad, precio_unitario) VALUES
  (1, 1, 1,  'Mix Sour Clásico 500 ml',       'OS-MIX-001', 2, 4990.00),
  (2, 1, 5,  'Jarabe de Goma Premium 250 ml', 'OS-SYR-001', 1, 3290.00),
  (3, 2, 2,  'Mix Maracuyá 500 ml',           'OS-MIX-002', 1, 5290.00),
  (4, 2, 11, 'Jigger Medidor Doble',          'OS-ACC-003', 1, 6490.00),
  (5, 3, 4,  'Mix Mojito 500 ml',             'OS-MIX-004', 1, 4990.00),
  (6, 3, 7,  'Jugo de Arándano Premium 1 L',  'OS-JUG-001', 2, 4390.00);

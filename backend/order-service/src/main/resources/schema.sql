-- =============================================================================
--  Our Sour · MICROSERVICIOS · order-service
--  schema-order.sql  ·  esquema oursour_order  ·  MySQL 8.0+  ·  InnoDB  ·  utf8mb4
-- -----------------------------------------------------------------------------
--  CREATE DATABASE oursour_order CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
--  CREATE USER 'order_user'@'%' IDENTIFIED BY '<password>';
--  GRANT ALL PRIVILEGES ON oursour_order.* TO 'order_user'@'%';
--  -- order_user NO recibe permisos sobre oursour_auth ni oursour_catalog (RNF-15)
--
--  Este es el esquema que MAS cambia en el refactor a microservicios.
--
--  FK que MUEREN (apuntaban a otros servicios):
--    pedido.usuario_id      -> usuario (oursour_auth)    => BIGINT OPACO, sin FK
--    item_pedido.producto_id-> producto (oursour_catalog)=> INT OPACO, sin FK
--  La integridad la dan ahora: el JWT validado (usuario existe) y la validacion
--  Feign contra catalog (producto existe y esta activo), NO la base.
--
--  COLUMNAS REPLICADAS (desnormalizacion deliberada, se congelan al transaccionar):
--    pedido.usuario_email        <- del JWT, al confirmar
--    item_pedido.nombre_producto <- de catalog (Feign), al agregar
--    item_pedido.sku             <- de catalog (Feign), al agregar
--    item_pedido.precio_unitario <- de catalog (Feign), al agregar (ya existia)
--  Permiten que el historial y el panel admin NO llamen a auth ni a catalog.
--  El stock NO se replica: se consulta en vivo a catalog al agregar y confirmar.
--
--  La unicidad del carrito ABIERTO (uno por usuario) la valida PedidoService
--  dentro de una transaccion, no el esquema (MySQL no tiene indices unicos parciales).
-- =============================================================================

DROP TABLE IF EXISTS item_pedido;
DROP TABLE IF EXISTS pedido;

-- 1. pedido  ·  carrito y pedido simulado (RF-10 a RF-13, RF-16).
--    ABIERTO = el carrito. El ciclo que ve el usuario empieza en SOLICITADO.
CREATE TABLE pedido (
  id             BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  usuario_id     BIGINT UNSIGNED NOT NULL COMMENT 'OPACO: uid del JWT, sin FK (usuario vive en oursour_auth)',
  usuario_email  VARCHAR(120)    NULL     COMMENT 'REPLICADO del JWT al confirmar; el historial no llama a auth',
  estado         VARCHAR(15)     NOT NULL DEFAULT 'ABIERTO',
  total          DECIMAL(12,2)   NOT NULL DEFAULT 0.00 COMMENT 'Derivado: lo recalcula PedidoService',
  creado_en      DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP,
  actualizado_en DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (id),
  KEY ix_pedido_usuario_estado (usuario_id, estado) COMMENT 'Busca el carrito ABIERTO del usuario',
  CONSTRAINT ck_pedido_estado
    CHECK (estado IN ('ABIERTO','SOLICITADO','EN_PREPARACION','COMPLETADO','CANCELADO')),
  CONSTRAINT ck_pedido_total CHECK (total >= 0)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 2. item_pedido  ·  lineas del carrito y del pedido (RF-09).
--    producto_id OPACO (sin FK). precio_unitario, nombre_producto y sku son COPIAS
--    congeladas al agregar: si el catalogo cambia, el pedido viejo no cambia.
CREATE TABLE item_pedido (
  id              BIGINT UNSIGNED   NOT NULL AUTO_INCREMENT,
  pedido_id       BIGINT UNSIGNED   NOT NULL,
  producto_id     INT UNSIGNED      NOT NULL COMMENT 'OPACO: id en oursour_catalog, sin FK',
  nombre_producto VARCHAR(120)      NOT NULL COMMENT 'REPLICADO de catalog al agregar',
  sku             VARCHAR(30)       NOT NULL COMMENT 'REPLICADO de catalog al agregar',
  cantidad        SMALLINT UNSIGNED NOT NULL,
  precio_unitario DECIMAL(10,2)     NOT NULL COMMENT 'REPLICADO de catalog al agregar (precio congelado)',
  PRIMARY KEY (id),
  UNIQUE KEY uq_item_pedido_producto (pedido_id, producto_id) COMMENT 'Agregar dos veces suma cantidad',
  KEY ix_item_producto (producto_id),
  CONSTRAINT fk_item_pedido FOREIGN KEY (pedido_id) REFERENCES pedido (id) ON DELETE CASCADE,
  CONSTRAINT ck_item_cantidad CHECK (cantidad > 0),
  CONSTRAINT ck_item_precio   CHECK (precio_unitario >= 0)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

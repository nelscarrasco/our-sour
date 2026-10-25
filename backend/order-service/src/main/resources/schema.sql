-- esquema oursour_order (mysql 8)
-- order_user solo tiene permisos sobre esta base

DROP TABLE IF EXISTS item_pedido;
DROP TABLE IF EXISTS pedido;

-- pedido: carrito (estado ABIERTO) y pedidos
CREATE TABLE pedido (
  id             BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  usuario_id     BIGINT UNSIGNED NOT NULL,
  usuario_email  VARCHAR(120)    NULL,
  estado         VARCHAR(15)     NOT NULL DEFAULT 'ABIERTO',
  total          DECIMAL(12,2)   NOT NULL DEFAULT 0.00,
  creado_en      DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP,
  actualizado_en DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (id),
  KEY ix_pedido_usuario_estado (usuario_id, estado),
  CONSTRAINT ck_pedido_estado
    CHECK (estado IN ('ABIERTO','SOLICITADO','EN_PREPARACION','COMPLETADO','CANCELADO')),
  CONSTRAINT ck_pedido_total CHECK (total >= 0)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- item_pedido: lineas del pedido, el precio se guarda al agregar
CREATE TABLE item_pedido (
  id              BIGINT UNSIGNED   NOT NULL AUTO_INCREMENT,
  pedido_id       BIGINT UNSIGNED   NOT NULL,
  producto_id     INT UNSIGNED      NOT NULL,
  nombre_producto VARCHAR(120)      NOT NULL,
  sku             VARCHAR(30)       NOT NULL,
  cantidad        SMALLINT UNSIGNED NOT NULL,
  precio_unitario DECIMAL(10,2)     NOT NULL,
  PRIMARY KEY (id),
  UNIQUE KEY uq_item_pedido_producto (pedido_id, producto_id),
  KEY ix_item_producto (producto_id),
  CONSTRAINT fk_item_pedido FOREIGN KEY (pedido_id) REFERENCES pedido (id) ON DELETE CASCADE,
  CONSTRAINT ck_item_cantidad CHECK (cantidad > 0),
  CONSTRAINT ck_item_precio   CHECK (precio_unitario >= 0)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

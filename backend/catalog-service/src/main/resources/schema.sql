-- =============================================================================
--  Our Sour · MICROSERVICIOS · catalog-service
--  schema-catalog.sql  ·  esquema oursour_catalog  ·  MySQL 8.0+  ·  InnoDB  ·  utf8mb4
-- -----------------------------------------------------------------------------
--  CREATE DATABASE oursour_catalog CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
--  CREATE USER 'catalog_user'@'%' IDENTIFIED BY '<password>';
--  GRANT ALL PRIVILEGES ON oursour_catalog.* TO 'catalog_user'@'%';
--  -- catalog_user NO recibe permisos sobre oursour_auth ni oursour_order (RNF-15)
--
--  Contiene el dominio de catalogo + recomendacion + metricas.
--  FK que se MANTIENEN (todas internas a este esquema):
--    producto.ingrediente_id -> ingrediente   (puente comercial CU-07)
--    receta.producto_id       -> producto      (producto protagonista)
--    receta_ingrediente        -> receta, ingrediente
--    consulta_ingrediente      -> consulta, ingrediente
--    visita_receta.receta_id   -> receta
--  FK que MUEREN en el refactor (apuntaban a oursour_auth, otro servicio):
--    consulta.usuario_id      -> usuario   (ahora BIGINT opaco, anulable)
--    visita_receta.usuario_id -> usuario   (ahora BIGINT opaco, anulable)
--  usuario_id anulable a proposito: anonimiza sin perder la metrica (Ley 21.719).
-- =============================================================================

-- Orden inverso a las dependencias de FK internas.
DROP TABLE IF EXISTS visita_receta;
DROP TABLE IF EXISTS consulta_ingrediente;
DROP TABLE IF EXISTS consulta;
DROP TABLE IF EXISTS receta_ingrediente;
DROP TABLE IF EXISTS receta;
DROP TABLE IF EXISTS producto;
DROP TABLE IF EXISTS ingrediente;

-- 1. ingrediente  ·  catalogo maestro declarable por el usuario (RF-04)
CREATE TABLE ingrediente (
  id        INT UNSIGNED NOT NULL AUTO_INCREMENT,
  nombre    VARCHAR(80)  NOT NULL,
  categoria VARCHAR(20)  NOT NULL,
  activo    BOOLEAN      NOT NULL DEFAULT TRUE COMMENT 'Baja logica: nunca DELETE',
  generico  BOOLEAN      NOT NULL DEFAULT FALSE COMMENT 'Comun a casi todas las recetas (hielo): no basta solo para un match',
  PRIMARY KEY (id),
  UNIQUE KEY uq_ingrediente_nombre (nombre),
  KEY ix_ingrediente_categoria (categoria, activo),
  CONSTRAINT ck_ingrediente_categoria
    CHECK (categoria IN ('DESTILADO','LICOR','JUGO','FRUTA','OTRO'))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 2. producto  ·  catalogo Our Sour (RF-14). ingrediente_id = puente comercial CU-07.
CREATE TABLE producto (
  id              INT UNSIGNED  NOT NULL AUTO_INCREMENT,
  sku             VARCHAR(30)   NOT NULL,
  nombre          VARCHAR(120)  NOT NULL,
  descripcion     VARCHAR(500)  NULL,
  precio_unitario DECIMAL(10,2) NOT NULL COMMENT 'BigDecimal en Java, nunca double',
  stock_simulado  INT           NOT NULL DEFAULT 0 COMMENT 'Se valida al agregar, no se descuenta',
  ingrediente_id  INT UNSIGNED  NULL COMMENT 'NULL = accesorio, no cubre ningun insumo',
  activo          BOOLEAN       NOT NULL DEFAULT TRUE,
  PRIMARY KEY (id),
  UNIQUE KEY uq_producto_sku (sku),
  KEY ix_producto_ingrediente (ingrediente_id, activo),
  CONSTRAINT fk_producto_ingrediente FOREIGN KEY (ingrediente_id) REFERENCES ingrediente (id) ON DELETE SET NULL,
  CONSTRAINT ck_producto_precio CHECK (precio_unitario >= 0),
  CONSTRAINT ck_producto_stock  CHECK (stock_simulado  >= 0)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 3. receta  ·  catalogo maestro (RF-08). producto_id = producto PROTAGONISTA.
CREATE TABLE receta (
  id          INT UNSIGNED NOT NULL AUTO_INCREMENT,
  titulo      VARCHAR(120) NOT NULL,
  descripcion VARCHAR(500) NULL,
  preparacion TEXT         NOT NULL,
  con_alcohol BOOLEAN      NOT NULL COMMENT 'FALSE = mocktail. El anexo pide ambos',
  imagen_url  VARCHAR(255) NULL,
  producto_id INT UNSIGNED NULL COMMENT 'Producto Our Sour destacado',
  activo      BOOLEAN      NOT NULL DEFAULT TRUE,
  PRIMARY KEY (id),
  UNIQUE KEY uq_receta_titulo (titulo),
  KEY ix_receta_producto (producto_id),
  KEY ix_receta_alcohol (con_alcohol, activo),
  CONSTRAINT fk_receta_producto FOREIGN KEY (producto_id) REFERENCES producto (id) ON DELETE SET NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 4. receta_ingrediente  ·  intermedia CON columnas propias. @EmbeddedId, no @ManyToMany.
--    'opcional' decide el match: los opcionales no cuentan para clasificar preparable.
CREATE TABLE receta_ingrediente (
  receta_id      INT UNSIGNED NOT NULL,
  ingrediente_id INT UNSIGNED NOT NULL,
  cantidad       DECIMAL(6,2) NOT NULL,
  unidad         VARCHAR(15)  NOT NULL,
  opcional       BOOLEAN      NOT NULL DEFAULT FALSE,
  PRIMARY KEY (receta_id, ingrediente_id),
  KEY ix_ri_ingrediente (ingrediente_id) COMMENT 'Indice que hace rapida la consulta de match',
  CONSTRAINT fk_ri_receta      FOREIGN KEY (receta_id)      REFERENCES receta (id)      ON DELETE CASCADE,
  CONSTRAINT fk_ri_ingrediente FOREIGN KEY (ingrediente_id) REFERENCES ingrediente (id) ON DELETE RESTRICT,
  CONSTRAINT ck_ri_cantidad CHECK (cantidad > 0),
  CONSTRAINT ck_ri_unidad
    CHECK (unidad IN ('ML','OZ','GR','UNIDAD','CUCHARADA','CUCHARADITA','HOJA','GOTA','AL_GUSTO'))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 5. consulta  ·  una fila por busqueda de match (CU-19, RF-19).
--    usuario_id: OPACO y anulable. En el monolito tenia FK a usuario; aqui NO,
--    porque usuario vive en oursour_auth (otro servicio). Lo pone catalog desde
--    el uid del JWT ya validado. NULL para anonimizar (Ley 21.719, anexo 5).
CREATE TABLE consulta (
  id            BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  usuario_id    BIGINT UNSIGNED NULL COMMENT 'Identificador opaco del uid del JWT, sin FK (otro servicio)',
  consultado_en DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (id),
  KEY ix_consulta_fecha (consultado_en),
  KEY ix_consulta_usuario (usuario_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 6. consulta_ingrediente  ·  que ingredientes traia cada busqueda (CU-17).
--    FK internas a catalog: se mantienen.
CREATE TABLE consulta_ingrediente (
  consulta_id    BIGINT UNSIGNED NOT NULL,
  ingrediente_id INT UNSIGNED    NOT NULL,
  PRIMARY KEY (consulta_id, ingrediente_id),
  KEY ix_ci_ingrediente (ingrediente_id),
  CONSTRAINT fk_ci_consulta    FOREIGN KEY (consulta_id)    REFERENCES consulta (id)    ON DELETE CASCADE,
  CONSTRAINT fk_ci_ingrediente FOREIGN KEY (ingrediente_id) REFERENCES ingrediente (id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 7. visita_receta  ·  alimenta "recetas mas consultadas" (CU-17).
--    receta_id: FK interna, se mantiene. usuario_id: OPACO anulable, sin FK.
CREATE TABLE visita_receta (
  id          BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  receta_id   INT UNSIGNED    NOT NULL,
  usuario_id  BIGINT UNSIGNED NULL COMMENT 'Identificador opaco del uid del JWT, sin FK (otro servicio)',
  visitado_en DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (id),
  KEY ix_visita_receta_fecha (receta_id, visitado_en),
  KEY ix_visita_usuario (usuario_id),
  CONSTRAINT fk_visita_receta FOREIGN KEY (receta_id) REFERENCES receta (id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

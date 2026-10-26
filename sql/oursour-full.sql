-- #############################################################################
--  Our Sour · MVP (DSY1105) · ESQUEMA SQL CONSOLIDADO (vista de referencia)
-- -----------------------------------------------------------------------------
--  Este archivo junta, en un solo lugar y SOLO PARA LECTURA/REFERENCIA, los tres
--  esquemas de los microservicios y sus seeds. Es la "vista general" del modelo
--  de datos completo, util para revisar el diseno de un vistazo y para la defensa.
--
--  NO es el que cargan los servicios. Cada microservicio carga SU PROPIO par
--  schema.sql + data.sql desde su carpeta (Spring, spring.sql.init.mode=always):
--    backend/auth-service/src/main/resources/
--    backend/catalog-service/src/main/resources/
--    backend/order-service/src/main/resources/
--  La fuente de verdad son esos 6 archivos; este consolidado se arma a partir de
--  ellos. Si editas un esquema, hazlo en el archivo del servicio y regenera este.
--
--  ARQUITECTURA DE MICROSERVICIOS: tres esquemas MySQL AISLADOS, un usuario por
--  esquema, SIN FK entre servicios. Las FK que cruzaban dominios se eliminaron
--  (pedido.usuario_id, item_pedido.producto_id, consulta/visita.usuario_id ->
--  identificadores opacos). order replica usuario_email, nombre_producto y sku.
--
--  Para crear las tres bases y sus usuarios (una vez, a mano):
--    CREATE DATABASE oursour_auth    CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
--    CREATE DATABASE oursour_catalog CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
--    CREATE DATABASE oursour_order   CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
--    CREATE USER 'auth_user'@'%'    IDENTIFIED BY '<pass>'; GRANT ALL ON oursour_auth.*    TO 'auth_user'@'%';
--    CREATE USER 'catalog_user'@'%' IDENTIFIED BY '<pass>'; GRANT ALL ON oursour_catalog.* TO 'catalog_user'@'%';
--    CREATE USER 'order_user'@'%'   IDENTIFIED BY '<pass>'; GRANT ALL ON oursour_order.*   TO 'order_user'@'%';
--  (En microservicios cada usuario SOLO tiene permisos sobre su propio esquema — RNF-15.)
-- #############################################################################


-- #############################################################################
-- ##  SERVICIO 1 · auth-service  ·  esquema oursour_auth
-- #############################################################################

USE oursour_auth;

-- ----- schema (backend/auth-service/src/main/resources/schema.sql) -----
-- =============================================================================
--  Our Sour · MICROSERVICIOS · auth-service
--  schema-auth.sql  ·  esquema oursour_auth  ·  MySQL 8.0+  ·  InnoDB  ·  utf8mb4
-- -----------------------------------------------------------------------------
--  Crear la base y el usuario una sola vez, a mano, antes de levantar el servicio:
--    CREATE DATABASE oursour_auth CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
--    CREATE USER 'auth_user'@'%' IDENTIFIED BY '<password>';
--    GRANT ALL PRIVILEGES ON oursour_auth.* TO 'auth_user'@'%';
--    -- auth_user NO recibe permisos sobre oursour_catalog ni oursour_order (RNF-15)
--
--  application.properties:
--    spring.sql.init.mode=always
--    spring.jpa.hibernate.ddl-auto=validate
--  NO activar spring.jpa.defer-datasource-initialization.
--
--  Contiene SOLO el dominio de identidad. Ninguna tabla de catalogo ni de pedidos.
--  Respecto del monolito de Nelson: las tres tablas van IDENTICAS, sus FK son
--  todas internas a este esquema, no muere ninguna.
-- =============================================================================

DROP TABLE IF EXISTS usuario_rol;
DROP TABLE IF EXISTS usuario;
DROP TABLE IF EXISTS rol;

-- 1. rol  ·  catalogo cerrado, se carga por seed (CU-01, CU-02)
CREATE TABLE rol (
  id     TINYINT UNSIGNED NOT NULL AUTO_INCREMENT,
  nombre VARCHAR(20)      NOT NULL COMMENT 'Prefijo ROLE_ exigido por Spring Security',
  PRIMARY KEY (id),
  UNIQUE KEY uq_rol_nombre (nombre)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 2. usuario  ·  consumidores y administradores (RF-01, RF-02)
CREATE TABLE usuario (
  id            BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  email         VARCHAR(120)    NOT NULL,
  password_hash VARCHAR(100)    NOT NULL COMMENT 'BCrypt: 60 caracteres, 100 deja margen',
  nombre        VARCHAR(80)     NOT NULL,
  activo        BOOLEAN         NOT NULL DEFAULT TRUE,
  creado_en     DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (id),
  UNIQUE KEY uq_usuario_email (email)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 3. usuario_rol  ·  N:M, se mapea con @ManyToMany. FK internas a auth: se mantienen.
CREATE TABLE usuario_rol (
  usuario_id BIGINT UNSIGNED  NOT NULL,
  rol_id     TINYINT UNSIGNED NOT NULL,
  PRIMARY KEY (usuario_id, rol_id),
  CONSTRAINT fk_usuario_rol_usuario FOREIGN KEY (usuario_id) REFERENCES usuario (id) ON DELETE CASCADE,
  CONSTRAINT fk_usuario_rol_rol     FOREIGN KEY (rol_id)     REFERENCES rol (id)     ON DELETE RESTRICT
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- ----- seed (backend/auth-service/src/main/resources/data.sql) -----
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


-- #############################################################################
-- ##  SERVICIO 2 · catalog-service  ·  esquema oursour_catalog
-- #############################################################################

USE oursour_catalog;

-- ----- schema (backend/catalog-service/src/main/resources/schema.sql) -----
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

-- ----- seed (backend/catalog-service/src/main/resources/data.sql) -----
-- =============================================================================
--  Our Sour · MICROSERVICIOS · catalog-service
--  data-catalog.sql  ·  seed SINTETICO del esquema oursour_catalog
-- -----------------------------------------------------------------------------
--  Anexo seccion 5: prohibido usar datos reales de Our Sour. Todo ficticio:
--    recetas de dominio publico o inventadas, productos/SKU/precios ficticios.
--
--  IDs FIJOS Y COORDINADOS CON order-service:
--    producto 1-8 cubren un ingrediente (ofrecibles como compra, CU-07).
--    producto 9-12 accesorios (ingrediente_id NULL).
--    producto 12 (Set Cucharas) con stock 0 a proposito: demuestra el 409 por
--    stock insuficiente sin editar la base en vivo.
--  order-service replica nombre/sku/precio de estos productos en item_pedido;
--  si cambias un ID o un precio aqui, avisa a order para que su seed coincida.
--
--  usuario_id en consulta y visita_receta: valores 2 y 3 son OPACOS (el uid que
--  venia del JWT). Ya NO hay FK a usuario (vive en oursour_auth). NULL = anonimo.
--
--  Orden impuesto por FK internas: ingrediente > producto > receta >
--  receta_ingrediente > consulta > consulta_ingrediente > visita_receta.
-- =============================================================================

-- 1. INGREDIENTES ------------------------------------------------------------
INSERT INTO ingrediente (id, nombre, categoria, activo) VALUES
  (1,  'Pisco',                 'DESTILADO', TRUE),
  (2,  'Ron blanco',            'DESTILADO', TRUE),
  (3,  'Ron oscuro',            'DESTILADO', TRUE),
  (4,  'Vodka',                 'DESTILADO', TRUE),
  (5,  'Gin',                   'DESTILADO', TRUE),
  (6,  'Tequila',               'DESTILADO', TRUE),
  (7,  'Whisky',                'DESTILADO', TRUE),
  (8,  'Triple sec',            'LICOR',     TRUE),
  (9,  'Licor de café',         'LICOR',     TRUE),
  (10, 'Amaretto',              'LICOR',     TRUE),
  (11, 'Licor de durazno',      'LICOR',     TRUE),
  (12, 'Vermut rojo',           'LICOR',     TRUE),
  (13, 'Jugo de limón',         'JUGO',      TRUE),
  (14, 'Jugo de lima',          'JUGO',      TRUE),
  (15, 'Jugo de naranja',       'JUGO',      TRUE),
  (16, 'Jugo de maracuyá',      'JUGO',      TRUE),
  (17, 'Jugo de piña',          'JUGO',      TRUE),
  (18, 'Jugo de arándano',      'JUGO',      TRUE),
  (19, 'Jugo de pomelo',        'JUGO',      TRUE),
  (20, 'Frutilla',              'FRUTA',     TRUE),
  (21, 'Piña',                  'FRUTA',     TRUE),
  (22, 'Frambuesa',             'FRUTA',     TRUE),
  (23, 'Naranja en rodajas',    'FRUTA',     TRUE),
  (24, 'Limón en rodajas',      'FRUTA',     TRUE),
  (25, 'Azúcar granulada',      'OTRO',      TRUE),
  (26, 'Jarabe de goma',        'OTRO',      TRUE),
  (27, 'Agua mineral con gas',  'OTRO',      TRUE),
  (28, 'Agua tónica',           'OTRO',      TRUE),
  (29, 'Hielo',                 'OTRO',      TRUE),
  (30, 'Menta fresca',          'OTRO',      TRUE),
  (31, 'Jengibre',              'OTRO',      TRUE),
  (32, 'Clara de huevo',        'OTRO',      TRUE);

-- Genericos: estan en casi todas las recetas, asi que compartirlos no basta para que una receta coincida.
-- Si el usuario no los tiene, igual aparecen como faltantes.
UPDATE ingrediente SET generico = TRUE WHERE id = 29;  -- Hielo

-- 2. PRODUCTOS (catalogo ficticio) -------------------------------------------
INSERT INTO producto (id, sku, nombre, descripcion, precio_unitario, stock_simulado, ingrediente_id, activo) VALUES
  (1,  'OS-MIX-001', 'Mix Sour Clásico 500 ml',        'Base lista para preparar sours de limón.',        4990.00, 120, 13,   TRUE),
  (2,  'OS-MIX-002', 'Mix Maracuyá 500 ml',            'Base de maracuyá lista para servir y mezclar.',   5290.00,  80, 16,   TRUE),
  (3,  'OS-MIX-003', 'Mix Piña Colada 500 ml',         'Base tropical de piña para cócteles y mocktails.',5490.00,  60, 17,   TRUE),
  (4,  'OS-MIX-004', 'Mix Mojito 500 ml',              'Base de lima y hierbas para mojitos.',            4990.00,  95, 14,   TRUE),
  (5,  'OS-SYR-001', 'Jarabe de Goma Premium 250 ml',  'Jarabe de goma para endulzar sin granos.',        3290.00, 150, 26,   TRUE),
  (6,  'OS-SYR-002', 'Jarabe de Jengibre 250 ml',      'Jarabe de jengibre natural, picor medio.',        3690.00,  70, 31,   TRUE),
  (7,  'OS-JUG-001', 'Jugo de Arándano Premium 1 L',   'Jugo de arándano sin azúcar añadida.',            4390.00, 110, 18,   TRUE),
  (8,  'OS-MIX-005', 'Mix Pomelo y Tónica 500 ml',     'Base de pomelo para combinar con tónica.',        5190.00,  45, 19,   TRUE),
  (9,  'OS-ACC-001', 'Coctelera de Acero 500 ml',      'Coctelera de acero inoxidable con colador.',     12990.00,  25, NULL, TRUE),
  (10, 'OS-ACC-002', 'Set de Vasos Sour x4',           'Cuatro vasos de vidrio para servir sours.',      15990.00,  18, NULL, TRUE),
  (11, 'OS-ACC-003', 'Jigger Medidor Doble',           'Medidor doble de 30 y 60 ml.',                    6490.00,  40, NULL, TRUE),
  (12, 'OS-ACC-004', 'Set Cucharas Mezcladoras x2',    'Dos cucharas mezcladoras de 30 cm.',              7990.00,   0, NULL, TRUE);

-- 3. RECETAS -----------------------------------------------------------------
-- Ocho con alcohol y siete mocktails, como pide el anexo.
INSERT INTO receta (id, titulo, descripcion, preparacion, con_alcohol, producto_id, activo) VALUES
  (1,  'Pisco Sour Clásico',          'El sour chileno de siempre, con espuma firme.',        '1. Enfriar la copa. 2. Mezclar pisco, jugo de limón y jarabe de goma con hielo. 3. Agitar fuerte 15 segundos. 4. Colar y servir.', TRUE,  1,    TRUE),
  (2,  'Mojito Tradicional',          'Refrescante, con menta macerada y agua con gas.',      '1. Macerar menta con azúcar y jugo de lima. 2. Agregar ron y hielo. 3. Completar con agua con gas. 4. Revolver suave.',            TRUE,  4,    TRUE),
  (3,  'Daiquiri de Frutilla',        'Versión frutal del daiquiri, dulce y ácida.',          '1. Licuar frutillas con hielo. 2. Agregar ron, jugo de limón y jarabe. 3. Agitar. 4. Servir en copa fría.',                        TRUE,  1,    TRUE),
  (4,  'Gin Tonic de Pomelo',         'Amargo y cítrico, para tragos largos.',                '1. Llenar el vaso con hielo. 2. Agregar gin y jugo de pomelo. 3. Completar con agua tónica. 4. Decorar con limón.',                 TRUE,  8,    TRUE),
  (5,  'Margarita Clásica',           'Tres ingredientes y nada más.',                        '1. Escarchar la copa con sal. 2. Agitar tequila, triple sec y jugo de lima con hielo. 3. Colar y servir.',                          TRUE,  1,    TRUE),
  (6,  'Ron Piña',                    'Tropical y directo, sin licuadora.',                   '1. Llenar el vaso con hielo. 2. Agregar ron oscuro, jugo de piña y jugo de limón. 3. Revolver y decorar con piña.',                 TRUE,  3,    TRUE),
  (7,  'Maracuyá Sour',               'Un sour de maracuyá con espuma suave.',                '1. Agitar pisco, jugo de maracuyá y jarabe con hielo. 2. Colar en copa fría. 3. Servir de inmediato.',                               TRUE,  2,    TRUE),
  (8,  'Cosmopolitan',                'Equilibrado entre cítrico y arándano.',                '1. Agitar vodka, triple sec, jugo de arándano y jugo de lima con hielo. 2. Colar en copa de cóctel.',                               TRUE,  7,    TRUE),
  (9,  'Limonada de Jengibre',        'Mocktail cítrico con picor suave.',                    '1. Machacar jengibre con azúcar. 2. Agregar jugo de limón y hielo. 3. Completar con agua con gas.',                                 FALSE, 6,    TRUE),
  (10, 'Mojito sin Alcohol',          'El mojito de siempre, sin ron.',                       '1. Macerar menta con azúcar y jugo de lima. 2. Agregar hielo. 3. Completar con agua con gas. 4. Revolver suave.',                  FALSE, 4,    TRUE),
  (11, 'Frutilla Spritz sin Alcohol', 'Burbujeante y frutal, ideal para la tarde.',           '1. Machacar frutillas con jarabe. 2. Agregar jugo de limón y hielo. 3. Completar con agua con gas.',                                FALSE, 1,    TRUE),
  (12, 'Maracuyá Refrescante',        'Dos jugos y jarabe, listo en un minuto.',              '1. Mezclar jugo de maracuyá y jugo de naranja. 2. Endulzar con jarabe. 3. Servir con hielo.',                                      FALSE, 2,    TRUE),
  (13, 'Piña Tropical sin Alcohol',   'Mocktail de piña y naranja.',                          '1. Mezclar jugo de piña y jugo de naranja. 2. Servir con hielo. 3. Decorar con piña fresca.',                                      FALSE, 3,    TRUE),
  (14, 'Arándano Tónico',             'Amargo y seco, con color intenso.',                    '1. Llenar el vaso con hielo. 2. Agregar jugo de arándano. 3. Completar con agua tónica. 4. Decorar con limón.',                     FALSE, 7,    TRUE),
  (15, 'Pomelo Fizz',                 'Burbujas y pomelo, poco dulce.',                       '1. Mezclar jugo de pomelo con jarabe. 2. Agregar hielo. 3. Completar con agua con gas.',                                           FALSE, 8,    TRUE);

-- 4. RECETA_INGREDIENTE ------------------------------------------------------
-- Disenado para que la demo tenga casos interesantes (recetas 2 y 10 difieren en
-- exactamente un obligatorio: ron blanco).
INSERT INTO receta_ingrediente (receta_id, ingrediente_id, cantidad, unidad, opcional) VALUES
  (1, 1, 60.00, 'ML', FALSE), (1, 13, 30.00, 'ML', FALSE), (1, 26, 20.00, 'ML', FALSE),
  (1, 29, 1.00, 'AL_GUSTO', FALSE), (1, 32, 1.00, 'UNIDAD', TRUE),
  (2, 2, 50.00, 'ML', FALSE), (2, 14, 25.00, 'ML', FALSE), (2, 30, 8.00, 'HOJA', FALSE),
  (2, 25, 2.00, 'CUCHARADITA', FALSE), (2, 27, 100.00, 'ML', FALSE), (2, 29, 1.00, 'AL_GUSTO', FALSE),
  (3, 2, 50.00, 'ML', FALSE), (3, 13, 25.00, 'ML', FALSE), (3, 26, 15.00, 'ML', FALSE),
  (3, 20, 4.00, 'UNIDAD', FALSE), (3, 29, 1.00, 'AL_GUSTO', FALSE),
  (4, 5, 50.00, 'ML', FALSE), (4, 19, 40.00, 'ML', FALSE), (4, 28, 150.00, 'ML', FALSE),
  (4, 29, 1.00, 'AL_GUSTO', FALSE), (4, 24, 2.00, 'UNIDAD', TRUE),
  (5, 6, 50.00, 'ML', FALSE), (5, 8, 25.00, 'ML', FALSE), (5, 14, 25.00, 'ML', FALSE),
  (5, 29, 1.00, 'AL_GUSTO', FALSE),
  (6, 3, 50.00, 'ML', FALSE), (6, 17, 90.00, 'ML', FALSE), (6, 13, 15.00, 'ML', FALSE),
  (6, 29, 1.00, 'AL_GUSTO', FALSE), (6, 21, 1.00, 'UNIDAD', TRUE),
  (7, 1, 60.00, 'ML', FALSE), (7, 16, 50.00, 'ML', FALSE), (7, 26, 20.00, 'ML', FALSE),
  (7, 29, 1.00, 'AL_GUSTO', FALSE), (7, 32, 1.00, 'UNIDAD', TRUE),
  (8, 4, 45.00, 'ML', FALSE), (8, 8, 15.00, 'ML', FALSE), (8, 18, 30.00, 'ML', FALSE),
  (8, 14, 15.00, 'ML', FALSE), (8, 29, 1.00, 'AL_GUSTO', FALSE),
  (9, 13, 40.00, 'ML', FALSE), (9, 31, 10.00, 'GR', FALSE), (9, 25, 2.00, 'CUCHARADITA', FALSE),
  (9, 27, 150.00, 'ML', FALSE), (9, 29, 1.00, 'AL_GUSTO', FALSE),
  (10, 14, 25.00, 'ML', FALSE), (10, 30, 8.00, 'HOJA', FALSE), (10, 25, 2.00, 'CUCHARADITA', FALSE),
  (10, 27, 150.00, 'ML', FALSE), (10, 29, 1.00, 'AL_GUSTO', FALSE),
  (11, 20, 5.00, 'UNIDAD', FALSE), (11, 13, 20.00, 'ML', FALSE), (11, 26, 15.00, 'ML', FALSE),
  (11, 27, 120.00, 'ML', FALSE), (11, 29, 1.00, 'AL_GUSTO', FALSE),
  (12, 16, 60.00, 'ML', FALSE), (12, 15, 60.00, 'ML', FALSE), (12, 26, 10.00, 'ML', FALSE),
  (12, 29, 1.00, 'AL_GUSTO', FALSE),
  (13, 17, 100.00, 'ML', FALSE), (13, 15, 50.00, 'ML', FALSE), (13, 29, 1.00, 'AL_GUSTO', FALSE),
  (13, 21, 1.00, 'UNIDAD', TRUE),
  (14, 18, 60.00, 'ML', FALSE), (14, 28, 120.00, 'ML', FALSE), (14, 29, 1.00, 'AL_GUSTO', FALSE),
  (14, 24, 2.00, 'UNIDAD', TRUE),
  (15, 19, 70.00, 'ML', FALSE), (15, 27, 120.00, 'ML', FALSE), (15, 26, 10.00, 'ML', FALSE),
  (15, 29, 1.00, 'AL_GUSTO', FALSE);

-- 5. METRICAS ----------------------------------------------------------------
-- usuario_id 2 y 3 son OPACOS (sin FK). NULL = busqueda anonima.
INSERT INTO consulta (id, usuario_id, consultado_en) VALUES
  (1, 2,    DATE_SUB(NOW(), INTERVAL 7 DAY)),
  (2, 2,    DATE_SUB(NOW(), INTERVAL 5 DAY)),
  (3, 3,    DATE_SUB(NOW(), INTERVAL 5 DAY)),
  (4, 3,    DATE_SUB(NOW(), INTERVAL 4 DAY)),
  (5, 2,    DATE_SUB(NOW(), INTERVAL 2 DAY)),
  (6, NULL, DATE_SUB(NOW(), INTERVAL 2 DAY)),
  (7, 3,    DATE_SUB(NOW(), INTERVAL 1 DAY)),
  (8, 2,    NOW());

INSERT INTO consulta_ingrediente (consulta_id, ingrediente_id) VALUES
  (1, 1), (1, 13), (1, 26), (1, 29),
  (2, 2), (2, 14), (2, 30), (2, 29),
  (3, 1), (3, 16), (3, 26),
  (4, 13), (4, 25), (4, 27), (4, 29),
  (5, 1), (5, 13), (5, 29),
  (6, 17), (6, 15),
  (7, 5), (7, 19), (7, 28),
  (8, 1), (8, 13), (8, 26), (8, 32), (8, 29);

INSERT INTO visita_receta (id, receta_id, usuario_id, visitado_en) VALUES
  (1,  1,  2,    DATE_SUB(NOW(), INTERVAL 7 DAY)),
  (2,  1,  3,    DATE_SUB(NOW(), INTERVAL 5 DAY)),
  (3,  7,  2,    DATE_SUB(NOW(), INTERVAL 5 DAY)),
  (4,  2,  2,    DATE_SUB(NOW(), INTERVAL 5 DAY)),
  (5,  10, 3,    DATE_SUB(NOW(), INTERVAL 4 DAY)),
  (6,  9,  3,    DATE_SUB(NOW(), INTERVAL 4 DAY)),
  (7,  1,  NULL, DATE_SUB(NOW(), INTERVAL 2 DAY)),
  (8,  13, NULL, DATE_SUB(NOW(), INTERVAL 2 DAY)),
  (9,  4,  3,    DATE_SUB(NOW(), INTERVAL 1 DAY)),
  (10, 1,  2,    NOW()),
  (11, 3,  2,    NOW()),
  (12, 7,  2,    NOW());


-- #############################################################################
-- ##  SERVICIO 3 · order-service  ·  esquema oursour_order
-- #############################################################################

USE oursour_order;

-- ----- schema (backend/order-service/src/main/resources/schema.sql) -----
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

-- ----- seed (backend/order-service/src/main/resources/data.sql) -----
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

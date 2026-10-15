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

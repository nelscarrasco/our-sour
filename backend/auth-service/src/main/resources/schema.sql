-- esquema oursour_auth (mysql 8, innodb, utf8mb4)
-- crear antes la base y el usuario a mano:
--   CREATE DATABASE oursour_auth CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
--   CREATE USER 'auth_user'@'%' IDENTIFIED BY '<password>';
--   GRANT ALL PRIVILEGES ON oursour_auth.* TO 'auth_user'@'%';

DROP TABLE IF EXISTS usuario_rol;
DROP TABLE IF EXISTS usuario;
DROP TABLE IF EXISTS rol;

-- rol
CREATE TABLE rol (
  id     TINYINT UNSIGNED NOT NULL AUTO_INCREMENT,
  nombre VARCHAR(20)      NOT NULL COMMENT 'Prefijo ROLE_ exigido por Spring Security',
  PRIMARY KEY (id),
  UNIQUE KEY uq_rol_nombre (nombre)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- usuario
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

-- usuario_rol (n a m)
CREATE TABLE usuario_rol (
  usuario_id BIGINT UNSIGNED  NOT NULL,
  rol_id     TINYINT UNSIGNED NOT NULL,
  PRIMARY KEY (usuario_id, rol_id),
  CONSTRAINT fk_usuario_rol_usuario FOREIGN KEY (usuario_id) REFERENCES usuario (id) ON DELETE CASCADE,
  CONSTRAINT fk_usuario_rol_rol     FOREIGN KEY (rol_id)     REFERENCES rol (id)     ON DELETE RESTRICT
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

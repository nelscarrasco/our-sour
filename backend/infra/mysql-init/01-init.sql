-- =============================================================================
--  Our Sour · MICROSERVICIOS · init de MySQL para docker-compose (A-14)
--  Crea los 3 esquemas y 3 usuarios aislados. Cada usuario SOLO ve su esquema
--  (RNF-15: aislamiento). El schema.sql/data.sql de cada servicio los cargan los
--  propios servicios Spring al arrancar (spring.sql.init.mode=always).
--
--  Este script corre una sola vez, al crear el volumen de datos de MySQL
--  (docker-entrypoint-initdb.d). Las passwords de dev salen de variables de
--  entorno del compose; en produccion irian por Secrets Manager.
-- =============================================================================

-- 1. Esquemas -----------------------------------------------------------------
CREATE DATABASE IF NOT EXISTS oursour_auth    CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
CREATE DATABASE IF NOT EXISTS oursour_catalog CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
CREATE DATABASE IF NOT EXISTS oursour_order   CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;

-- 2. Usuarios (uno por esquema, sin permisos cruzados) ------------------------
CREATE USER IF NOT EXISTS 'auth_user'@'%'    IDENTIFIED BY 'auth_pass';
CREATE USER IF NOT EXISTS 'catalog_user'@'%' IDENTIFIED BY 'catalog_pass';
CREATE USER IF NOT EXISTS 'order_user'@'%'   IDENTIFIED BY 'order_pass';

GRANT ALL PRIVILEGES ON oursour_auth.*    TO 'auth_user'@'%';
GRANT ALL PRIVILEGES ON oursour_catalog.* TO 'catalog_user'@'%';
GRANT ALL PRIVILEGES ON oursour_order.*   TO 'order_user'@'%';
-- Ningun GRANT cruzado: auth_user NO toca catalog ni order, y asi los demas.

FLUSH PRIVILEGES;

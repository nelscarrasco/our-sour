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

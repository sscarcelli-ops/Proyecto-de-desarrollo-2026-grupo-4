-- Datos para mostrar el paginado y los filtros: cada listado paginado (10 por página) pasa a tener 2 o 3 páginas.
-- Todo es nuevo y aparte (emails *.demo, CUIT y DNI propios): no se modifica ningún dato que ya usan los casos de
-- prueba. Todas las cuentas tienen la contraseña Prueba123.
--
--   Administrador   Barrios privados              +12 (8 activos con Operador, 4 inactivos)
--                   Operadores                    +12 (8 asignados, 4 disponibles)
--                   Empresas y Monotributistas    +12 (aprobados, pendientes y rechazados de los dos tipos)
--   Operador        Guardias de Los Álamos        +11 (algunos deshabilitados)
--   (operador@)     Empresas y Monotributistas    los 8 aprobados nuevos (habilitados y deshabilitados)
--                   Historial de accesos          las visitas de empresa.demo y mono.demo
--   Empresa         Trabajadores                  28 (vigentes, vencidos, sin documentación y bajas)
--   (empresa.demo@) Historial de accesos          28 movimientos en el último mes
--   Monotributista  Historial de accesos          24 movimientos en el último mes
--   (mono.demo@)
--   Guardia         Garita: DNI 42000101 con 5 vínculos (ver más abajo)
--   (guardia@)

-- ============================================================================================
-- Usuarios y roles
-- ============================================================================================
INSERT INTO usuario (email, password_hash)
SELECT v.email, '$2a$10$p5r72fnKScsMFwcSBC5ILOwGeEo2byCvzm0fMI73oT6VEugMlDHWq'
FROM (
    SELECT 'operador.demo' || lpad(n::text, 2, '0') || '@seed.test' FROM generate_series(1, 12) n
    UNION ALL
    SELECT 'guardia.demo' || lpad(n::text, 2, '0') || '@seed.test' FROM generate_series(1, 11) n
    UNION ALL
    SELECT 'empresa.demo' || lpad(n::text, 2, '0') || '@seed.test' FROM generate_series(1, 5) n
    UNION ALL
    SELECT 'mono.demo' || lpad(n::text, 2, '0') || '@seed.test' FROM generate_series(1, 5) n
    UNION ALL
    VALUES ('empresa.demo@seed.test'), ('mono.demo@seed.test')
) AS v(email);

-- EMPRESA / MONOTRIBUTISTA: solo los aprobados (más abajo, al crear los perfiles)
INSERT INTO usuario_rol (usuario_id, rol_id)
SELECT u.id, r.id
FROM usuario u
JOIN rol r ON r.codigo = CASE WHEN u.email LIKE 'operador.demo%' THEN 'OPERADOR' ELSE 'GUARDIA' END
WHERE u.email LIKE 'operador.demo%' OR u.email LIKE 'guardia.demo%';

-- ============================================================================================
-- Operadores y barrios: los 8 primeros Operadores quedan asignados a un barrio activo; los 4 últimos, disponibles
-- ============================================================================================
INSERT INTO operador (usuario_id, nombre, apellido, telefono)
SELECT u.id, v.nombre, v.apellido, '11455510' || lpad(v.n::text, 2, '0')
FROM (VALUES
        (1, 'Andrea', 'Molina'),   (2, 'Bruno', 'Castillo'), (3, 'Cecilia', 'Navarro'), (4, 'Damián', 'Vega'),
        (5, 'Elena', 'Ríos'),      (6, 'Fernando', 'Luna'),  (7, 'Gabriela', 'Cabrera'), (8, 'Hernán', 'Paz'),
        (9, 'Inés', 'Correa'),     (10, 'Javier', 'Ibáñez'), (11, 'Karina', 'Ledesma'), (12, 'Leandro', 'Quiroga')
     ) AS v(n, nombre, apellido)
JOIN usuario u ON u.email = 'operador.demo' || lpad(v.n::text, 2, '0') || '@seed.test';

-- Localidades por su código de Georef (T-11)
INSERT INTO barrio (nombre, localidad_id, direccion, estado, operador_id)
SELECT v.nombre, v.localidad, v.direccion,
       CASE WHEN v.n <= 8 THEN 'ACTIVO' ELSE 'INACTIVO' END,
       CASE WHEN v.n <= 8 THEN u.id END
FROM (VALUES
        (1, 'Barrio El Ombú',         '06805010', 'Av. Santa María 1500'),
        (2, 'Barrio Las Acacias',     '06638040', 'Ruta 25 km 12'),
        (3, 'Barrio Los Ceibos',      '06252010', 'Calle Colectora 450'),
        (4, 'Barrio Santa Clara',     '06497060', 'Ruta 6 km 3'),
        (5, 'Barrio Lomas del Río',   '06882050', 'Av. Lavalle 2300'),
        (6, 'Barrio Los Jacarandás',  '06070010', 'Camino Real 800'),
        (7, 'Barrio Costa Verde',     '06644010', 'Av. Bunge 1200'),
        (8, 'Barrio Altos del Sol',   '06357110', 'Ruta 226 km 9'),
        (9, 'Barrio El Molino',       '06770050', 'Calle 3 de Febrero 100'),
        (10, 'Barrio Las Golondrinas','06134030', 'Ruta 3 km 65'),
        (11, 'Barrio Los Tilos',      '06441030', 'Calle 520 y 30'),
        (12, 'Barrio Haras del Sur',  '06805010', 'Av. Liniers 4100')
     ) AS v(n, nombre, localidad, direccion)
LEFT JOIN usuario u ON v.n <= 8 AND u.email = 'operador.demo' || lpad(v.n::text, 2, '0') || '@seed.test';

-- ============================================================================================
-- Guardias de Barrio Los Álamos (el del Operador operador@seed.test): uno de cada cuatro, deshabilitado
-- ============================================================================================
INSERT INTO guardia (usuario_id, barrio_id, nombre, apellido, habilitado)
SELECT u.id, b.id, v.nombre, v.apellido, v.n % 4 <> 0
FROM (VALUES
        (1, 'Ramiro', 'Soria'),  (2, 'Silvia', 'Godoy'),  (3, 'Tobías', 'Maidana'), (4, 'Úrsula', 'Bravo'),
        (5, 'Víctor', 'Ojeda'),  (6, 'Walter', 'Funes'),  (7, 'Ximena', 'Arias'),   (8, 'Yamil', 'Coria'),
        (9, 'Zulema', 'Peralta'),(10, 'Alan', 'Domínguez'),(11, 'Belén', 'Cáceres')
     ) AS v(n, nombre, apellido)
JOIN usuario u ON u.email = 'guardia.demo' || lpad(v.n::text, 2, '0') || '@seed.test'
JOIN barrio b  ON b.nombre = 'Barrio Los Álamos';

-- ============================================================================================
-- Perfiles: 6 Empresas y 6 Monotributistas. empresa.demo y mono.demo son los que tienen trabajadores y movimientos
-- ============================================================================================
INSERT INTO perfil (usuario_id, tipo, estado, cuit_cuil, razon_social, telefono, constancia_ruta, motivo_rechazo,
                    resuelto_en)
SELECT u.id, 'EMPRESA', v.estado, v.cuit, v.razon, '11455530' || v.n,
       'perfiles/seed/' || split_part(v.email, '@', 1) || '/constancia.pdf',
       CASE WHEN v.estado = 'RECHAZADO' THEN 'La razón social no coincide con la constancia de AFIP.' END,
       CASE WHEN v.estado <> 'PENDIENTE' THEN now() - (v.n || ' days')::interval END
FROM (VALUES
        (0, 'empresa.demo@seed.test',   'APROBADO',  '30-71999888-5', 'Mantenimiento Integral S.R.L.'),
        (1, 'empresa.demo01@seed.test', 'APROBADO',  '30-71999801-1', 'Jardines del Oeste S.A.'),
        (2, 'empresa.demo02@seed.test', 'APROBADO',  '30-71999802-2', 'Piletas y Riego S.R.L.'),
        (3, 'empresa.demo03@seed.test', 'APROBADO',  '30-71999803-3', 'Construcciones Delta S.A.'),
        (4, 'empresa.demo04@seed.test', 'PENDIENTE', '30-71999804-4', 'Seguridad Electrónica Norte S.R.L.'),
        (5, 'empresa.demo05@seed.test', 'RECHAZADO', '30-71999805-5', 'Fumigaciones Rápidas S.A.')
     ) AS v(n, email, estado, cuit, razon)
JOIN usuario u ON u.email = v.email;

INSERT INTO perfil (usuario_id, tipo, estado, cuit_cuil, nombre, apellido, dni_titular, telefono, constancia_ruta,
                    motivo_rechazo, resuelto_en)
SELECT u.id, 'MONOTRIBUTISTA', v.estado, v.cuit, v.nombre, v.apellido, v.dni, '11455540' || v.n,
       'perfiles/seed/' || split_part(v.email, '@', 1) || '/constancia.pdf',
       CASE WHEN v.estado = 'RECHAZADO' THEN 'La constancia de inscripción está vencida.' END,
       CASE WHEN v.estado <> 'PENDIENTE' THEN now() - (v.n || ' days')::interval END
FROM (VALUES
        (0, 'mono.demo@seed.test',   'APROBADO',  '20-42000100-3', 'Marcelo', 'Ferreyra', '42000100'),
        (1, 'mono.demo01@seed.test', 'APROBADO',  '20-42000101-1', 'Claudio', 'Vera',     '42000101'),
        (2, 'mono.demo02@seed.test', 'APROBADO',  '27-42000102-2', 'Natalia', 'Rivas',    '42000102'),
        (3, 'mono.demo03@seed.test', 'APROBADO',  '20-42000103-3', 'Osvaldo', 'Paredes',  '42000103'),
        (4, 'mono.demo04@seed.test', 'PENDIENTE', '27-42000104-4', 'Patricia', 'Moreno',  '42000104'),
        (5, 'mono.demo05@seed.test', 'RECHAZADO', '20-42000105-5', 'Raúl', 'Suárez',      '42000105')
     ) AS v(n, email, estado, cuit, nombre, apellido, dni)
JOIN usuario u ON u.email = v.email;

INSERT INTO usuario_rol (usuario_id, rol_id)
SELECT p.usuario_id, r.id
FROM perfil p
JOIN usuario u ON u.id = p.usuario_id AND (u.email LIKE 'empresa.demo%' OR u.email LIKE 'mono.demo%')
JOIN rol r ON r.codigo = p.tipo
WHERE p.estado = 'APROBADO';

-- Los aprobados en Barrio Los Álamos: habilitados empresa.demo, mono.demo y los demo01 y demo02; el resto queda
-- aprobado pero deshabilitado, para el filtro del Operador
INSERT INTO habilitacion_barrio (perfil_id, barrio_id)
SELECT p.id, b.id
FROM perfil p
JOIN usuario u ON u.id = p.usuario_id
JOIN barrio b  ON b.nombre = 'Barrio Los Álamos'
WHERE u.email IN ('empresa.demo@seed.test', 'mono.demo@seed.test', 'empresa.demo01@seed.test',
                  'empresa.demo02@seed.test', 'mono.demo01@seed.test', 'mono.demo02@seed.test');

-- ============================================================================================
-- Trabajadores. Cada Monotributista aprobado es su propio trabajador (RF-09).
-- En empresa.demo, n define el estado: múltiplo de 9 → baja; de 5 → sin documentación; de 4 → ART vencida;
-- el resto, vigente
-- ============================================================================================
INSERT INTO trabajador (perfil_id, nombre, apellido, dni)
SELECT id, nombre, apellido, dni_titular
FROM perfil
WHERE tipo = 'MONOTRIBUTISTA' AND estado = 'APROBADO' AND cuit_cuil LIKE '__-420001__-_';

INSERT INTO trabajador (perfil_id, nombre, apellido, dni, fecha_baja)
SELECT p.id, v.nombre, v.apellido, (41000000 + v.n)::text,
       CASE WHEN v.n % 9 = 0 THEN now() - (v.n || ' days')::interval END
FROM perfil p,
     (VALUES
        (1, 'Lucía', 'Fernández'),   (2, 'Martín', 'Gómez'),      (3, 'Sofía', 'Rodríguez'),
        (4, 'Diego', 'López'),       (5, 'Valentina', 'Díaz'),    (6, 'Federico', 'Martínez'),
        (7, 'Camila', 'Sánchez'),    (8, 'Nicolás', 'Romero'),    (9, 'Julieta', 'Sosa'),
        (10, 'Matías', 'Torres'),    (11, 'Agustina', 'Álvarez'), (12, 'Tomás', 'Ruiz'),
        (13, 'Florencia', 'Ramírez'),(14, 'Facundo', 'Flores'),   (15, 'Carolina', 'Acosta'),
        (16, 'Gonzalo', 'Benítez'),  (17, 'Micaela', 'Medina'),   (18, 'Santiago', 'Herrera'),
        (19, 'Rocío', 'Aguirre'),    (20, 'Pablo', 'Pereyra'),    (21, 'Daniela', 'Gutiérrez'),
        (22, 'Joaquín', 'Giménez'),  (23, 'Milagros', 'Molina'),  (24, 'Ezequiel', 'Silva'),
        (25, 'Antonella', 'Castro'), (26, 'Lautaro', 'Rojas'),    (27, 'Brenda', 'Ortiz')
     ) AS v(n, nombre, apellido)
WHERE p.cuit_cuil = '30-71999888-5';

-- ============================================================================================
-- Garita: un DNI con varios vínculos (RN-08). Claudio Vera (DNI 42000101) es Monotributista y además trabaja
-- para 4 Empresas. Al buscarlo, el Guardia de Los Álamos elige bajo cuál ingresa, y cada una da un resultado:
--   Claudio Vera (Monotributista)   habilitado, documentación vigente  → ingresa
--   Mantenimiento Integral S.R.L.   habilitada, documentación vigente  → ingresa
--   Jardines del Oeste S.A.         habilitada, ART vencida            → rechazado por documentación
--   Piletas y Riego S.R.L.          habilitada, dado de baja           → rechazado por baja en ese vínculo
--   Construcciones Delta S.A.       no habilitada en Los Álamos        → rechazado por no estar habilitada
-- ============================================================================================
INSERT INTO trabajador (perfil_id, nombre, apellido, dni, fecha_baja)
SELECT p.id, 'Claudio', 'Vera', '42000101',
       CASE WHEN p.cuit_cuil = '30-71999802-2' THEN now() - INTERVAL '3 days' END
FROM perfil p
WHERE p.cuit_cuil IN ('30-71999888-5', '30-71999801-1', '30-71999802-2', '30-71999803-3');

-- Documentación: los Monotributistas y los vínculos de Claudio Vera, vigente salvo la ART en Jardines del Oeste;
-- en empresa.demo, según n
INSERT INTO documento (trabajador_id, tipo, archivo_ruta, fecha_vencimiento)
SELECT t.id, d.tipo, 'trabajadores/seed/' || t.dni || '/' || p.id || '/' || lower(d.tipo) || '.pdf',
       CASE WHEN d.tipo = 'ART' AND t.dni LIKE '41%' AND (t.dni::int - 41000000) % 4 = 0 THEN CURRENT_DATE - 15
            WHEN d.tipo = 'ART' AND p.cuit_cuil = '30-71999801-1' THEN CURRENT_DATE - 15
            ELSE CURRENT_DATE + 200 END
FROM trabajador t
JOIN perfil p ON p.id = t.perfil_id
CROSS JOIN (VALUES ('ART'), ('SEGURO_VIDA')) AS d(tipo)
WHERE (t.dni LIKE '410000%' AND (t.dni::int - 41000000) % 5 <> 0)
   OR t.dni LIKE '420001%';

-- ============================================================================================
-- Movimientos en Los Álamos, todos cerrados (ingreso a las 8, egreso a las 16), cada visita un día distinto
-- ============================================================================================
-- empresa.demo: una visita por cada trabajador activo con documentación vigente
INSERT INTO movimiento (trabajador_id, barrio_id, guardia_id, tipo, fecha_hora)
SELECT t.id, b.id, g.usuario_id, m.tipo,
       date_trunc('day', now()) - ((t.dni::int - 41000000) || ' days')::interval + m.hora
FROM trabajador t
JOIN perfil p   ON p.id = t.perfil_id AND p.cuit_cuil = '30-71999888-5'
JOIN barrio b   ON b.nombre = 'Barrio Los Álamos'
JOIN usuario ug ON ug.email = 'guardia@seed.test'
JOIN guardia g  ON g.usuario_id = ug.id
CROSS JOIN (VALUES ('INGRESO', INTERVAL '8 hours'), ('EGRESO', INTERVAL '16 hours')) AS m(tipo, hora)
WHERE t.fecha_baja IS NULL
  AND t.dni LIKE '410000%'
  AND (t.dni::int - 41000000) % 5 <> 0
  AND (t.dni::int - 41000000) % 4 <> 0;

-- mono.demo: 12 visitas, día por medio
INSERT INTO movimiento (trabajador_id, barrio_id, guardia_id, tipo, fecha_hora)
SELECT t.id, b.id, g.usuario_id, m.tipo,
       date_trunc('day', now()) - ((d.n * 2) || ' days')::interval + m.hora
FROM trabajador t
JOIN barrio b   ON b.nombre = 'Barrio Los Álamos'
JOIN usuario ug ON ug.email = 'guardia@seed.test'
JOIN guardia g  ON g.usuario_id = ug.id
CROSS JOIN generate_series(1, 12) AS d(n)
CROSS JOIN (VALUES ('INGRESO', INTERVAL '9 hours'), ('EGRESO', INTERVAL '13 hours')) AS m(tipo, hora)
WHERE t.dni = '42000100';

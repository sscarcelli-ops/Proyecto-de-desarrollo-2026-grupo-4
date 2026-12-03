-- Egresos automáticos con motivo, para mostrar el botón "+" de la columna Motivo en los historiales.
-- Complementa V202612031200__seed_paginado (va aparte porque esa migración ya está aplicada). Contraseña Prueba123.
--   * Por suspensión: empresa.demo06 (Suspendida), en el historial de operador@seed.test (Los Álamos).
--   * Por desactivación del barrio: Barrio El Molino, en el historial de empresa.demo@seed.test.

-- ============================================================================================
-- Egresos automáticos (guardia_id NULL y motivo): los textos son los mismos que usa el backend
-- (PerfilService.MOTIVO_EGRESO_SUSPENSION y BarrioService.MOTIVO_EGRESO_DESACTIVACION)
-- ============================================================================================
INSERT INTO usuario (email, password_hash) VALUES
    ('empresa.demo06@seed.test', '$2a$10$p5r72fnKScsMFwcSBC5ILOwGeEo2byCvzm0fMI73oT6VEugMlDHWq'),
    ('guardia.demo12@seed.test', '$2a$10$p5r72fnKScsMFwcSBC5ILOwGeEo2byCvzm0fMI73oT6VEugMlDHWq');

-- Suspensión: una Empresa suspendida hace 2 días con sus 4 trabajadores adentro de Los Álamos. Como en la app,
-- conserva el rol y la habilitación (lo que le impide operar es el estado)
INSERT INTO usuario_rol (usuario_id, rol_id)
SELECT u.id, r.id FROM usuario u, rol r WHERE u.email = 'empresa.demo06@seed.test' AND r.codigo = 'EMPRESA';

INSERT INTO perfil (usuario_id, tipo, estado, cuit_cuil, razon_social, telefono, constancia_ruta, motivo_suspension,
                    resuelto_en)
SELECT id, 'EMPRESA', 'SUSPENDIDO', '30-71999806-6', 'Servicios Generales del Plata S.A.', '114555306',
       'perfiles/seed/empresa.demo06/constancia.pdf', 'Seguro de responsabilidad civil vencido.', now() - INTERVAL '20 days'
FROM usuario WHERE email = 'empresa.demo06@seed.test';

INSERT INTO habilitacion_barrio (perfil_id, barrio_id)
SELECT p.id, b.id FROM perfil p, barrio b WHERE p.cuit_cuil = '30-71999806-6' AND b.nombre = 'Barrio Los Álamos';

INSERT INTO trabajador (perfil_id, nombre, apellido, dni)
SELECT p.id, v.nombre, v.apellido, v.dni
FROM perfil p,
     (VALUES ('Hugo', 'Barrios', '43000001'), ('Gisela', 'Lucero', '43000002'),
             ('Ramón', 'Villalba', '43000003'), ('Noelia', 'Prieto', '43000004')) AS v(nombre, apellido, dni)
WHERE p.cuit_cuil = '30-71999806-6';

INSERT INTO documento (trabajador_id, tipo, archivo_ruta, fecha_vencimiento)
SELECT t.id, d.tipo, 'trabajadores/seed/' || t.dni || '/' || lower(d.tipo) || '.pdf', CURRENT_DATE + 200
FROM trabajador t
CROSS JOIN (VALUES ('ART'), ('SEGURO_VIDA')) AS d(tipo)
WHERE t.dni LIKE '430000%';

-- Una visita normal hace 5 días y, el día de la suspensión, el ingreso con su egreso automático
INSERT INTO movimiento (trabajador_id, barrio_id, guardia_id, tipo, fecha_hora, motivo)
SELECT t.id, b.id,
       CASE WHEN m.automatico THEN NULL ELSE g.usuario_id END,
       m.tipo,
       date_trunc('day', now()) - (m.dias || ' days')::interval + m.hora,
       CASE WHEN m.automatico THEN 'Egreso automático por suspensión de Empresa o Monotributista' END
FROM trabajador t
JOIN barrio b   ON b.nombre = 'Barrio Los Álamos'
JOIN usuario ug ON ug.email = 'guardia@seed.test'
JOIN guardia g  ON g.usuario_id = ug.id
CROSS JOIN (VALUES
        ('INGRESO', 5, INTERVAL '8 hours',  FALSE),
        ('EGRESO',  5, INTERVAL '15 hours', FALSE),
        ('INGRESO', 2, INTERVAL '8 hours',  FALSE),
        ('EGRESO',  2, INTERVAL '11 hours', TRUE)
     ) AS m(tipo, dias, hora, automatico)
WHERE t.dni LIKE '430000%';

-- Desactivación: empresa.demo también trabajaba en Barrio El Molino, que se desactivó hace 10 días con 3 de sus
-- trabajadores adentro
INSERT INTO usuario_rol (usuario_id, rol_id)
SELECT u.id, r.id FROM usuario u, rol r WHERE u.email = 'guardia.demo12@seed.test' AND r.codigo = 'GUARDIA';

INSERT INTO guardia (usuario_id, barrio_id, nombre, apellido)
SELECT u.id, b.id, 'Mario', 'Escobar'
FROM usuario u, barrio b WHERE u.email = 'guardia.demo12@seed.test' AND b.nombre = 'Barrio El Molino';

INSERT INTO habilitacion_barrio (perfil_id, barrio_id)
SELECT p.id, b.id FROM perfil p, barrio b WHERE p.cuit_cuil = '30-71999888-5' AND b.nombre = 'Barrio El Molino';

INSERT INTO movimiento (trabajador_id, barrio_id, guardia_id, tipo, fecha_hora, motivo)
SELECT t.id, b.id,
       CASE WHEN m.automatico THEN NULL ELSE g.usuario_id END,
       m.tipo,
       date_trunc('day', now()) - INTERVAL '10 days' + m.hora,
       CASE WHEN m.automatico THEN 'Egreso automático por desactivación del barrio' END
FROM trabajador t
JOIN perfil p   ON p.id = t.perfil_id AND p.cuit_cuil = '30-71999888-5'
JOIN barrio b   ON b.nombre = 'Barrio El Molino'
JOIN usuario ug ON ug.email = 'guardia.demo12@seed.test'
JOIN guardia g  ON g.usuario_id = ug.id
CROSS JOIN (VALUES ('INGRESO', INTERVAL '7 hours', FALSE), ('EGRESO', INTERVAL '10 hours', TRUE))
     AS m(tipo, hora, automatico)
WHERE t.dni IN ('41000001', '41000002', '41000003');

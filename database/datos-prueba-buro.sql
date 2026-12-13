BEGIN;

DO $$
BEGIN
    IF current_database() <> 'dbBuro' THEN
        RAISE EXCEPTION 'Ejecute la carga en dbBuro';
    END IF;
END $$;

INSERT INTO public."titularesCrediticios" ("identificacion", "score", "usuarioCreacion")
VALUES ('1721001400', 650, 'prueba-equipo1'),
       ('1731001473', 649, 'prueba-equipo1'),
       ('1741001547', 800, 'prueba-equipo1'),
       ('1751001619', 800, 'prueba-equipo1'),
       ('1701001685', 720, 'prueba-equipo1')
ON CONFLICT ("identificacion") DO NOTHING;

INSERT INTO public."obligacionesReportadas"
    ("idTitular", "entidadReportante", "referenciaReportante", "estado", "saldo", "diasMora", "usuarioCreacion")
SELECT t."idTitularCrediticio", 'Entidad de prueba', o.referencia, o.estado, o.saldo, o.dias, 'prueba-equipo1'
FROM (VALUES
    ('1721001400', 'EQ1-001', 'VIGENTE', 250.00, 0),
    ('1731001473', 'EQ1-002', 'VIGENTE', 300.00, 0),
    ('1741001547', 'EQ1-003', 'CASTIGADA', 450.00, 210),
    ('1751001619', 'EQ1-004', 'MORA', 120.00, 181),
    ('1701001685', 'EQ1-005', 'CANCELADA', 0.00, 0)
) AS o(identificacion, referencia, estado, saldo, dias)
JOIN public."titularesCrediticios" t ON t."identificacion" = o.identificacion
WHERE t."usuarioCreacion" = 'prueba-equipo1'
ON CONFLICT ("entidadReportante", "referenciaReportante") DO NOTHING;

COMMIT;

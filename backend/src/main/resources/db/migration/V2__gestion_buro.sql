ALTER TABLE public."obligacionesReportadas"
    ADD COLUMN "periodo" char(6),
    ADD COLUMN "tipoCredito" varchar(20),
    ADD COLUMN "fechaOtorgamiento" date,
    ADD COLUMN "montoOriginal" numeric(10,2),
    ADD COLUMN "montoCastigado" numeric(10,2) CHECK ("montoCastigado" >= 0),
    ADD COLUMN "fechaExtincion" date;

CREATE INDEX "ixObligacionesTitular" ON public."obligacionesReportadas" ("idTitular");

CREATE TABLE public."consultasRechazadas" (
    "idRechazo" bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    "canal" varchar(8) NOT NULL,
    "codigo" varchar(40) NOT NULL,
    "consumidor" varchar(80),
    "identificacion" varchar(10),
    "consultadoEn" timestamptz NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE public."cargasObligaciones" (
    "idCarga" int GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    "periodo" char(6) NOT NULL,
    "aceptados" int NOT NULL,
    "rechazados" int NOT NULL,
    "omitidos" int NOT NULL,
    "usuarioCreacion" varchar(50) NOT NULL,
    "fechaCreacion" timestamptz NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE public."rectificaciones" (
    "idSolicitud" int GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    "idObligacion" int NOT NULL REFERENCES public."obligacionesReportadas" ("idObligacionReportada"),
    "campo" varchar(20) NOT NULL,
    "valorAnterior" varchar(40),
    "valorPropuesto" varchar(40) NOT NULL,
    "motivo" varchar(250) NOT NULL,
    "estado" varchar(10) NOT NULL DEFAULT 'RECIBIDA' CHECK ("estado" IN ('RECIBIDA','ACEPTADA','RECHAZADA')),
    "observacion" varchar(250),
    "versionObligacion" timestamptz NOT NULL,
    "usuarioCreacion" varchar(50) NOT NULL,
    "fechaCreacion" timestamptz NOT NULL DEFAULT CURRENT_TIMESTAMP,
    "usuarioResolucion" varchar(50),
    "fechaResolucion" timestamptz
);

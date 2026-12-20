GRANT INSERT, SELECT ON public."consultasRechazadas", public."cargasObligaciones" TO "msBuro";
GRANT INSERT, SELECT, UPDATE ON public."rectificaciones" TO "msBuro";
GRANT USAGE ON SEQUENCE public."consultasRechazadas_idRechazo_seq",
    public."cargasObligaciones_idCarga_seq", public."rectificaciones_idSolicitud_seq" TO "msBuro";

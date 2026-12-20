package com.grupob.banquito.burocredito.titular.internal;

import com.grupob.banquito.burocredito.titular.GestionTitular;
import java.io.InputStream;
import java.time.OffsetDateTime;
import java.util.List;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

@Service
class GestionTitularService implements GestionTitular {

    private final JdbcClient jdbc;
    private final CalculadoraScore calculadora;
    private final ActualizadorScore actualizador;
    private final CargaObligaciones cargas;

    GestionTitularService(JdbcClient jdbc, CalculadoraScore calculadora, ActualizadorScore actualizador,
                          CargaObligaciones cargas) {
        this.jdbc = jdbc;
        this.calculadora = calculadora;
        this.actualizador = actualizador;
        this.cargas = cargas;
    }

    @Override
    @Transactional(readOnly = true, isolation = Isolation.REPEATABLE_READ)
    public Reporte reporte(String identificacion) {
        var titular = jdbc.sql("""
                SELECT "idTitularCrediticio" AS id, score FROM "titularesCrediticios" WHERE identificacion = ?
                """).param(identificacion).query(Titular.class).optional().orElseThrow();
        var obligaciones = jdbc.sql("""
                SELECT "idObligacionReportada" AS id, "entidadReportante" AS entidad,
                    "referenciaReportante" AS referencia, "tipoCredito", estado, "fechaOtorgamiento",
                    "montoOriginal", saldo, "diasMora", "montoCastigado", "fechaExtincion"
                FROM "obligacionesReportadas" WHERE "idTitular" = ? ORDER BY "idObligacionReportada"
                """).param(titular.id()).query(Obligacion.class).list();
        return new Reporte(identificacion, titular.score(), calculadora.banda(titular.score()),
                obligaciones.stream().anyMatch(Obligacion::castigada), obligaciones);
    }

    @Override
    @Transactional
    public Carga cargar(String nombre, InputStream archivo, String analista) {
        return cargas.procesar(nombre, archivo, analista);
    }

    @Override
    @Transactional
    public Rectificacion solicitar(String identificacion, Solicitud solicitud, String analista) {
        String campo = FilaObligacion.texto(solicitud.campo(), 20);
        String valor = FilaObligacion.texto(solicitud.valorPropuesto(), 40);
        String motivo = FilaObligacion.texto(solicitud.motivo(), 250);
        String propuesto = switch (campo) {
            case "estado" -> FilaObligacion.estado(valor);
            case "diasMora" -> Integer.toString(FilaObligacion.dias(valor));
            case "saldo", "montoCastigado" -> FilaObligacion.monto(valor).toPlainString();
            default -> throw new IllegalArgumentException("Campo no rectificable.");
        };
        int id = jdbc.sql("""
                INSERT INTO rectificaciones ("idObligacion", campo, "valorAnterior", "valorPropuesto",
                                             motivo, "versionObligacion", "usuarioCreacion")
                SELECT o."idObligacionReportada", ?, to_jsonb(o) ->> ?, ?, ?, o."actualizadoEn", ?
                FROM "obligacionesReportadas" o JOIN "titularesCrediticios" t ON t."idTitularCrediticio" = o."idTitular"
                WHERE t.identificacion = ? AND o."idObligacionReportada" = ?
                RETURNING "idSolicitud"
                """).params(campo, campo, propuesto, motivo, analista, identificacion, solicitud.idObligacion())
                .query(Integer.class).optional().orElseThrow();
        return consultar(id);
    }

    @Override
    public Rectificacion consultar(int id) {
        return jdbc.sql("""
                SELECT "idSolicitud", "idObligacion", campo, "valorAnterior", "valorPropuesto", estado, observacion
                FROM rectificaciones WHERE "idSolicitud" = ?
                """).param(id).query(Rectificacion.class).optional().orElseThrow();
    }

    @Override
    @Transactional
    public Rectificacion resolver(int id, Decision decision, String analista) {
        if (!"ACEPTADA".equals(decision.decision()) && !"RECHAZADA".equals(decision.decision())) {
            throw new IllegalArgumentException("Decisión inválida.");
        }
        String observacion = FilaObligacion.texto(decision.observacion(), 250);
        var cambio = jdbc.sql("""
                SELECT r."idObligacion", o."idTitular", r.campo, r."valorPropuesto", r.estado, r."versionObligacion"
                FROM rectificaciones r JOIN "obligacionesReportadas" o ON r."idObligacion" = o."idObligacionReportada"
                WHERE r."idSolicitud" = ? FOR UPDATE OF r
                """).param(id).query(Cambio.class).optional().orElseThrow();
        if (!"RECIBIDA".equals(cambio.estado())) {
            throw new IllegalStateException("Solicitud ya resuelta.");
        }
        if ("ACEPTADA".equals(decision.decision())) {
            aplicar(cambio, analista);
        }
        jdbc.sql("""
                UPDATE rectificaciones SET estado = ?, observacion = ?, "usuarioResolucion" = ?,
                    "fechaResolucion" = clock_timestamp() WHERE "idSolicitud" = ?
                """).params(decision.decision(), observacion, analista, id).update();
        return consultar(id);
    }

    private void aplicar(Cambio cambio, String analista) {
        jdbc.sql("""
                SELECT "idTitularCrediticio" FROM "titularesCrediticios" WHERE "idTitularCrediticio" = ? FOR UPDATE
                """).param(cambio.idTitular()).query(Integer.class).single();
        int filas = jdbc.sql("""
                UPDATE "obligacionesReportadas"
                SET estado = CASE WHEN :campo = 'estado' THEN :valor ELSE estado END,
                    "fechaExtincion" = CASE WHEN :campo <> 'estado' THEN "fechaExtincion"
                        WHEN :valor = 'CANCELADA' THEN CURRENT_DATE ELSE NULL END,
                    saldo = CASE WHEN :campo = 'saldo' THEN cast(:valor AS numeric) ELSE saldo END,
                    "montoCastigado" = CASE WHEN :campo = 'montoCastigado' THEN cast(:valor AS numeric) ELSE "montoCastigado" END,
                    "diasMora" = CASE WHEN :campo = 'diasMora' THEN cast(:valor AS int) ELSE "diasMora" END,
                    "actualizadoEn" = clock_timestamp()
                WHERE "idObligacionReportada" = :id AND "actualizadoEn" = :version
                """).param("campo", cambio.campo()).param("valor", cambio.valorPropuesto())
                .param("id", cambio.idObligacion()).param("version", cambio.versionObligacion()).update();
        if (filas != 1) {
            throw new IllegalStateException("La obligación cambió. Se requiere otra revisión.");
        }
        actualizador.recalcular(List.of(cambio.idTitular()), analista);
    }

    private record Titular(int id, int score) {}

    private record Cambio(int idObligacion, int idTitular, String campo, String valorPropuesto, String estado,
                          OffsetDateTime versionObligacion) {}
}

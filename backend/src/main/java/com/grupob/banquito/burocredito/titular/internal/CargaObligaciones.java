package com.grupob.banquito.burocredito.titular.internal;

import com.grupob.banquito.burocredito.titular.GestionTitular.Carga;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Component;

@Component
class CargaObligaciones {

    private final JdbcClient jdbc;
    private final JdbcTemplate lotes;
    private final ActualizadorScore score;

    CargaObligaciones(JdbcClient jdbc, JdbcTemplate lotes, ActualizadorScore score) {
        this.jdbc = jdbc;
        this.lotes = lotes;
        this.score = score;
    }

    Carga procesar(String nombre, InputStream archivo, String analista) {
        String periodo = periodo(nombre);
        var errores = new ArrayList<Integer>();
        jdbc.sql("""
                CREATE TEMP TABLE lote_buro (
                    linea int, cedula text, entidad text, referencia text, tipo text, estado text,
                    inicio date, original numeric, saldo numeric, dias int, castigado numeric, fin date
                ) ON COMMIT DROP
                """).update();
        int total = leer(archivo, errores);
        jdbc.sql("""
                CREATE TEMP TABLE ultimo_buro ON COMMIT DROP AS
                SELECT DISTINCT ON (entidad, referencia) * FROM lote_buro
                ORDER BY entidad, referencia, linea DESC
                """).update();
        int conflictos = jdbc.sql("""
                SELECT count(*) FROM (
                    SELECT entidad, referencia FROM lote_buro GROUP BY entidad, referencia
                    HAVING count(DISTINCT cedula) > 1
                ) conflictos
                """).query(Integer.class).single();
        if (conflictos > 0) {
            throw new IllegalArgumentException("Una operación tiene varios titulares en el archivo.");
        }
        jdbc.sql("""
                INSERT INTO "titularesCrediticios" (identificacion, score, "usuarioCreacion")
                SELECT DISTINCT u.cedula, 0, :usuario FROM ultimo_buro u
                WHERE NOT EXISTS (SELECT 1 FROM "obligacionesReportadas" o
                    WHERE o."entidadReportante" = u.entidad AND o."referenciaReportante" = u.referencia)
                ORDER BY u.cedula ON CONFLICT (identificacion) DO NOTHING
                """).param("usuario", analista).update();
        jdbc.sql("""
                SELECT "idTitularCrediticio" FROM "titularesCrediticios"
                WHERE identificacion IN (SELECT cedula FROM ultimo_buro)
                ORDER BY "idTitularCrediticio" FOR UPDATE
                """).query(Integer.class).list();
        var titulares = jdbc.sql("""
                INSERT INTO "obligacionesReportadas" AS o
                    ("idTitular", "entidadReportante", "referenciaReportante", "tipoCredito",
                     estado, "fechaOtorgamiento", "montoOriginal", saldo, "diasMora",
                     "montoCastigado", "fechaExtincion", periodo, "usuarioCreacion")
                SELECT t."idTitularCrediticio", u.entidad, u.referencia, u.tipo, u.estado, u.inicio,
                       u.original, u.saldo, u.dias, u.castigado, u.fin, :periodo, :usuario
                FROM ultimo_buro u JOIN "titularesCrediticios" t ON t.identificacion = u.cedula
                ORDER BY u.entidad, u.referencia
                ON CONFLICT ("entidadReportante", "referenciaReportante") DO UPDATE
                SET estado = excluded.estado, saldo = excluded.saldo, "diasMora" = excluded."diasMora",
                    "montoCastigado" = excluded."montoCastigado", "fechaExtincion" = excluded."fechaExtincion",
                    "tipoCredito" = excluded."tipoCredito", "montoOriginal" = excluded."montoOriginal",
                    "fechaOtorgamiento" = excluded."fechaOtorgamiento", periodo = excluded.periodo,
                    "actualizadoEn" = clock_timestamp()
                WHERE o."idTitular" = excluded."idTitular" AND (o.periodo IS NULL OR o.periodo < excluded.periodo)
                RETURNING "idTitular"
                """).param("periodo", periodo).param("usuario", analista).query(Integer.class).list();
        var afectados = titulares.stream().distinct().toList();
        for (int i = 0; i < afectados.size(); i += 1000) {
            score.recalcular(afectados.subList(i, Math.min(i + 1000, afectados.size())), analista);
        }
        int omitidos = total - errores.size() - titulares.size();
        int id = jdbc.sql("""
                INSERT INTO "cargasObligaciones" (periodo, aceptados, rechazados, omitidos, "usuarioCreacion")
                VALUES (?, ?, ?, ?, ?) RETURNING "idCarga"
                """).params(periodo, titulares.size(), errores.size(), omitidos, analista).query(Integer.class).single();
        return new Carga(id, periodo, titulares.size(), errores.size(), omitidos, errores.stream().limit(100).toList());
    }

    private String periodo(String nombre) {
        if (nombre == null || !nombre.matches("BURO_[0-9]{6}\\.txt")) {
            throw new IllegalArgumentException("Use BURO_AAAAMM.txt.");
        }
        String periodo = nombre.substring(5, 11);
        try {
            YearMonth.parse(periodo, DateTimeFormatter.ofPattern("uuuuMM"));
            return periodo;
        } catch (DateTimeParseException ex) {
            throw new IllegalArgumentException("Periodo inválido.");
        }
    }

    private int leer(InputStream archivo, List<Integer> errores) {
        int linea = 0;
        var filas = new ArrayList<Object[]>();
        try (var lector = new BufferedReader(new InputStreamReader(archivo, StandardCharsets.UTF_8.newDecoder()))) {
            String texto;
            while ((texto = lector.readLine()) != null) {
                linea++;
                try {
                    var f = FilaObligacion.leer(texto);
                    filas.add(new Object[]{linea, f.cedula(), f.entidad(), f.referencia(), f.tipo(), f.estado(),
                            f.otorgamiento(), f.original(), f.saldo(), f.diasMora(), f.castigado(), f.extincion()});
                } catch (IllegalArgumentException | DateTimeParseException ex) {
                    errores.add(linea);
                }
                if (filas.size() == 1000) {
                    insertar(filas);
                }
            }
            if (!filas.isEmpty()) {
                insertar(filas);
            }
        } catch (IOException ex) {
            throw new IllegalArgumentException("Archivo ilegible. Use UTF-8.");
        }
        if (linea == 0) {
            throw new IllegalArgumentException("El archivo está vacío.");
        }
        return linea;
    }

    private void insertar(List<Object[]> filas) {
        lotes.batchUpdate("INSERT INTO lote_buro VALUES (?,?,?,?,?,?,?,?,?,?,?,?)", filas);
        filas.clear();
    }
}

package com.grupob.banquito.burocredito.titular.internal;

import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Component;

@Component
@EnableConfigurationProperties(CalculadoraScore.class)
class ActualizadorScore {

    private final JdbcClient jdbc;
    private final CalculadoraScore reglas;

    ActualizadorScore(JdbcClient jdbc, CalculadoraScore reglas) {
        this.jdbc = jdbc;
        this.reglas = reglas;
    }

    void recalcular(java.util.Collection<Integer> titulares, String analista) {
        jdbc.sql("""
                WITH resumen AS (
                    SELECT "idTitular",
                        sum(CASE WHEN estado = 'CANCELADA' THEN 0 ELSE saldo END) AS deuda,
                        max(CASE WHEN estado IN ('VIGENTE','MORA') THEN "diasMora" ELSE 0 END) AS mora,
                        count(*) FILTER (WHERE estado = 'MORA') AS vencidas,
                        sum(CASE WHEN estado = 'CASTIGADA'
                            THEN :castigo + floor(coalesce("montoCastigado", saldo) / :divisorCastigo)
                            ELSE 0 END) AS castigos
                    FROM "obligacionesReportadas"
                    WHERE "idTitular" IN (:titulares)
                    GROUP BY "idTitular"
                )
                UPDATE "titularesCrediticios" t
                SET score = greatest(0, :base - least(floor(r.deuda / :divisorDeuda), :topeDeuda)
                          - least(r.mora::bigint * :puntosMora, :topeMora)
                          - r.vencidas * :vencida - r.castigos),
                    "fechaActualizacion" = clock_timestamp(), "usuarioModificacion" = :usuario,
                    "fechaModificacion" = clock_timestamp()
                FROM resumen r WHERE t."idTitularCrediticio" = r."idTitular"
                """)
                .param("base", reglas.base()).param("divisorDeuda", reglas.divisorDeuda())
                .param("topeDeuda", reglas.topeDeuda()).param("puntosMora", reglas.puntosMora())
                .param("topeMora", reglas.topeMora()).param("vencida", reglas.puntosVencida())
                .param("castigo", reglas.puntosCastigo()).param("divisorCastigo", reglas.divisorCastigo())
                .param("usuario", analista).param("titulares", titulares).update();
    }
}

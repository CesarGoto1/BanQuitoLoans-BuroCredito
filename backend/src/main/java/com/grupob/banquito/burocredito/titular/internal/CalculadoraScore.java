package com.grupob.banquito.burocredito.titular.internal;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties("buro.score")
record CalculadoraScore(int base, int divisorDeuda, int topeDeuda, int puntosMora, int topeMora,
                        int puntosVencida, int puntosCastigo, int divisorCastigo, int bandaMedia, int bandaBaja) {

    CalculadoraScore {
        if (base < 0 || base > 999 || divisorDeuda <= 0 || divisorCastigo <= 0 || topeDeuda < 0
                || puntosMora < 0 || topeMora < 0 || puntosVencida < 0 || puntosCastigo < 0
                || bandaMedia < 0 || bandaMedia >= bandaBaja || bandaBaja > 999) {
            throw new IllegalArgumentException("Configuración de score o bandas inválida.");
        }
    }

    String banda(int score) {
        if (score >= bandaBaja) {
            return "BAJO";
        }
        return score >= bandaMedia ? "MEDIO" : "ALTO";
    }
}

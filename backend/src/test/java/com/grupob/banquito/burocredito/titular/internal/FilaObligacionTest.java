package com.grupob.banquito.burocredito.titular.internal;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.time.format.DateTimeParseException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class FilaObligacionTest {

    private static final String FILA = "CEDULA|1700000001|Banco|OP1|CONSUMO|VENCIDA|2025-01-15|500|250.01|181|0|";

    @Test
    void adaptaElEstadoSinPerderLosDiasDeMora() {
        var fila = FilaObligacion.leer(FILA);
        assertEquals("MORA", fila.estado());
        assertEquals(181, fila.diasMora());
        assertEquals("250.01", fila.saldo().toPlainString());
    }

    @ParameterizedTest
    @CsvSource({"250.01,-1", "250.01,250.011", "1700000001,123", "181,-5", "VENCIDA,CANCELADA", "CONSUMO,OTRA"})
    void rechazaCamposInvalidos(String buscar, String reemplazo) {
        assertThrows(IllegalArgumentException.class, () -> FilaObligacion.leer(FILA.replace(buscar, reemplazo)));
    }

    @Test
    void rechazaFechasInvalidas() {
        assertThrows(DateTimeParseException.class, () -> FilaObligacion.leer(FILA.replace("01-15", "02-30")));
    }

    @ParameterizedTest
    @CsvSource({"0,ALTO","649,ALTO","650,MEDIO","799,MEDIO","800,BAJO","999,BAJO"})
    void clasificaLasBandas(int score, String banda) {
        var reglas = new CalculadoraScore(900, 50, 200, 5, 400, 80, 150, 10, 650, 800);
        assertEquals(banda, reglas.banda(score));
    }
}

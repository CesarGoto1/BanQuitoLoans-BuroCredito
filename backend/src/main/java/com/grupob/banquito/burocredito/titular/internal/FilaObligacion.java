package com.grupob.banquito.burocredito.titular.internal;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Set;

record FilaObligacion(String cedula, String entidad, String referencia, String tipo, String estado,
                      LocalDate otorgamiento, BigDecimal original, BigDecimal saldo, int diasMora,
                      BigDecimal castigado, LocalDate extincion) {

    private static final Set<String> TIPOS = Set.of("CONSUMO", "VIVIENDA", "TARJETA", "OTRO");

    static FilaObligacion leer(String linea) {
        String[] datos = linea.strip().split("\\|", -1);
        if (datos.length != 12 || !"CEDULA".equals(datos[0]) || !datos[1].matches("[0-9]{10}")
                || !TIPOS.contains(datos[4])) {
            throw new IllegalArgumentException("Formato de obligación inválido.");
        }
        String estado = estado(datos[5]);
        LocalDate inicio = LocalDate.parse(datos[6]);
        LocalDate fin = datos[11].isBlank() ? null : LocalDate.parse(datos[11]);
        if ("CANCELADA".equals(estado) != (fin != null) || (fin != null && fin.isBefore(inicio))) {
            throw new IllegalArgumentException("Fecha de extinción incompatible.");
        }
        return new FilaObligacion(datos[1], texto(datos[2], 120), texto(datos[3], 100), datos[4], estado,
                inicio, monto(datos[7]), monto(datos[8]), dias(datos[9]), monto(datos[10]), fin);
    }

    static String texto(String valor, int limite) {
        if (valor == null || valor.isBlank() || valor.length() > limite || valor.indexOf(0) >= 0) {
            throw new IllegalArgumentException("Campo vacío o de longitud inválida.");
        }
        return valor.strip();
    }

    static String estado(String valor) {
        return switch (valor) {
            case "VENCIDA", "MORA" -> "MORA";
            case "VIGENTE", "CASTIGADA", "CANCELADA" -> valor;
            default -> throw new IllegalArgumentException("Estado de obligación inválido.");
        };
    }

    static BigDecimal monto(String valor) {
        if (!valor.matches("[0-9]{1,8}([.][0-9]{1,2})?")) {
            throw new IllegalArgumentException("Monto inválido.");
        }
        return new BigDecimal(valor);
    }

    static int dias(String valor) {
        if (!valor.matches("[0-9]{1,9}")) {
            throw new IllegalArgumentException("Días de mora inválidos.");
        }
        return Integer.parseInt(valor);
    }
}

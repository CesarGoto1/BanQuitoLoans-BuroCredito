package com.grupob.banquito.burocredito.titular;

import java.io.InputStream;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public interface GestionTitular {

    Reporte reporte(String identificacion);

    Carga cargar(String nombre, InputStream archivo, String analista);

    Rectificacion solicitar(String identificacion, Solicitud solicitud, String analista);

    Rectificacion consultar(int id);

    Rectificacion resolver(int id, Decision decision, String analista);

    record Reporte(String identificacion, int score, String bandaRiesgo, boolean tieneCastigadas,
                   List<Obligacion> obligaciones) {}

    record Obligacion(int id, String entidad, String referencia, String tipoCredito, String estado,
                      LocalDate fechaOtorgamiento, BigDecimal montoOriginal, BigDecimal saldo,
                      int diasMora, BigDecimal montoCastigado, LocalDate fechaExtincion) {

        public boolean castigada() {
            return "CASTIGADA".equals(estado) || ("MORA".equals(estado) && diasMora > 180);
        }
    }

    record Carga(int idCarga, String periodo, int aceptados, int rechazados, int omitidos,
                 List<Integer> primerasLineasRechazadas) {}

    record Solicitud(int idObligacion, String campo, String valorPropuesto, String motivo) {}

    record Decision(String decision, String observacion) {}

    record Rectificacion(int idSolicitud, int idObligacion, String campo, String valorAnterior,
                         String valorPropuesto, String estado, String observacion) {}
}

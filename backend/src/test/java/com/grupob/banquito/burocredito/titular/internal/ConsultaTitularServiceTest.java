package com.grupob.banquito.burocredito.titular.internal;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class ConsultaTitularServiceTest {

    private final TitularRepository titulares = mock(TitularRepository.class);
    private final ConsultaCrediticiaRepository consultas = mock(ConsultaCrediticiaRepository.class);
    private final ConsultaTitularService servicio = new ConsultaTitularService(titulares, consultas);

    @ParameterizedTest
    @CsvSource({"123,riesgo,prueba", "0000000001,'',prueba", "0000000001,riesgo,''", "000000000X,riesgo,prueba"})
    void rechazaDatosInvalidosAntesDeConsultar(String cedula, String consumidor, String motivo) {
        assertThrows(IllegalArgumentException.class, () -> servicio.consultar(cedula, consumidor, motivo));
        verifyNoInteractions(titulares, consultas);
    }

    @Test
    void noInventaUnPerfilSiNoExisteElTitular() {
        when(titulares.findByIdentificacion("0000000001")).thenReturn(Optional.empty());
        assertTrue(servicio.consultar("0000000001", "riesgo", "prueba").isEmpty());
        verifyNoInteractions(consultas);
    }
}

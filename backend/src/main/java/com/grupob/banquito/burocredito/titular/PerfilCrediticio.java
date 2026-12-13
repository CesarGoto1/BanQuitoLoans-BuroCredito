package com.grupob.banquito.burocredito.titular;

import java.time.OffsetDateTime;

public record PerfilCrediticio(int idConsulta, int score, boolean tieneCastigadas, OffsetDateTime consultadoEn) {
}

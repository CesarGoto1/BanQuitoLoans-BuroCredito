package com.grupob.banquito.burocredito.titular;

import java.util.Optional;

public interface ConsultaTitular {
    Optional<PerfilCrediticio> consultar(String identificacion, String consumidor, String motivo);
}

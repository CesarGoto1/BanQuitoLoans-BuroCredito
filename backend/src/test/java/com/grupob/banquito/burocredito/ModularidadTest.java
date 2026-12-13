package com.grupob.banquito.burocredito;

import org.junit.jupiter.api.Test;
import org.springframework.modulith.core.ApplicationModules;

class ModularidadTest {

    @Test
    void verificaLaEstructuraDeModulos() {
        ApplicationModules.of(BuroCreditoApplication.class).verify();
    }
}

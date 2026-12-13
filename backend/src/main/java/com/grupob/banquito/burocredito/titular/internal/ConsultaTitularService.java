package com.grupob.banquito.burocredito.titular.internal;

import com.grupob.banquito.burocredito.titular.ConsultaTitular;
import com.grupob.banquito.burocredito.titular.PerfilCrediticio;
import java.util.Optional;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

@Service
class ConsultaTitularService implements ConsultaTitular {

    private final TitularRepository titulares;
    private final ConsultaCrediticiaRepository consultas;

    ConsultaTitularService(TitularRepository titulares, ConsultaCrediticiaRepository consultas) {
        this.titulares = titulares;
        this.consultas = consultas;
    }

    @Override
    @Transactional(isolation = Isolation.REPEATABLE_READ)
    public Optional<PerfilCrediticio> consultar(String identificacion, String consumidor, String motivo) {
        if (identificacion == null || !identificacion.matches("[0-9]{10}")) {
            throw new IllegalArgumentException("La identificación debe tener diez dígitos.");
        }
        if (consumidor == null || consumidor.isBlank() || consumidor.length() > 80
                || motivo == null || motivo.isBlank() || motivo.length() > 120) {
            throw new IllegalArgumentException("Se requieren consumidor y motivo válidos.");
        }
        return titulares.findByIdentificacion(identificacion).map(titular -> {
            boolean castigadas = titulares.tieneCastigadas(titular.id());
            ConsultaCrediticia consulta = new ConsultaCrediticia(titular, consumidor.trim(), motivo.trim(), castigadas);
            return consultas.save(consulta).perfil();
        });
    }
}

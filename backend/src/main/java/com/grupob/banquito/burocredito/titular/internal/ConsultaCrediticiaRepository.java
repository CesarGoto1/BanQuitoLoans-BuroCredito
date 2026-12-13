package com.grupob.banquito.burocredito.titular.internal;

import org.springframework.data.repository.Repository;

interface ConsultaCrediticiaRepository extends Repository<ConsultaCrediticia, Integer> {
    ConsultaCrediticia save(ConsultaCrediticia consulta);
}

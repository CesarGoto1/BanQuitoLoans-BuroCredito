package com.grupob.banquito.burocredito.titular.internal;

import java.util.Optional;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;

interface TitularRepository extends Repository<TitularCrediticio, Integer> {

    Optional<TitularCrediticio> findByIdentificacion(String identificacion);

    @Query(value = """
            SELECT EXISTS (
                SELECT 1 FROM "obligacionesReportadas"
                WHERE "idTitular" = :idTitular
                  AND ("estado" = 'CASTIGADA' OR ("estado" = 'MORA' AND "diasMora" > 180))
            )
            """, nativeQuery = true)
    boolean tieneCastigadas(int idTitular);
}

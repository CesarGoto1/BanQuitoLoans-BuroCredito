package com.grupob.banquito.burocredito.titular.internal;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import org.hibernate.annotations.Immutable;

@Entity
@Immutable
@Table(name = "titularesCrediticios")
class TitularCrediticio {

    @Id
    private Integer idTitularCrediticio;
    private String identificacion;
    private int score;

    protected TitularCrediticio() {
    }

    int id() {
        return idTitularCrediticio;
    }

    int score() {
        return score;
    }
}

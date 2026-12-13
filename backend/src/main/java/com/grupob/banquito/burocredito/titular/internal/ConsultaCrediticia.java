package com.grupob.banquito.burocredito.titular.internal;

import com.grupob.banquito.burocredito.titular.PerfilCrediticio;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.OffsetDateTime;

@Entity
@Table(name = "consultasCrediticias")
class ConsultaCrediticia {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer idConsultaCrediticia;
    private int idTitular;
    private String idConsumidor;
    private String motivo;
    private int scoreEntregado;
    private boolean tieneCastigadas;
    private OffsetDateTime consultadoEn;
    private String usuarioCreacion;

    protected ConsultaCrediticia() {
    }

    ConsultaCrediticia(TitularCrediticio titular, String consumidor, String motivo, boolean castigadas) {
        this.idTitular = titular.id();
        this.idConsumidor = consumidor;
        this.motivo = motivo;
        this.scoreEntregado = titular.score();
        this.tieneCastigadas = castigadas;
        this.consultadoEn = OffsetDateTime.now();
        this.usuarioCreacion = "burocredito";
    }

    PerfilCrediticio perfil() {
        return new PerfilCrediticio(idConsultaCrediticia, scoreEntregado, tieneCastigadas, consultadoEn);
    }
}

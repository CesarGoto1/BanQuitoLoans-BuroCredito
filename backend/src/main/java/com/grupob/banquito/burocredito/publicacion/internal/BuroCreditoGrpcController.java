package com.grupob.banquito.burocredito.publicacion.internal;

import com.grupob.banquito.burocredito.grpc.BuroCreditoGrpc;
import com.grupob.banquito.burocredito.grpc.PeticionPerfil;
import com.grupob.banquito.burocredito.grpc.RespuestaPerfil;
import com.grupob.banquito.burocredito.titular.ConsultaTitular;
import io.grpc.Status;
import io.grpc.stub.StreamObserver;
import org.springframework.dao.DataAccessException;
import org.springframework.grpc.server.service.GrpcService;

@GrpcService
class BuroCreditoGrpcController extends BuroCreditoGrpc.BuroCreditoImplBase {

    private final ConsultaTitular consultas;

    BuroCreditoGrpcController(ConsultaTitular consultas) {
        this.consultas = consultas;
    }

    @Override
    public void consultarPerfil(PeticionPerfil peticion, StreamObserver<RespuestaPerfil> respuesta) {
        try {
            var perfil = consultas.consultar(peticion.getIdentificacion(), peticion.getConsumidor(), peticion.getMotivo());
            if (perfil.isEmpty()) {
                respuesta.onError(Status.NOT_FOUND.withDescription("Titular no registrado.").asRuntimeException());
                return;
            }
            var resultado = perfil.orElseThrow();
            respuesta.onNext(RespuestaPerfil.newBuilder()
                    .setIdConsulta(resultado.idConsulta())
                    .setScore(resultado.score())
                    .setTieneCastigadas(resultado.tieneCastigadas())
                    .setConsultadoEn(resultado.consultadoEn().toString())
                    .build());
            respuesta.onCompleted();
        } catch (IllegalArgumentException ex) {
            respuesta.onError(Status.INVALID_ARGUMENT.withDescription(ex.getMessage()).asRuntimeException());
        } catch (DataAccessException ex) {
            respuesta.onError(Status.UNAVAILABLE.withDescription("Buró no disponible.").asRuntimeException());
        }
    }
}

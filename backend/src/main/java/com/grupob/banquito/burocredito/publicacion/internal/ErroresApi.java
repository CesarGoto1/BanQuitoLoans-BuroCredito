package com.grupob.banquito.burocredito.publicacion.internal;

import java.util.NoSuchElementException;
import org.springframework.dao.DataAccessException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestControllerAdvice
class ErroresApi {

    @ExceptionHandler(NoSuchElementException.class)
    ProblemDetail noEncontrado() {
        return ProblemDetail.forStatusAndDetail(HttpStatus.NOT_FOUND, "Registro no encontrado.");
    }

    @ExceptionHandler(IllegalStateException.class)
    ProblemDetail conflicto() {
        return ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT, "Solicitud resuelta o información desactualizada.");
    }

    @ExceptionHandler(IllegalArgumentException.class)
    ProblemDetail datosInvalidos() {
        return ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, "Verifique los datos de la solicitud.");
    }

    @ExceptionHandler(DataAccessException.class)
    ProblemDetail servicioNoDisponible() {
        return ProblemDetail.forStatusAndDetail(HttpStatus.SERVICE_UNAVAILABLE, "Servicio temporalmente no disponible.");
    }
}

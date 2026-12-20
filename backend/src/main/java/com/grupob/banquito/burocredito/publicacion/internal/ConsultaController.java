package com.grupob.banquito.burocredito.publicacion.internal;

import com.grupob.banquito.burocredito.titular.ConsultaTitular;
import com.grupob.banquito.burocredito.titular.PerfilCrediticio;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.ExampleObject;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/v1/consultas")
@Tag(name = "Buró de crédito", description = "Consulta para analistas activos. Requiere Identidad.")
@ApiResponse(responseCode = "400", description = "Datos inválidos",
        content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))
@ApiResponse(responseCode = "401", description = "Falta identificación o rol, o la sesión no es válida",
        content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))
@ApiResponse(responseCode = "403", description = "Solo para analistas activos",
        content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))
@ApiResponse(responseCode = "404", description = "Titular no registrado",
        content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))
@ApiResponse(responseCode = "503", description = "Dependencia indispensable no disponible",
        content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))
class ConsultaController {

    private final ConsultaTitular consultas;
    private final AccesoAnalista acceso;

    ConsultaController(ConsultaTitular consultas, AccesoAnalista acceso) {
        this.consultas = consultas;
        this.acceso = acceso;
    }

    @PostMapping
    @io.swagger.v3.oas.annotations.parameters.RequestBody(required = true, content = @Content(
            mediaType = "application/json", schema = @Schema(implementation = PeticionConsulta.class),
            examples = @ExampleObject(name = "Datos de demostración", value = """
                        {"identificacion":"1721001400","motivo":"Evaluación de solicitud"}
                        """)))
    @Operation(summary = "Registra una consulta y devuelve el score y la presencia de castigos")
    @ApiResponse(responseCode = "201", description = "Consulta registrada en Buró", useReturnTypeSchema = true)
    ResponseEntity<PerfilCrediticio> consultar(
            @Parameter(required = true, example = "1799999901")
            @RequestHeader(value = "X-Identificacion", required = false) String identificacion,
            @Parameter(required = true, example = "ANALISTA")
            @RequestHeader(value = "X-Rol", required = false) String rol,
            @Valid @RequestBody PeticionConsulta peticion, HttpServletRequest request) {
        request.setAttribute("titularConsultado", peticion.identificacion());
        acceso.verificar(identificacion, rol);
        var resultado = consultas.consultar(peticion.identificacion(), identificacion, peticion.motivo())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Titular no registrado."));
        return ResponseEntity.status(HttpStatus.CREATED).body(resultado);
    }

    record PeticionConsulta(@NotBlank @Pattern(regexp = "[0-9]{10}") String identificacion,
                            @NotBlank @Size(max = 120) String motivo) {
    }
}

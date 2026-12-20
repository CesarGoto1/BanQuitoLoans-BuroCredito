package com.grupob.banquito.burocredito.publicacion.internal;

import com.grupob.banquito.burocredito.titular.GestionTitular;
import com.grupob.banquito.burocredito.titular.GestionTitular.Carga;
import com.grupob.banquito.burocredito.titular.GestionTitular.Decision;
import com.grupob.banquito.burocredito.titular.GestionTitular.Rectificacion;
import com.grupob.banquito.burocredito.titular.GestionTitular.Reporte;
import com.grupob.banquito.burocredito.titular.GestionTitular.Solicitud;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.constraints.Pattern;
import java.io.IOException;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/api/v1")
@Tag(name = "Gestión de historial", description = "Operaciones internas para analistas activos de prueba.")
class GestionTitularController {

    private final GestionTitular gestion;
    private final AccesoAnalista acceso;

    GestionTitularController(GestionTitular gestion, AccesoAnalista acceso) {
        this.gestion = gestion;
        this.acceso = acceso;
    }

    @GetMapping("/titulares/{identificacion}/reporte")
    @Operation(summary = "Consulta el score, su banda y el detalle de las obligaciones")
    Reporte reporte(@RequestHeader("X-Identificacion") String analista, @RequestHeader("X-Rol") String rol,
                    @PathVariable @Pattern(regexp = "[0-9]{10}") String identificacion) {
        acceso.verificar(analista, rol);
        return gestion.reporte(identificacion);
    }

    @PostMapping(value = "/cargas", consumes = "multipart/form-data")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Procesa BURO_AAAAMM.txt con doce campos separados por | y sin cabecera")
    Carga cargar(@RequestHeader("X-Identificacion") String analista, @RequestHeader("X-Rol") String rol,
                 @RequestPart("archivo") MultipartFile archivo) throws IOException {
        acceso.verificar(analista, rol);
        return gestion.cargar(archivo.getOriginalFilename(), archivo.getInputStream(), analista);
    }

    @PostMapping("/titulares/{identificacion}/rectificaciones")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Solicita corregir estado, saldo, montoCastigado o diasMora de una obligación")
    Rectificacion solicitar(@RequestHeader("X-Identificacion") String analista, @RequestHeader("X-Rol") String rol,
                            @PathVariable @Pattern(regexp = "[0-9]{10}") String identificacion,
                            @RequestBody Solicitud solicitud) {
        acceso.verificar(analista, rol);
        return gestion.solicitar(identificacion, solicitud, analista);
    }

    @GetMapping("/rectificaciones/{id}")
    @Operation(summary = "Consulta una solicitud de rectificación")
    Rectificacion consultar(@RequestHeader("X-Identificacion") String analista, @RequestHeader("X-Rol") String rol,
                            @PathVariable int id) {
        acceso.verificar(analista, rol);
        return gestion.consultar(id);
    }

    @PatchMapping("/rectificaciones/{id}")
    @Operation(summary = "Registra una decisión ACEPTADA o RECHAZADA con su observación")
    Rectificacion resolver(@RequestHeader("X-Identificacion") String analista, @RequestHeader("X-Rol") String rol,
                           @PathVariable int id, @RequestBody Decision decision) {
        acceso.verificar(analista, rol);
        return gestion.resolver(id, decision, analista);
    }
}

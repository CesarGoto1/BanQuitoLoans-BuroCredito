package com.grupob.banquito.burocredito.publicacion.internal;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataAccessException;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

@Component
class RegistroRechazos extends OncePerRequestFilter {

    private static final Logger LOG = LoggerFactory.getLogger(RegistroRechazos.class);
    private final JdbcClient jdbc;

    RegistroRechazos(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        return !"POST".equals(request.getMethod()) || !"/api/v1/consultas".equals(request.getServletPath());
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain cadena)
            throws IOException, ServletException {
        cadena.doFilter(request, response);
        if (response.getStatus() >= 400) {
            registrar("REST", "HTTP_" + response.getStatus(), request.getHeader("X-Identificacion"),
                    (String) request.getAttribute("titularConsultado"));
        }
    }

    void registrar(String canal, String codigo, String consumidor, String identificacion) {
        String titular = identificacion != null && identificacion.matches("[0-9]{10}") ? identificacion : null;
        String origen = consumidor != null && consumidor.matches("[a-zA-Z0-9._-]{1,80}") ? consumidor : null;
        try {
            jdbc.sql("""
                    INSERT INTO "consultasRechazadas" (canal, codigo, consumidor, identificacion)
                    VALUES (?, ?, ?, ?)
                    """).params(canal, codigo, origen, titular).update();
        } catch (DataAccessException ex) {
            LOG.error("No se pudo guardar el rechazo del canal {} con código {}", canal, codigo);
        }
    }
}

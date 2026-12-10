package com.JoseEnriqueRodriguezBenitez.hermandad_vera_cruz.dto.listadodto;

import com.JoseEnriqueRodriguezBenitez.hermandad_vera_cruz.modelo.EstadoEvento;
import com.JoseEnriqueRodriguezBenitez.hermandad_vera_cruz.modelo.EstadoSolicitud;

import java.time.LocalDateTime;
import java.util.List;

/**
 * Listado de atributos de una Solicitud de Evento que puedo utilizar en una consulta
 *
 * - Es un record de Java: una clase inmutable con sus campos, constructor, getters (id(), titulo()...), equals y
 *   toString generados automáticamente. Encaja con lo que es: datos de solo lectura para pintar en la vista.
 * - Decisión: las consultas del repositorio devuelven este DTO directamente (select new ...) en lugar de la
 *   entidad. Así se traen solo las columnas necesarias, se hacen los join en la propia consulta y la vista nunca
 *   toca una entidad LAZY con la sesión de Hibernate ya cerrada (spring.jpa.open-in-view=false).
 * - En Thymeleaf se accede con paréntesis porque son métodos de record: ${evento.titulo()}.
 */
public record EventoSolicitudDto(
        Long inscripcionId,
        Long eventoId,
        String titulo,
        LocalDateTime fechaInicio,
        EstadoSolicitud estadoSolicitud,
        LocalDateTime fechaSolicitud,
        List<Long> invitadosIds
) {
    /**
     * Método propio del record para la columna "Invitados" de las tablas: cuenta los ids del array (0 si es null).
     * Se calcula aquí para no repetir la comprobación de null en cada vista.
     */
    public int numeroInvitados() {
        return invitadosIds == null ? 0 : invitadosIds.size();
    }
}

package com.JoseEnriqueRodriguezBenitez.hermandad_vera_cruz.dto.listadodto;

import com.JoseEnriqueRodriguezBenitez.hermandad_vera_cruz.modelo.EstadoSolicitud;

import java.time.LocalDateTime;

/**
 * Evento al que una persona ha sido apuntada como invitada dentro de la solicitud de otro usuario.
 * invitadoPor es el nombre del usuario que hizo la solicitud.
 *
 * - Es un record de Java: una clase inmutable con sus campos, constructor, getters (id(), titulo()...), equals y
 *   toString generados automáticamente. Encaja con lo que es: datos de solo lectura para pintar en la vista.
 * - Decisión: las consultas del repositorio devuelven este DTO directamente (select new ...) en lugar de la
 *   entidad. Así se traen solo las columnas necesarias, se hacen los join en la propia consulta y la vista nunca
 *   toca una entidad LAZY con la sesión de Hibernate ya cerrada (spring.jpa.open-in-view=false).
 * - En Thymeleaf se accede con paréntesis porque son métodos de record: ${evento.titulo()}.
 */
public record EventoInvitacionDto(
        Long inscripcionId,
        Long eventoId,
        String titulo,
        LocalDateTime fechaInicio,
        EstadoSolicitud estadoSolicitud,
        String invitadoPor
) {
}

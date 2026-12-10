package com.JoseEnriqueRodriguezBenitez.hermandad_vera_cruz.dto.listadodto;

import com.JoseEnriqueRodriguezBenitez.hermandad_vera_cruz.modelo.EstadoEvento;
import com.JoseEnriqueRodriguezBenitez.hermandad_vera_cruz.modelo.Tema;

import java.time.LocalDateTime;
import java.util.List;

/**
 * Listado de atributos de un Evento que puedo utilizar en una consulta
 *
 * - Es un record de Java: una clase inmutable con sus campos, constructor, getters (id(), titulo()...), equals y
 *   toString generados automáticamente. Encaja con lo que es: datos de solo lectura para pintar en la vista.
 * - Decisión: las consultas del repositorio devuelven este DTO directamente (select new ...) en lugar de la
 *   entidad. Así se traen solo las columnas necesarias, se hacen los join en la propia consulta y la vista nunca
 *   toca una entidad LAZY con la sesión de Hibernate ya cerrada (spring.jpa.open-in-view=false).
 * - En Thymeleaf se accede con paréntesis porque son métodos de record: ${evento.titulo()}.
 */
public record EventoListadoDto (
        Long id,
        String titulo,
        String subtitulo,
        String descripcion,
        LocalDateTime fechaPublicacion,
        LocalDateTime fechaInicio,
        LocalDateTime fechaFin,
        LocalDateTime fechaInicioRegistro,
        LocalDateTime fechaFinRegistro,
        Integer aforo,
        EstadoEvento estado,
        List<Tema> temas
) {
}

package com.JoseEnriqueRodriguezBenitez.hermandad_vera_cruz.dto.listadodto;

import com.JoseEnriqueRodriguezBenitez.hermandad_vera_cruz.modelo.Persona;
import com.JoseEnriqueRodriguezBenitez.hermandad_vera_cruz.modelo.RolUsuario;

import java.time.LocalDate;

/**
 * Listado de atributos de un Usuario que puedo utilizar en una consulta
 *
 * - Es un record de Java: una clase inmutable con sus campos, constructor, getters (id(), titulo()...), equals y
 *   toString generados automáticamente. Encaja con lo que es: datos de solo lectura para pintar en la vista.
 * - Decisión: las consultas del repositorio devuelven este DTO directamente (select new ...) en lugar de la
 *   entidad. Así se traen solo las columnas necesarias, se hacen los join en la propia consulta y la vista nunca
 *   toca una entidad LAZY con la sesión de Hibernate ya cerrada (spring.jpa.open-in-view=false).
 * - En Thymeleaf se accede con paréntesis porque son métodos de record: ${evento.titulo()}.
 */
public record UsuarioListadoDto(
        Long id,
        String nombreCompleto,
        LocalDate fechaNacimiento,
        String dni,
        String nombreUsuario,
        String email,
        String telefono,
        Integer numeroHermano,
        RolUsuario rolUsuario
) {
}

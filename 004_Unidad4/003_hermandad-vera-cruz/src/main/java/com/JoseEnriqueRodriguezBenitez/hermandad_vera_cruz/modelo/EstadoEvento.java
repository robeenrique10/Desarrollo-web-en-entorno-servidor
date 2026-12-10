package com.JoseEnriqueRodriguezBenitez.hermandad_vera_cruz.modelo;

/**
 * Enum de estados de un evento, por defecto, cuando creemos un evento se le dará el valor de borrador,
 * y una vez ya publicado se le dará otro valor dependiendo de todos sus campos.
 *
 * - Transiciones permitidas (mapa TRANSICIONES de EventoServicio):
 *     · BORRADOR  -> PUBLICADO o ELIMINADO
 *     · PUBLICADO -> ELIMINADO
 *     · ELIMINADO -> ninguna
 * - ELIMINADO es un borrado lógico: el evento sigue en la tabla para conservar sus solicitudes.
 * - etiqueta es el texto que se enseña en las vistas.
 */
public enum EstadoEvento {

    PUBLICADO("Publicado"),
    BORRADOR("Borrador"),
    ELIMINADO("Eliminado");

    private final String etiqueta;

    EstadoEvento(String etiqueta) {
        this.etiqueta = etiqueta;
    }

    public String getEtiqueta() {
        return etiqueta;
    }
}

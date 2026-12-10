package com.JoseEnriqueRodriguezBenitez.hermandad_vera_cruz.modelo;

/**
 * Enum de estados de una noticia, por defecto, cuando creemos una noticia se le dará el valor de borrador,
 * y una vez ya publicado se le dará otro valor dependiendo de todos sus campos.
 *
 * - Transiciones (las comprueba NoticiaServicio):
 *     · BORRADOR  -> PUBLICADO (publicar(): guarda la fecha de publicación)
 *     · PUBLICADO -> ARCHIVADO (archivar(): deja de mostrarse como actual pero no se borra)
 * - Eliminar una noticia sí la borra de la tabla, porque ninguna otra tabla depende de ella.
 * - etiqueta es el texto que se enseña en las vistas.
 */
public enum EstadoNoticia {

    BORRADOR("Borrador"),
    PUBLICADO("Publicado"),
    ARCHIVADO("Archivado");

    private String etiqueta;

    EstadoNoticia(String etiqueta) {
        this.etiqueta = etiqueta;
    }

    public String getEtiqueta() {
        return etiqueta;
    }
}

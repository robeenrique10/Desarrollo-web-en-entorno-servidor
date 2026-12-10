package com.JoseEnriqueRodriguezBenitez.hermandad_vera_cruz.modelo;

/**
 * Enum de Temas tanto de noticia como de Evento, será un campo obligatorio al crear un nuevo campo ya sea de noticia
 * o de evento
 *
 * - Decisión: los temas son un enum y no una tabla porque son una lista cerrada que no cambia desde la web. Así se
 *   evita una tabla y sus joins, y los temas se guardan como array de texto dentro de la propia noticia o evento.
 *
 * - etiqueta es el texto que se muestra en los selectores y casillas de las vistas ("Cultos y liturgia"); en la BD
 *   y en la URL (?tema=CULTOS) se usa el nombre del enum.
 */
public enum Tema {

    CULTOS("Cultos y liturgia"),
    PROCESION("Procesiones y salidas"),
    CORONACION("Coronación y hitos"),
    SECRETARIA("Secretaría y avisos"),
    CABILDOS("Cabildos y elecciones"),
    VIDA_HERMANDAD("Vida de hermandad"),
    PATRIMONIO("Patrimonio y enseres"),
    CARTELERIA("Cartelería"),
    MUSICA("Música y marchas"),
    FESTEJOS("Festejos y verbenas"),
    CONVIVENCIA("Convivencias"),
    GRUPO_JOVEN("Grupo joven"),
    CARIDAD("Caridad y obra social"),
    DEPORTE("Deporte y actividades solidarias"),
    FORMACION("Formación"),
    HISTORIA("Historia y archivo"),
    OTROS("Otros");

    private final String etiqueta;

    private Tema(String etiqueta) {
        this.etiqueta = etiqueta;
    }

    public String getEtiqueta() {
        return etiqueta;
    }
}

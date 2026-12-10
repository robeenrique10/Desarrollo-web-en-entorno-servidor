package com.JoseEnriqueRodriguezBenitez.hermandad_vera_cruz.modelo;

/**
 * Enum de estados de una solicitud, ya sea de evento (Solicita) o de imagen (Imagen).
 *
 * - Toda solicitud empieza en PENDIENTE. Después, quien la revisa la pasa a ACEPTADA o RECHAZADA; una vez
 *   respondida ya no se puede volver a responder (lo comprueba SolicitudServicio.responder()).
 *
 * - etiqueta es el texto que se enseña en las vistas ("Pendiente") en lugar del nombre del enum ("PENDIENTE").
 *   Las vistas además usan el nombre en minúsculas para la clase CSS del color (estado-pendiente, estado-aceptada...).
 */
public enum EstadoSolicitud {

    ACEPTADA("Aceptada"),
    RECHAZADA("Rechazada"),
    PENDIENTE("Pendiente");

    private final String etiqueta;

    EstadoSolicitud(String etiqueta) {
        this.etiqueta = etiqueta;
    }

    public String getEtiqueta() {
        return etiqueta;
    }
}

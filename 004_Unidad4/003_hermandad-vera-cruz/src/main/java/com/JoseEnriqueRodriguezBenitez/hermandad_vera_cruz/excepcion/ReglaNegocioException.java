package com.JoseEnriqueRodriguezBenitez.hermandad_vera_cruz.excepcion;

/**
 * Excepción que lanzan los servicios cuando una operación incumple una regla de negocio, es decir, algo que las
 * anotaciones de validación (@NotBlank, @Size...) no pueden comprobar porque necesita consultar la base de datos.
 *
 * - Ejemplos: correo o DNI ya registrados, solicitar plaza en un evento sin inscripción abierta, superar el aforo,
 *   publicar una noticia que no está en borrador, editar un evento ya publicado...
 *
 * - Guarda el nombre del campo del formulario al que pertenece el error ("email", "eventoId", "invitados"...):
 *     · En los formularios, el controlador hace resultado.rejectValue(ex.getCampo(), "regla", ex.getMessage()),
 *       y el error aparece debajo de ese campo, igual que un error de validación normal.
 *     · En las acciones de los listados (publicar, archivar, responder...), la clase Redirecciones manda el mensaje
 *       como aviso de error ("error") en la redirección.
 *
 * - Extiende RuntimeException para que Spring haga rollback automático de la transacción del servicio (si falla
 *   una regla a mitad de la operación, no queda nada guardado a medias) y para no tener que declararla con throws.
 */
public class ReglaNegocioException extends RuntimeException {

    /**
     * Campo del formulario al que se asocia el error.
     */
    private final String campo;

    public ReglaNegocioException(String campo, String mensaje) {
        super(mensaje);
        this.campo = campo;
    }

    public String getCampo() {
        return campo;
    }
}

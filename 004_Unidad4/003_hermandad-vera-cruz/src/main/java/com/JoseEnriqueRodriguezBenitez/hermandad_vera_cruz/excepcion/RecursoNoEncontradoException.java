package com.JoseEnriqueRodriguezBenitez.hermandad_vera_cruz.excepcion;

/**
 * Excepción de negocio lanzada cuando se solicita un registro que no existe
 * en la base de datos (por ejemplo, al editar o eliminar un id inexistente).
 *
 * Extiende RuntimeException para que Spring haga rollback automático si ocurre
 * dentro de una transacción y pueda ser capturada de forma centralizada por
 * @ControllerAdvice.
 */
public class RecursoNoEncontradoException extends RuntimeException {

    public RecursoNoEncontradoException(String msg) {
        super(msg);
    }
}

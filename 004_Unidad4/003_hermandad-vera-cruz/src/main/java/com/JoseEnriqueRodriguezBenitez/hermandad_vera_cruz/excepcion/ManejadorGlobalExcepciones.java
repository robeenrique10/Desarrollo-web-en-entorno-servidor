package com.JoseEnriqueRodriguezBenitez.hermandad_vera_cruz.excepcion;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.servlet.ModelAndView;

/**
 * Manejador global de excepciones para todos los controladores MVC de la aplicación.
 *
 * - @ControllerAdvice intercepta excepciones lanzadas desde cualquier @Controller (o desde los servicios que estos
 *   invocan) para no repetir bloques try/catch en cada método ni mostrar al usuario la pantalla de error genérica
 *   de Spring (Whitelabel Error Page).
 *
 * - Reparto de errores en el proyecto:
 *     · ReglaNegocioException -> NO se trata aquí: la captura el propio controlador, porque quiere volver al
 *       formulario con el error pintado en su campo (rejectValue) o mandarlo como aviso tras una acción
 *       (clase Redirecciones).
 *     · RecursoNoEncontradoException -> aquí, página 404.
 *     · DataIntegrityViolationException -> aquí, página 409.
 *
 * - Las vistas están en templates/error/ (404.html e integridad.html) y usan los mismos fragmentos que el resto
 *   del panel.
 *
 * - El resto de errores (400 por un id con formato incorrecto, 405 al recargar un formulario enviado, 413 por
 *   imágenes demasiado grandes, 500...) no pasan por aquí: Spring Boot los manda a templates/error.html, la página
 *   de error genérica, para que nunca aparezca la Whitelabel Error Page.
 *
 * [CHECKLIST DE DEPURACIÓN — Manejo global de errores]  (marcar con [x] solo lo que se haya ejecutado y observado)
 * [x] Breakpoint en manejarNoEncontrado(): GET /admin/eventos/9999/editar llega aquí y responde HTTP 404 con la
 *     vista error/404 (sin Whitelabel Error Page).
 * [x] Breakpoint en manejarIntegridadReferencial(): una operación con registros relacionados o con un valor único
 *     repetido llega aquí y responde HTTP 409 con la vista error/integridad.
 * [x] Una operación sin conflicto se completa y redirige con HTTP 302.
 * [x] Un id con formato incorrecto (/admin/noticias/abc/editar) no pasa por aquí y muestra error.html (400).
 * - Patrón aplicado: manejo centralizado de excepciones (@ControllerAdvice), sin try/catch repetidos en cada método.
 */
@ControllerAdvice
public class ManejadorGlobalExcepciones {

    /**
     * Captura errores de recurso inexistente (por ejemplo, GET /admin/eventos/999/editar o
     * /admin/usuarios/9999) y devuelve una página HTML limpia con código de estado HTTP 404 (Not Found).
     * El mensaje lo pone el servicio al lanzar la excepción ("No existe el evento con id 999").
     */
    @ExceptionHandler(RecursoNoEncontradoException.class)
    public ModelAndView manejarNoEncontrado(RecursoNoEncontradoException ex) {
        ModelAndView mav = new ModelAndView("error/404");
        mav.setStatus(HttpStatus.NOT_FOUND);
        mav.addObject("mensaje", ex.getMessage());
        return mav;
    }

    /**
     * Captura violaciones de integridad referencial o de unicidad lanzadas por la base de datos
     * (Spring traduce la SQLException de PostgreSQL a DataIntegrityViolationException).
     *
     * - Ejemplos en este proyecto: borrar una noticia o una solicitud que otra tabla todavía referencia, o guardar
     *   un valor que tiene que ser único (DNI, correo, número de hermano) si se cuela sin pasar por las
     *   comprobaciones del servicio.
     * - Los eventos no se borran de verdad (borrado lógico a ELIMINADO), así que sus solicitudes nunca provocan
     *   este error.
     * - Se responde con HTTP 409 (Conflict), una explicación clara para el usuario y el detalle técnico de la BD.
     */
    @ExceptionHandler(DataIntegrityViolationException.class)
    public ModelAndView manejarIntegridadReferencial(DataIntegrityViolationException ex) {
        ModelAndView mav = new ModelAndView("error/integridad");
        mav.setStatus(HttpStatus.CONFLICT);
        mav.addObject("mensaje",
                "No se puede completar la operación porque existen registros relacionados "
                        + "en la base de datos o el valor ya está registrado.");
        mav.addObject("detalleTecnico", ex.getMostSpecificCause().getMessage());
        return mav;
    }
}

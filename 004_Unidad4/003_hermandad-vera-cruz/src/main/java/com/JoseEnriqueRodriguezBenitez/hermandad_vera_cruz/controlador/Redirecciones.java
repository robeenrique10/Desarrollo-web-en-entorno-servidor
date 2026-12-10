package com.JoseEnriqueRodriguezBenitez.hermandad_vera_cruz.controlador;

import com.JoseEnriqueRodriguezBenitez.hermandad_vera_cruz.excepcion.ReglaNegocioException;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.Map;
import java.util.Set;

/**
 * La clase Redirecciones es una clase que nos ayudará a evitar hacer try catch constantemente, simplemente llamaremos
 * a la clase y se hará el try catch dependiendo de a lo que realmente llamemos dentro del try catch
 *
 * - Se usa en todas las acciones de los listados (publicar, archivar, eliminar, responder, cancelar), que hacen
 *   siempre lo mismo: ejecutar algo del servicio, avisar de si ha ido bien o mal y volver al listado con los mismos
 *   filtros y la misma página.
 *
 * - Es final y con constructor privado porque solo tiene un método static: es una clase de utilidad que no se
 *   instancia ni se hereda.
 */
public final class Redirecciones {

    /**
     * Lista blanca de parámetros que se copian a la URL de vuelta. Decisión de seguridad: el Map de filtros trae
     * TODOS los campos del formulario, y así solo se reenvían los de búsqueda y paginación, nunca otros (por ejemplo
     * "estado" en responder).
     */
    private static final Set<String> PERMITIDOS = Set.of("texto", "tema", "eventoId", "page", "size", "sort");

    private Redirecciones() {
    }

    /**
     *
     * Ejecuta la acción y prepara la redirección.
     *
     * @param accion    lo que hay que hacer -> eventoServicio.eliminar(id). No recibe nada ni devuelve nada.
     * @param mensajeOk aviso verde si todo va bien ("Evento publicado").
     * @param ruta      a dónde volver ("/admin/eventos").
     * @param ra        RedirectAttributes: addAttribute añade cada valor a la URL de la redirección
     *                  (?mensaje=...&texto=...&page=...). El aviso viaja en la URL y la vista lo lee con
     *                  ${param.mensaje} / ${param.error}; así no se guarda nada en el servidor entre peticiones.
     * Si el servicio lanza ReglaNegocioException, su mensaje se muestra como aviso rojo ("error"). Otras excepciones
     * (por ejemplo, 404) no se capturan aquí y las trata ManejadorGlobalExcepciones.
     */
    public static String accion(Runnable accion, String mensajeOk, String ruta,
                                Map<String, String> filtros, RedirectAttributes ra) {
        try {
            accion.run();
            ra.addAttribute("mensaje", mensajeOk);
        } catch (ReglaNegocioException ex) {
            ra.addAttribute("error", ex.getMessage());
        }
        filtros.forEach((clave, valor) -> {
            if (PERMITIDOS.contains(clave) && valor != null && !valor.isBlank()) {
                ra.addAttribute(clave, valor);
            }
        });
        return "redirect:" + ruta;
    }
}
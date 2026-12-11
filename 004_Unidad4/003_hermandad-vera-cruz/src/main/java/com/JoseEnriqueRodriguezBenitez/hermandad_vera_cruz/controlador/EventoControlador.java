package com.JoseEnriqueRodriguezBenitez.hermandad_vera_cruz.controlador;

import com.JoseEnriqueRodriguezBenitez.hermandad_vera_cruz.dto.formulario.EventoFormulario;
import com.JoseEnriqueRodriguezBenitez.hermandad_vera_cruz.excepcion.ReglaNegocioException;
import com.JoseEnriqueRodriguezBenitez.hermandad_vera_cruz.modelo.EstadoEvento;
import com.JoseEnriqueRodriguezBenitez.hermandad_vera_cruz.modelo.Tema;
import com.JoseEnriqueRodriguezBenitez.hermandad_vera_cruz.servicio.EventoServicio;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.Map;

/**
 * EventoControlador: rutas de los eventos en el panel de administración (/admin/eventos).
 *
 * - Listado con filtros de texto y tema, formulario de alta y de edición, publicar y eliminar eventos.
 *
 * - Patrón MVC: el controlador no tiene lógica de negocio ni accede a repositorios. Recoge los datos de la petición,
 *   llama a EventoServicio, mete en el Model lo que necesita la vista y devuelve el nombre de la plantilla
 *   (templates/evento/...).
 *
 * - @RequiredArgsConstructor (Lombok) genera el constructor con los atributos final: es la inyección de
 *   dependencias por constructor sin tener que escribirlo.
 *
 * - Patrón POST/Redirect/GET: después de guardar o de una acción se redirige al listado ("redirect:..."). Así, si
 *   el usuario recarga la página, el navegador repite el GET del listado y no vuelve a enviar el formulario.
 *   Los mensajes viajan como parámetro de la URL (ra.addAttribute -> ?mensaje=...), sin guardar nada en el servidor.
 *
 * [CHECKLIST DE DEPURACIÓN — Controlador]  (marcar con [x] solo lo que se haya ejecutado y observado)
 * [x] Breakpoint en crear(): con el plazo de inscripción cerrando después del inicio del evento, el @AssertTrue de
 *     EventoFormulario marca el error, BindingResult.hasErrors() es true y se recargan los temas del formulario.
 * [ ] Network del navegador: el alta y la edición válidas responden 302 (POST/Redirect/GET).
 * [x] Editar un evento ya publicado vuelve al formulario con el error "Solo se pueden editar eventos en borrador".
 * [x] Publicar y eliminar se envían por POST y vuelven al listado con los mismos filtros y la misma página.
 * [x] GET /admin/eventos/9999/editar lanza RecursoNoEncontradoException y devuelve HTTP 404.
 * - Patrón aplicado: separación MVC (sin llamadas a repositorios) + DTO de entrada (EventoFormulario) + inyección
 *   por constructor (@RequiredArgsConstructor).
 */
@Controller
@RequestMapping("/admin/eventos")
@RequiredArgsConstructor
public class EventoControlador {

    private final EventoServicio eventoServicio;

    /**
     * GET /admin/eventos -> listado paginado (vista evento/lista).
     * - texto y tema son opcionales (required = false). Spring convierte "CULTOS" de la URL al enum Tema; si llega
     *   vacío (opción "Todos los temas") queda null.
     * - @PageableDefault: si la URL no dice nada, 10 por página ordenados por fecha de inicio, la más reciente primero.
     *   ?page=1&sort=titulo,asc cambia la página y el orden (máximo 50 por página, ver application.properties).
     * - Se devuelven al Model texto y temaSeleccionado para que los filtros sigan rellenos tras buscar, y para que
     *   la paginación y los formularios de acción los conserven (fragmentos paginacion y filtrosOcultos).
     */
    @GetMapping
    public String listar(@RequestParam(required = false) String texto,
                         @RequestParam(required = false) Tema tema,
                         @PageableDefault(size = 10, sort = "fechaInicio", direction = Sort.Direction.DESC) Pageable pageable,
                         Model model) {
        model.addAttribute("pagina", eventoServicio.listar(texto, tema, pageable));
        model.addAttribute("texto", texto);
        model.addAttribute("temaSeleccionado", tema);
        model.addAttribute("todosLosTemas", Tema.values());
        return "evento/lista";
    }

    /**
     * GET /admin/eventos/nuevo -> formulario vacío. eventoId = null le dice a la vista que es un alta
     * (título "Nuevo evento" y action POST /admin/eventos).
     */
    @GetMapping("/nuevo")
    public String nuevo(Model model) {
        model.addAttribute("formulario", new EventoFormulario());
        prepararFormulario(model, null);
        return "evento/formulario";
    }

    /**
     * GET /admin/eventos/{id}/editar -> mismo formulario que el alta, relleno con los datos del evento.
     * Decisión: un único formulario.html para crear y editar; la vista distingue los casos por eventoId.
     */
    @GetMapping("/{id}/editar")
    public String editar(@PathVariable Long id, Model model) {
        model.addAttribute("formulario", eventoServicio.obtenerParaEditar(id));
        prepararFormulario(model, id);
        return "evento/formulario";
    }

    /**
     * POST /admin/eventos -> guarda el evento nuevo.
     * - @Valid ejecuta las validaciones de EventoFormulario (@NotBlank, @NotNull, @AssertTrue de las fechas...).
     * - BindingResult tiene que ir JUSTO después del objeto validado: recoge los errores en vez de lanzar excepción.
     * - Con errores se vuelve a mostrar el formulario (no se redirige) para conservar lo escrito y pintar los errores;
     *   por eso hay que volver a cargar la lista de temas (prepararFormulario).
     */
    @PostMapping
    public String crear(@Valid @ModelAttribute("formulario") EventoFormulario formulario,
                        BindingResult resultado, Model model, RedirectAttributes ra) {
        if (resultado.hasErrors()) {
            prepararFormulario(model, null);
            return "evento/formulario";
        }
        eventoServicio.crear(formulario);
        ra.addAttribute("mensaje", "Evento creado como borrador");
        return "redirect:/admin/eventos";
    }

    /**
     * POST /admin/eventos/{id} -> guarda los cambios.
     * - Igual que crear(), y además captura ReglaNegocioException ("Solo se pueden editar eventos en borrador").
     * - Se usa reject() (error global) y no rejectValue(): el error es del evento entero, no de un campo, y
     *   EventoFormulario no tiene campo "estado". La vista lo enseña arriba con #fields.globalErrors().
     */
    @PostMapping("/{id}")
    public String actualizar(@PathVariable Long id,
                             @Valid @ModelAttribute("formulario") EventoFormulario formulario,
                             BindingResult resultado, Model model, RedirectAttributes ra) {
        if (resultado.hasErrors()) {
            prepararFormulario(model, id);
            return "evento/formulario";
        }
        try {
            eventoServicio.actualizar(id, formulario);
        } catch (ReglaNegocioException ex) {
            resultado.reject("regla", ex.getMessage());
            prepararFormulario(model, id);
            return "evento/formulario";
        }
        ra.addAttribute("mensaje", "Evento actualizado");
        return "redirect:/admin/eventos";
    }

    /**
     * POST /admin/eventos/{id}/publicar (botón "Publicar" de la tarjeta).
     * - Es POST y no GET porque cambia datos: un GET se puede repetir solo (recargar, buscadores, precarga del
     *   navegador) y nunca debe modificar nada.
     * - filtros recoge los campos ocultos del formulario (texto, tema, page...) para volver a la misma vista.
     * - Redirecciones.accion() hace el try/catch y la redirección (ver esa clase).
     */
    @PostMapping("/{id}/publicar")
    public String publicar(@PathVariable Long id, @RequestParam Map<String, String> filtros,
                           RedirectAttributes ra) {
        return Redirecciones.accion(() -> eventoServicio.cambiarEstado(id, EstadoEvento.PUBLICADO),
                "Evento publicado", "/admin/eventos", filtros, ra);
    }

    /**
     * POST /admin/eventos/{id}/eliminar -> borrado lógico (el evento pasa a ELIMINADO). La vista pide confirmación
     * antes con un <details> ("¿Seguro que quieres eliminarlo?").
     */
    @PostMapping("/{id}/eliminar")
    public String eliminar(@PathVariable Long id, @RequestParam Map<String, String> filtros,
                           RedirectAttributes ra) {
        return Redirecciones.accion(() -> eventoServicio.eliminar(id),
                "Evento eliminado", "/admin/eventos", filtros, ra);
    }

    /**
     * Datos que el formulario necesita además del propio formulario: los temas para las casillas y el id del evento
     * (null en un alta). Se llama desde todos los métodos que muestran el formulario, para no repetir código.
     */
    private void prepararFormulario(Model model, Long id) {
        model.addAttribute("todosLosTemas", Tema.values());
        model.addAttribute("eventoId", id);
    }
}
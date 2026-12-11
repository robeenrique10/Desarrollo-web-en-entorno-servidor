package com.JoseEnriqueRodriguezBenitez.hermandad_vera_cruz.controlador;

import com.JoseEnriqueRodriguezBenitez.hermandad_vera_cruz.dto.formulario.InvitadoFormulario;
import com.JoseEnriqueRodriguezBenitez.hermandad_vera_cruz.dto.formulario.SolicitudFormulario;
import com.JoseEnriqueRodriguezBenitez.hermandad_vera_cruz.excepcion.ReglaNegocioException;
import com.JoseEnriqueRodriguezBenitez.hermandad_vera_cruz.modelo.EstadoSolicitud;
import com.JoseEnriqueRodriguezBenitez.hermandad_vera_cruz.servicio.EventoServicio;
import com.JoseEnriqueRodriguezBenitez.hermandad_vera_cruz.servicio.SolicitudServicio;
import com.JoseEnriqueRodriguezBenitez.hermandad_vera_cruz.servicio.UsuarioServicio;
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
 *
 * SolicitudControlador: solicitudes de los usuarios a los eventos.
 *
 * - GET /admin/solicitudes lista todas; con ?eventoId= solo las de ese evento.
 *
 * - GET /admin/solicitudes/usuario/{id} lista los eventos a los que se ha apuntado un usuario con id de ese
 * usuario en concreto.
 *
 * - Invitados sin máximo: los botones "Añadir invitado" y "Quitar" le dicen al formulario que añada o elimine un
 * campo de invitación de una persona.
 *
 * [CHECKLIST DE DEPURACIÓN — Controlador]  (marcar con [x] solo lo que se haya ejecutado y observado)
 * [x] Breakpoint en anadirInvitado() y quitarInvitado(): el formulario conserva lo escrito y prepararFormulario()
 *     recarga los <select> de eventos publicados y de usuarios.
 * [x] Breakpoint en crear(): con errores de validación (invitado mayor de 14 años sin DNI) BindingResult.hasErrors()
 *     es true y se vuelve al formulario con los selectores cargados.
 * [x] Una regla incumplida (aforo, plazo, solicitud repetida) se pinta en su campo con rejectValue().
 * [ ] Network del navegador: la solicitud válida responde 302 y redirige al listado (POST/Redirect/GET).
 * [x] Responder y cancelar van por POST y vuelven al listado conservando eventoId y la página.
 * - Patrón aplicado: separación MVC (sin llamadas a repositorios) + DTO de entrada (SolicitudFormulario).
 */
@Controller
@RequestMapping("/admin/solicitudes")
@RequiredArgsConstructor
public class SolicitudControlador {

    private final SolicitudServicio solicitudServicio;
    private final EventoServicio eventoServicio;
    private final UsuarioServicio usuarioServicio;

    /**
     *
     * GET /admin/solicitudes -> listado de solicitudes de eventos listada, la cual está ordenada siendo la primera
     * la más reciente.
     *
     * - eventoId opcional: filtra por evento (desde el <select> o desde "Ver solicitudes" en la tarjeta del evento).
     *
     * - "eventos" llena el <select> del filtro con todos los eventos.
     *
     */
    @GetMapping
    public String listar(@RequestParam(required = false) Long eventoId,
                         @PageableDefault(size = 10, sort = "fechaSolicitud", direction = Sort.Direction.DESC) Pageable pageable,
                         Model model) {
        model.addAttribute("pagina", solicitudServicio.listar(eventoId, pageable));
        model.addAttribute("eventoId", eventoId);
        model.addAttribute("eventos", eventoServicio.listarParaSelector());
        return "solicitud/solicitud_eventos";
    }

    /**
     *
     * GET /admin/solicitudes/usuario/{usuarioId} -> eventos a los que se ha apuntado ese usuario.
     * Si el usuario no existe, el servicio lanza la excepción de 404.
     *
     */
    @GetMapping("/usuario/{usuarioId}")
    public String eventosDeUsuario(@PathVariable Long usuarioId, Model model) {
        model.addAttribute("eventos", solicitudServicio.eventosDeUsuario(usuarioId));
        model.addAttribute("usuarioId", usuarioId);
        return "solicitud/solicitud_usuario";
    }

    /**
     *
     * El formulario empieza sin invitados: no hay un número fijo de huecos porque los ids de los invitados
     * se guardan en un array de PostgreSQL sin límite. Se añaden con el botón "Añadir invitado".
     *
     */
    @GetMapping("/nueva")
    public String nueva(Model model) {
        model.addAttribute("formulario", new SolicitudFormulario());
        prepararFormulario(model);
        return "solicitud/formulario";
    }

    /**
     *
     * Botón "Añadir invitado": el formulario se envía al servidor, se le añade
     * un hueco vacío y se vuelve a mostrar con todo lo escrito. No se valida: aún no se está registrando nada.
     * params = "anadirInvitado" hace que Spring elija este método en lugar de crear() aunque la URL sea la misma.
     *
     */
    @PostMapping(params = "anadirInvitado")
    public String anadirInvitado(@ModelAttribute("formulario") SolicitudFormulario formulario,
                                 BindingResult resultado, Model model) {
        formulario.getInvitados().add(new InvitadoFormulario());
        prepararFormulario(model);
        return "solicitud/formulario";
    }

    /**
     *
     * Botón "Quitar" de cada invitado (name="quitarInvitado", value = posición del invitado en la lista).
     *
     */
    @PostMapping(params = "quitarInvitado")
    public String quitarInvitado(@ModelAttribute("formulario") SolicitudFormulario formulario,
                                 BindingResult resultado,
                                 @RequestParam("quitarInvitado") int posicion, Model model) {
        if (posicion >= 0 && posicion < formulario.getInvitados().size()) {
            formulario.getInvitados().remove(posicion);
        }
        prepararFormulario(model);
        return "solicitud/formulario";
    }

    /**
     *
     * POST /admin/solicitudes (botón "Registrar solicitud", sin parámetro anadirInvitado ni quitarInvitado).
     *
     * - @Valid valida también cada invitado de la lista.
     *
     * - Las reglas de negocio (plazo, aforo, solicitud repetida...) llegan como ReglaNegocioException y se pintan en
     *   su campo con rejectValue.
     *
     */
    @PostMapping
    public String crear(@Valid @ModelAttribute("formulario") SolicitudFormulario formulario,
                        BindingResult resultado, Model model, RedirectAttributes ra) {
        if (resultado.hasErrors()) {
            prepararFormulario(model);
            return "solicitud/formulario";
        }
        try {
            solicitudServicio.registrar(formulario);
        } catch (ReglaNegocioException ex) {
            resultado.rejectValue(ex.getCampo(), "regla", ex.getMessage());
            prepararFormulario(model);
            return "solicitud/formulario";
        }
        ra.addAttribute("mensaje", "Solicitud registrada");
        return "redirect:/admin/solicitudes";
    }

    /**
     *
     * POST /admin/solicitudes/{id}/responder con estado=ACEPTADA o estado=RECHAZADA.
     * Spring convierte el texto al enum EstadoSolicitud. El mensaje se monta con la etiqueta: "Solicitud aceptada".
     *
     */
    @PostMapping("/{id}/responder")
    public String responder(@PathVariable Long id, @RequestParam EstadoSolicitud estado,
                            @RequestParam Map<String, String> filtros, RedirectAttributes ra) {
        return Redirecciones.accion(() -> solicitudServicio.responder(id, estado),
                "Solicitud " + estado.getEtiqueta().toLowerCase(), "/admin/solicitudes", filtros, ra);
    }

    /**
     *
     * POST /admin/solicitudes/{id}/cancelar -> borra la solicitud.
     *
     */
    @PostMapping("/{id}/cancelar")
    public String cancelar(@PathVariable Long id, @RequestParam Map<String, String> filtros,
                           RedirectAttributes ra) {
        return Redirecciones.accion(() -> solicitudServicio.cancelar(id),
                "Solicitud cancelada", "/admin/solicitudes", filtros, ra);
    }

    /**
     *
     * Selectores del formulario: solo eventos PUBLICADOS y todos los usuarios.
     *
     */
    private void prepararFormulario(Model model) {
        model.addAttribute("eventos", eventoServicio.listarPublicadosParaSelector());
        model.addAttribute("usuarios", usuarioServicio.listarParaSelector());
    }
}
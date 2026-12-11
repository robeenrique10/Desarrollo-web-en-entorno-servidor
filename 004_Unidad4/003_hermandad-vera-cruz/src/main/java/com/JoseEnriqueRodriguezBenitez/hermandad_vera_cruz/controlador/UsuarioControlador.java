package com.JoseEnriqueRodriguezBenitez.hermandad_vera_cruz.controlador;

import com.JoseEnriqueRodriguezBenitez.hermandad_vera_cruz.dto.formulario.UsuarioEdicionFormulario;
import com.JoseEnriqueRodriguezBenitez.hermandad_vera_cruz.dto.formulario.UsuarioRegistroFormulario;
import com.JoseEnriqueRodriguezBenitez.hermandad_vera_cruz.excepcion.ReglaNegocioException;
import com.JoseEnriqueRodriguezBenitez.hermandad_vera_cruz.modelo.RolUsuario;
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

/**
 * UsuarioControlador: usuarios y personas.
 * - GET  /admin/usuarios listado de usuarios (búsqueda por nombre, usuario, correo o DNI)
 * - GET  /admin/usuarios/personas listado de todas las personas, tengan usuario o no
 * - GET  /admin/usuarios/{id} ficha con todos los datos del usuario, los eventos a los que se ha apuntado
 *                                y aquellos a los que otro usuario lo ha apuntado como invitado
 * - GET  /admin/usuarios/nuevo + POST /admin/usuarios          alta
 * - GET  /admin/usuarios/{id}/editar + POST /admin/usuarios/{id}  edición
 *
 * - Decisión: el alta y la edición usan formularios distintos (UsuarioRegistroFormulario y UsuarioEdicionFormulario)
 *   y vistas distintas (nuevo.html y editar.html), porque piden datos diferentes: el alta pide contraseña y no rol;
 *   la edición pide rol y número de hermano, y no toca la contraseña.
 *
 * - Tras crear o editar se redirige a la ficha del usuario (y no al listado) para ver el resultado.
 *
 * - Spring da prioridad a las rutas fijas (/personas, /nuevo) sobre las de variable (/{id}), así que no chocan.
 *
 * [CHECKLIST DE DEPURACIÓN — Controlador]  (marcar con [x] solo lo que se haya ejecutado y observado)
 * [x] El listado de usuarios y el de personas muestran datos distintos (personas sin usuario solo en el segundo)
 * [x] La ficha muestra los eventos apuntados y los eventos como invitado
 * [x] Breakpoint en crear(): con un DNI de letra incorrecta @DniValido marca el error y BindingResult.hasErrors()
 *     es true.
 * [x] Alta con correo repetido vuelve al formulario con el error en el campo
 * [x] Edición con DNI de otra persona vuelve al formulario con el error en el campo
 * [ ] Network del navegador: el alta y la edición válidas responden 302 y redirigen a la ficha (POST/Redirect/GET).
 * [x] GET /admin/usuarios/9999 y /admin/usuarios/9999/editar devuelven 404
 * - Patrón aplicado: separación MVC (sin llamadas a repositorios) + DTOs de entrada distintos para alta y edición.
 */
@Controller
@RequestMapping("/admin/usuarios")
@RequiredArgsConstructor
public class UsuarioControlador {

    private final UsuarioServicio usuarioServicio;
    private final SolicitudServicio solicitudServicio;

    /**
     * GET /admin/usuarios -> tabla paginada de usuarios, ordenada por nombre de usuario (A-Z).
     */
    @GetMapping
    public String listar(@RequestParam(required = false) String texto,
                         @PageableDefault(size = 10, sort = "nombreUsuario") Pageable pageable,
                         Model model) {
        model.addAttribute("pagina", usuarioServicio.listar(texto, pageable));
        model.addAttribute("texto", texto);
        return "usuario/lista";
    }

    /**
     * GET /admin/usuarios/personas -> todas las personas (también los invitados sin cuenta), por nombre (A-Z).
     */
    @GetMapping("/personas")
    public String listarPersonas(@RequestParam(required = false) String texto,
                                 @PageableDefault(size = 10, sort = "nombreCompleto", direction = Sort.Direction.ASC)
                                 Pageable pageable,
                                 Model model) {
        model.addAttribute("pagina", usuarioServicio.listarPersonas(texto, pageable));
        model.addAttribute("texto", texto);
        return "usuario/personas";
    }

    /**
     * GET /admin/usuarios/{id} -> ficha del usuario con tres bloques: sus datos, los eventos a los que se ha apuntado
     * y los eventos a los que otro usuario lo ha llevado como invitado.
     * - eventosComoInvitado recibe el id del usuario como id de persona: es el mismo por el @MapsId.
     * - Si el id no existe, obtenerDetalle lanza la excepción y se muestra la página 404.
     */
    @GetMapping("/{id}")
    public String detalle(@PathVariable Long id, Model model) {
        model.addAttribute("usuario", usuarioServicio.obtenerDetalle(id));
        model.addAttribute("eventosApuntado", solicitudServicio.eventosDeUsuario(id));
        model.addAttribute("eventosInvitado", solicitudServicio.eventosComoInvitado(id));
        return "usuario/detalle";
    }

    /**
     * GET /admin/usuarios/nuevo -> formulario de alta vacío.
     */
    @GetMapping("/nuevo")
    public String nuevo(Model model) {
        model.addAttribute("formulario", new UsuarioRegistroFormulario());
        return "usuario/nuevo";
    }

    /**
     * POST /admin/usuarios -> alta. Errores de validación o de negocio (correo repetido, persona con usuario...)
     * vuelven al formulario con el error en su campo. Si todo va bien, redirige a la ficha del usuario nuevo.
     */
    @PostMapping
    public String crear(@Valid @ModelAttribute("formulario") UsuarioRegistroFormulario formulario,
                        BindingResult resultado, RedirectAttributes ra) {
        if (resultado.hasErrors()) {
            return "usuario/nuevo";
        }
        Long id;
        try {
            id = usuarioServicio.registrar(formulario);
        } catch (ReglaNegocioException ex) {
            resultado.rejectValue(ex.getCampo(), "regla", ex.getMessage());
            return "usuario/nuevo";
        }
        ra.addAttribute("mensaje", "Usuario creado");
        return "redirect:/admin/usuarios/" + id;
    }

    /**
     * GET /admin/usuarios/{id}/editar -> formulario de edición relleno (datos de persona + usuario).
     */
    @GetMapping("/{id}/editar")
    public String editar(@PathVariable Long id, Model model) {
        model.addAttribute("formulario", usuarioServicio.obtenerParaEditar(id));
        prepararEdicion(model, id);
        return "usuario/editar";
    }

    /**
     * POST /admin/usuarios/{id} -> guarda la edición. Mismo tratamiento de errores que el alta (DNI de otra persona,
     * correo o número de hermano repetidos -> error en su campo).
     */
    @PostMapping("/{id}")
    public String actualizar(@PathVariable Long id,
                             @Valid @ModelAttribute("formulario") UsuarioEdicionFormulario formulario,
                             BindingResult resultado, Model model, RedirectAttributes ra) {
        if (resultado.hasErrors()) {
            prepararEdicion(model, id);
            return "usuario/editar";
        }
        try {
            usuarioServicio.actualizar(id, formulario);
        } catch (ReglaNegocioException ex) {
            resultado.rejectValue(ex.getCampo(), "regla", ex.getMessage());
            prepararEdicion(model, id);
            return "usuario/editar";
        }
        ra.addAttribute("mensaje", "Usuario actualizado");
        return "redirect:/admin/usuarios/" + id;
    }

    /**
     * Datos extra del formulario de edición: el id (para la URL del action y el botón "Volver a la ficha") y los
     * roles para el <select>.
     */
    private void prepararEdicion(Model model, Long id) {
        model.addAttribute("usuarioId", id);
        model.addAttribute("todosLosRoles", RolUsuario.values());
    }
}

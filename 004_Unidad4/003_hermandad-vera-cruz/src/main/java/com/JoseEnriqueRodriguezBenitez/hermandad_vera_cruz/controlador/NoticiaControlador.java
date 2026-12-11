package com.JoseEnriqueRodriguezBenitez.hermandad_vera_cruz.controlador;

import com.JoseEnriqueRodriguezBenitez.hermandad_vera_cruz.dto.formulario.NoticiaFormulario;
import com.JoseEnriqueRodriguezBenitez.hermandad_vera_cruz.excepcion.ReglaNegocioException;
import com.JoseEnriqueRodriguezBenitez.hermandad_vera_cruz.modelo.Tema;
import com.JoseEnriqueRodriguezBenitez.hermandad_vera_cruz.servicio.NoticiaServicio;
import com.JoseEnriqueRodriguezBenitez.hermandad_vera_cruz.servicio.UsuarioServicio;
import jakarta.validation.Valid;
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
 * NoticiaControlador: rutas de las noticias en el panel de administración (/admin/noticias).
 *
 * - No accede a repositorios: todo pasa por NoticiaServicio y UsuarioServicio (para el <select> de autores).
 *
 * - Si el formulario tiene errores, se vuelven a cargar los selectores y se conserva lo escrito.
 *
 * - Tras guardar o ejecutar una acción se redirige (POST/Redirect/GET).
 *
 * [CHECKLIST DE DEPURACIÓN — Controlador]  (marcar con [x] solo lo que se haya ejecutado y observado)
 * [x] Breakpoint en crear(): con datos inválidos (título vacío, sin temas) BindingResult.hasErrors() es true, se
 *     vuelve a noticia/formulario con lo escrito y prepararFormulario() recarga el <select> de autores y los temas.
 * [ ] Network del navegador: el alta válida responde 302 y redirige a GET /admin/noticias (POST/Redirect/GET).
 * [x] Publicar, archivar y eliminar se envían por POST y vuelven al listado conservando texto, tema, page y sort.
 * [ ] Archivar una noticia en borrador muestra el aviso rojo (ReglaNegocioException), sin error 500.
 * [x] GET /admin/noticias/9999/editar lanza RecursoNoEncontradoException y devuelve HTTP 404 con error/404.html.
 * [ ] Escribir <script>alert(1)</script> en el título: el listado lo muestra como texto literal (th:text).
 * - Patrón aplicado: separación MVC (sin llamadas a repositorios, todo pasa por NoticiaServicio y UsuarioServicio)
 *   + DTO de entrada (NoticiaFormulario) + POST/Redirect/GET.
 */
@Controller
@RequestMapping("/admin/noticias")
public class NoticiaControlador {

    private final NoticiaServicio noticiaServicio;
    private final UsuarioServicio usuarioServicio;

    public NoticiaControlador(NoticiaServicio noticiaServicio, UsuarioServicio usuarioServicio) {
        this.noticiaServicio = noticiaServicio;
        this.usuarioServicio = usuarioServicio;
    }

    /**
     * GET /admin/noticias -> listado paginado (vista noticia/lista), con búsqueda libre y filtro de tema.
     * Por defecto 10 por página ordenadas por id descendente (las últimas creadas primero).
     */
    @GetMapping
    public String listar(@RequestParam(required = false) String texto,
                         @RequestParam(required = false) Tema tema,
                         @PageableDefault(size = 10, sort = "id", direction = Sort.Direction.DESC) Pageable pageable,
                         Model model) {
        model.addAttribute("pagina", noticiaServicio.listar(texto, tema, pageable));
        model.addAttribute("texto", texto);
        model.addAttribute("temaSeleccionado", tema);
        model.addAttribute("todosLosTemas", Tema.values());
        return "noticia/lista";
    }

    /**
     * GET /admin/noticias/nueva -> formulario vacío (noticiaId = null indica que es un alta).
     */
    @GetMapping("/nueva")
    public String nueva(Model model) {
        model.addAttribute("formulario", new NoticiaFormulario());
        prepararFormulario(model, null);
        return "noticia/formulario";
    }

    /**
     * GET /admin/noticias/{id}/editar -> el mismo formulario relleno con la noticia. Si no existe -> 404.
     */
    @GetMapping("/{id}/editar")
    public String editar(@PathVariable Long id, Model model) {
        model.addAttribute("formulario", noticiaServicio.obtenerParaEditar(id));
        prepararFormulario(model, id);
        return "noticia/formulario";
    }

    /**
     * POST /admin/noticias -> guarda la noticia nueva como borrador.
     * - Primero los errores de validación (@Valid + BindingResult); después las reglas de negocio del servicio.
     * - rejectValue(ex.getCampo(), ...) convierte la ReglaNegocioException en un error del campo indicado
     *   (por ejemplo "autorId"), que se pinta debajo de ese campo igual que uno de validación.
     */
    @PostMapping
    public String crear(@Valid @ModelAttribute("formulario") NoticiaFormulario formulario,
                        BindingResult resultado, Model model, RedirectAttributes ra) {
        if (resultado.hasErrors()) {
            prepararFormulario(model, null);
            return "noticia/formulario";
        }
        try {
            noticiaServicio.crear(formulario);
        } catch (ReglaNegocioException ex) {
            resultado.rejectValue(ex.getCampo(), "regla", ex.getMessage());
            prepararFormulario(model, null);
            return "noticia/formulario";
        }
        ra.addAttribute("mensaje", "Noticia creada como borrador");
        return "redirect:/admin/noticias";
    }

    /**
     * POST /admin/noticias/{id} -> guarda los cambios, con el mismo tratamiento de errores que crear().
     */
    @PostMapping("/{id}")
    public String actualizar(@PathVariable Long id,
                             @Valid @ModelAttribute("formulario") NoticiaFormulario formulario,
                             BindingResult resultado, Model model, RedirectAttributes ra) {
        if (resultado.hasErrors()) {
            prepararFormulario(model, id);
            return "noticia/formulario";
        }
        try {
            noticiaServicio.actualizar(id, formulario);
        } catch (ReglaNegocioException ex) {
            resultado.rejectValue(ex.getCampo(), "regla", ex.getMessage());
            prepararFormulario(model, id);
            return "noticia/formulario";
        }
        ra.addAttribute("mensaje", "Noticia actualizada");
        return "redirect:/admin/noticias";
    }

    /**
     * Acciones de la tarjeta (publicar, archivar, eliminar): POST porque modifican datos, y Redirecciones.accion()
     * para el aviso y la vuelta al listado con los mismos filtros (ver EventoControlador.publicar).
     */
    @PostMapping("/{id}/publicar")
    public String publicar(@PathVariable Long id, @RequestParam Map<String, String> filtros,
                           RedirectAttributes ra) {
        return Redirecciones.accion(() -> noticiaServicio.publicar(id),
                "Noticia publicada", "/admin/noticias", filtros, ra);
    }

    @PostMapping("/{id}/archivar")
    public String archivar(@PathVariable Long id, @RequestParam Map<String, String> filtros,
                           RedirectAttributes ra) {
        return Redirecciones.accion(() -> noticiaServicio.archivar(id),
                "Noticia archivada", "/admin/noticias", filtros, ra);
    }

    @PostMapping("/{id}/eliminar")
    public String eliminar(@PathVariable Long id, @RequestParam Map<String, String> filtros,
                           RedirectAttributes ra) {
        return Redirecciones.accion(() -> noticiaServicio.eliminar(id),
                "Noticia eliminada", "/admin/noticias", filtros, ra);
    }

    /**
     * Datos extra del formulario: los autores para el <select>, los temas para las casillas y el id de la noticia
     * (null en un alta).
     */
    private void prepararFormulario(Model model, Long id) {
        model.addAttribute("autores", usuarioServicio.listarParaSelector());
        model.addAttribute("todosLosTemas", Tema.values());
        model.addAttribute("noticiaId", id);
    }
}
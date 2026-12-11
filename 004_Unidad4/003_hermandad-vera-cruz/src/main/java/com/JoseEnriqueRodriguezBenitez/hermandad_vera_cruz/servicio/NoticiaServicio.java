package com.JoseEnriqueRodriguezBenitez.hermandad_vera_cruz.servicio;

import com.JoseEnriqueRodriguezBenitez.hermandad_vera_cruz.dto.formulario.NoticiaFormulario;
import com.JoseEnriqueRodriguezBenitez.hermandad_vera_cruz.dto.listadodto.NoticiaListadoDto;
import com.JoseEnriqueRodriguezBenitez.hermandad_vera_cruz.excepcion.RecursoNoEncontradoException;
import com.JoseEnriqueRodriguezBenitez.hermandad_vera_cruz.excepcion.ReglaNegocioException;
import com.JoseEnriqueRodriguezBenitez.hermandad_vera_cruz.modelo.EstadoNoticia;
import com.JoseEnriqueRodriguezBenitez.hermandad_vera_cruz.modelo.Noticia;
import com.JoseEnriqueRodriguezBenitez.hermandad_vera_cruz.modelo.Tema;
import com.JoseEnriqueRodriguezBenitez.hermandad_vera_cruz.modelo.Usuario;
import com.JoseEnriqueRodriguezBenitez.hermandad_vera_cruz.repositorio.NoticiaRepositorio;
import com.JoseEnriqueRodriguezBenitez.hermandad_vera_cruz.repositorio.UsuarioRepositorio;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.ArrayList;

/**
 * NoticiaServicio: lógica de negocio de las noticias. Igual que EventoServicio, es de solo lectura por defecto
 * (@Transactional(readOnly = true) en la clase) y los métodos que escriben llevan su propio @Transactional.
 *
 * - Necesita también UsuarioRepositorio para convertir el autorId del formulario en el Usuario autor.
 *
 * - listar(): El servicio elige si utiliza buscarPorTexto en el caso de que el campo de Tema sea null, en el caso
 * de tener también un filtro de tema, buscará también por tema con buscarPorTextoYTema.
 *
 * - publicar() y archivar(): Cambios de estado de la noticia.
 *
 * - eliminar(): usa flush() para que un posible error de integridad salte aquí.
 *
 * - Pendiente: el formulario ya envía las imágenes (NoticiaFormulario.archivos), pero este servicio todavía no las
 *   guarda en disco ni rellena Noticia.imagenes.
 *
 * [CHECKLIST DE DEPURACIÓN — Servicio]  (marcar con [x] solo lo que se haya ejecutado y observado)
 * [x] Breakpoint en publicar(): la noticia llega gestionada dentro de @Transactional y Hibernate lanza el UPDATE
 *     (estado y fecha_publicacion) al cerrar el método sin llamar a save() (dirty checking).
 * [x] Breakpoint en archivar() con una noticia en borrador: salta ReglaNegocioException y no se ejecuta ningún UPDATE.
 * [x] Breakpoint en obtenerParaEditar(): getAutor().getId() se lee dentro de la transacción (con
 *     open-in-view=false no salta LazyInitializationException en la vista).
 * [x] eliminar(): en la consola SQL el DELETE aparece en el flush(), dentro del propio método.
 * - Patrón aplicado: capa de Servicio + inyección por constructor + SRP.
 */
@Service
@Transactional(readOnly = true)
public class NoticiaServicio {

    private final NoticiaRepositorio noticiaRepositorio;
    private final UsuarioRepositorio usuarioRepositorio;

    public NoticiaServicio(NoticiaRepositorio noticiaRepositorio,
                           UsuarioRepositorio usuarioRepositorio) {
        this.noticiaRepositorio = noticiaRepositorio;
        this.usuarioRepositorio = usuarioRepositorio;
    }

    /**
     * Listado paginado con búsqueda libre (título, subtítulo y cuerpo) y filtro de tema opcional.
     * Se pasa tema.name() como String: ver el comentario [ERROR CORREGIDO] de NoticiaRepositorio.
     */
    public Page<NoticiaListadoDto> listar(String texto, Tema tema, Pageable pageable) {
        String busqueda = texto == null ? "" : texto.trim();
        if (tema == null) {
            return noticiaRepositorio.buscarPorTexto(busqueda, pageable);
        }
        return noticiaRepositorio.buscarPorTextoYTema(busqueda, tema.name(), pageable);
    }

    /**
     * Copia los datos de la noticia en un NoticiaFormulario para rellenar el formulario de edición.
     * Del autor solo se guarda el id, que es lo que usa el <select> de autores.
     * Se puede llamar a noticia.getAutor().getId() aunque el autor sea LAZY porque estamos dentro de la transacción.
     */
    public NoticiaFormulario obtenerParaEditar(Long id) {
        Noticia noticia = buscar(id);
        NoticiaFormulario formulario = new NoticiaFormulario();
        formulario.setTitulo(noticia.getTitulo());
        formulario.setSubtitulo(noticia.getSubtitulo());
        formulario.setDescripcion(noticia.getDescripcion());
        formulario.setTemas(new ArrayList<>(noticia.getTemas()));
        formulario.setAutorId(noticia.getAutor().getId());
        return formulario;
    }

    /**
     * Crea la noticia como BORRADOR (sin fecha de publicación). Se publica después con publicar().
     */
    @Transactional
    public Long crear(NoticiaFormulario formulario) {
        Noticia noticia = new Noticia();
        noticia.setEstado(EstadoNoticia.BORRADOR);
        copiarCampos(formulario, noticia);
        return noticiaRepositorio.save(noticia).getId();
    }

    /**
     * Actualiza la noticia en cualquier estado (a diferencia de los eventos, corregir una noticia publicada no
     * perjudica a nadie). Hibernate guarda los cambios solo al terminar la transacción, sin llamar a save().
     */
    @Transactional
    public void actualizar(Long id, NoticiaFormulario formulario) {
        Noticia noticia = buscar(id);
        copiarCampos(formulario, noticia);
    }

    /**
     * Convierte el autorId del formulario en el Usuario. Si no existe lanza ReglaNegocioException con el campo
     * "autorId", para que el controlador pinte el error debajo del <select> de autores.
     */
    private Usuario buscarAutor(Long autorId) {
        return usuarioRepositorio.findById(autorId)
                .orElseThrow(() -> new ReglaNegocioException("autorId", "El autor indicado no existe"));
    }

    /**
     * BORRADOR -> PUBLICADO. Guarda la fecha y hora de publicación. Desde otro estado lanza ReglaNegocioException,
     * que el controlador muestra como aviso de error en el listado.
     */
    @Transactional
    public void publicar(Long id) {
        Noticia noticia = buscar(id);
        if (noticia.getEstado() != EstadoNoticia.BORRADOR) {
            throw new ReglaNegocioException("estado", "Solo se puede publicar una noticia en borrador");
        }
        noticia.setEstado(EstadoNoticia.PUBLICADO);
        noticia.setFechaPublicacion(LocalDateTime.now());
    }

    /**
     * PUBLICADO -> ARCHIVADO. Solo se archivan noticias publicadas: un borrador no tiene nada que archivar.
     */
    @Transactional
    public void archivar(Long id) {
        Noticia noticia = buscar(id);
        if (noticia.getEstado() != EstadoNoticia.PUBLICADO) {
            throw new ReglaNegocioException("estado", "Solo se puede archivar una noticia publicada");
        }
        noticia.setEstado(EstadoNoticia.ARCHIVADO);
    }

    /**
     * Borrado físico de la noticia (ninguna tabla depende de ella).
     * flush() fuerza el DELETE en este momento: si la BD lo rechazara, la excepción salta dentro del servicio y no
     * más tarde, al cerrar la transacción, cuando ya sería más difícil saber qué la provocó.
     */
    @Transactional
    public void eliminar(Long id) {
        Noticia noticia = buscar(id);
        noticiaRepositorio.delete(noticia);
        noticiaRepositorio.flush();
    }

    /**
     * Busca la noticia o lanza RecursoNoEncontradoException (-> página 404).
     */
    private Noticia buscar(Long id) {
        return noticiaRepositorio.findById(id)
                .orElseThrow(() -> new RecursoNoEncontradoException("No existe la noticia con id " + id));
    }

    /**
     * Pasa los datos del formulario a la entidad, al crear y al actualizar. El subtítulo vacío se guarda como null.
     */
    private void copiarCampos(NoticiaFormulario formulario, Noticia noticia) {
        noticia.setTitulo(formulario.getTitulo().trim());
        noticia.setSubtitulo(normalizarTexto(formulario.getSubtitulo()));
        noticia.setDescripcion(formulario.getDescripcion().trim());
        noticia.setTemas(new ArrayList<>(formulario.getTemas()));
        noticia.setAutor(buscarAutor(formulario.getAutorId()));
    }

    private String normalizarTexto(String texto) {
        return (texto == null || texto.isBlank()) ? null : texto.trim();
    }
}
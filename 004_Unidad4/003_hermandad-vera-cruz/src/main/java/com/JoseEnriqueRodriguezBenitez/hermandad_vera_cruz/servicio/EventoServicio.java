package com.JoseEnriqueRodriguezBenitez.hermandad_vera_cruz.servicio;

import com.JoseEnriqueRodriguezBenitez.hermandad_vera_cruz.dto.formulario.EventoFormulario;
import com.JoseEnriqueRodriguezBenitez.hermandad_vera_cruz.dto.listadodto.EventoListadoDto;
import com.JoseEnriqueRodriguezBenitez.hermandad_vera_cruz.excepcion.RecursoNoEncontradoException;
import com.JoseEnriqueRodriguezBenitez.hermandad_vera_cruz.excepcion.ReglaNegocioException;
import com.JoseEnriqueRodriguezBenitez.hermandad_vera_cruz.modelo.EstadoEvento;
import com.JoseEnriqueRodriguezBenitez.hermandad_vera_cruz.modelo.Evento;
import com.JoseEnriqueRodriguezBenitez.hermandad_vera_cruz.modelo.Tema;
import com.JoseEnriqueRodriguezBenitez.hermandad_vera_cruz.repositorio.EventoRepositorio;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * EventoServicio: lógica de negocio de los eventos. Es la única capa que habla con EventoRepositorio; el
 * controlador solo recoge datos del formulario y elige la vista.
 *
 * - @Transactional(readOnly = true) en la clase: por defecto todos los métodos son de solo lectura (más ligeros,
 *   Hibernate no revisa cambios). Los que modifican datos llevan su propio @Transactional, que lo sobrescribe.
 *
 * - Trabaja con DTOs: recibe EventoFormulario y devuelve EventoListadoDto. Las entidades no salen del servicio, así
 *   las vistas nunca tocan una entidad LAZY con la sesión de Hibernate cerrada (open-in-view=false).
 *
 * - El ciclo de vida es BORRADOR -> PUBLICADO -> ELIMINADO (un borrador también puede pasar a ELIMINADO).
 *   cambiarEstado() solo permite los pasos de la tabla TRANSICIONES.
 *
 * - eliminar() hace un borrado lógico: cambia el estado a ELIMINADO en vez de borrar la fila.
 *
 * - En el caso de no tener fecha de publicación o de tenerla, pero no haber llegado a publicarse aún, el estado
 * será borrador.
 *
 * - listar(): elige entre buscarPorTexto y buscarPorTextoYTema para que nunca llegue un null a la consulta.
 *
 * [CHECKLIST DE DEPURACIÓN — Servicio]  (marcar con [x] solo lo que se haya ejecutado y observado)
 * [x] Breakpoint en cambiarEstado(): el evento llega gestionado y Hibernate ejecuta el UPDATE al cerrar el método.
 * [x] Una transición no permitida (ELIMINADO -> PUBLICADO) lanza ReglaNegocioException y no se guarda nada.
 * [ ] eliminar(): en la consola SQL aparece un UPDATE del estado y no un DELETE (borrado lógico).
 * [x] actualizar() sobre un evento publicado lanza ReglaNegocioException.
 * [x] listar() sin tema usa buscarPorTexto y con tema usa buscarPorTextoYTema (nunca llega un null a la consulta).
 * - Patrón aplicado: capa de Servicio + inyección por constructor + SRP + tabla de transiciones (Map).
 */
@Service
@Transactional(readOnly = true)
public class EventoServicio {

    /**
     * Tabla de transiciones de estado: para cada estado, a qué estados se puede pasar.
     * Decisión: tenerlo en un Map en lugar de muchos if hace que las reglas se lean de un vistazo y que añadir un
     * estado nuevo solo sea añadir una línea. Map.of y Set.of crean colecciones inmutables.
     */
    private static final Map<EstadoEvento, Set<EstadoEvento>> TRANSICIONES = Map.of(
            EstadoEvento.BORRADOR, Set.of(EstadoEvento.PUBLICADO, EstadoEvento.ELIMINADO),
            EstadoEvento.PUBLICADO, Set.of(EstadoEvento.ELIMINADO),
            EstadoEvento.ELIMINADO, Set.of());

    private final EventoRepositorio eventoRepositorio;

    /**
     * Inyección de dependencias por constructor: Spring pasa el repositorio al crear el servicio. Se prefiere al
     * @Autowired en el atributo porque permite que el atributo sea final y facilita las pruebas.
     */
    public EventoServicio(EventoRepositorio eventoRepositorio) {
        this.eventoRepositorio = eventoRepositorio;
    }

    /**
     * Listado paginado con búsqueda libre y filtro de tema opcional.
     * - El texto null se convierte en "" (like '%%' encuentra todo) y se le quitan los espacios de los lados.
     * - Se pasa tema.name() (String) y no el enum: ver el comentario [ERROR CORREGIDO] de EventoRepositorio.
     * - Pageable trae la página, el tamaño y el orden que vienen en la URL (?page=1&sort=titulo,asc).
     */
    public Page<EventoListadoDto> listar(String texto, Tema tema, Pageable pageable) {
        String busqueda = texto == null ? "" : texto.trim();
        if (tema == null) {
            return eventoRepositorio.buscarPorTexto(busqueda, pageable);
        }
        return eventoRepositorio.buscarPorTextoYTema(busqueda, tema.name(), pageable);
    }

    /**
     * Todos los eventos sin paginar, para el <select> que filtra el listado de solicitudes por evento.
     */
    public List<EventoListadoDto> listarParaSelector() {
        return eventoRepositorio.listarParaSelector();
    }

    /**
     * Solo los eventos publicados, para el <select> del formulario de nueva solicitud: no tiene sentido ofrecer
     * eventos en borrador o eliminados, porque el servicio no deja apuntarse a ellos.
     */
    public List<EventoListadoDto> listarPublicadosParaSelector() {
        return eventoRepositorio.listarParaSelectorPorEstado(EstadoEvento.PUBLICADO);
    }

    /**
     * Copia los datos del evento en un EventoFormulario para rellenar el formulario de edición.
     * Si el id no existe, buscar() lanza RecursoNoEncontradoException y el manejador global muestra la página 404.
     */
    public EventoFormulario obtenerParaEditar(Long id) {
        Evento evento = buscar(id);
        EventoFormulario formulario = new EventoFormulario();
        formulario.setTitulo(evento.getTitulo());
        formulario.setSubtitulo(evento.getSubtitulo());
        formulario.setDescripcion(evento.getDescripcion());
        formulario.setFechaInicio(evento.getFechaInicio());
        formulario.setFechaFin(evento.getFechaFin());
        formulario.setFechaInicioRegistro(evento.getFechaInicioRegistro());
        formulario.setFechaFinRegistro(evento.getFechaFinRegistro());
        formulario.setAforo(evento.getAforo());
        formulario.setTemas(new ArrayList<>(evento.getTemas()));
        return formulario;
    }

    /**
     * Crea el evento siempre como BORRADOR: así se puede revisar antes de que sea visible y de que la gente se apunte.
     * Devuelve el id generado por la base de datos.
     */
    @Transactional
    public Long crear(EventoFormulario formulario) {
        Evento evento = new Evento();
        evento.setEstado(EstadoEvento.BORRADOR);
        copiarCampos(formulario, evento);
        return eventoRepositorio.save(evento).getId();
    }

    /**
     * Actualiza un evento, solo si sigue en BORRADOR.
     * - Decisión: un evento publicado no se edita porque la gente ya puede haberse apuntado con esas fechas y ese aforo.
     * - No hace falta llamar a save(): dentro de una transacción la entidad está "gestionada" y Hibernate guarda solo
     *   los cambios al terminar el método (dirty checking).
     */
    @Transactional
    public void actualizar(Long id, EventoFormulario formulario) {
        Evento evento = buscar(id);
        if (evento.getEstado() != EstadoEvento.BORRADOR) {
            throw new ReglaNegocioException("estado", "Solo se pueden editar eventos en borrador");
        }
        copiarCampos(formulario, evento);
    }

    /**
     * Cambia el estado del evento si la tabla TRANSICIONES lo permite; si no, lanza ReglaNegocioException con un
     * mensaje del tipo "No se puede pasar de Eliminado a Publicado".
     * Al publicar por primera vez se guarda la fecha de publicación.
     */
    @Transactional
    public void cambiarEstado(Long id, EstadoEvento nuevoEstado) {
        Evento evento = buscar(id);
        EstadoEvento actual = evento.getEstado();

        if (!TRANSICIONES.get(actual).contains(nuevoEstado)) {
            throw new ReglaNegocioException("estado", "No se puede pasar de "
                    + actual.getEtiqueta() + " a " + nuevoEstado.getEtiqueta());
        }
        evento.setEstado(nuevoEstado);
        if (nuevoEstado == EstadoEvento.PUBLICADO && evento.getFechaPublicacion() == null) {
            evento.setFechaPublicacion(LocalDateTime.now());
        }
    }

    /**
     * Borrado lógico: el evento no se borra de la tabla, solo pasa a estado ELIMINADO.
     * Así se conservan sus solicitudes y no salta la restricción de clave foránea.
     */
    @Transactional
    public void eliminar(Long id) {
        cambiarEstado(id, EstadoEvento.ELIMINADO);
    }

    /**
     * Busca la entidad o lanza RecursoNoEncontradoException (-> página 404). Se usa en todos los métodos que
     * reciben un id, para no repetir el findById + orElseThrow.
     */
    private Evento buscar(Long id) {
        return eventoRepositorio.findById(id)
                .orElseThrow(() -> new RecursoNoEncontradoException("No existe el evento con id " + id));
    }

    /**
     * Pasa los datos del formulario a la entidad (se usa al crear y al actualizar, para no repetir código).
     * - trim() quita espacios sobrantes; el subtítulo vacío se guarda como null (normalizarTexto).
     * - Se crea una lista nueva de temas para no compartir la misma lista entre el formulario y la entidad.
     */
    private void copiarCampos(EventoFormulario formulario, Evento evento) {
        evento.setTitulo(formulario.getTitulo().trim());
        evento.setSubtitulo(normalizarTexto(formulario.getSubtitulo()));
        evento.setDescripcion(formulario.getDescripcion().trim());
        evento.setFechaInicio(formulario.getFechaInicio());
        evento.setFechaFin(formulario.getFechaFin());
        evento.setFechaInicioRegistro(formulario.getFechaInicioRegistro());
        evento.setFechaFinRegistro(formulario.getFechaFinRegistro());
        evento.setAforo(formulario.getAforo());
        evento.setTemas(new ArrayList<>(formulario.getTemas()));
    }

    /**
     * Texto opcional: si viene vacío o solo con espacios se guarda null, para no tener "" y null mezclados en la BD.
     */
    private String normalizarTexto(String texto) {
        return (texto == null || texto.isBlank()) ? null : texto.trim();
    }
}
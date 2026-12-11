package com.JoseEnriqueRodriguezBenitez.hermandad_vera_cruz.servicio;

import com.JoseEnriqueRodriguezBenitez.hermandad_vera_cruz.dto.formulario.InvitadoFormulario;
import com.JoseEnriqueRodriguezBenitez.hermandad_vera_cruz.dto.formulario.SolicitudFormulario;
import com.JoseEnriqueRodriguezBenitez.hermandad_vera_cruz.dto.listadodto.EventoInvitacionDto;
import com.JoseEnriqueRodriguezBenitez.hermandad_vera_cruz.dto.listadodto.EventoSolicitudDto;
import com.JoseEnriqueRodriguezBenitez.hermandad_vera_cruz.dto.listadodto.SolicitudListadoDto;
import com.JoseEnriqueRodriguezBenitez.hermandad_vera_cruz.excepcion.RecursoNoEncontradoException;
import com.JoseEnriqueRodriguezBenitez.hermandad_vera_cruz.excepcion.ReglaNegocioException;
import com.JoseEnriqueRodriguezBenitez.hermandad_vera_cruz.modelo.*;
import com.JoseEnriqueRodriguezBenitez.hermandad_vera_cruz.repositorio.*;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

/**
 * SolicitudServicio: un usuario se apunta a un evento y puede llevar invitados.
 * - Los invitados son Personas: si el DNI ya existe se reutiliza la persona; si no, se crea.
 *   En el array solo se guardan sus ids (la BD no comprueba esos ids, lo hace este servicio).
 * - Reglas: el evento debe tener la inscripción abierta y dentro de plazo, no se puede
 *   repetir solicitud, no se puede invitar a uno mismo ni a quien ya tiene su solicitud,
 *   y cabe en el aforo (el usuario más sus invitados ocupan plaza).
 * - Todo va en una transacción: si falla una regla, no queda ninguna Persona a medias.
 *
 * [CHECKLIST DE DEPURACIÓN — Servicio]  (marcar con [x] solo lo que se haya ejecutado y observado)
 * [x] Solicitud válida: se guarda en PENDIENTE con los ids de los invitados
 * [ ] Invitar a un DNI que ya existe reutiliza la persona (no duplica)
 * [ ] Evento sin inscripción abierta: error
 * [x] Segunda solicitud al mismo evento del mismo usuario: error
 * [x] Invitarse a uno mismo: error
 * [x] Superar el aforo: error
 * [ ] Si falla una regla, no queda ninguna Persona nueva en la BD
 * [ ] Breakpoint en responder(): la solicitud llega gestionada y Hibernate ejecuta el UPDATE al cerrar el método
 *     (dirty checking).
 * [x] cancelar(): el DELETE aparece en la consola SQL en el flush() y las personas invitadas no se borran.
 * - Patrón aplicado: capa de Servicio + inyección por constructor + SRP.
 */
@Service
@Transactional(readOnly = true)
public class SolicitudServicio {

    private final SolicitudRepositorio solicitudRepositorio;
    private final UsuarioRepositorio usuarioRepositorio;
    private final EventoRepositorio eventoRepositorio;
    private final PersonaRepositorio personaRepositorio;

    public SolicitudServicio(SolicitudRepositorio solicitudRepositorio,
                             UsuarioRepositorio usuarioRepositorio,
                             EventoRepositorio eventoRepositorio,
                             PersonaRepositorio personaRepositorio) {
        this.solicitudRepositorio = solicitudRepositorio;
        this.usuarioRepositorio = usuarioRepositorio;
        this.eventoRepositorio = eventoRepositorio;
        this.personaRepositorio = personaRepositorio;
    }

    /**
     * Sin eventoId devuelve todas las solicitudes; con eventoId, solo las de ese evento.
     */
    public Page<SolicitudListadoDto> listar(Long eventoId, Pageable pageable) {
        return solicitudRepositorio.buscarConFiltros(eventoId, pageable);
    }

    public List<EventoSolicitudDto> eventosDeUsuario(Long usuarioId) {
        if (!usuarioRepositorio.existsById(usuarioId)) {
            throw new RecursoNoEncontradoException("No existe el usuario con id " + usuarioId);
        }
        return solicitudRepositorio.buscarEventosDeUsuario(usuarioId);
    }

    /**
     * Eventos a los que la persona ha sido apuntada como invitada por otro usuario.
     * El id de un usuario es el mismo que el de su persona (@MapsId), así que sirve para ambos.
     */
    public List<EventoInvitacionDto> eventosComoInvitado(Long personaId) {
        return solicitudRepositorio.buscarEventosComoInvitado(personaId);
    }

    /**
     * Registra la solicitud de un usuario a un evento, con sus invitados. Comprueba, por este orden:
     *  1. Que el usuario y el evento existen (campo del error: usuarioId / eventoId).
     *  2. Que el evento está PUBLICADO.
     *  3. Que hoy está dentro del plazo de inscripción (fechaInicioRegistro - fechaFinRegistro).
     *  4. Que el usuario no tiene ya una solicitud para ese evento.
     *  5. Para cada invitado no vacío: se busca o se crea su Persona, y se comprueba que no es el propio usuario ni
     *     alguien que ya tiene su propia solicitud al evento.
     *  6. Que el usuario más sus invitados caben en el aforo (si el evento tiene aforo).
     * - Los invitados se guardan en un LinkedHashSet: no se repite el mismo id y se mantiene el orden del formulario.
     * - Al ser @Transactional, si falla cualquier comprobación después de crear alguna Persona, se deshace todo
     *   (rollback): no quedan personas creadas para una solicitud que no se ha guardado.
     * - La solicitud se guarda como PENDIENTE: la acepta o rechaza después un administrador.
     */
    @Transactional
    public Long registrar(SolicitudFormulario formulario) {
        Usuario usuario = usuarioRepositorio.findById(formulario.getUsuarioId())
                .orElseThrow(() -> new ReglaNegocioException("usuarioId", "El usuario elegido no existe"));
        Evento evento = eventoRepositorio.findById(formulario.getEventoId())
                .orElseThrow(() -> new ReglaNegocioException("eventoId", "El evento elegido no existe"));

        if (evento.getEstado() != EstadoEvento.PUBLICADO) {
            throw new ReglaNegocioException("eventoId", "Solo se puede solicitar plaza en eventos publicados");
        }

        LocalDateTime ahora = LocalDateTime.now();
        LocalDateTime inicioRegistro = evento.getFechaInicioRegistro();
        LocalDateTime finRegistro = evento.getFechaFinRegistro();

        if (inicioRegistro != null && ahora.isBefore(inicioRegistro)) {
            throw new ReglaNegocioException("eventoId", "Este evento no tiene la inscripción abierta");
        }
        if (finRegistro != null && ahora.isAfter(finRegistro)) {
            throw new ReglaNegocioException("eventoId", "El plazo de inscripción ha terminado");
        }

        if (solicitudRepositorio.existsByUsuarioIdAndEventoId(usuario.getId(), evento.getId())) {
            throw new ReglaNegocioException("eventoId", "Ya tienes una solicitud para este evento");
        }

        Set<Long> invitadosIds = new LinkedHashSet<>();
        for (InvitadoFormulario invitado : formulario.getInvitados()) {
            if (invitado.estaVacio()) {
                continue;
            }
            Persona persona = obtenerOCrearPersona(invitado);
            if (persona.getId().equals(usuario.getId())) {
                throw new ReglaNegocioException("invitados", "No puedes invitarte a ti mismo");
            }
            if (solicitudRepositorio.existsByUsuarioIdAndEventoId(persona.getId(), evento.getId())) {
                throw new ReglaNegocioException("invitados",
                        persona.getNombreCompleto() + " ya tiene su propia solicitud para este evento");
            }
            invitadosIds.add(persona.getId());
        }

        if (evento.getAforo() != null) {
            int plazasPedidas = 1 + invitadosIds.size();
            if (plazasOcupadas(evento.getId()) + plazasPedidas > evento.getAforo()) {
                throw new ReglaNegocioException("invitados", "No quedan plazas suficientes");
            }
        }

        Solicita solicitud = new Solicita();
        solicitud.setUsuario(usuario);
        solicitud.setEvento(evento);
        solicitud.setEstado(EstadoSolicitud.PENDIENTE);
        solicitud.setInvitadosIds(new ArrayList<>(invitadosIds));
        return solicitudRepositorio.save(solicitud).getId();
    }

    /**
     * Acepta o rechaza una solicitud. Solo se responde a las PENDIENTES (una vez respondida no se cambia), y el nuevo
     * estado no puede ser PENDIENTE otra vez. El estado llega del formulario como parámetro (estado=ACEPTADA).
     */
    @Transactional
    public void responder(Long id, EstadoSolicitud nuevoEstado) {
        Solicita solicitud = buscar(id);
        if (solicitud.getEstado() != EstadoSolicitud.PENDIENTE) {
            throw new ReglaNegocioException("estado", "Solo se puede responder a una solicitud en espera");
        }
        if (nuevoEstado == EstadoSolicitud.PENDIENTE) {
            throw new ReglaNegocioException("estado", "Elige aceptar o rechazar");
        }
        solicitud.setEstado(nuevoEstado);
    }

    /**
     * Cancelar borra la solicitud de la tabla (libera las plazas del aforo). Las personas invitadas NO se borran:
     * pueden estar invitadas en otras solicitudes o ser usuarios.
     * flush() hace el DELETE en este momento para que cualquier error de la BD salte aquí.
     */
    @Transactional
    public void cancelar(Long id) {
        Solicita solicitud = buscar(id);
        solicitudRepositorio.delete(solicitud);
        solicitudRepositorio.flush();
    }

    /**
     * Busca la solicitud o lanza RecursoNoEncontradoException (-> página 404).
     */
    private Solicita buscar(Long id) {
        return solicitudRepositorio.findById(id)
                .orElseThrow(() -> new RecursoNoEncontradoException("No existe la solicitud con id " + id));
    }

    /**
     * Plazas ya ocupadas en un evento: cada solicitud ocupa 1 (el usuario) + su número de invitados.
     * Las RECHAZADAS no cuentan; las PENDIENTES sí, para no aceptar más gente de la que cabe mientras se revisan.
     */
    private int plazasOcupadas(Long eventoId) {
        return solicitudRepositorio.findByEventoId(eventoId).stream()
                .filter(s -> s.getEstado() != EstadoSolicitud.RECHAZADA)
                .mapToInt(s -> 1 + (s.getInvitadosIds() == null ? 0 : s.getInvitadosIds().size()))
                .sum();
    }

    /**
     * Devuelve la Persona del invitado: si tiene DNI y ya existe una persona con ese DNI, se reutiliza (no se
     * duplica); si no, se crea una nueva.
     * - Los invitados sin DNI (menores de 14) no se pueden identificar, así que siempre se crea una persona nueva:
     *   si el mismo menor va a dos eventos, aparecerá dos veces en la tabla persona.
     */
    private Persona obtenerOCrearPersona(InvitadoFormulario invitado) {
        String dni = normalizarDni(invitado.getDni());
        if (dni != null) {
            Optional<Persona> existente = personaRepositorio.findByDni(dni);
            if (existente.isPresent()) {
                return existente.get();
            }
        }
        Persona persona = new Persona();
        persona.setDni(dni);
        persona.setNombreCompleto(invitado.getNombreCompleto().trim());
        persona.setFechaNacimiento(invitado.getFechaNacimiento());
        return personaRepositorio.save(persona);
    }

    /**
     * DNI vacío -> null. Si no, se quitan todos los espacios y se pasa a mayúsculas, para que "12345678z" y
     * "12345678 Z" se guarden y se busquen igual que "12345678Z".
     */
    private String normalizarDni(String dni) {
        if (dni == null || dni.isBlank()) {
            return null;
        }
        return dni.replaceAll("\\s", "").toUpperCase();
    }
}
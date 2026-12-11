package com.JoseEnriqueRodriguezBenitez.hermandad_vera_cruz.repositorio;

import com.JoseEnriqueRodriguezBenitez.hermandad_vera_cruz.dto.listadodto.EventoInvitacionDto;
import com.JoseEnriqueRodriguezBenitez.hermandad_vera_cruz.dto.listadodto.EventoSolicitudDto;
import com.JoseEnriqueRodriguezBenitez.hermandad_vera_cruz.dto.listadodto.SolicitudListadoDto;
import com.JoseEnriqueRodriguezBenitez.hermandad_vera_cruz.modelo.Solicita;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

/**
 *
 * - Query 1 (buscarConFiltros) -> solicitudes cuyo id de evento coincidan con el evento seleccionado.
 *
 * - Query 2 (buscarEventoDeUsuario) -> busca los eventos a los que un usuario se ha apuntado en cualquier momento
 *                                      por su id, es deci, coge el id del usuario y busca todos los eventos a los
 *                                      que se haya apuntado o haya solicitado estar.
 *
 * - Tiene dos búsquedas diferentes, ya que en una busca todas las solicitudes por id de evento, es decir, buscará
 * todas las solicitudes de usuarios a un evento en concreto y la segunda buscará todos los eventos a los que un
 * usuario en concreto ha solicitado asistir.
 *
 * - Las consultas devolverán un dto, por ello el select new para que el atributo de open-in-view=false del
 * application.properties se cumpla.
 *
 * - countQuery -> cuenta el total de las solicitudes que se encuentran para saber cuantas páginas se han de cargar.
 *
 * - Funcionamiento general (común a todos los repositorios):
 *     · Es una interfaz: Spring Data JPA crea la clase que la implementa al arrancar. Al extender JpaRepository
 *       ya trae save, findById, findAll, delete, count, existsById... sin escribir nada.
 *     · Métodos derivados (existsBy..., findBy...): Spring genera la consulta a partir del nombre del método.
 *     · @Query: consultas escritas a mano en JPQL (sobre las entidades y sus atributos, no sobre tablas).
 *     · Con un parámetro Pageable, Spring añade a la consulta el order by (sort) y el limit/offset de la página;
 *       el countQuery aparte sirve para saber el total de resultados y de páginas sin traer todas las filas.
 *     · @Param("texto") une el parámetro del método con el :texto de la consulta.
 *
 * [CHECKLIST DE DEPURACIÓN — Repositorio y acceso a datos]  (marcar con [x] solo lo que se haya ejecutado y observado)
 * [x] Pila observada: Spring Data JPA -> Hibernate ORM -> JDBC Driver (PostgreSQL).
 * [x] Consola SQL: el listado (con o sin eventoId) son 2 consultas (1 SELECT con JOIN a usuario, persona y evento
 *     proyectado a SolicitudListadoDto + 1 SELECT COUNT), sin problema N+1.
 * [ ] buscarEventosComoInvitado(): array_contains se traduce a una consulta sobre el array invitados_ids de PostgreSQL.
 * [x] Derived Query existsByUsuarioIdAndEventoId(): se ve el SELECT generado antes de guardar una solicitud.
 */
public interface SolicitudRepositorio extends JpaRepository<Solicita, Long> {

    @Query(value = """
           select new com.JoseEnriqueRodriguezBenitez.hermandad_vera_cruz.dto.listadodto.SolicitudListadoDto(
                i.id, i.fechaSolicitud, e.id, e.titulo, u.id, p.nombreCompleto, i.estado , i.invitadosIds)
            from Solicita i
            join i.evento e
            join i.usuario u
            join u.persona p
           """,
            countQuery = """
            select count(i)
            from Solicita i
            """ )
    Page<SolicitudListadoDto> obtenerTodas(Pageable pageable);

    // [SIN USO] obtenerTodas() lo cubre buscarConFiltros() con eventoId = null.

    /**
     * Solicitudes con filtro opcional de evento en una sola consulta: si eventoId es null, la condición
     * ":eventoId is null" es cierta y salen todas; si no, solo las de ese evento.
     */
    @Query(value = """
            select new com.JoseEnriqueRodriguezBenitez.hermandad_vera_cruz.dto.listadodto.SolicitudListadoDto(
                i.id, i.fechaSolicitud, e.id, e.titulo, u.id, p.nombreCompleto, i.estado , i.invitadosIds)
            from Solicita i
            join i.evento e
            join i.usuario u
            join u.persona p
            where (:eventoId is null or e.id = :eventoId)
            """,
            countQuery = """
            select count(i)
            from Solicita i
            where (:eventoId is null or i.evento.id = :eventoId)
            """)
    Page<SolicitudListadoDto> buscarConFiltros(
            @Param("eventoId") Long eventoId,
            Pageable pageable);

    @Query(value = """
            select new com.JoseEnriqueRodriguezBenitez.hermandad_vera_cruz.dto.listadodto.EventoSolicitudDto(
            i.id, e.id, e.titulo, e.fechaInicio, i.estado,i.fechaSolicitud, i.invitadosIds)
        from Solicita i
        join i.evento e
        where i.usuario.id = :usuarioId
        order by e.fechaInicio desc
        """)
    List<EventoSolicitudDto> buscarEventosDeUsuario(@Param("usuarioId") Long usuarioId);

    /**
     * Eventos a los que una persona ha sido apuntada como invitada: solicitudes de otros usuarios
     * cuyo array invitadosIds contiene el id de la persona.
     */
    @Query("""
            select new com.JoseEnriqueRodriguezBenitez.hermandad_vera_cruz.dto.listadodto.EventoInvitacionDto(
                i.id, e.id, e.titulo, e.fechaInicio, i.estado, p.nombreCompleto)
            from Solicita i
            join i.evento e
            join i.usuario u
            join u.persona p
            where array_contains(i.invitadosIds, :personaId)
            order by e.fechaInicio desc
            """)
    List<EventoInvitacionDto> buscarEventosComoInvitado(@Param("personaId") Long personaId);

    boolean existsByUsuarioIdAndEventoId(Long usuarioId, Long eventoId);

    List<Solicita> findByEventoId(Long eventoId);
}

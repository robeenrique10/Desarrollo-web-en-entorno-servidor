package com.JoseEnriqueRodriguezBenitez.hermandad_vera_cruz.repositorio;

import com.JoseEnriqueRodriguezBenitez.hermandad_vera_cruz.dto.listadodto.EventoListadoDto;
import com.JoseEnriqueRodriguezBenitez.hermandad_vera_cruz.modelo.EstadoEvento;
import com.JoseEnriqueRodriguezBenitez.hermandad_vera_cruz.modelo.Evento;
import com.JoseEnriqueRodriguezBenitez.hermandad_vera_cruz.modelo.Tema;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

/**
 *
 * - Query 1 (buscarPorTexto) -> eventos cuyo título, subtítulo o descripción contiene el texto que recibe por
 *                               parámetros ignorando mayúsculas (búsqueda libre: se puede escribir cualquier cosa).
 *
 * - Query 2 (buscarPorTextoYTema) -> lo mismo que la Query 1 y además filtra por tema. En el caso de que un evento
 *                                    tuviese más de un tema, buscaría dentro del array de temas.
 *   [ERROR CORREGIDO] Antes se usaba array_contains(e.temas, :tema) pasando el enum Tema: Hibernate no enlazaba bien
 *   el enum dentro del array de PostgreSQL y la consulta fallaba (error 500 al filtrar por tema). Ahora el array se
 *   convierte a texto con array_to_string ("CULTOS,PROCESION") y se busca el nombre del tema como String
 *   (",CULTOS,"), así que el servicio pasa tema.name().
 *
 * - Tiene dos búsquedas diferentes para que nunca llegue un null a la consulta, es decir el servicio llamará a uno u
 * a otro en el caso de que la noticia tuviese un tema o no lo tuviese.
 *
 * - Las consultas devolverán un dto, por ello, el select new para que el atributo de open-in-view=false del
 * application.properties se cumpla.
 *
 * - countQuery -> cuenta el total de los eventos que se encuentran para saber cuantas páginas se han de cargar.
 *
 *  - existsByTituloIgnoreCase -> Método que se llamará desde el servicio para evitar que se generen títulos repetidos.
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
 * [ ] Consola SQL: una página del listado son 2 consultas (1 SELECT proyectado a EventoListadoDto + 1 SELECT COUNT),
 *     sin problema N+1.
 * [x] Paginación + filtros (texto y tema) conservan totalElements y totalPages correctamente.
 * [x] listarParaSelector() se resuelve en una sola consulta.
 * [x] Derived Query existsByTituloIgnoreCase(): Hibernate genera un SELECT con lower(titulo) = lower(?).
 */
public interface EventoRepositorio extends JpaRepository<Evento, Long> {

    @Query(value = """
            select new com.JoseEnriqueRodriguezBenitez.hermandad_vera_cruz.dto.listadodto.EventoListadoDto(
                e.id, e.titulo, e.subtitulo, e.descripcion, e.fechaPublicacion, e.fechaInicio,
                e.fechaFin, e.fechaInicioRegistro, e.fechaFinRegistro, e.aforo, e.estado, e.temas)
            from Evento e
            where (lower(e.titulo) like lower(concat('%', :texto, '%'))
                or lower(coalesce(e.subtitulo, '')) like lower(concat('%', :texto, '%'))
                or lower(e.descripcion) like lower(concat('%', :texto, '%')))
            """,
            countQuery = """
            select count(e)
            from Evento e
            where (lower(e.titulo) like lower(concat('%', :texto, '%'))
                or lower(coalesce(e.subtitulo, '')) like lower(concat('%', :texto, '%'))
                or lower(e.descripcion) like lower(concat('%', :texto, '%')))
            """)
    Page<EventoListadoDto> buscarPorTexto(@Param("texto") String texto, Pageable pageable);

    @Query(value = """
            select new com.JoseEnriqueRodriguezBenitez.hermandad_vera_cruz.dto.listadodto.EventoListadoDto(
                e.id, e.titulo, e.subtitulo, e.descripcion, e.fechaPublicacion, e.fechaInicio,
                e.fechaFin, e.fechaInicioRegistro, e.fechaFinRegistro, e.aforo, e.estado, e.temas)
            from Evento e
            where (lower(e.titulo) like lower(concat('%', :texto, '%'))
                or lower(coalesce(e.subtitulo, '')) like lower(concat('%', :texto, '%'))
                or lower(e.descripcion) like lower(concat('%', :texto, '%')))
              and concat(',', array_to_string(e.temas, ','), ',') like concat('%,', :tema, ',%')
            """,
            countQuery = """
            select count(e)
            from Evento e
            where (lower(e.titulo) like lower(concat('%', :texto, '%'))
                or lower(coalesce(e.subtitulo, '')) like lower(concat('%', :texto, '%'))
                or lower(e.descripcion) like lower(concat('%', :texto, '%')))
              and concat(',', array_to_string(e.temas, ','), ',') like concat('%,', :tema, ',%')
            """)
    Page<EventoListadoDto> buscarPorTextoYTema(@Param("texto") String texto,
                                               @Param("tema") String tema,
                                               Pageable pageable);

    /**
     * Todos los eventos, para el <select> de filtro del listado de solicitudes.
     */
    @Query("""
            select new com.JoseEnriqueRodriguezBenitez.hermandad_vera_cruz.dto.listadodto.EventoListadoDto(
                e.id, e.titulo, e.subtitulo, e.descripcion, e.fechaPublicacion, e.fechaInicio,
                e.fechaFin, e.fechaInicioRegistro, e.fechaFinRegistro, e.aforo, e.estado, e.temas)
            from Evento e
            order by e.fechaInicio desc
            """)
    List<EventoListadoDto> listarParaSelector();

    /**
     * Eventos en un estado concreto (p. ej. PUBLICADO), para el <select> del formulario de solicitud.
     */
    @Query("""
            select new com.JoseEnriqueRodriguezBenitez.hermandad_vera_cruz.dto.listadodto.EventoListadoDto(
                e.id, e.titulo, e.subtitulo, e.descripcion, e.fechaPublicacion, e.fechaInicio,
                e.fechaFin, e.fechaInicioRegistro, e.fechaFinRegistro, e.aforo, e.estado, e.temas)
            from Evento e
            where e.estado = :estado
            order by e.fechaInicio desc
            """)
    List<EventoListadoDto> listarParaSelectorPorEstado(@Param("estado") EstadoEvento estado);

    /**
     * [SIN USO] Pensado para no repetir títulos de evento, pero EventoServicio todavía no lo llama.
     */
    boolean existsByTituloIgnoreCase(String titulo);
}

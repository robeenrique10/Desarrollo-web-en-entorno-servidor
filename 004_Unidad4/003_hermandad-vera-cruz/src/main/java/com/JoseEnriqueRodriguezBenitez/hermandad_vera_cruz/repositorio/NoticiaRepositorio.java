package com.JoseEnriqueRodriguezBenitez.hermandad_vera_cruz.repositorio;

import com.JoseEnriqueRodriguezBenitez.hermandad_vera_cruz.dto.listadodto.NoticiaListadoDto;
import com.JoseEnriqueRodriguezBenitez.hermandad_vera_cruz.modelo.Noticia;
import com.JoseEnriqueRodriguezBenitez.hermandad_vera_cruz.modelo.Tema;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

/**
 *
 * - Query 1 (buscarPorTexto) -> noticias cuyo título contiene el texto que recibe por parámetros ignorando mayúsculas.
 *
 * - Query 2 (buscarPorTextoYTema) -> busca por texto y por tema de la misma. En el caso de que una noticia tuviese
 *                                    más de un tema, buscaría dentro del array de temas.
 *
 * - [ERROR CORREGIDO] El texto ahora se busca en título, subtítulo y cuerpo (antes solo en el título). Y el filtro
 *   por tema usaba array_contains(n.temas, :tema) con el enum Tema, que daba error 500; ahora el array se pasa a
 *   texto con array_to_string y se busca el nombre del tema como String (el servicio pasa tema.name()).
 *
 * - Tiene dos búsquedas diferentes para que nunca llegue un null a la consulta, es decir el servicio llamará a uno u
 * a otro en el caso de que la noticia tuviese un tema o no lo tuviese.
 *
 * - Las consultas devolverán un dto, por ello el select new para que el atributo de open-in-view=false del
 * application.properties se cumpla.
 *
 * - countQuery -> cuenta el total de las personas que se encuentran para saber cuantas páginas se han de cargar.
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
 * [x] Consola SQL (show-sql=true): al cargar una página del listado solo se ejecutan 2 consultas (1 SELECT con JOIN
 *     a usuario y persona proyectado a NoticiaListadoDto + 1 SELECT COUNT), sin problema N+1.
 * [x] Con texto y tema a la vez, totalElements y totalPages coinciden con las filas filtradas.
 * [x] El parámetro sort de la URL aparece como ORDER BY en el SQL generado.
 */
public interface NoticiaRepositorio extends JpaRepository<Noticia, Long> {

    @Query(value = """
            select new com.JoseEnriqueRodriguezBenitez.hermandad_vera_cruz.dto.listadodto.NoticiaListadoDto(
                n.id, a.id, p.nombreCompleto, n.titulo, n.subtitulo, n.descripcion,
                n.fechaPublicacion, n.temas, n.estado, n.imagenes)
            from Noticia n
            join n.autor a
            join a.persona p
            where (lower(n.titulo) like lower(concat('%', :texto, '%'))
                or lower(coalesce(n.subtitulo, '')) like lower(concat('%', :texto, '%'))
                or lower(n.descripcion) like lower(concat('%', :texto, '%')))
            """,
            countQuery = """
            select count(n)
            from Noticia n
            where (lower(n.titulo) like lower(concat('%', :texto, '%'))
                or lower(coalesce(n.subtitulo, '')) like lower(concat('%', :texto, '%'))
                or lower(n.descripcion) like lower(concat('%', :texto, '%')))
            """)
    Page<NoticiaListadoDto> buscarPorTexto(@Param("texto") String texto, Pageable pageable);

    @Query(value = """
            select new com.JoseEnriqueRodriguezBenitez.hermandad_vera_cruz.dto.listadodto.NoticiaListadoDto(
                n.id, a.id, p.nombreCompleto, n.titulo, n.subtitulo, n.descripcion,
                n.fechaPublicacion, n.temas, n.estado, n.imagenes)
            from Noticia n
            join n.autor a
            join a.persona p
            where (lower(n.titulo) like lower(concat('%', :texto, '%'))
                or lower(coalesce(n.subtitulo, '')) like lower(concat('%', :texto, '%'))
                or lower(n.descripcion) like lower(concat('%', :texto, '%')))
              and concat(',', array_to_string(n.temas, ','), ',') like concat('%,', :tema, ',%')
            """,
            countQuery = """
            select count(n)
            from Noticia n
            where (lower(n.titulo) like lower(concat('%', :texto, '%'))
                or lower(coalesce(n.subtitulo, '')) like lower(concat('%', :texto, '%'))
                or lower(n.descripcion) like lower(concat('%', :texto, '%')))
              and concat(',', array_to_string(n.temas, ','), ',') like concat('%,', :tema, ',%')
            """)
    Page<NoticiaListadoDto> buscarPorTextoYTema(@Param("texto") String texto,
                                                @Param("tema") String tema,
                                                Pageable pageable);

}

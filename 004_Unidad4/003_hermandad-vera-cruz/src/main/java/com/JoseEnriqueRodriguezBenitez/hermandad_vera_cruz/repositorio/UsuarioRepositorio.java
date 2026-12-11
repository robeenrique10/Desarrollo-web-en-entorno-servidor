package com.JoseEnriqueRodriguezBenitez.hermandad_vera_cruz.repositorio;

import com.JoseEnriqueRodriguezBenitez.hermandad_vera_cruz.dto.listadodto.UsuarioListadoDto;
import com.JoseEnriqueRodriguezBenitez.hermandad_vera_cruz.modelo.Usuario;
import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

/**
 *
 * - Query 1 (buscarUsuarioPorNombre) -> Usuarios cuyo nombre completo, nombre de usuario, correo o DNI contiene
 *                                       el texto, sin mirar mayúsculas. El texto nunca es null: sin búsqueda,
 *                                       el servicio manda "".
 *
 * - Devuelve un DTO select new con join a Persona, para que la vista no necesite
 *   cargar entidades open-in-view=false.
 *
 * - countQuery -> cuenta el total para saber cuántas páginas hay.
 *
 * - existsBy -> consultas derivadas para avisar de correo o nombre de usuario repetidos.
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
 * [ ] Pila observada: Spring Data JPA -> Hibernate ORM -> JDBC Driver (PostgreSQL).
 * [ ] Consola SQL: el listado paginado son 2 consultas (1 SELECT con JOIN a persona proyectado a UsuarioListadoDto
 *     + 1 SELECT COUNT), sin problema N+1.
 * [ ] buscarDetalle() trae la ficha en una sola consulta; con un id inexistente devuelve Optional vacío (-> 404).
 * [ ] Derived Queries (existsByEmailIgnoreCase, existsByNumeroHermanoAndIdNot...): se ve en consola el SELECT generado.
 */
public interface UsuarioRepositorio extends JpaRepository<Usuario, Long> {

    @Query(value = """
            select new com.JoseEnriqueRodriguezBenitez.hermandad_vera_cruz.dto.listadodto.UsuarioListadoDto(
                u.id, p.nombreCompleto, p.fechaNacimiento, p.dni, u.nombreUsuario, u.email, u.telefono,
                u.numeroHermano, u.rolUsuario)
            from Usuario u
            join u.persona p
            where (lower(p.nombreCompleto) like lower(concat('%', :texto, '%'))
                or lower(u.nombreUsuario) like lower(concat('%', :texto, '%'))
                or lower(u.email) like lower(concat('%', :texto, '%'))
                or lower(coalesce(p.dni, '')) like lower(concat('%', :texto, '%')))
            """,
            countQuery = """
            select count(u)
            from Usuario u
            join u.persona p
            where (lower(p.nombreCompleto) like lower(concat('%', :texto, '%'))
                or lower(u.nombreUsuario) like lower(concat('%', :texto, '%'))
                or lower(u.email) like lower(concat('%', :texto, '%'))
                or lower(coalesce(p.dni, '')) like lower(concat('%', :texto, '%')))
            """)
    Page<UsuarioListadoDto> buscarUsuarioPorNombre(@Param("texto") String texto, Pageable pageable);

    /**
     * Todos los usuarios ordenados por nombre, para rellenar los <select> de los formularios.
     */
    @Query("""
            select new com.JoseEnriqueRodriguezBenitez.hermandad_vera_cruz.dto.listadodto.UsuarioListadoDto(
                u.id, p.nombreCompleto, p.fechaNacimiento, p.dni, u.nombreUsuario, u.email, u.telefono,
                u.numeroHermano, u.rolUsuario)
            from Usuario u
            join u.persona p
            order by p.nombreCompleto
            """)
    List<UsuarioListadoDto> listarParaSelector();

    /**
     * Todos los datos de un usuario (y de su persona) para la vista de detalle.
     */
    @Query("""
            select new com.JoseEnriqueRodriguezBenitez.hermandad_vera_cruz.dto.listadodto.UsuarioListadoDto(
                u.id, p.nombreCompleto, p.fechaNacimiento, p.dni, u.nombreUsuario, u.email, u.telefono,
                u.numeroHermano, u.rolUsuario)
            from Usuario u
            join u.persona p
            where u.id = :id
            """)
    Optional<UsuarioListadoDto> buscarDetalle(@Param("id") Long id);

    boolean existsByEmailIgnoreCaseAndIdNot(String email, Long id);

    boolean existsByNumeroHermanoAndIdNot(Integer numeroHermano, Long id);

    Optional<Usuario> findByPersonaNombreCompletoIgnoreCase(String nombreCompleto);

    boolean existsByEmailIgnoreCase(String email);

    boolean existsByNombreUsuarioIgnoreCase(String nombreUsuario);
}

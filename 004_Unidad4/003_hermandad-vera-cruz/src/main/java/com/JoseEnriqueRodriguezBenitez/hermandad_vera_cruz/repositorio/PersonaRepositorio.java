package com.JoseEnriqueRodriguezBenitez.hermandad_vera_cruz.repositorio;

import com.JoseEnriqueRodriguezBenitez.hermandad_vera_cruz.dto.listadodto.PersonaListadoDto;
import com.JoseEnriqueRodriguezBenitez.hermandad_vera_cruz.modelo.Persona;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

/**
 *
 * - Query 1 (buscarPersonaPorNombre) -> Búsqueda de personas por su nombreCompleto o su DNI (o parte de ellos).
 *
 * - Query 2 (buscarPersonaPorNombreYDni) -> Búsqueda de personas por su nombreCompleto o parcial y su dni. [SIN USO: la Query 1 ya busca por nombre o DNI]
 *
 * - Query 3 (buscarPersonaPorDni) -> Búsqueda de personas por su dni. [SIN USO: la Query 1 ya busca por nombre o DNI]
 *
 * - Tiene tres búsquedas diferentes para que nunca llegue un null a la consulta(en el caso de que una persona no tenga
 * dni registrado), es decir el servicio llamará a uno u a otro en el caso de que la persona tuviese dni o
 * no lo tuviese.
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
 * [x] Consola SQL: el listado de personas son 2 consultas (1 SELECT proyectado a PersonaListadoDto + 1 SELECT COUNT).
 * [ ] Las personas sin usuario (invitados) aparecen en este listado y no en el de usuarios.
 * [x] Derived Query findByDni(): genera un SELECT ... WHERE dni = ? y se usa para no duplicar personas.
 */
public interface PersonaRepositorio extends JpaRepository<Persona, Long> {

    @Query(value = """
            select new com.JoseEnriqueRodriguezBenitez.hermandad_vera_cruz.dto.listadodto.PersonaListadoDto(
                p.id, p.nombreCompleto, p.dni, p.fechaNacimiento )
            from Persona p
            where (lower(p.nombreCompleto) like lower(concat('%', :texto, '%'))
                or lower(coalesce(p.dni, '')) like lower(concat('%', :texto, '%')))
            """,
    countQuery = """
            select count(p)
            from Persona p
            where (lower(p.nombreCompleto) like lower(concat('%', :texto, '%'))
                or lower(coalesce(p.dni, '')) like lower(concat('%', :texto, '%')))
            """)
    Page<PersonaListadoDto> buscarPersonaPorNombre(@Param("texto") String texto,
                                                   Pageable pageable);

    @Query(value = """
            select new com.JoseEnriqueRodriguezBenitez.hermandad_vera_cruz.dto.listadodto.PersonaListadoDto(
                p.id, p.nombreCompleto, p.dni, p.fechaNacimiento )
            from Persona p
            where lower(p.nombreCompleto) like lower(concat('%', :texto, '%'))
                and lower(p.dni) like lower(:dni)
            """,
            countQuery = """
            select count(p)
            from Persona p
            where lower(p.nombreCompleto) like lower(concat('%', :texto, '%'))
                and lower(p.dni) like lower(:dni)
            """)
    Page<PersonaListadoDto> buscarPersonaPorNombreYDni(@Param("texto") String texto,
                                                       @Param("dni") String dni,
                                                       Pageable pageable);

    @Query(value = """
            select new com.JoseEnriqueRodriguezBenitez.hermandad_vera_cruz.dto.listadodto.PersonaListadoDto(
                p.id, p.nombreCompleto, p.dni, p.fechaNacimiento )
            from Persona p
            where lower(p.dni) like lower(:dni)
            """,
            countQuery = """
            select count(p)
            from Persona p
            where lower(p.dni) like lower(:dni)
            """)
    Page<PersonaListadoDto> buscarPersonaPorDni(@Param("dni") String dni,
                                                       Pageable pageable);

    Optional<Persona> findByDni(String dni);
}

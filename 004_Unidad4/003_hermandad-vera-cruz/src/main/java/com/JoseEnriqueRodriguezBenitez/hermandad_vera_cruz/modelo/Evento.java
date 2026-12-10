package com.JoseEnriqueRodriguezBenitez.hermandad_vera_cruz.modelo;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Entidad Evento, tabla que recogerá todos los datos de un evento
 *
 * - Fechas: un evento tiene dos periodos:
 *     · fechaInicio / fechaFin -> cuándo se celebra.
 *     · fechaInicioRegistro / fechaFinRegistro -> plazo en el que los usuarios pueden apuntarse. Tiene que cerrar
 *       antes de que empiece el evento (lo comprueba EventoFormulario con @AssertTrue).
 *   fechaPublicacion es null hasta que el evento se publica.
 *
 * - aforo es opcional: null significa que el evento no tiene límite de plazas. Si tiene, SolicitudServicio
 *   comprueba que el usuario y sus invitados quepan.
 *
 * - Ciclo de vida (EstadoEvento): BORRADOR -> PUBLICADO -> ELIMINADO. Eliminar es un borrado lógico (solo cambia
 *   el estado) para no perder las solicitudes que ya apuntan al evento.
 *
 * - temas: array de PostgreSQL con los nombres de los temas, igual que en Noticia.
 *
 * - gestores: usuarios responsables del evento. Es @ManyToMany (un evento tiene varios gestores y un usuario puede
 *   gestionar varios eventos), así que JPA crea la tabla intermedia evento_gestor. Se usa Set para no repetir gestor.
 */
@Entity
@Table(name = "evento")
@Getter
@Setter
@NoArgsConstructor
public class Evento {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 150)
    private String titulo;

    @Column(nullable = true, length = 150)
    private String subtitulo;

    @Column(nullable = false, length = 4000)
    private String descripcion;

    @Column(nullable = true)
    private LocalDateTime fechaPublicacion;

    @Column(nullable = false)
    private LocalDateTime fechaInicio;

    @Column(nullable = false)
    private LocalDateTime fechaFin;

    @Column(nullable = false)
    private LocalDateTime fechaInicioRegistro;

    @Column(nullable = false)
    private LocalDateTime fechaFinRegistro;

    @Column(nullable = true)
    private Integer aforo;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 25)
    private EstadoEvento estado = EstadoEvento.BORRADOR;

    @JdbcTypeCode(SqlTypes.ARRAY)
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 25)
    private List<Tema> temas = new ArrayList<>();

    /**
     * Array de usuarios gestores del evento en concreto
     */
    @ManyToMany
    @JoinTable(name = "evento_gestor",
            joinColumns = @JoinColumn(name = "evento_id"),
            inverseJoinColumns = @JoinColumn(name = "usuario_id"))
    private Set<Usuario> gestores = new HashSet<>();
}

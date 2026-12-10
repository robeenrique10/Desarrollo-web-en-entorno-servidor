package com.JoseEnriqueRodriguezBenitez.hermandad_vera_cruz.modelo;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * Entidad inscripción, tabla que recogerá todos los datos de una incripcion
 *
 * - Representa la solicitud de un usuario para apuntarse a un evento, con los invitados que lleva.
 *   La clase se llama Solicita (la relación "un usuario solicita un evento") y la tabla "inscripcion".
 *
 * - uniqueConstraints (usuario_id, evento_id): un usuario solo puede tener una solicitud por evento. El servicio ya
 *   lo comprueba antes de guardar (para dar un mensaje claro), y la restricción en la BD es la red de seguridad por
 *   si dos peticiones llegasen a la vez.
 *
 * - Estado: PENDIENTE al crearla; el administrador la pasa a ACEPTADA o RECHAZADA. Cancelar la borra.
 */
@Entity
@Table(name = "inscripcion",
        uniqueConstraints = @UniqueConstraint(
            name = "uk_inscripcion_usuario_evento",
            columnNames = {"usuario_id", "evento_id"}))
@Getter
@Setter
@NoArgsConstructor
public class Solicita {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /**
     * @CreationTimestamp: Hibernate rellena la fecha automáticamente al insertar la fila.
     * updatable = false: la fecha de solicitud no cambia aunque la solicitud se acepte o rechace después.
     */
    @CreationTimestamp
    @Column(nullable = false, updatable = false)
    private LocalDateTime fechaSolicitud;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 25)
    private EstadoSolicitud estado = EstadoSolicitud.PENDIENTE;

    /**
     * Arrays de ids de personas invitadas al evento
     *
     * - Decisión de diseño: se usa un array nativo de PostgreSQL (bigint[]) en lugar de una tabla intermedia
     *   solicitud_invitado. Ventajas: no hay límite de invitados, se guarda todo en la misma fila y se consulta
     *   fácil con array_contains (ver SolicitudRepositorio.buscarEventosComoInvitado).
     * - Inconveniente asumido: la BD no puede poner clave foránea sobre los elementos de un array, así que no
     *   comprueba que esos ids existan en persona. Lo garantiza SolicitudServicio, que solo mete ids de personas
     *   que acaba de buscar o crear.
     * - @JdbcTypeCode(SqlTypes.ARRAY) le dice a Hibernate que la lista se guarda como un array SQL.
     */
    @JdbcTypeCode(SqlTypes.ARRAY)
    @Column(name = "invitados_ids", columnDefinition = "bigint[]")
    private List<Long> invitadosIds = new ArrayList<>();

    /**
     * Usuario que realiza la solicitud de inscripción al evento
     */
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "usuario_id", nullable = false)
    private Usuario usuario;

    /**
     * Evento al que se le realiza la solicitud de inscripción
     */
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "evento_id", nullable = false)
    private Evento evento;
}
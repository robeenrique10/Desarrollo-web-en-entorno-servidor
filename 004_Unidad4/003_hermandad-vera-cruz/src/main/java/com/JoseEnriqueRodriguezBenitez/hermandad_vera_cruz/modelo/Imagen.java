package com.JoseEnriqueRodriguezBenitez.hermandad_vera_cruz.modelo;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;


/**
 * Entidad Imagen, tabla que recogerá todos los datos de una imagen
 *
 * - Pensada para la galería: un usuario (autor) pide publicar una imagen y otro (validador) la acepta o la
 *   rechaza, por eso reutiliza el enum EstadoSolicitud (PENDIENTE, ACEPTADA, RECHAZADA).
 *
 * - url es única para no subir dos veces el mismo archivo. textoAlternativo es obligatorio por accesibilidad
 *   (es el alt de la etiqueta <img>).
 *
 * - Estado actual: la tabla existe, pero la galería todavía no tiene repositorio, servicio ni controlador
 *   (los enlaces "Galería" del menú aún no llevan a ninguna página).
 */
@Entity
@Table(name = "imagen")
@Getter
@Setter
@NoArgsConstructor
public class Imagen {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 150)
    private String titulo;

    @Column(nullable = false, length = 150)
    private String textoAlternativo;

    @Column(nullable = true, length = 4000)
    private String descripcion;

    @Column(nullable = false, unique = true, length = 500)
    private String url;

    @Column(nullable = true, length = 150)
    private LocalDateTime fecha;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 25)
    private EstadoSolicitud estadoSolicitud = EstadoSolicitud.PENDIENTE;

    /**
     * Datos del usuario que solicita postear la imagen
     */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "usuario_id_poster", nullable = false)
    private Usuario autor;

    /**
     * Datos del usuario que valida la imagen para poder subirla
     */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "usuario_id_validador", nullable = false)
    private Usuario validador;
}

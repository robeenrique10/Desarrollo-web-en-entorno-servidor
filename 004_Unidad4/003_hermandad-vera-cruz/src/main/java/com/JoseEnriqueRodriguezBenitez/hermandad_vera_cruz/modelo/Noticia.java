package com.JoseEnriqueRodriguezBenitez.hermandad_vera_cruz.modelo;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * Entidad Noticia, tabla que recogerá todos los datos de una noticia
 *
 * - Ciclo de vida (EstadoNoticia): BORRADOR al crearla -> PUBLICADO (se guarda la fecha de publicación) ->
 *   ARCHIVADO. Las transiciones las controla NoticiaServicio.
 *
 * - temas e imagenes son arrays de PostgreSQL (igual que en Evento y Solicita): una noticia puede tener varios
 *   temas y varias imágenes sin necesitar tablas intermedias.
 *
 * - fechaPublicacion es null mientras la noticia está en borrador.
 */
@Entity
@Table(name = "noticia")
@Getter
@Setter
@NoArgsConstructor
public class Noticia {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 150)
    private String titulo;

    @Column(nullable = true, length = 150)
    private String subtitulo;

    @Column(nullable = false, length = 4000)
    private String descripcion;

    /**
     * Temas de la noticia, guardados como array de texto en PostgreSQL ({CULTOS,PROCESION}).
     * @Enumerated(STRING) hace que cada elemento se guarde por su nombre y no por su posición en el enum.
     */
    @JdbcTypeCode(SqlTypes.ARRAY)
    @Enumerated(EnumType.STRING)
    @Column(name = "temas", nullable = false, length = 25)
    private List<Tema> temas = new ArrayList<>();

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 25)
    private EstadoNoticia estado = EstadoNoticia.BORRADOR;

    @Column(nullable = true)
    private LocalDateTime fechaPublicacion;

    /**
     * Lista de urls de imágenes pertenecientes a cada una de las noticias
     */
    @JdbcTypeCode(SqlTypes.ARRAY)
    @Column(name = "imagenes", columnDefinition = "text[]")
    private List<String> imagenes = new ArrayList<>();

    /**
     * Usuario que postea la noticia
     * - Muchas noticias pueden ser de un mismo autor (@ManyToOne). LAZY para no cargar el usuario si no se usa.
     */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "usuario_id", nullable = false)
    private Usuario autor;

}

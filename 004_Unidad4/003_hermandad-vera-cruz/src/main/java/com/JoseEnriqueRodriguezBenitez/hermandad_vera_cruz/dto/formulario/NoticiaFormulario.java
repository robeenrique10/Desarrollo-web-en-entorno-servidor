package com.JoseEnriqueRodriguezBenitez.hermandad_vera_cruz.dto.formulario;

import com.JoseEnriqueRodriguezBenitez.hermandad_vera_cruz.modelo.Tema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.springframework.web.multipart.MultipartFile;

import java.util.ArrayList;
import java.util.List;

/**
 * Dto de la clase Noticia
 *
 * - Es el objeto que se enlaza con el formulario de noticias (th:object="${formulario}" y th:field="*{titulo}"):
 *   Spring rellena sus atributos con lo que llega del formulario y Thymeleaf los usa para volver a pintarlo.
 *
 * - Decisión: los formularios usan un DTO propio y no la entidad Noticia porque:
 *     · Las anotaciones de validación y sus mensajes van aquí, no en la entidad.
 *     · El formulario solo puede modificar lo que este DTO tiene: nadie puede colar el estado o la fecha de
 *       publicación mandando un campo de más (sobre-asignación o "mass assignment").
 *     · El autor llega como un simple id (autorId) desde el <select>, no como un objeto Usuario.
 *
 * - Necesita constructor vacío y getters/setters (Lombok) porque Spring lo crea vacío y lo va rellenando.
 */
@Getter
@Setter
@NoArgsConstructor
public class NoticiaFormulario {

    @NotBlank(message = "El titulo de la noticia es obligatorio.")
    @Size(max = 150, message = "Máximo 150 caracteres.")
    private String titulo;

    @Size(max = 150, message = "Máximo 150 caracteres.")
    private String subtitulo;

    @NotBlank(message = "El cuerpo de la noticia es obligatorio.")
    @Size(max = 4000, message = "Máximo 4000 caracteres.")
    private String descripcion;

    @NotEmpty(message = "Elige al menos un tema para la noticia")
    private List<Tema> temas;

    /**
     * Id del usuario autor, viene del <select> de autores del formulario.
     */
    @NotNull(message = "Elige el autor de la noticia")
    private Long autorId;

    /**
     * Imágenes subidas desde el <input type="file" multiple>. MultipartFile es el archivo recibido; por eso el
     * formulario usa enctype="multipart/form-data". Tamaño máximo en application.properties (5MB por archivo).
     * [PENDIENTE] NoticiaServicio todavía no las guarda.
     */
    private List<MultipartFile> archivos = new ArrayList<>();
}

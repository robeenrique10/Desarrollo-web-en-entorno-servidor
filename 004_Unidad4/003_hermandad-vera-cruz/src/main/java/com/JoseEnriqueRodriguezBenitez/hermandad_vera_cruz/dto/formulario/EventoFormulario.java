package com.JoseEnriqueRodriguezBenitez.hermandad_vera_cruz.dto.formulario;

import com.JoseEnriqueRodriguezBenitez.hermandad_vera_cruz.modelo.Tema;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.springframework.format.annotation.DateTimeFormat;

import java.time.LocalDateTime;
import java.util.List;

/**
 * Dto de la entidad Evento
 */
@Getter
@Setter
@NoArgsConstructor
public class EventoFormulario {

    @NotBlank(message = "El titulo del evento es obligatorio")
    @Size(max = 150, message = "Máximo 150 caracteres")
    private String titulo;

    @Size(max = 150, message = "Máximo 150 caracteres")
    private String subtitulo;

    @NotBlank(message = "La descripción es obligatoria")
    @Size(max = 4000, message = "Máximo 4000 caracteres")
    private String descripcion;

    /**
     * Las cuatro fechas usan @DateTimeFormat(iso = DATE_TIME): el <input type="datetime-local"> envía la fecha como
     * "2026-12-19T14:00" y así Spring sabe convertirla a LocalDateTime (y al revés, al rellenar el formulario).
     * Las comprobaciones entre fechas están en los @AssertTrue del final de la clase.
     */
    @NotNull(message = "La fecha de inicio del evento es obligatoria")
    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME)
    private LocalDateTime fechaInicio;

    @NotNull(message = "La fecha de fin del evento es obligatoria")
    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME)
    private LocalDateTime fechaFin;

    @NotNull(message = "La fecha de inicio de inscripción es obligatoria")
    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME)
    private LocalDateTime fechaInicioRegistro;

    @NotNull(message = "La fecha de fin de inscripción es obligatoria")
    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME)
    private LocalDateTime fechaFinRegistro;

    /**
     * Opcional: vacío (null) significa que el evento no tiene límite de plazas. Integer y no int para poder ser null.
     */
    private Integer aforo;

    @NotEmpty(message = "Elige al menos un tema")
    private List<Tema> temas;

    /**
     * AssertTrue nos servirá como un boolean, en el caso de que alguna de las fechas que se introduzca no cumpla las
     * condiciones nos devolverá false. Por ejemplo, en el caso de que alguna fecha de inicio de un evento sea anterior
     * a la fecha de fin del mismo.
     */
    @AssertTrue(message = "La fecha de fin debe ser posterior a la de inicio")
    public boolean isFechaFinValida() {
        if(fechaInicio == null || fechaFin == null) return true;
        return fechaFin.isAfter(fechaInicio);
    }

    /**
     * AssertTrue que nos indica true en el caso de que la fecha de inscripción sea anterior a la fecha de inicio del
     * evento y false en el caso de que la fecha de fin de inscripción del evento sea posterior a la fecha de inicio
     * del evento en concreto.
     */
    @AssertTrue(message = "El plazo de inscripción debe cerrar antes del inicio")
    public boolean isPlazoInscripcionValido() {
        if (fechaFinRegistro == null || fechaInicio == null) return true;
        return !fechaFinRegistro.isAfter(fechaInicio);
    }

    /**
     * AssertTrue que comprueba que el plazo de inscripción se abre antes de cerrarse.
     */
    @AssertTrue(message = "La inscripción debe abrirse antes de cerrarse")
    public boolean isPlazoRegistroCoherente() {
        if (fechaInicioRegistro == null || fechaFinRegistro == null) return true;
        return fechaInicioRegistro.isBefore(fechaFinRegistro);
    }
}

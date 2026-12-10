package com.JoseEnriqueRodriguezBenitez.hermandad_vera_cruz.dto.formulario;

import com.JoseEnriqueRodriguezBenitez.hermandad_vera_cruz.validacion.DniValido;
import jakarta.validation.constraints.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.springframework.format.annotation.DateTimeFormat;

import java.time.LocalDate;

/**
 * Dto de formulario de invitado en un evento
 */
@Getter
@Setter
@NoArgsConstructor
public class InvitadoFormulario {

    /**
     * @DniValido servirá para validar el dni introducido por teclado
     */
    @DniValido
    private String dni;

    /**
     * No lleva @NotBlank porque el formulario trae huecos de invitado que pueden quedar vacíos;
     * la obligatoriedad se comprueba en isNombrePresente() solo si el hueco tiene algún dato.
     */
    @Size(max = 100, message = "Máximo 100 caracteres")
    private String nombreCompleto;

    /**
     * @Past nos servirá para verificar que la fecha de nacimiento de un usuario, sea anterior a la fecha actual.
     * Igual que el nombre, su obligatoriedad se comprueba en isFechaNacimientoPresente().
     */
    @Past(message = "La fecha de nacimiento debe ser pasada")
    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
    private LocalDate fechaNacimiento;

    /**
     * Campo que controla que si el invitado es mayor de 14 años, tendrá que introducir el dni obligatoriamente
     */
    @AssertTrue(message = "El DNI es obligatorio a partir de los 14 años")
    public boolean isDniPresenteSiEsMayor() {
        if (fechaNacimiento == null) return true;
        boolean tieneDni = dni != null && !dni.isBlank();
        return tieneDni || fechaNacimiento.plusYears(14).isAfter(LocalDate.now());
    }

    @AssertTrue(message = "El nombre es obligatorio")
    public boolean isNombrePresente() {
        return estaVacio() || (nombreCompleto != null && !nombreCompleto.isBlank());
    }

    @AssertTrue(message = "La fecha de nacimiento es obligatoria")
    public boolean isFechaNacimientoPresente() {
        return estaVacio() || fechaNacimiento != null;
    }

    /**
     * Un hueco de invitado está vacío si no se ha escrito nada en él: se ignora al validar y al guardar.
     * (No empieza por "is" para que no se tome como propiedad del formulario.)
     */
    public boolean estaVacio() {
        return (dni == null || dni.isBlank())
                && (nombreCompleto == null || nombreCompleto.isBlank())
                && fechaNacimiento == null;
    }
}
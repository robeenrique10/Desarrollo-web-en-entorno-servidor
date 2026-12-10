package com.JoseEnriqueRodriguezBenitez.hermandad_vera_cruz.dto.formulario;

import com.JoseEnriqueRodriguezBenitez.hermandad_vera_cruz.modelo.RolUsuario;
import com.JoseEnriqueRodriguezBenitez.hermandad_vera_cruz.validacion.DniValido;
import jakarta.validation.constraints.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.springframework.format.annotation.DateTimeFormat;

import java.time.LocalDate;

/**
 * Formulario de edición de un usuario: datos de su Persona y del propio Usuario.
 * - El nombre de usuario no se edita (se genera al registrarse) y la contraseña tampoco se cambia aquí.
 * - Las anotaciones comprueban el formato de cada campo; lo que necesita la BD (correo, DNI o número de hermano
 *   repetidos) lo comprueba UsuarioServicio.actualizar() y lo devuelve como ReglaNegocioException.
 * - @DateTimeFormat(iso = DATE) indica que la fecha llega como "2001-08-17", que es lo que envía un <input type="date">.
 * - @Past: la fecha de nacimiento tiene que ser anterior a hoy.
 * - numeroHermano es opcional (los que no son hermanos no tienen) pero si se pone tiene que ser positivo.
 */
@Getter
@Setter
@NoArgsConstructor
public class UsuarioEdicionFormulario {

    @NotBlank(message = "El nombre completo es obligatorio")
    @Size(max = 100, message = "Máximo 100 caracteres")
    private String nombreCompleto;

    @NotBlank(message = "El DNI es obligatorio")
    @DniValido
    private String dni;

    @NotNull(message = "La fecha de nacimiento es obligatoria")
    @Past(message = "La fecha de nacimiento debe ser pasada")
    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
    private LocalDate fechaNacimiento;

    @NotBlank(message = "El correo es obligatorio")
    @Email(message = "El correo no tiene un formato válido")
    @Size(max = 120, message = "Máximo 120 caracteres")
    private String email;

    @Size(max = 15, message = "Máximo 15 caracteres")
    private String telefono;

    @Positive(message = "El número de hermano debe ser positivo")
    private Integer numeroHermano;

    @NotNull(message = "Elige un rol")
    private RolUsuario rolUsuario;
}

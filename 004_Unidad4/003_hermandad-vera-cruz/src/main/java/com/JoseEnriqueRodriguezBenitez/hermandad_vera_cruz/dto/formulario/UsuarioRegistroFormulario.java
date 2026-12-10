package com.JoseEnriqueRodriguezBenitez.hermandad_vera_cruz.dto.formulario;

import com.JoseEnriqueRodriguezBenitez.hermandad_vera_cruz.validacion.DniValido;
import jakarta.validation.constraints.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.springframework.format.annotation.DateTimeFormat;

import java.time.LocalDate;

/**
 * Formulario de Registro de un usuario
 *
 * - Datos de la persona (nombre, DNI, fecha de nacimiento) y del usuario (correo, teléfono, contraseña) juntos en
 *   un solo formulario; UsuarioServicio.registrar() los reparte entre las tablas persona y usuario.
 * - No tiene rol ni número de hermano: todo usuario nuevo es REGISTRADO y eso lo cambia después un administrador.
 * - El DNI es obligatorio aquí (@NotBlank + @DniValido), a diferencia de los invitados: para tener cuenta hay que
 *   identificarse.
 * - La contraseña: entre 8 y 72 caracteres. 72 es el máximo que admite BCrypt, el cifrado previsto.
 *   [PENDIENTE] Ahora mismo UsuarioServicio no usa esta contraseña (ver su Javadoc).
 */
@Getter
@Setter
@NoArgsConstructor
public class UsuarioRegistroFormulario {

    @NotBlank(message = "El correo es obligatorio")
    @Email(message = "El correo no tiene un formato válido")
    @Size(max = 120, message = "Máximo 120 caracteres")
    private String email;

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

    @Size(max = 15, message = "Máximo 15 caracteres")
    private String telefono;

    @NotBlank(message = "La contraseña es obligatoria")
    @Size(min = 8, max = 72, message = "Entre 8 y 72 caracteres")
    private String contrasena;

    @NotBlank(message = "Confirma la contraseña")
    private String confirmarContrasena;

    /**
     * @AssertTrue sobre un método "isXxx": Bean Validation lo trata como una propiedad "contrasenasCoinciden" que
     * tiene que valer true. Sirve para validaciones que comparan dos campos. La vista pinta el error con
     * #fields.hasErrors('contrasenasCoinciden') debajo de "Repite la contraseña".
     */
    @AssertTrue(message = "Las contraseñas no coinciden")
    public boolean isContrasenasCoinciden() {
        return contrasena != null && contrasena.equals(confirmarContrasena);
    }
}

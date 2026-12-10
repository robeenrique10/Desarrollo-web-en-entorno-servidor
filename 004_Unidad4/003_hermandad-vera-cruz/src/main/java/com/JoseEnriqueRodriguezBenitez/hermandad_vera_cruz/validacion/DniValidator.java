package com.JoseEnriqueRodriguezBenitez.hermandad_vera_cruz.validacion;

import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;

import java.util.regex.Pattern;

/**
 * Validador de la anotación @DniValido: comprueba que el DNI tiene 8 números y que la letra es la correcta.
 *
 * - Implementa ConstraintValidator<DniValido, String>: la anotación que valida y el tipo del campo (String).
 *
 * - Cálculo de la letra (algoritmo oficial del Ministerio del Interior): se divide el número entre 23 y el resto
 *   (de 0 a 22) es la posición de la letra en la cadena "TRWAGMYFPDXBNJZSQVHLCKE".
 *   Ejemplo: 28745123 % 23 = 22 -> LETRAS.charAt(22) = 'E' -> el DNI correcto es 28745123E (el del administrador
 *   de la carga inicial). Si se escribe otra letra, el DNI no es válido.
 *
 * - Un DNI vacío se da por válido: esta anotación solo comprueba que el DNI esté bien escrito. Que sea obligatorio
 *   lo decide cada formulario:
 *     · En el registro y la edición de usuarios se le añade @NotBlank.
 *     · En los invitados NO es obligatorio, porque los menores de 14 años pueden no tener DNI; eso lo controla
 *       InvitadoFormulario.isDniPresenteSiEsMayor().
 */
public class DniValidator implements ConstraintValidator<DniValido, String> {

    private static final String LETRAS = "TRWAGMYFPDXBNJZSQVHLCKE";

    /**
     * 8 dígitos seguidos de una letra mayúscula. Se compila una sola vez (static) para no repetirlo en cada validación.
     */
    private static final Pattern FORMATO = Pattern.compile("^\\d{8}[A-Z]$");

    @Override
    public boolean isValid(String valor, ConstraintValidatorContext contexto) {
        if (valor == null || valor.isBlank()) {
            return true;
        }
        // Se aceptan espacios alrededor y la letra en minúscula: se normaliza antes de comprobar
        String dni = valor.trim().toUpperCase();
        if (!FORMATO.matcher(dni).matches()) {
            return false;
        }
        int numero = Integer.parseInt(dni.substring(0, 8));
        return dni.charAt(8) == LETRAS.charAt(numero % 23);
    }

}

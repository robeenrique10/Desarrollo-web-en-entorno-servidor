package com.JoseEnriqueRodriguezBenitez.hermandad_vera_cruz.validacion;

import jakarta.validation.Constraint;
import jakarta.validation.Payload;

import java.lang.annotation.*;

/**
 * Anotación de validación propia para comprobar que un DNI es correcto (formato y letra).
 *
 * - Se usa como cualquier anotación de Bean Validation: @DniValido encima del campo dni de los formularios
 *   (UsuarioRegistroFormulario, UsuarioEdicionFormulario e InvitadoFormulario). Al hacer @Valid en el controlador,
 *   Spring la comprueba junto al resto de anotaciones y, si falla, el error aparece en el campo del formulario.
 *
 * - Partes de la anotación:
 *     · @Constraint(validatedBy = DniValidator.class) -> la clase que hace la comprobación de verdad.
 *     · @Target({FIELD, PARAMETER}) -> se puede poner en atributos y en parámetros de métodos.
 *     · @Retention(RUNTIME) -> la anotación tiene que existir en tiempo de ejecución para que el validador la lea.
 *     · message, groups y payload -> los tres atributos obligatorios de toda anotación de validación.
 *       message es el texto que se muestra si el DNI no es válido.
 *
 * - Decisión: se ha hecho una anotación propia en vez de un @Pattern porque @Pattern solo comprueba el formato
 *   (8 números y una letra), pero no que la letra sea la correcta para ese número.
 */
@Documented
@Constraint(validatedBy = DniValidator.class)
@Target({ElementType.FIELD, ElementType.PARAMETER})
@Retention(RetentionPolicy.RUNTIME)
public @interface DniValido {

    String message() default "El DNI no es válido: revisa el formato y la letra";

    Class<?>[] groups() default {};

    Class<? extends Payload>[] payload() default {};
}

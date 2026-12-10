package com.JoseEnriqueRodriguezBenitez.hermandad_vera_cruz.dto.formulario;

import jakarta.validation.Valid;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Dto de inscripción de una persona en un formulario de evento
 *
 * - eventoId y usuarioId llegan de los dos <select> del formulario.
 * - invitados: lista sin tamaño fijo. Empieza vacía y crece o decrece con los botones "Añadir invitado" y "Quitar"
 *   (SolicitudControlador). En el HTML cada campo se llama invitados[0].dni, invitados[1].dni... y Spring rellena
 *   la lista por esa posición.
 */
@Getter
@Setter
@NoArgsConstructor
public class SolicitudFormulario {

    @NotNull(message = "Elige un evento")
    private Long eventoId;

    @NotNull(message = "Indica quién se inscribe")
    private Long usuarioId;

    /**
     * @Valid hace que la validación entre en cada InvitadoFormulario de la lista (DNI válido, nombre obligatorio...).
     * Sin @Valid solo se validaría la lista, no lo que hay dentro.
     */
    @Valid
    private List<InvitadoFormulario> invitados = new ArrayList<>();

    /**
     * AssertTrue que nos devolverá true en el caso de que el dni que se introduzca por teclado esté repetido entre los
     * invitados en un mismo formulario de evento, en el caso de estar repetido saldrá el mensaje que se muestra en el
     * message de AssertTrue.
     */
    @AssertTrue(message = "Hay DNI repetidos entre los invitados")
    public boolean isInvitadosSinRepetir() {
        Set<String> vistos = new HashSet<>();
        for (InvitadoFormulario invitado : invitados) {
            if (invitado.getDni() == null || invitado.getDni().isBlank()) {
                continue;
            }
            if (!vistos.add(invitado.getDni().trim().toUpperCase())) {
                return false;
            }
        }
        return true;
    }
}
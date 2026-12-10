package com.JoseEnriqueRodriguezBenitez.hermandad_vera_cruz.modelo;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDate;

/**
 * Entidad Persona, tabla que recogerá todos los datos de una persona
 *
 * - Guarda los datos personales de cualquiera que aparezca en la aplicación: usuarios registrados (su fila de
 *   usuario comparte el mismo id, ver Usuario) e invitados a eventos que no tienen cuenta.
 *
 * - El DNI es único pero opcional (sin nullable = false): los menores de 14 años no están obligados a tenerlo, así
 *   que pueden ir como invitados sin DNI. En PostgreSQL varios null no chocan con la restricción unique.
 *   [ERROR CORREGIDO] La tabla se creó cuando el DNI era obligatorio y ddl-auto=update no quita restricciones
 *   NOT NULL ya existentes, así que la carga inicial fallaba con el invitado menor sin DNI. Se arregló con:
 *   ALTER TABLE persona ALTER COLUMN dni DROP NOT NULL;
 *
 * - length = 9: 8 números + la letra.
 */
@Entity
@Table(name = "persona")
@Getter
@Setter
@NoArgsConstructor
public class Persona {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column( unique = true, length = 9)
    private String dni;

    @Column(nullable = false, length = 100)
    private String nombreCompleto;

    @Column(nullable = false)
    private LocalDate fechaNacimiento;
}

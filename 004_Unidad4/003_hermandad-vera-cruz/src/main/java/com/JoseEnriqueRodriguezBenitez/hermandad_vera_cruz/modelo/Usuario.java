package com.JoseEnriqueRodriguezBenitez.hermandad_vera_cruz.modelo;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDate;

/**
 * Entidad Usuario, tabla que recogerá todos los datos de un usuario
 *
 * - Decisión de diseño: Persona y Usuario son tablas separadas. Toda persona (hermano, invitado, menor sin DNI...)
 *   está en "persona", pero solo las que se registran en la web tienen además una fila en "usuario" con sus datos
 *   de acceso (nombre de usuario, correo, contraseña, rol). Así un invitado puede apuntarse a eventos sin tener
 *   cuenta y, si algún día se registra, se reutiliza su persona (se busca por DNI) en vez de duplicarla.
 *
 * - Relación 1 a 1 con @MapsId: el id del usuario ES el id de su persona (clave primaria compartida). No hay un
 *   id propio ni una columna persona_id aparte, por eso el @Id no lleva @GeneratedValue: lo copia de la persona.
 *
 * - nombreUsuario, email y numeroHermano son únicos (unique = true). numeroHermano es opcional (null para los
 *   usuarios que no son hermanos) y en PostgreSQL varios null no chocan con la restricción unique.
 *
 * - El rol por defecto es REGISTRADO: es el rol de cualquiera que se da de alta en la web.
 */
@Entity
@Table(name = "usuario")
@Getter
@Setter
@NoArgsConstructor
public class Usuario {

    @Id
    private Long id;

    @Column(nullable = false, unique = true, length = 20)
    private String nombreUsuario;

    @Column(nullable = false,unique = true, length = 120)
    private String email;

    @Column(nullable = true, unique = true)
    private Integer numeroHermano;

    @Column(nullable = true, length = 15)
    private String telefono;

    /**
     * Longitud 255 por margen (por ejemplo, si en el futuro se guardara cifrada). Ahora mismo se guarda tal cual,
     * sin cifrar.
     */
    @Column(nullable = false, length = 255)
    private String password;

    /**
     * @Enumerated(EnumType.STRING) guarda el nombre del rol ("ADMIN") y no su posición (0, 1, 2...): así, si se
     * añade o reordena un rol en el enum, los datos ya guardados no cambian de significado.
     */
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private RolUsuario rolUsuario = RolUsuario.REGISTRADO;

    /**
     * Persona a la que corresponde el usuario.
     * - LAZY: la persona no se carga de la BD hasta que se use (los listados usan DTOs con join, así que no hace falta).
     * - optional = false: no puede existir un usuario sin persona.
     * - @MapsId + @JoinColumn(name = "id"): la columna id de usuario es a la vez su clave primaria y la clave foránea
     *   que apunta a persona.id.
     */
    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @MapsId
    @JoinColumn(name = "id")
    private Persona persona;

    /**
     * Métodos get para obtener todos los datos del usuario personas, ya que son los mismos que necesitará el usuario
     * para completar sus datos
     * - Son atajos: usuario.getDni() en lugar de usuario.getPersona().getDni().
     * - getId() devuelve el id de la persona, que es el mismo que el del usuario por el @MapsId.
     */
    public Long getId() {
        return this.persona.getId();
    }

    public String getDni() {
        return this.persona.getDni();
    }

    public String getNombrePersona() {
        return this.persona.getNombreCompleto();
    }

    public LocalDate GetFechaNacimiento() {
        return this.persona.getFechaNacimiento();
    }
}

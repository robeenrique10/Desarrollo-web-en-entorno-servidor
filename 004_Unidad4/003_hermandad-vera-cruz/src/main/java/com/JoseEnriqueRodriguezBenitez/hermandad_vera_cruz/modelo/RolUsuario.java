package com.JoseEnriqueRodriguezBenitez.hermandad_vera_cruz.modelo;

/**
 * Enum de roles de un usuario, por defecto, cuando se registra un usuario se le dará el valor de registrado por defecto
 *
 * - Los roles forman una jerarquía por nivel: cuanto MENOR es el nivel, MÁS permisos tiene el rol.
 *     · ADMIN (0)      -> administración completa (Hermano Mayor).
 *     · MANAGER (1)    -> gestiona eventos y noticias (Secretaría).
 *     · FILTER (2)     -> revisa y valida contenido, por ejemplo las imágenes de la galería (Mayordomía).
 *     · POSTER (3)     -> publica contenido (Comunicación).
 *     · HERMANO (4)    -> hermano de la Hermandad, puede apuntarse a eventos.
 *     · REGISTRADO (5) -> cualquier persona registrada en la web.
 *
 * - "rol" es el nombre corto que se muestra en las vistas (getRol()).
 */
public enum RolUsuario {

    ADMIN("admin", 0),
    MANAGER("manager", 1),
    FILTER("filter", 2),
    POSTER("poster", 3),
    HERMANO("hermano", 4),
    REGISTRADO("registrado", 5);

    private final String rol;
    private final int nivel;

    RolUsuario(String rol, int nivel) {
        this.rol = rol;
        this.nivel = nivel;
    }

    public String getRol() {
        return rol;
    }

    public int getNivel() {
        return nivel;
    }

    /**
     * Método que servirá para saber si los permisos de un usuario están dentro del otro, es decir, sirve para que la jerarquía
     * de usuarios funcione, sabiendo que mientras menor sea el rol asociado al usuario mayor será su responsabilidad
     * - Ejemplo: MANAGER.incluye(POSTER) es true (1 <= 3): un manager puede hacer todo lo que hace un poster.
     *            POSTER.incluye(MANAGER) es false (3 <= 1 no se cumple).
     */
    public boolean incluye(RolUsuario otro) {
        return this.nivel <= otro.nivel;
    }
}

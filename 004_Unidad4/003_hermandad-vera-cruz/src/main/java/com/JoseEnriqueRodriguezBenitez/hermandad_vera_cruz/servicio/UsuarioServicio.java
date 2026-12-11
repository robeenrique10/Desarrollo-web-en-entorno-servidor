package com.JoseEnriqueRodriguezBenitez.hermandad_vera_cruz.servicio;

import com.JoseEnriqueRodriguezBenitez.hermandad_vera_cruz.dto.formulario.UsuarioEdicionFormulario;
import com.JoseEnriqueRodriguezBenitez.hermandad_vera_cruz.dto.formulario.UsuarioRegistroFormulario;
import com.JoseEnriqueRodriguezBenitez.hermandad_vera_cruz.dto.listadodto.PersonaListadoDto;
import com.JoseEnriqueRodriguezBenitez.hermandad_vera_cruz.dto.listadodto.UsuarioListadoDto;
import com.JoseEnriqueRodriguezBenitez.hermandad_vera_cruz.excepcion.RecursoNoEncontradoException;
import com.JoseEnriqueRodriguezBenitez.hermandad_vera_cruz.excepcion.ReglaNegocioException;
import com.JoseEnriqueRodriguezBenitez.hermandad_vera_cruz.modelo.Persona;
import com.JoseEnriqueRodriguezBenitez.hermandad_vera_cruz.modelo.RolUsuario;
import com.JoseEnriqueRodriguezBenitez.hermandad_vera_cruz.modelo.Usuario;
import com.JoseEnriqueRodriguezBenitez.hermandad_vera_cruz.repositorio.PersonaRepositorio;
import com.JoseEnriqueRodriguezBenitez.hermandad_vera_cruz.repositorio.UsuarioRepositorio;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.text.Normalizer;
import java.time.format.DateTimeFormatter;
import java.util.Arrays;
import java.util.List;
import java.util.Set;

/**
 *
 * - El servicio es el paso intermedio entre el controlador yel repositorio, es decir, la lógica de negocio.
 *
 * - registrar(): utiliza el objeto Persona, si está creado con anterioridad, si no, lo crea. Una vez obtenido el
 * objeto Persona, utilizará los datos que tiene de la persona, para crear el nombre de usuario que tendrá el formato
 * primera letra de tu nombre, 3 primeras letras del primer apellido, 3 primeras letras del segundo apellido y
 * 3 o 4 números seguido, dependiendo plenamente si el usuario tiene o no tiene dni, en el caso de tener registrado el
 * dni o registrarlo en ese momento, se complementará el nombre de usuario con los 3 primeros números del dni o en el
 * caso de no tener dni, 4 números los cuales serán día y mes de su fecha de nacimiento. Por ejemplo:
 * Nombre Completo: Amapola García Pérez
 * Dni: 85694328B
 * Fecha Nacimiento:17/08/2001
 * En este caso el nombre de usuario de esta persona será agarper856 o en el caso de no contar con dni agarper1708.
 * Antes de crear un nuevo usuario buscará que no haya otro usuario con ese mismo nombre de usuario, ya que este deberá
 * ser único, en el caso de que coincidan, se le añadirá un 2 a la parte final.
 *
 * - eliminar(): usa flush() para que el error de integridad salte aquí (409).
 *
 * - La contraseña será el mismo valor que el nombre de usuario.
 *   Por eso registrar() no usa la contraseña escrita en el formulario (contrasena/confirmarContrasena):
 *   solo se valida que coincidan. Se guarda sin cifrar.
 *
 * - Usuarios y personas: este servicio maneja las dos tablas a la vez porque un usuario siempre va unido a su
 *   persona (ver la entidad Usuario).
 *
 * [CHECKLIST DE DEPURACIÓN — Servicio]  (marcar con [x] solo lo que se haya ejecutado y observado)
 * [ ] Breakpoint en registrar(): en la consola SQL se inserta primero la persona y después el usuario con el mismo
 *     id (@MapsId).
 * [ ] Registrar con el DNI de una persona que ya existe (un invitado) reutiliza esa persona y no la duplica.
 * [ ] El nombre de usuario generado sigue el formato esperado (por ejemplo agarper856) y, si ya existe, añade un número.
 * [ ] Breakpoint en obtenerParaEditar(): getPersona() se lee dentro de la transacción sin LazyInitializationException.
 * [ ] actualizar() con el correo o el DNI de otro usuario lanza ReglaNegocioException y no se ejecuta ningún UPDATE.
 * - Patrón aplicado: capa de Servicio + inyección por constructor + SRP.
 */
@Service
@Transactional(readOnly = true)
public class UsuarioServicio {

    /**
     * Palabras que se saltan al generar el nombre de usuario, para que "María del Carmen López de la Rosa" use
     * los apellidos de verdad y no "del" o "la".
     */
    private static final Set<String> PARTICULAS = Set.of("de", "del", "la", "las", "los", "y", "e");

    private final UsuarioRepositorio usuarioRepositorio;
    private final PersonaRepositorio personaRepositorio;

    public UsuarioServicio(UsuarioRepositorio usuarioRepositorio,
                           PersonaRepositorio personaRepositorio) {
        this.usuarioRepositorio = usuarioRepositorio;
        this.personaRepositorio = personaRepositorio;
    }

    /**
     * Listado paginado de usuarios con búsqueda libre por nombre, nombre de usuario, correo o DNI.
     * El texto null se convierte en "" para que la consulta nunca reciba null.
     */
    public Page<UsuarioListadoDto> listar(String texto, Pageable pageable) {
        String busqueda = texto == null ? "" : texto.trim();
        return usuarioRepositorio.buscarUsuarioPorNombre(busqueda, pageable);
    }

    /**
     * Todos los usuarios sin paginar, para los <select> de autor (noticias) y de usuario (solicitudes).
     */
    public List<UsuarioListadoDto> listarParaSelector() {
        return usuarioRepositorio.listarParaSelector();
    }

    /**
     * Listado de todas las personas (tengan usuario o no), filtrado por nombre o DNI.
     */
    public Page<PersonaListadoDto> listarPersonas(String texto, Pageable pageable) {
        String busqueda = texto == null ? "" : texto.trim();
        return personaRepositorio.buscarPersonaPorNombre(busqueda, pageable);
    }

    /**
     * Datos completos de un usuario para su ficha. La consulta ya devuelve el DTO (con join a persona), así que no
     * se carga ninguna entidad. Si no existe -> 404.
     */
    public UsuarioListadoDto obtenerDetalle(Long id) {
        return usuarioRepositorio.buscarDetalle(id)
                .orElseThrow(() -> new RecursoNoEncontradoException("No existe el usuario con id " + id));
    }

    /**
     * Rellena el formulario de edición con los datos de la persona y del usuario juntos.
     */
    public UsuarioEdicionFormulario obtenerParaEditar(Long id) {
        Usuario usuario = buscar(id);
        Persona persona = usuario.getPersona();
        UsuarioEdicionFormulario formulario = new UsuarioEdicionFormulario();
        formulario.setNombreCompleto(persona.getNombreCompleto());
        formulario.setDni(persona.getDni());
        formulario.setFechaNacimiento(persona.getFechaNacimiento());
        formulario.setEmail(usuario.getEmail());
        formulario.setTelefono(usuario.getTelefono());
        formulario.setNumeroHermano(usuario.getNumeroHermano());
        formulario.setRolUsuario(usuario.getRolUsuario());
        return formulario;
    }

    /**
     * Actualiza los datos de la persona y del usuario. Comprueba que el correo, el DNI y el número de
     * hermano no los tenga ya otra persona/usuario (excluyendo al propio usuario que se edita).
     * - Los métodos ...AndIdNot excluyen al propio usuario: si guarda sin cambiar su correo, no debe chocar consigo mismo.
     * - El correo se guarda en minúsculas para que "Ana@Ejemplo.com" y "ana@ejemplo.com" no cuenten como distintos.
     * - Cada error lleva el nombre de su campo, para que salga debajo del input correspondiente.
     * - El nombre de usuario no se cambia aunque cambie el nombre completo: es el identificador para entrar.
     */
    @Transactional
    public void actualizar(Long id, UsuarioEdicionFormulario formulario) {
        Usuario usuario = buscar(id);
        String email = formulario.getEmail().trim().toLowerCase();
        String dni = normalizarDni(formulario.getDni());

        if (usuarioRepositorio.existsByEmailIgnoreCaseAndIdNot(email, id)) {
            throw new ReglaNegocioException("email", "Ya existe otro usuario con ese correo");
        }
        if (dni != null && personaRepositorio.findByDni(dni)
                .filter(p -> !p.getId().equals(id)).isPresent()) {
            throw new ReglaNegocioException("dni", "Ya existe otra persona con ese DNI");
        }
        if (formulario.getNumeroHermano() != null
                && usuarioRepositorio.existsByNumeroHermanoAndIdNot(formulario.getNumeroHermano(), id)) {
            throw new ReglaNegocioException("numeroHermano", "Ese número de hermano ya está asignado");
        }

        Persona persona = usuario.getPersona();
        persona.setNombreCompleto(formulario.getNombreCompleto().trim());
        persona.setDni(dni);
        persona.setFechaNacimiento(formulario.getFechaNacimiento());

        usuario.setEmail(email);
        usuario.setTelefono(normalizarTexto(formulario.getTelefono()));
        usuario.setNumeroHermano(formulario.getNumeroHermano());
        usuario.setRolUsuario(formulario.getRolUsuario());
    }

    /**
     * Busca el usuario o lanza RecursoNoEncontradoException (-> página 404).
     */
    private Usuario buscar(Long id) {
        return usuarioRepositorio.findById(id)
                .orElseThrow(() -> new RecursoNoEncontradoException("No existe el usuario con id " + id));
    }

    /**
     * Da de alta un usuario nuevo (rol REGISTRADO) y devuelve su id.
     * - Si ya existe una persona con ese DNI (por ejemplo, alguien que fue invitado a un evento), se reutiliza y se
     *   le crea el usuario; así no se duplica la persona. Si esa persona ya tenía usuario -> error en "dni".
     * - Si no existe, se crea la persona primero y después el usuario, que toma su mismo id (@MapsId).
     * - El nombre de usuario se genera automáticamente (generarNombreUsuario) y la contraseña inicial es ese mismo
     *   nombre de usuario (ver [PENDIENTE] en el Javadoc de la clase).
     */
    @Transactional
    public Long registrar(UsuarioRegistroFormulario formulario) {
        String dni = normalizarDni(formulario.getDni());
        String email = formulario.getEmail().trim().toLowerCase();

        if (usuarioRepositorio.existsByEmailIgnoreCase(email)) {
            throw new ReglaNegocioException("email", "Ya existe un usuario con ese correo");
        }

        Persona persona = dni == null ? null : personaRepositorio.findByDni(dni).orElse(null);

        if (persona == null) {
            persona = new Persona();
            persona.setDni(dni);
            persona.setNombreCompleto(formulario.getNombreCompleto().trim());
            persona.setFechaNacimiento(formulario.getFechaNacimiento());
            persona = personaRepositorio.save(persona);
        } else if (usuarioRepositorio.existsById(persona.getId())) {
            throw new ReglaNegocioException("dni", "Esa persona ya tiene un usuario");
        }

        Usuario usuario = new Usuario();
        usuario.setPersona(persona);
        usuario.setNombreUsuario(generarNombreUsuario(persona));
        usuario.setEmail(email);
        usuario.setTelefono(normalizarTexto(formulario.getTelefono()));
        usuario.setPassword(generarNombreUsuario(persona));
        usuario.setRolUsuario(RolUsuario.REGISTRADO);

        return usuarioRepositorio.save(usuario).getId();
    }

    /**
     * Borra el usuario (la persona se queda). Si el usuario tiene solicitudes o noticias, la BD rechaza el borrado por
     * clave foránea: flush() hace que el error salte aquí y el manejador global muestre la página 409.
     * Nota: de momento ningún controlador llama a este método (no hay botón de eliminar usuario).
     */
    @Transactional
    public void eliminar(Long id) {
        Usuario usuario = buscar(id);
        usuarioRepositorio.delete(usuario);
        usuarioRepositorio.flush();
    }

    /**
     * DNI vacío -> null; si no, sin espacios y en mayúsculas (mismo criterio que en SolicitudServicio).
     */
    private String normalizarDni(String dni) {
        if (dni == null || dni.isBlank()) {
            return null;
        }
        return dni.replaceAll("\\s", "").toUpperCase();
    }

    /**
     * Texto opcional (teléfono): vacío -> null.
     */
    private String normalizarTexto(String texto) {
        return (texto == null || texto.isBlank()) ? null : texto.trim();
    }

    /**
     * Genera el nombre de usuario con el formato explicado en el Javadoc de la clase:
     * inicial del nombre + 3 letras del 1er apellido + 3 del 2º + (3 primeros números del DNI o ddMM del nacimiento).
     * - Primero quita tildes y signos y descarta las partículas ("de", "la"...).
     * - Los apellidos son las dos últimas palabras; así funciona también con nombres compuestos ("José Manuel ...").
     * - Con una sola palabra no hay apellidos y con dos solo hay primer apellido.
     * - Al final hacerUnico() añade un número si el nombre ya existe.
     */
    private String generarNombreUsuario(Persona persona) {
        List<String> palabras = Arrays.stream(quitarTildes(persona.getNombreCompleto()).split("\\s+"))
                .filter(p -> !p.isBlank() && !PARTICULAS.contains(p))
                .toList();

        if (palabras.isEmpty()) {
            throw new ReglaNegocioException("nombreCompleto",
                    "El nombre completo debe contener letras");
        }

        String apellido1 = "";
        String apellido2 = "";
        if (palabras.size() >= 3) {
            apellido1 = palabras.get(palabras.size() - 2);
            apellido2 = palabras.get(palabras.size() - 1);
        } else if (palabras.size() == 2) {
            apellido1 = palabras.get(1);
        }

        String sufijo;
        if (persona.getDni() != null) {
            String digitos = persona.getDni().replaceAll("\\D", "");
            sufijo = digitos.substring(0, Math.min(3, digitos.length()));
        } else {
            sufijo = persona.getFechaNacimiento().format(DateTimeFormatter.ofPattern("ddMM"));
        }

        String base = palabras.get(0).substring(0, 1) + prefijo(apellido1) + prefijo(apellido2) + sufijo;
        return hacerUnico(base);
    }

    /**
     * Las 3 primeras letras (o menos si la palabra es más corta, por ejemplo "Gil" o "Ra").
     */
    private String prefijo(String texto) {
        return texto.substring(0, Math.min(3, texto.length()));
    }

    /**
     * "Ibáñez Peña" -> "ibanez pena".
     * Normalizer NFD separa cada letra de su tilde ("á" -> "a" + tilde), \p{M} borra las tildes sueltas y después
     * todo lo que no sea una letra a-z se cambia por un espacio.
     */
    private String quitarTildes(String texto) {
        return Normalizer.normalize(texto, Normalizer.Form.NFD)
                .replaceAll("\\p{M}", "")
                .toLowerCase()
                .replaceAll("[^a-z\\s]", " ");
    }

    /**
     * Si el nombre ya existe prueba base2, base3... hasta encontrar uno libre (nombreUsuario es único en la BD).
     */
    private String hacerUnico(String base) {
        String candidato = base;
        int n = 2;
        while (usuarioRepositorio.existsByNombreUsuarioIgnoreCase(candidato)) {
            candidato = base + n++;
        }
        return candidato;
    }
}
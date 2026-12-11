package com.JoseEnriqueRodriguezBenitez.hermandad_vera_cruz.config;

import com.JoseEnriqueRodriguezBenitez.hermandad_vera_cruz.modelo.*;
import com.JoseEnriqueRodriguezBenitez.hermandad_vera_cruz.repositorio.*;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/**
 * Carga inicial de datos de la Hermandad de la Santa Vera+Cruz de Albaida del Aljarafe.
 *
 * - Se ejecuta al arrancar la aplicación (CommandLineRunner) para que las vistas no aparezcan vacías.
 *
 * - Como el application.properties usa ddl-auto=update, los datos se conservan entre reinicios; por eso, si ya hay
 *   usuarios en la base de datos, no se vuelve a cargar nada y así se evitan duplicados (email, dni, títulos...).
 *
 * - Hay dos cargas:
 *     · cargarDatosBase(): los datos originales, solo si no hay ningún usuario.
 *     · cargarDatosAmpliados(): más usuarios, eventos y noticias para que se vea la paginación (de 10 en 10).
 *       Se comprueba aparte, buscando el correo de su primer usuario (MARCA_CARGA_AMPLIADA), para que también se
 *       cargue en una base de datos que ya tenía los datos base, y no se repita en los siguientes reinicios.
 *
 * - Orden de carga: personas -> usuarios -> eventos -> solicitudes -> noticias, ya que cada una depende de la anterior.
 *
 * - Las contraseñas siguen el mismo criterio que el registro del UsuarioServicio: la contraseña inicial es el
 *   propio nombre de usuario.
 *
 * [CHECKLIST DE DEPURACIÓN — Precarga inicial]  (marcar con [x] solo lo que se haya ejecutado y observado)
 * [ ] Arrancar contra la BD vacía: Hibernate crea las tablas (ddl-auto=update) y se cargan los datos semilla.
 * [ ] Reiniciar la aplicación: usuarioRepositorio.count() > 0, no se repite la carga base y no hay duplicados.
 * [ ] La carga ampliada no se repite (ya existe el correo MARCA_CARGA_AMPLIADA).
 * [ ] Los datos creados o editados desde la web siguen ahí tras reiniciar.
 */
@Component
@RequiredArgsConstructor
public class CargaInicial implements CommandLineRunner {

    private final PersonaRepositorio personaRepositorio;
    private final UsuarioRepositorio usuarioRepositorio;
    private final EventoRepositorio eventoRepositorio;
    private final SolicitudRepositorio solicitudRepositorio;
    private final NoticiaRepositorio noticiaRepositorio;

    /**
     * Correo del primer usuario de la carga ampliada: si ya existe, esa carga ya se hizo y no se repite.
     */
    private static final String MARCA_CARGA_AMPLIADA = "rmorenogil@ejemplo.com";

    @Override
    /**
     * Método de CommandLineRunner: Spring lo llama una vez al terminar de arrancar.
     * @Transactional: toda la carga va en una transacción; si algo falla, no queda nada a medias en la BD.
     */
    @Transactional
    public void run(String... args) {
        // Carga base: solo con la base de datos vacía
        if (usuarioRepositorio.count() == 0) {
            cargarDatosBase();
        }
        // Carga ampliada (más usuarios, eventos y noticias para que se vea la paginación).
        // Tiene su propia comprobación para que también llegue a bases de datos que ya tenían la carga base.
        if (!usuarioRepositorio.existsByEmailIgnoreCase(MARCA_CARGA_AMPLIADA)) {
            cargarDatosAmpliados();
        }
    }

    /**
     * Datos originales: 9 usuarios con todos los roles, 4 invitados sin usuario (uno menor sin DNI), 7 eventos,
     * 11 solicitudes en los tres estados y 6 noticias en los tres estados.
     */
    private void cargarDatosBase() {
        // ------------------------------------------------------------------ USUARIOS (con su persona)
        Usuario admin = crearUsuario("Antonio Pérez Romero", "28745123E", LocalDate.of(1968, 4, 12),
                "aperezromero", "hermano.mayor@veracruzalbaida.es", "600111222", 1, RolUsuario.ADMIN);
        Usuario manager = crearUsuario("María del Carmen López Ruiz", "30214587Q", LocalDate.of(1975, 9, 3),
                "mlopezruiz", "secretaria@veracruzalbaida.es", "600222333", 15, RolUsuario.MANAGER);
        Usuario filter = crearUsuario("Manuel Jesús Sánchez Gómez", "47852369H", LocalDate.of(1982, 1, 28),
                "msanchezgomez", "mayordomia@veracruzalbaida.es", "600333444", 42, RolUsuario.FILTER);
        Usuario poster = crearUsuario("Rocío Fernández Moreno", "52147896L", LocalDate.of(1994, 6, 17),
                "rfernandezmoreno", "comunicacion@veracruzalbaida.es", "600444555", 87, RolUsuario.POSTER);
        Usuario hermano1 = crearUsuario("Francisco Javier Ortega Díaz", "29874512L", LocalDate.of(1979, 11, 5),
                "fortegadiaz", "fjortega@ejemplo.com", "611222333", 103, RolUsuario.HERMANO);
        Usuario hermano2 = crearUsuario("Lucía Martín Castro", "77845123J", LocalDate.of(2001, 3, 21),
                "lmartincastro", "lucia.martin@ejemplo.com", "622333444", 215, RolUsuario.HERMANO);
        Usuario hermano3 = crearUsuario("José Manuel Rodríguez Vega", "48521479N", LocalDate.of(1988, 8, 14),
                "jrodriguezvega", "jmrodriguez@ejemplo.com", null, 178, RolUsuario.HERMANO);
        Usuario registrado1 = crearUsuario("Ana Isabel Torres Navarro", "53214785F", LocalDate.of(1997, 12, 2),
                "atorresnavarro", "anaisabel.torres@ejemplo.com", "633444555", null, RolUsuario.REGISTRADO);
        Usuario registrado2 = crearUsuario("Pablo Ramírez Delgado", "28963147Y", LocalDate.of(2004, 5, 30),
                "pramirezdelgado", "pablo.ramirez@ejemplo.com", null, null, RolUsuario.REGISTRADO);

        // ------------------------------------------------------------------ PERSONAS SIN USUARIO (invitados)
        Persona invitada1 = crearPersona("Carmen Ruiz Benítez", "49875214J", LocalDate.of(1950, 2, 9));
        Persona invitado2 = crearPersona("Alejandro Ortega Martín", null, LocalDate.of(2015, 7, 23));
        Persona invitada3 = crearPersona("Isabel Romero Pérez", "30587412B", LocalDate.of(1972, 10, 11));
        Persona invitado4 = crearPersona("Daniel Torres Navarro", "54123698Y", LocalDate.of(1999, 4, 4));

        // ------------------------------------------------------------------ EVENTOS
        Evento exaltacion = crearEvento(
                "Función Solemne a la Exaltación de la Santa Cruz",
                "Fiesta litúrgica de nuestra Hermandad",
                "Con motivo de la festividad de la Exaltación de la Santa Cruz, la Hermandad celebró Función "
                        + "Solemne en la Parroquia de Albaida del Aljarafe, presidida por la Santa Vera+Cruz. "
                        + "Al término de la misma tuvo lugar la jura de reglas de los nuevos hermanos.",
                LocalDateTime.of(2026, 9, 14, 20, 30), LocalDateTime.of(2026, 9, 14, 22, 0),
                LocalDateTime.of(2026, 8, 25, 9, 0), LocalDateTime.of(2026, 9, 12, 23, 59),
                200, EstadoEvento.PUBLICADO, List.of(Tema.CULTOS), Set.of(admin, manager));

        Evento convivenciaNavidad = crearEvento(
                "Convivencia de Navidad de la Hermandad",
                "Comida de hermandad en la Casa Hermandad",
                "Como cada año, celebramos la Navidad en familia. Tras la misa de hermandad compartiremos una "
                        + "comida en la Casa Hermandad. Los hermanos pueden apuntarse con sus invitados hasta "
                        + "completar el aforo. El donativo se destinará a la Bolsa de Caridad.",
                LocalDateTime.of(2026, 12, 19, 14, 0), LocalDateTime.of(2026, 12, 19, 19, 0),
                LocalDateTime.of(2026, 11, 25, 9, 0), LocalDateTime.of(2026, 12, 16, 23, 59),
                120, EstadoEvento.PUBLICADO, List.of(Tema.CONVIVENCIA, Tema.VIDA_HERMANDAD), Set.of(manager));

        Evento zambomba = crearEvento(
                "Zambomba flamenca del Grupo Joven",
                "Villancicos, dulces navideños y belén",
                "El Grupo Joven organiza su tradicional zambomba en el patio de la Casa Hermandad, con "
                        + "villancicos populares, chocolate con churros y la inauguración del belén montado por "
                        + "los jóvenes. Lo recaudado irá destinado a la campaña de juguetes de Reyes.",
                LocalDateTime.of(2026, 12, 27, 18, 0), LocalDateTime.of(2026, 12, 27, 22, 30),
                LocalDateTime.of(2026, 12, 1, 9, 0), LocalDateTime.of(2026, 12, 24, 14, 0),
                80, EstadoEvento.PUBLICADO, List.of(Tema.GRUPO_JOVEN, Tema.FESTEJOS, Tema.CARIDAD),
                Set.of(manager, poster));

        Evento rutaSolidaria = crearEvento(
                "Ruta ciclista solidaria por el Aljarafe",
                "Albaida – Olivares – Salteras – Albaida",
                "Ruta en bicicleta de unos 35 km por los caminos del Aljarafe. La inscripción incluye "
                        + "avituallamiento y camiseta conmemorativa. Todo lo recaudado se entregará a Cáritas "
                        + "Parroquial. Los menores deberán ir acompañados de un adulto.",
                LocalDateTime.of(2027, 1, 24, 9, 30), LocalDateTime.of(2027, 1, 24, 14, 0),
                LocalDateTime.of(2026, 12, 1, 9, 0), LocalDateTime.of(2027, 1, 20, 23, 59),
                60, EstadoEvento.PUBLICADO, List.of(Tema.DEPORTE, Tema.CARIDAD), Set.of(filter));

        Evento papeletas = crearEvento(
                "Reparto de papeletas de sitio – Semana Santa 2027",
                "Estación de penitencia de la Santa Vera+Cruz",
                "Se comunica a todos los hermanos que el reparto de papeletas de sitio para la estación de "
                        + "penitencia se realizará en la Casa Hermandad en horario de tarde. Es imprescindible "
                        + "estar al corriente de pago de las cuotas. Los cirios, cruces de penitencia e insignias "
                        + "se asignarán por orden de antigüedad.",
                LocalDateTime.of(2027, 3, 1, 19, 0), LocalDateTime.of(2027, 3, 12, 21, 30),
                LocalDateTime.of(2027, 2, 15, 9, 0), LocalDateTime.of(2027, 3, 12, 21, 30),
                400, EstadoEvento.PUBLICADO, List.of(Tema.SECRETARIA, Tema.PROCESION), Set.of(admin, manager));

        crearEvento(
                "Cabildo General Ordinario de Cuentas",
                "Aprobación de cuentas y presupuesto",
                "Se convoca a los hermanos mayores de edad y con al menos un año de antigüedad al Cabildo "
                        + "General Ordinario de Cuentas, con el siguiente orden del día: lectura del acta anterior, "
                        + "estado de cuentas del ejercicio, presupuesto del próximo ejercicio y ruegos y preguntas.",
                LocalDateTime.of(2027, 2, 5, 20, 30), LocalDateTime.of(2027, 2, 5, 22, 30),
                LocalDateTime.of(2027, 1, 15, 9, 0), LocalDateTime.of(2027, 2, 4, 23, 59),
                null, EstadoEvento.BORRADOR, List.of(Tema.CABILDOS), Set.of(admin));

        crearEvento(
                "Cruz de Mayo 2027",
                "Fiesta de la Invención de la Santa Cruz",
                "Con motivo de la festividad de la Invención de la Santa Cruz, la Hermandad montará su "
                        + "tradicional Cruz de Mayo con ambigú, música en directo y actividades para los más "
                        + "pequeños. Programa pendiente de confirmar.",
                LocalDateTime.of(2027, 5, 1, 20, 0), LocalDateTime.of(2027, 5, 3, 23, 59),
                LocalDateTime.of(2027, 4, 1, 9, 0), LocalDateTime.of(2027, 4, 28, 23, 59),
                300, EstadoEvento.BORRADOR, List.of(Tema.FESTEJOS, Tema.MUSICA), Set.of(manager, poster));

        // ------------------------------------------------------------------ SOLICITUDES DE INSCRIPCIÓN
        crearSolicitud(hermano1, exaltacion, EstadoSolicitud.ACEPTADA, List.of(invitada1.getId()));
        crearSolicitud(hermano2, exaltacion, EstadoSolicitud.ACEPTADA, List.of());

        crearSolicitud(hermano1, convivenciaNavidad, EstadoSolicitud.ACEPTADA,
                List.of(invitada1.getId(), invitado2.getId()));
        crearSolicitud(hermano3, convivenciaNavidad, EstadoSolicitud.PENDIENTE, List.of(invitada3.getId()));
        crearSolicitud(registrado1, convivenciaNavidad, EstadoSolicitud.PENDIENTE, List.of(invitado4.getId()));
        crearSolicitud(registrado2, convivenciaNavidad, EstadoSolicitud.RECHAZADA, List.of());

        crearSolicitud(hermano2, zambomba, EstadoSolicitud.ACEPTADA, List.of());
        crearSolicitud(registrado2, zambomba, EstadoSolicitud.PENDIENTE, List.of());
        crearSolicitud(poster, zambomba, EstadoSolicitud.ACEPTADA, List.of(invitado2.getId()));

        crearSolicitud(hermano3, rutaSolidaria, EstadoSolicitud.PENDIENTE, List.of());
        crearSolicitud(filter, rutaSolidaria, EstadoSolicitud.ACEPTADA, List.of(invitado4.getId()));

        // ------------------------------------------------------------------ NOTICIAS
        crearNoticia(admin,
                "Nueva Junta de Gobierno para el periodo 2026–2030",
                "Toma de posesión ante el Delegado Diocesano",
                "Tras el Cabildo General de Elecciones, la nueva Junta de Gobierno tomó posesión en la "
                        + "Parroquia. El Hermano Mayor agradeció la confianza depositada por los hermanos y "
                        + "presentó las líneas de trabajo para los próximos años: formación, caridad y juventud.",
                List.of(Tema.CABILDOS, Tema.VIDA_HERMANDAD), EstadoNoticia.PUBLICADO,
                LocalDateTime.of(2026, 6, 20, 12, 0));

        crearNoticia(poster,
                "Crónica de la Función a la Exaltación de la Santa Cruz",
                "Doce nuevos hermanos juraron las reglas",
                "El pasado 14 de septiembre la Hermandad celebró su Función Solemne con una gran asistencia de "
                        + "hermanos y devotos. Al término de la celebración, doce nuevos hermanos realizaron la "
                        + "jura de reglas y recibieron la medalla de la corporación.",
                List.of(Tema.CULTOS, Tema.VIDA_HERMANDAD), EstadoNoticia.PUBLICADO,
                LocalDateTime.of(2026, 9, 16, 10, 0));

        crearNoticia(poster,
                "Campaña de recogida de alimentos de Navidad",
                "La Bolsa de Caridad necesita tu colaboración",
                "Durante todo el mes de diciembre la Casa Hermandad permanecerá abierta por las tardes para "
                        + "recoger alimentos no perecederos y productos de higiene. Todo lo recogido se entregará "
                        + "a las familias del municipio a través de Cáritas Parroquial.",
                List.of(Tema.CARIDAD), EstadoNoticia.PUBLICADO,
                LocalDateTime.of(2026, 12, 1, 9, 0));

        crearNoticia(manager,
                "Restauración de la Cruz de guía",
                "Los trabajos concluirán antes de la Cuaresma",
                "La Junta de Gobierno ha aprobado la restauración de la Cruz de guía de la cofradía, que "
                        + "presentaba desgaste en el dorado y en los remates. Los trabajos se realizarán en un "
                        + "taller sevillano y la pieza será presentada a los hermanos antes de la Cuaresma.",
                List.of(Tema.PATRIMONIO), EstadoNoticia.PUBLICADO,
                LocalDateTime.of(2026, 11, 10, 18, 30));

        crearNoticia(poster,
                "Presentación del cartel de Semana Santa 2027",
                null,
                "Próximamente se dará a conocer el autor y la fecha de presentación del cartel que anunciará "
                        + "la estación de penitencia de la Santa Vera+Cruz en la Semana Santa de 2027.",
                List.of(Tema.CARTELERIA, Tema.PROCESION), EstadoNoticia.BORRADOR, null);

        crearNoticia(manager,
                "Horario de verano de la Secretaría",
                "Atención a los hermanos durante julio y agosto",
                "Durante los meses de verano la Secretaría de la Hermandad atendió a los hermanos únicamente "
                        + "los jueves de 20:00 a 21:30. Desde septiembre se recupera el horario habitual.",
                List.of(Tema.SECRETARIA), EstadoNoticia.ARCHIVADO,
                LocalDateTime.of(2026, 7, 1, 9, 0));
    }

    // ====================================================================== CARGA AMPLIADA

    /**
     * Datos extra para que los listados tengan más de una página (se pagina de 10 en 10):
     * 12 usuarios y 4 personas más, 10 eventos, 12 noticias y algunas solicitudes.
     * Los gestores y autores se toman de los usuarios de la carga base, buscándolos por su nombre.
     */
    private void cargarDatosAmpliados() {
        Usuario admin = buscarUsuario("Antonio Pérez Romero");
        Usuario manager = buscarUsuario("María del Carmen López Ruiz");
        Usuario filter = buscarUsuario("Manuel Jesús Sánchez Gómez");
        Usuario poster = buscarUsuario("Rocío Fernández Moreno");

        // ------------------------------------------------------------------ USUARIOS
        Usuario u1 = crearUsuario("Rafael Moreno Gil", "31245876P", LocalDate.of(1965, 2, 14),
                "rmorenogil", MARCA_CARGA_AMPLIADA, "644111222", 12, RolUsuario.HERMANO);
        Usuario u2 = crearUsuario("Dolores Jiménez Vázquez", "45698712N", LocalDate.of(1958, 7, 30),
                "djimenezvazquez", "dolores.jimenez@ejemplo.com", "644222333", 8, RolUsuario.HERMANO);
        Usuario u3 = crearUsuario("Álvaro Castillo Romero", "28456321P", LocalDate.of(2003, 10, 9),
                "acastilloromero", "alvaro.castillo@ejemplo.com", "644333444", 251, RolUsuario.HERMANO);
        Usuario u4 = crearUsuario("Marta Navarro Ruiz", "52369874R", LocalDate.of(1990, 1, 18),
                "mnavarroruiz", "marta.navarro@ejemplo.com", null, 196, RolUsuario.POSTER);
        Usuario u5 = crearUsuario("Juan Carlos Herrera León", "47125896T", LocalDate.of(1971, 5, 6),
                "jherreraleon", "jc.herrera@ejemplo.com", "644555666", 64, RolUsuario.FILTER);
        Usuario u6 = crearUsuario("Inmaculada Reyes Prieto", "30258741X", LocalDate.of(1984, 12, 8),
                "ireyesprieto", "inma.reyes@ejemplo.com", "644666777", 120, RolUsuario.HERMANO);
        crearUsuario("Sergio Domínguez Cano", "49632587J", LocalDate.of(1999, 9, 25),
                "sdominguezcano", "sergio.dominguez@ejemplo.com", null, null, RolUsuario.REGISTRADO);
        Usuario u8 = crearUsuario("Pilar Guerrero Molina", "53698214E", LocalDate.of(1962, 3, 19),
                "pguerreromolina", "pilar.guerrero@ejemplo.com", "644888999", 23, RolUsuario.HERMANO);
        crearUsuario("Miguel Ángel Rubio Santos", "29147852K", LocalDate.of(1977, 6, 29),
                "mrubiosantos", "miguel.rubio@ejemplo.com", "655111222", 88, RolUsuario.HERMANO);
        crearUsuario("Elena Vargas Ramos", "48756932Z", LocalDate.of(2006, 4, 2),
                "evargasramos", "elena.vargas@ejemplo.com", null, null, RolUsuario.REGISTRADO);
        Usuario u11 = crearUsuario("Fernando Ibáñez Serrano", "77512369T", LocalDate.of(1986, 11, 11),
                "fibanezserrano", "fernando.ibanez@ejemplo.com", "655333444", 142, RolUsuario.HERMANO);
        crearUsuario("Teresa Cabrera Medina", "28637415T", LocalDate.of(1993, 8, 15),
                "tcabreramedina", "teresa.cabrera@ejemplo.com", "655444555", null, RolUsuario.REGISTRADO);

        // ------------------------------------------------------------------ PERSONAS SIN USUARIO (invitados)
        Persona p1 = crearPersona("Hugo Herrera Castillo", null, LocalDate.of(2017, 3, 12));
        Persona p2 = crearPersona("Rosario León Muñoz", "51247896D", LocalDate.of(1948, 1, 6));
        Persona p3 = crearPersona("Andrés Reyes Prieto", "30698521F", LocalDate.of(1981, 7, 22));
        crearPersona("Claudia Moreno Jiménez", null, LocalDate.of(2014, 10, 3));

        // ------------------------------------------------------------------ EVENTOS
        Evento triduo = crearEvento(
                "Solemne Triduo a la Santa Vera+Cruz",
                "Cultos preparatorios de la Cuaresma",
                "La Hermandad celebrará Solemne Triduo en honor a la Santa Vera+Cruz en la Parroquia, con "
                        + "rezo del Santo Rosario, ejercicio del Triduo y Santa Misa con predicación.",
                LocalDateTime.of(2027, 2, 18, 20, 0), LocalDateTime.of(2027, 2, 20, 21, 30),
                LocalDateTime.of(2027, 1, 25, 9, 0), LocalDateTime.of(2027, 2, 17, 23, 59),
                250, EstadoEvento.PUBLICADO, List.of(Tema.CULTOS), Set.of(admin));

        Evento viaCrucis = crearEvento(
                "Vía Crucis por las calles de Albaida",
                "Primer viernes de Cuaresma",
                "Rezo del Vía Crucis presidido por la Santa Vera+Cruz por las calles del casco antiguo. "
                        + "Los hermanos que deseen portar la cruz deberán inscribirse previamente.",
                LocalDateTime.of(2027, 2, 12, 21, 0), LocalDateTime.of(2027, 2, 12, 23, 0),
                LocalDateTime.of(2027, 1, 15, 9, 0), LocalDateTime.of(2027, 2, 10, 23, 59),
                150, EstadoEvento.PUBLICADO, List.of(Tema.CULTOS, Tema.PROCESION), Set.of(admin, manager));

        Evento concierto = crearEvento(
                "Concierto de marchas procesionales",
                "Banda de Música de Albaida del Aljarafe",
                "Concierto de marchas procesionales en la plaza de la Iglesia, con estreno de una marcha "
                        + "dedicada a la Santa Vera+Cruz. La entrada es libre hasta completar el aforo.",
                LocalDateTime.of(2027, 3, 6, 20, 30), LocalDateTime.of(2027, 3, 6, 22, 30),
                LocalDateTime.of(2027, 2, 1, 9, 0), LocalDateTime.of(2027, 3, 5, 23, 59),
                300, EstadoEvento.PUBLICADO, List.of(Tema.MUSICA), Set.of(poster));

        Evento recogidaJuguetes = crearEvento(
                "Recogida solidaria de juguetes de Reyes",
                "Campaña del Grupo Joven",
                "El Grupo Joven recogerá juguetes nuevos o en buen estado en la Casa Hermandad para "
                        + "repartirlos entre las familias del municipio el día de Reyes.",
                LocalDateTime.of(2027, 1, 3, 10, 0), LocalDateTime.of(2027, 1, 5, 14, 0),
                LocalDateTime.of(2026, 12, 1, 9, 0), LocalDateTime.of(2027, 1, 2, 23, 59),
                null, EstadoEvento.PUBLICADO, List.of(Tema.GRUPO_JOVEN, Tema.CARIDAD), Set.of(manager));

        crearEvento(
                "Curso de formación cofrade",
                "Historia, liturgia y vida de hermandad",
                "Ciclo de cuatro sesiones dirigido a nuevos hermanos y a todo aquel que quiera profundizar "
                        + "en la historia de la Hermandad, la liturgia y el sentido de la estación de penitencia.",
                LocalDateTime.of(2027, 1, 14, 20, 0), LocalDateTime.of(2027, 2, 4, 21, 30),
                LocalDateTime.of(2026, 12, 10, 9, 0), LocalDateTime.of(2027, 1, 12, 23, 59),
                40, EstadoEvento.PUBLICADO, List.of(Tema.FORMACION), Set.of(filter));

        crearEvento(
                "Visita guiada al archivo de la Hermandad",
                "Documentos y enseres históricos",
                "Visita guiada por el archivo histórico, donde se mostrarán las reglas fundacionales, "
                        + "libros de actas antiguos y enseres restaurados recientemente.",
                LocalDateTime.of(2027, 4, 10, 11, 0), LocalDateTime.of(2027, 4, 10, 13, 0),
                LocalDateTime.of(2027, 3, 20, 9, 0), LocalDateTime.of(2027, 4, 8, 23, 59),
                25, EstadoEvento.BORRADOR, List.of(Tema.HISTORIA, Tema.PATRIMONIO), Set.of(manager));

        crearEvento(
                "Torneo benéfico de pádel",
                "A beneficio de la Bolsa de Caridad",
                "Torneo de pádel por parejas en el polideportivo municipal. La inscripción por pareja se "
                        + "destinará íntegramente a la Bolsa de Caridad de la Hermandad.",
                LocalDateTime.of(2027, 5, 22, 9, 0), LocalDateTime.of(2027, 5, 23, 14, 0),
                LocalDateTime.of(2027, 4, 20, 9, 0), LocalDateTime.of(2027, 5, 18, 23, 59),
                64, EstadoEvento.BORRADOR, List.of(Tema.DEPORTE, Tema.CARIDAD), Set.of(filter));

        crearEvento(
                "Convivencia de hermanos en El Rocío",
                "Peregrinación y misa en la aldea",
                "Convivencia de un día en la aldea de El Rocío con misa ante la Virgen, almuerzo de "
                        + "hermandad y regreso por la tarde. El autobús sale desde la Casa Hermandad.",
                LocalDateTime.of(2026, 10, 17, 8, 0), LocalDateTime.of(2026, 10, 17, 20, 0),
                LocalDateTime.of(2026, 9, 20, 9, 0), LocalDateTime.of(2026, 10, 14, 23, 59),
                55, EstadoEvento.PUBLICADO, List.of(Tema.CONVIVENCIA), Set.of(manager));

        crearEvento(
                "Besapié a la Santa Vera+Cruz",
                "Tras la Función de Exaltación",
                "La Santa Vera+Cruz quedó expuesta en devoto besapié durante toda la jornada, con turnos "
                        + "de vela de los hermanos y del Grupo Joven.",
                LocalDateTime.of(2026, 9, 15, 10, 0), LocalDateTime.of(2026, 9, 15, 21, 0),
                LocalDateTime.of(2026, 8, 25, 9, 0), LocalDateTime.of(2026, 9, 13, 23, 59),
                null, EstadoEvento.PUBLICADO, List.of(Tema.CULTOS, Tema.VIDA_HERMANDAD), Set.of(admin));

        crearEvento(
                "Presentación del nuevo paso de la cofradía",
                "Proyecto de talla y dorado",
                "Presentación a los hermanos del proyecto del nuevo paso, con la maqueta, los diseños y el "
                        + "plan de financiación. Pendiente de aprobación en Cabildo.",
                LocalDateTime.of(2027, 6, 12, 20, 30), LocalDateTime.of(2027, 6, 12, 22, 0),
                LocalDateTime.of(2027, 5, 20, 9, 0), LocalDateTime.of(2027, 6, 10, 23, 59),
                200, EstadoEvento.BORRADOR, List.of(Tema.PATRIMONIO, Tema.CABILDOS), Set.of(admin, manager));

        // ------------------------------------------------------------------ SOLICITUDES
        crearSolicitud(u1, triduo, EstadoSolicitud.ACEPTADA, List.of(p2.getId()));
        crearSolicitud(u2, triduo, EstadoSolicitud.PENDIENTE, List.of());
        crearSolicitud(u3, viaCrucis, EstadoSolicitud.PENDIENTE, List.of());
        crearSolicitud(u5, concierto, EstadoSolicitud.ACEPTADA, List.of(p1.getId()));
        crearSolicitud(u6, concierto, EstadoSolicitud.PENDIENTE, List.of(p3.getId()));
        crearSolicitud(u8, recogidaJuguetes, EstadoSolicitud.ACEPTADA, List.of());
        crearSolicitud(u11, recogidaJuguetes, EstadoSolicitud.RECHAZADA, List.of());

        // ------------------------------------------------------------------ NOTICIAS
        crearNoticia(poster, "Abierto el plazo de inscripción para el Vía Crucis",
                "Los hermanos podrán portar la Santa Vera+Cruz",
                "Desde el 15 de enero los hermanos interesados en portar la cruz durante el Vía Crucis "
                        + "pueden inscribirse en la Secretaría o a través de la web.",
                List.of(Tema.CULTOS, Tema.SECRETARIA), EstadoNoticia.PUBLICADO, LocalDateTime.of(2026, 12, 9, 10, 0));

        crearNoticia(u4, "El Grupo Joven monta el belén de la Casa Hermandad",
                "Podrá visitarse hasta el 6 de enero",
                "Un año más los jóvenes de la Hermandad han montado el belén, que este año incluye una "
                        + "recreación de la plaza de Albaida. Se puede visitar por las tardes.",
                List.of(Tema.GRUPO_JOVEN, Tema.VIDA_HERMANDAD), EstadoNoticia.PUBLICADO,
                LocalDateTime.of(2026, 12, 8, 18, 0));

        crearNoticia(manager, "Cuotas de hermano para el año 2027",
                "Se mantienen las cuotas del año anterior",
                "La Junta de Gobierno informa de que las cuotas de hermano para 2027 no sufrirán cambios. "
                        + "Se recuerda la posibilidad de domiciliar el pago.",
                List.of(Tema.SECRETARIA), EstadoNoticia.PUBLICADO, LocalDateTime.of(2026, 12, 5, 12, 0));

        crearNoticia(poster, "Éxito de la convivencia en El Rocío",
                "Más de cincuenta hermanos peregrinaron a la aldea",
                "La convivencia celebrada en octubre reunió a hermanos de todas las edades, que compartieron "
                        + "misa ante la Virgen y almuerzo de hermandad.",
                List.of(Tema.CONVIVENCIA), EstadoNoticia.PUBLICADO, LocalDateTime.of(2026, 10, 19, 9, 30));

        crearNoticia(u4, "Nueva marcha dedicada a la Santa Vera+Cruz",
                "Se estrenará en el concierto de marzo",
                "El director de la Banda de Música de Albaida ha compuesto una marcha procesional dedicada "
                        + "a nuestra Hermandad, que se estrenará en el concierto de Cuaresma.",
                List.of(Tema.MUSICA), EstadoNoticia.PUBLICADO, LocalDateTime.of(2026, 11, 22, 17, 0));

        crearNoticia(admin, "Convocatoria de Cabildo General de Cuentas",
                null,
                "Se convoca a los hermanos al Cabildo General Ordinario de Cuentas que se celebrará en "
                        + "febrero. El orden del día se publicará con antelación.",
                List.of(Tema.CABILDOS), EstadoNoticia.BORRADOR, null);

        crearNoticia(manager, "Donación de un manto bordado",
                "Una familia de hermanos cede una pieza del siglo XIX",
                "La Hermandad ha recibido la donación de un manto bordado en oro que será restaurado y "
                        + "pasará a formar parte del patrimonio de la corporación.",
                List.of(Tema.PATRIMONIO, Tema.HISTORIA), EstadoNoticia.PUBLICADO,
                LocalDateTime.of(2026, 11, 3, 11, 0));

        crearNoticia(poster, "Fotografías de la Función de Exaltación",
                "Ya disponible la galería",
                "Ya puede consultarse en la galería de la web el reportaje fotográfico de la Función Solemne "
                        + "y del besapié a la Santa Vera+Cruz.",
                List.of(Tema.CULTOS), EstadoNoticia.ARCHIVADO, LocalDateTime.of(2026, 9, 20, 10, 0));

        crearNoticia(u4, "Resultados de la campaña de Navidad 2025",
                "Más de dos toneladas de alimentos",
                "Gracias a la generosidad de los hermanos, la campaña de Navidad del año pasado recogió más "
                        + "de dos toneladas de alimentos que se repartieron entre 60 familias.",
                List.of(Tema.CARIDAD), EstadoNoticia.ARCHIVADO, LocalDateTime.of(2026, 1, 15, 9, 0));

        crearNoticia(admin, "Mensaje del Hermano Mayor por Navidad",
                null,
                "Queridos hermanos: en estas fechas tan señaladas quiero haceros llegar, en nombre de la "
                        + "Junta de Gobierno, nuestros mejores deseos de paz y felicidad.",
                List.of(Tema.VIDA_HERMANDAD), EstadoNoticia.BORRADOR, null);

        crearNoticia(poster, "Concurso de fotografía cofrade",
                "Bases y plazo de presentación",
                "La Hermandad convoca su primer concurso de fotografía cofrade. Las obras premiadas formarán "
                        + "parte de la cartelería de los próximos cultos.",
                List.of(Tema.CARTELERIA, Tema.OTROS), EstadoNoticia.PUBLICADO, LocalDateTime.of(2026, 11, 15, 12, 0));

        crearNoticia(manager, "Inscripciones abiertas para el curso de formación",
                "Cuatro sesiones en enero y febrero",
                "Ya está abierta la inscripción para el curso de formación cofrade, con plazas limitadas. "
                        + "Los interesados pueden apuntarse desde el listado de eventos.",
                List.of(Tema.FORMACION), EstadoNoticia.PUBLICADO, LocalDateTime.of(2026, 12, 10, 9, 0));
    }

    // ====================================================================== MÉTODOS AUXILIARES

    private Usuario buscarUsuario(String nombreCompleto) {
        return usuarioRepositorio.findByPersonaNombreCompletoIgnoreCase(nombreCompleto)
                .orElseThrow(() -> new IllegalStateException("Falta el usuario de la carga base: " + nombreCompleto));
    }

    /**
     * Métodos auxiliares: crean y guardan cada entidad con sus datos, para que la carga se lea como una lista de
     * datos y no como una repetición de setters.
     */
    private Persona crearPersona(String nombreCompleto, String dni, LocalDate fechaNacimiento) {
        Persona persona = new Persona();
        persona.setNombreCompleto(nombreCompleto);
        persona.setDni(dni);
        persona.setFechaNacimiento(fechaNacimiento);
        return personaRepositorio.save(persona);
    }

    /**
     * Crea la persona y su usuario (mismo id por @MapsId). La contraseña inicial es el nombre de usuario.
     */
    private Usuario crearUsuario(String nombreCompleto, String dni, LocalDate fechaNacimiento,
                                 String nombreUsuario, String email, String telefono,
                                 Integer numeroHermano, RolUsuario rol) {
        Persona persona = crearPersona(nombreCompleto, dni, fechaNacimiento);

        Usuario usuario = new Usuario();
        usuario.setPersona(persona);
        usuario.setNombreUsuario(nombreUsuario);
        usuario.setEmail(email);
        usuario.setTelefono(telefono);
        usuario.setNumeroHermano(numeroHermano);
        usuario.setPassword(nombreUsuario);
        usuario.setRolUsuario(rol);
        return usuarioRepositorio.save(usuario);
    }

    private Evento crearEvento(String titulo, String subtitulo, String descripcion,
                               LocalDateTime fechaInicio, LocalDateTime fechaFin,
                               LocalDateTime fechaInicioRegistro, LocalDateTime fechaFinRegistro,
                               Integer aforo, EstadoEvento estado, List<Tema> temas, Set<Usuario> gestores) {
        Evento evento = new Evento();
        evento.setTitulo(titulo);
        evento.setSubtitulo(subtitulo);
        evento.setDescripcion(descripcion);
        evento.setFechaInicio(fechaInicio);
        evento.setFechaFin(fechaFin);
        evento.setFechaInicioRegistro(fechaInicioRegistro);
        evento.setFechaFinRegistro(fechaFinRegistro);
        evento.setAforo(aforo);
        evento.setEstado(estado);
        // Solo los eventos publicados tienen fecha de publicación (la del inicio del registro)
        evento.setFechaPublicacion(estado == EstadoEvento.PUBLICADO ? fechaInicioRegistro : null);
        evento.setTemas(new ArrayList<>(temas));
        evento.getGestores().addAll(gestores);
        return eventoRepositorio.save(evento);
    }

    private void crearSolicitud(Usuario usuario, Evento evento, EstadoSolicitud estado, List<Long> invitadosIds) {
        Solicita solicitud = new Solicita();
        solicitud.setUsuario(usuario);
        solicitud.setEvento(evento);
        solicitud.setEstado(estado);
        solicitud.setInvitadosIds(new ArrayList<>(invitadosIds));
        solicitudRepositorio.save(solicitud);
    }

    private void crearNoticia(Usuario autor, String titulo, String subtitulo, String descripcion,
                              List<Tema> temas, EstadoNoticia estado, LocalDateTime fechaPublicacion) {
        Noticia noticia = new Noticia();
        noticia.setAutor(autor);
        noticia.setTitulo(titulo);
        noticia.setSubtitulo(subtitulo);
        noticia.setDescripcion(descripcion);
        noticia.setTemas(new ArrayList<>(temas));
        noticia.setEstado(estado);
        noticia.setFechaPublicacion(fechaPublicacion);
        noticiaRepositorio.save(noticia);
    }
}

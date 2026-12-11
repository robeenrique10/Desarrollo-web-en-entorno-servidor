# Hermandad de la Santa Vera+Cruz · Panel de administración

Aplicación web con Spring Boot para gestionar la Hermandad de la Santa Vera+Cruz de Albaida del Aljarafe. Desde el panel se gestionan las **noticias**, los **eventos**, los **usuarios y personas** y las **solicitudes de inscripción** a los eventos, con sus invitados.

Proyecto del módulo *Desarrollo Web en Entorno Servidor* (2º DAW), Unidad 4: persistencia con Spring Data JPA.

---

## Tecnologías

| Capa | Tecnología |
|---|---|
| Lenguaje | Java 23 |
| Framework | Spring Boot 4.2 (Web MVC, Data JPA, Validation) |
| Vistas | Thymeleaf + CSS propio, sin JavaScript |
| Base de datos | PostgreSQL |
| ORM | Hibernate (`ddl-auto=update`) |
| Utilidades | Lombok |
| Construcción | Maven (incluye el wrapper `mvnw`) |

---

## Puesta en marcha

### 1. Crear la base de datos en PostgreSQL

```sql
CREATE DATABASE hermandad_vera_cruz;
```

Las tablas no hay que crearlas a mano: Hibernate las crea o actualiza al arrancar (`spring.jpa.hibernate.ddl-auto=update`).

> **Si la base de datos viene de una versión anterior** en la que el DNI era obligatorio, hay que quitar la restricción a mano, porque `update` no elimina restricciones `NOT NULL` que ya existen:
>
> ```sql
> ALTER TABLE persona ALTER COLUMN dni DROP NOT NULL;
> ```

### 2. Variables de entorno

Los datos de conexión no van escritos en el código. Se leen de variables de entorno:

| Variable | Obligatoria | Valor por defecto |
|---|---|---|
| `DB_URL` | No | `jdbc:postgresql://localhost:5432/hermandad_vera_cruz` |
| `DB_USERNAME` | No | `postgres` |
| `DB_PASSWORD` | **Sí** | (no tiene: la contraseña nunca se sube al repositorio) |

En PowerShell:

```powershell
$env:DB_PASSWORD = "tu_contraseña"
```

También se pueden definir en la configuración de ejecución de IntelliJ (*Run → Edit Configurations → Environment variables*).

### 3. Arrancar

```bash
./mvnw spring-boot:run        # Linux / macOS / Git Bash
mvnw.cmd spring-boot:run      # Windows (cmd / PowerShell)
```

Después se abre **http://localhost:8080/admin/noticias** (no hay página en `/` ni en `/admin`).

### Datos de prueba

Al arrancar, `config/CargaInicial` rellena la base de datos para que las vistas no salgan vacías:

- **Carga base** (solo si no hay ningún usuario): 9 usuarios, uno por cada rol, 4 invitados sin cuenta (uno de ellos menor y sin DNI), 7 eventos, 11 solicitudes en los tres estados y 6 noticias en los tres estados.
- **Carga ampliada**: más usuarios, eventos y noticias para que se vea la paginación. Se comprueba aparte (por el correo `rmorenogil@ejemplo.com`), así que no se repite en los siguientes arranques.

Todo va en una sola transacción: si algo falla, no se guarda nada.

---

## Modelo de datos

```
persona 1 ──── 0..1 usuario          (clave primaria compartida, @MapsId)
usuario 1 ──── *    noticia          (autor)
usuario 1 ──── *    inscripcion      (quien solicita)
evento  1 ──── *    inscripcion
evento  * ──── *    usuario          (gestores → tabla evento_gestor)
usuario 1 ──── *    imagen           (autor y validador)
```

| Entidad (tabla) | Para qué sirve |
|---|---|
| `Persona` (`persona`) | Datos personales de cualquiera: usuarios e invitados sin cuenta. El DNI es único pero **opcional**, porque los menores de 14 años pueden no tenerlo. |
| `Usuario` (`usuario`) | Datos de acceso: nombre de usuario, correo, contraseña, rol y número de hermano. Su `id` **es** el de su persona. |
| `Noticia` (`noticia`) | Título, subtítulo, descripción, temas, URLs de imágenes y autor. |
| `Evento` (`evento`) | Fechas del evento y del plazo de inscripción, aforo opcional, temas y gestores. |
| `Solicita` (`inscripcion`) | Solicitud de un usuario para un evento. Los invitados se guardan como array `bigint[]` de ids de persona. Restricción única `(usuario_id, evento_id)`. |
| `Imagen` (`imagen`) | Tabla preparada para la futura galería (todavía sin repositorio, servicio ni controlador). |

### Enumerados

- **`RolUsuario`**: jerarquía por nivel (un número menor da más permisos): `ADMIN (0)`, `MANAGER (1)`, `FILTER (2)`, `POSTER (3)`, `HERMANO (4)` y `REGISTRADO (5)`.
- **`EstadoNoticia`**: `BORRADOR → PUBLICADO → ARCHIVADO`.
- **`EstadoEvento`**: `BORRADOR → PUBLICADO | ELIMINADO` y `PUBLICADO → ELIMINADO`. Eliminar es un **borrado lógico**, para no perder las solicitudes.
- **`EstadoSolicitud`**: `PENDIENTE → ACEPTADA | RECHAZADA` (una vez respondida, no se puede cambiar).
- **`Tema`**: lista cerrada (Cultos, Procesión, Caridad, Grupo joven…). Se guarda como array de texto dentro de la noticia o del evento, así que no necesita tabla.

### Decisiones de diseño

- **Persona y Usuario por separado**: un invitado puede apuntarse a eventos sin tener cuenta. Si después se registra, se reutiliza su persona (se busca por DNI) en lugar de duplicarla.
- **Arrays nativos de PostgreSQL** (`temas`, `imagenes`, `invitados_ids`) en lugar de tablas intermedias. A cambio, la base de datos no puede poner clave foránea sobre los ids de los invitados; eso lo garantiza `SolicitudServicio`.
- **Los listados usan DTOs** (`dto/listadodto`) con consultas JPQL que devuelven solo lo que pinta la vista. Además, `open-in-view=false` obliga a que todo se resuelva dentro del servicio.

---

## Arquitectura

```
src/main/java/.../hermandad_vera_cruz/
├── config/          CargaInicial: datos de prueba al arrancar
├── controlador/     Controladores MVC + Redirecciones (utilidad para las acciones de los listados)
├── dto/
│   ├── formulario/  Objetos que reciben y validan los formularios
│   └── listadodto/  Proyecciones de solo lectura para los listados
├── excepcion/       Excepciones propias y ManejadorGlobalExcepciones (@ControllerAdvice)
├── modelo/          Entidades JPA y enumerados
├── repositorio/     Interfaces Spring Data JPA con consultas @Query
├── servicio/        Lógica de negocio y transacciones (@Transactional)
└── validacion/      Anotación @DniValido y su validador

src/main/resources/
├── application.properties
├── static/          css/style.css, images/escudo-veracruz.png
└── templates/       evento/, noticia/, solicitud/, usuario/, fragments/, error/
```

Flujo de una petición: **Controlador → Servicio → Repositorio → PostgreSQL**. Los controladores no tocan las entidades directamente: trabajan con los formularios y los DTOs.

### Gestión de errores

| Situación | Cómo se trata | Resultado |
|---|---|---|
| Regla de negocio incumplida (`ReglaNegocioException`) | La captura el propio controlador | Se vuelve al formulario con el error en su campo, o se muestra un aviso rojo en el listado |
| Recurso inexistente (`RecursoNoEncontradoException`) | `ManejadorGlobalExcepciones` | Página `error/404` (HTTP 404) |
| Violación de integridad en la BD (`DataIntegrityViolationException`) | `ManejadorGlobalExcepciones` | Página `error/integridad` (HTTP 409) |
| Cualquier otro error (400, 405, 413, 500…) | Spring Boot | Página genérica `error.html` |

---

## Rutas

Todas cuelgan de `/admin`. Los listados están paginados (10 por página por defecto, 50 como máximo) y las acciones vuelven al listado conservando los filtros y la página.

### Noticias: `/admin/noticias`

| Método | Ruta | Acción |
|---|---|---|
| GET | `/admin/noticias?texto=&tema=` | Listado con búsqueda y filtro por tema |
| GET | `/admin/noticias/nueva` | Formulario de alta |
| POST | `/admin/noticias` | Crear (en borrador) |
| GET | `/admin/noticias/{id}/editar` | Formulario de edición |
| POST | `/admin/noticias/{id}` | Guardar cambios |
| POST | `/admin/noticias/{id}/publicar` | Borrador → Publicado (guarda la fecha) |
| POST | `/admin/noticias/{id}/archivar` | Publicado → Archivado |
| POST | `/admin/noticias/{id}/eliminar` | Borrado físico |

### Eventos: `/admin/eventos`

| Método | Ruta | Acción |
|---|---|---|
| GET | `/admin/eventos?texto=&tema=` | Listado con búsqueda y filtro por tema |
| GET | `/admin/eventos/nuevo` | Formulario de alta |
| POST | `/admin/eventos` | Crear (en borrador) |
| GET | `/admin/eventos/{id}/editar` | Formulario de edición (solo en borrador) |
| POST | `/admin/eventos/{id}` | Guardar cambios |
| POST | `/admin/eventos/{id}/publicar` | Borrador → Publicado |
| POST | `/admin/eventos/{id}/eliminar` | Borrado lógico (→ Eliminado) |

### Usuarios y personas: `/admin/usuarios`

| Método | Ruta | Acción |
|---|---|---|
| GET | `/admin/usuarios?texto=` | Listado de usuarios (nombre, usuario, correo o DNI) |
| GET | `/admin/usuarios/personas?texto=` | Listado de todas las personas, tengan cuenta o no |
| GET | `/admin/usuarios/{id}` | Ficha: datos, eventos solicitados y eventos como invitado |
| GET | `/admin/usuarios/nuevo` | Formulario de alta |
| POST | `/admin/usuarios` | Crear (persona + usuario) |
| GET | `/admin/usuarios/{id}/editar` | Formulario de edición (rol, número de hermano…) |
| POST | `/admin/usuarios/{id}` | Guardar cambios |

### Solicitudes: `/admin/solicitudes`

| Método | Ruta | Acción |
|---|---|---|
| GET | `/admin/solicitudes?eventoId=` | Listado, que se puede filtrar por evento |
| GET | `/admin/solicitudes/usuario/{usuarioId}` | Eventos solicitados por un usuario |
| GET | `/admin/solicitudes/nueva` | Formulario de solicitud con invitados |
| POST | `/admin/solicitudes` (`anadirInvitado`) | Añade una fila de invitado al formulario |
| POST | `/admin/solicitudes` (`quitarInvitado`) | Quita una fila de invitado del formulario |
| POST | `/admin/solicitudes` | Registrar la solicitud (Pendiente) |
| POST | `/admin/solicitudes/{id}/responder?estado=` | Aceptar o rechazar |
| POST | `/admin/solicitudes/{id}/cancelar` | Borrar la solicitud (libera plazas) |

---

## Reglas de negocio

**Usuarios**
- El correo, el DNI y el número de hermano no se pueden repetir.
- El DNI se valida con `@DniValido`, que comprueba los 8 dígitos y la letra de control (módulo 23).
- El **nombre de usuario se genera solo**: inicial del nombre + 3 letras de cada apellido + 3 primeros dígitos del DNI (o `ddMM` de la fecha de nacimiento si no tiene DNI). Las partículas (*de*, *del*, *la*…) se ignoran y, si el nombre ya existe, se le añade un número.
  *Ejemplo:* Amapola García Pérez, DNI 85694328B → `agarper856`.
- Todo usuario nuevo empieza con el rol `REGISTRADO`.

**Eventos**
- El plazo de inscripción tiene que cerrar antes de que empiece el evento.
- Solo se pueden editar los eventos en borrador.

**Solicitudes**
- Solo se admiten en eventos **publicados** y dentro del **plazo de inscripción**.
- Una sola solicitud por usuario y evento.
- No puedes invitarte a ti mismo ni invitar a alguien que ya tiene su propia solicitud.
- Si el evento tiene aforo, el solicitante y sus invitados tienen que caber.
- Si el DNI de un invitado ya existe, se reutiliza esa persona. A los mayores de 14 años se les pide DNI y a los menores no.

---

## Comprobaciones

Lista de casos para probar a mano (marca los que vayas comprobando):

**Usuarios**
- [ ] El listado de usuarios y el de personas muestran datos distintos (las personas sin cuenta solo salen en el segundo)
- [ ] La ficha muestra los eventos solicitados y los eventos como invitado
- [ ] Un alta con un correo repetido vuelve al formulario con el error en el campo
- [ ] Una edición con el DNI de otra persona vuelve al formulario con el error en el campo
- [ ] `GET /admin/usuarios/9999` devuelve 404

**Solicitudes**
- [ ] Una solicitud válida se guarda como Pendiente con los ids de los invitados
- [ ] Invitar a un DNI que ya existe reutiliza la persona (no la duplica)
- [ ] Un evento sin la inscripción abierta da error
- [ ] Una segunda solicitud del mismo usuario al mismo evento da error
- [ ] Invitarse a uno mismo da error
- [ ] Superar el aforo da error
- [ ] Si falla una regla, no queda ninguna persona nueva en la BD

---

## Pendiente

- **Autenticación y seguridad**: no hay inicio de sesión y las contraseñas se guardan **sin cifrar** (la contraseña inicial es el propio nombre de usuario).
- **Galería de imágenes**: la entidad `Imagen` ya existe, pero faltan el repositorio, el servicio, el controlador y las vistas.
- Los enlaces del menú a **Inicio** (`/admin`), **Calendario**, **Galería** y **Perfil** todavía no llevan a ninguna página.
- `UsuarioServicio.eliminar()` está implementado, pero ningún controlador lo usa.

---

## Autor

José Enrique Rodríguez Benítez · 2º DAW

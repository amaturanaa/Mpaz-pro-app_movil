# MPAZ PRO 2.º

Aplicación móvil Android de apoyo didáctico para estudiantes de Segundo Básico
de la Escuela Escritora Marcela Paz (San Bernardo).

Proyecto de la Evaluación Final Transversal (EFT) de la asignatura DSY1105
Desarrollo de Aplicaciones Móviles, Duoc UC. Grupo 03.

## Integrantes

| Integrante |
|---|
| Alejandro Maturana |
| Sofía Mellado |

## Descripción del proyecto

Hoy el colegio trabaja los contenidos de Segundo Básico con guías impresas que
cada docente redacta, imprime, reparte y corrige a mano. Los resultados quedan
en papel y no existe un registro del avance de cada estudiante por objetivo de
aprendizaje.

MPAZ PRO 2.º reemplaza ese proceso por una aplicación que organiza unidades
didácticas de las cuatro asignaturas del nivel, con explicaciones breves y
lectura en voz alta. La app permite publicar contenidos, asignarlos a un curso,
rendir pruebas y revisar los resultados.

La aplicación Android se conecta a un **backend de microservicios** (Spring Boot
y MySQL) a través de un API Gateway, y consume además una **API externa**
(Wikipedia) para mostrar un dato curioso al estudiante.

Corresponde a un Producto Mínimo Viable (MVP). Es una herramienta de apoyo y no
reemplaza la labor ni la evaluación del docente.

### Asignaturas incluidas

- Lenguaje y Comunicación
- Matemática
- Ciencias Naturales
- Historia, Geografía y Ciencias Sociales

## Perfiles de usuario

El caso define tres perfiles, cada uno con privilegios distintos. Los permisos
se revisan en el API Gateway con el rol que viene dentro del token JWT (ver
[Permisos por perfil](#permisos-por-perfil)).

### Jefatura UTP

- Crea y edita unidades con su código OA, objetivo de aprendizaje, explicación
  y ejemplo.
- Crea y elimina las preguntas de cada unidad (cuatro alternativas, una correcta).
- Controla el estado de cada unidad: Borrador, En revisión, Autorizado,
  Publicado y Deshabilitado.
- Ve el **historial de cambios de estado** de cada unidad: de qué estado a cuál,
  quién lo hizo y cuándo.
- Filtra las unidades por asignatura.

### Docente

- Consulta solo las unidades que la UTP ya publicó.
- Asigna unidades a un curso y define el rango de fechas de disponibilidad.
- Configura el número máximo de intentos (de 1 a 3), que se aplica a la prueba
  de esa unidad.
- Decide si el estudiante puede revisar sus respuestas al terminar la prueba.
- Decide si se avisa o no al curso. Cuando se avisa, se envía una notificación.
- Revisa el informe de intentos y notas por estudiante, visible solo para este
  perfil, y lo descarga en PDF para compartirlo.
- Registra observaciones pedagógicas: elige la unidad y la app muestra solo a
  los estudiantes que rindieron esa prueba.

### Estudiante

- Crea su propia cuenta desde la pantalla de registro y elige su curso
  (2° Básico A o 2° Básico B).
- Ve solo las unidades que el docente asignó **a su curso**, dentro de cada
  asignatura. Una unidad publicada por la UTP que todavía no fue asignada, o que
  se asignó al otro curso, no aparece.
- Lee las explicaciones de cada asignatura y las escucha en voz alta.
- Rinde la prueba de cada unidad asignada, formada por las preguntas que creó la
  UTP, dentro de los intentos permitidos y solo entre las fechas que definió el
  docente. Las pruebas aparecen agrupadas por asignatura.
- Recibe su nota en escala de 1,0 a 7,0. La opción de revisar las respuestas
  aparece solo si el docente la habilitó al asignar la unidad.
- Realiza una actividad con la cámara en Ciencias Naturales (animales).
- Ve su avance: mejor nota, promedio e intentos usados en cada prueba.
- Ve la tarjeta "Conectando aprendo" con un resumen de Wikipedia por asignatura.
- No tiene acceso a informes pedagógicos.

### Cuentas de prueba

Se inicia sesión con **correo y contraseña**. El perfil (Alumno, Docente o UTP)
no se elige: lo decide la cuenta, y lo entrega el backend dentro del token JWT.
Son datos ficticios, solo para probar la aplicación.

| Perfil | Correo | Contraseña |
|---|---|---|
| UTP | `utp@mpaz.cl` | `123456` |
| Docente | `docente@mpaz.cl` | `123456` |
| Estudiante | `estudiante@mpaz.cl` | `123456` |

Estas cuentas las crea el `auth-service` la primera vez que arranca (si no
existen). `estudiante@mpaz.cl` es de **2° Básico B**. Las cuentas que se
registran desde la app son siempre de estudiante, y al crearlas se elige el
curso. Cada estudiante tiene un **código propio** (por ejemplo `EST-004`) y su
**curso**, que viajan en su token: así sus intentos y notas no se mezclan con
los de otro, solo ve las pruebas de su curso, y el docente ve solo el código,
nunca el nombre ni el correo.

Para que el login funcione, el backend debe estar corriendo (ver
[Backend](#backend-microservicios)).

## Funcionalidades implementadas

- **Inicio de sesión contra el backend** (`POST /auth/login`) con redirección
  según el perfil de la cuenta y cierre de sesión. El login distingue tres
  casos con mensajes distintos: clave incorrecta, sin conexión y error del
  servidor.
- **Registro de cuentas** (`POST /auth/register`): nombre, curso (2° Básico A o
  B), correo, contraseña y confirmación, con validación en la app y en el
  backend (curso inválido → 400, correo repetido → 409).
- **Recuperar contraseña** (`POST /auth/recuperar`): genera una contraseña
  temporal, la guarda con hash y la muestra en pantalla (los usuarios son
  ficticios, no hay un correo real donde enviarla).
- **Mi perfil** (`GET` y `PUT /auth/perfil`): muestra el rol, el correo y, en
  los estudiantes, el curso; permite cambiar el nombre y la contraseña (exige la
  contraseña actual). El nombre aparece en el saludo de los tres paneles.
- **Sesión que no se pierde**: se mantiene al girar el teléfono y también cuando
  Android cierra la app en segundo plano para liberar memoria.
- **Navegación** entre pantallas: barra inferior, menú lateral y botón para volver.
- **Formularios con validación por campo**, ícono, indicador de campo correcto y
  mensaje de error visible: unidad, pregunta, asignación, observación, registro,
  recuperar contraseña y Mi perfil. Los campos de fecha se formatean solos
  (`dd/mm/aaaa`).
- **Validaciones centralizadas** en `Validador`, `ValidadorCuenta` y `Fechas`,
  separadas de los componentes visuales.
- **Gestión de unidades y preguntas** con control de estados de publicación,
  guardadas en los microservicios `contenidos-service` y `actividades-service`.
- **Historial de aprobaciones**: cada cambio de estado pasa por `admin-service`,
  que lo aplica y deja registro de quién lo hizo y cuándo.
- **Asignación de unidades** con fechas, máximo de intentos y permiso para
  revisar respuestas, guardadas en `progreso-service`.
- **Pruebas por unidad** generadas con las preguntas de la UTP, con intentos
  limitados, nota en escala chilena y revisión de respuestas. Una prueba fuera
  de sus fechas aparece como "No disponible" y no se abre.
- **Informe pedagógico** y observaciones reservados al perfil docente. El
  informe se puede **descargar en PDF** y compartir (correo, WhatsApp, Drive);
  lleva solo códigos de estudiante.
- **API externa (Wikipedia)**: tarjeta "Conectando aprendo" en el perfil del
  estudiante.
- **Persistencia local con Room**: lo que llega del servidor se guarda en el
  teléfono. Si después el servidor no responde, se muestran esos datos con un
  aviso y un botón **Reintentar**.
- **Animaciones**: transición entre el inicio de sesión y cada panel, entre las
  pestañas de los tres perfiles y entre la lista, el detalle y la edición de
  unidades de la UTP. También hay animaciones en los mensajes de error, en los
  íconos de los formularios, en los campos de cambio de contraseña de Mi perfil
  y en la barra de progreso de la actividad con cámara.
- **Recursos nativos** del dispositivo (ver más abajo).
- **Programación orientada a objetos** (ver más abajo).
- **Pruebas unitarias** de la lógica: 255 pruebas, 96 % de cobertura.
- **Colección de Postman** con todos los endpoints del backend (ver
  [Probar la API con Postman](#probar-la-api-con-postman)).

### Reglas que la aplicación hace cumplir

| Regla | Dónde se aplica |
|---|---|
| Una unidad sin preguntas no puede pasar a revisión | UTP |
| Los estados siguen el orden Borrador → En revisión → Autorizado → Publicado → Deshabilitado; no se pueden saltar pasos | UTP y backend |
| Toda unidad nueva parte en Borrador | Backend |
| Una unidad publicada no se puede editar ni cambiar sus preguntas | UTP y backend |
| El código OA debe tener el formato `OA-XXX-00` y no puede repetirse | UTP |
| Los cambios de estado quedan registrados en el historial (no se pueden hacer por fuera de `admin-service`) | Backend |
| Solo se pueden asignar unidades publicadas | Docente |
| Solo se puede asignar una unidad que tenga prueba con preguntas | Docente |
| No se puede asignar la misma unidad dos veces al mismo curso | Docente |
| La fecha de término no puede ser anterior a la de inicio ni a la de hoy | Docente |
| El máximo de intentos va de 1 a 3 | Docente |
| El estudiante solo ve las unidades que fueron asignadas a su curso | Estudiante y backend |
| Una prueba solo se rinde entre su fecha de inicio y la de término | Estudiante y backend |
| Cuando el estudiante agota sus intentos, no puede volver a rendir la prueba | Estudiante y backend |
| Solo se puede comentar una unidad que ya fue asignada, y solo a un estudiante que rindió su prueba | Docente |
| Los informes solo se ven en el perfil docente y muestran códigos de estudiante, nunca nombres ni RUT | Docente y backend |
| Las cuentas registradas desde la app son siempre de estudiante, y deben elegir 2° Básico A o 2° Básico B | App y backend |
| Cada persona solo puede ver y cambiar su propio perfil (el correo sale del token) | Backend |

### Límites de los campos de texto

| Campo | Largo permitido |
|---|---|
| Título de la unidad | 5 a 60 caracteres |
| Objetivo de aprendizaje | 10 a 150 caracteres |
| Explicación | 20 a 300 caracteres |
| Ejemplo | 5 a 200 caracteres |
| Pregunta | 10 a 150 caracteres |
| Alternativa | 1 a 60 caracteres |
| Observación del docente | 10 a 200 caracteres |
| Nombre de la cuenta | 3 a 60 caracteres |
| Contraseña | 6 a 30 caracteres, sin espacios |

## Programación orientada a objetos

La cuenta de quien inició sesión se representa con una **clase abstracta** y
una subclase por perfil (`app/.../auth/Cuenta.kt`):

| Clase | Qué define |
|---|---|
| `Cuenta` (abstracta) | Correo y nombre; `abstract val rol`, `abstract val emoji`, `abstract fun descripcion()` y `open fun saludo()` |
| `CuentaAlumno` | Sobrescribe `saludo()` con un mensaje para niños ("¡Hola, Beto! Sigue aprendiendo ⭐") |
| `CuentaDocente` | Usa el saludo de la clase padre |
| `CuentaUtp` | Usa el saludo de la clase padre |

- **Herencia y polimorfismo:** `MainActivity` y `PerfilScreen` trabajan con una
  variable de tipo `Cuenta` y llaman a `saludo()`, `emoji` y `descripcion()` sin
  preguntar qué subclase es. `Cuenta.desdeBackend(...)` crea la subclase que
  corresponde al rol que entrega el servidor.
- **Clase sellada:** `ResultadoLogin` (`Correcto`, `CredencialesIncorrectas`,
  `SinConexion`, `ErrorDelServidor`) obliga a la pantalla de login a tratar cada
  caso con un `when`.
- **Excepciones propias:** `SinSesionException` y
  `ClaveActualIncorrectaException`. El ViewModel las convierte en mensajes
  claros para la persona.

## Recursos nativos

| Recurso | Uso en la aplicación |
|---|---|
| Notificaciones | Avisa cuando el docente asigna una unidad a un curso. |
| Texto a voz | Lee en voz alta las explicaciones y los ejemplos al estudiante, tanto de las asignaturas como de las unidades publicadas por la UTP. |
| Cámara | En la actividad de animales de Ciencias Naturales, el estudiante toma fotografías con la app de cámara del teléfono. |
| Compartir archivos | El docente comparte el informe en PDF con otras apps (correo, WhatsApp, Drive) mediante `FileProvider`, sin pedir permisos. |

Las notificaciones solicitan permiso en Android 13 o superior. Si el permiso se
niega, la aplicación sigue funcionando sin ese aviso. La cámara se abre con la
aplicación de cámara instalada en el teléfono y entrega la foto mediante un
`FileProvider`, por eso no requiere el permiso `CAMERA`.

## Backend (microservicios)

La carpeta `backend/` contiene los microservicios Spring Boot que usa la app.
Todo el tráfico pasa por el **API Gateway** (`http://localhost:9090`), que
revisa el token y redirige cada ruta al servicio que corresponde. Cada servicio
tiene su propia base de datos MySQL. Las tablas de `contenidos-service`,
`actividades-service`, `progreso-service` y `admin-service` se crean con
**Liquibase**; `auth-service` usa una sola tabla (`users`) que crea JPA
(`ddl-auto=update`).

| Servicio | Puerto interno | Base de datos | Rutas en el gateway |
|---|---|---|---|
| `api-gateway` | 9090 (único puerto abierto al PC) | — | Punto de entrada de la app |
| `auth-service` | 9094 | `bd_users` | `/auth/**` |
| `contenidos-service` | 9096 | `bd_contenidos` | `/asignaturas/**`, `/unidades/**`, `/objetivos/**`, `/contenidos/**` |
| `actividades-service` | 9097 | `bd_actividades` | `/desafios/**`, `/pruebas/**`, `/preguntas/**` |
| `progreso-service` | 9098 | `bd_progreso` | `/asignaciones/**`, `/progreso/**`, `/informes/**`, `/observaciones/**`, `/intentos/**` |
| `admin-service` | 9099 | `bd_admin` | `/admin/**` |

**Seguridad:**

- Solo el gateway (9090) y MySQL (3307, para revisar las tablas) publican un
  puerto. Los microservicios se hablan entre ellos por la red interna de
  Docker, así que nadie puede llamarlos directamente saltándose el gateway.
- La seguridad usa **JWT**: el login entrega un token con el rol del usuario (y
  el código y el curso, si es estudiante) y la app lo envía en cada petición con
  el encabezado `Authorization: Bearer <token>`.
- La clave que firma el token está en dos lugares que deben ser iguales:
  `jwt.secret` en `auth-service/src/main/resources/application.properties` (la
  usa para firmar) y `secret-key` en `api-gateway/src/main/resources/application.yml`
  (la usa para verificar).
- Las contraseñas se guardan con hash en `auth-service`; la app nunca las guarda.
- Los contenedores usan la hora de Chile, para que las fechas de disponibilidad
  de las pruebas coincidan con el día chileno.
- Los errores devuelven el motivo (`message`), por ejemplo por qué un cambio de
  estado no está permitido.

### Permisos por perfil

Reglas del gateway (`api-gateway/.../config/SecurityConfig.java`). Se revisan en
orden y se usa la primera que calza.

| Rutas | UTP | Docente | Estudiante |
|---|---|---|---|
| `/auth/**` (login, registro, recuperar, perfil) | ✅ | ✅ | ✅ |
| `/admin/**` (cambios de estado e historial) | ✅ | ❌ | ❌ |
| Consultar contenidos y actividades (GET) | ✅ | ✅ | ✅ |
| Crear, editar o borrar contenidos y actividades | ✅ | ❌ | ❌ |
| Cambiar un estado directamente (`PATCH .../estado`) | ❌ | ❌ | ❌ |
| `/observaciones/**` | ❌ | ✅ | ❌ |
| Informes (`GET /informes/**`) | ❌ | ✅ | ❌ |
| Rendir una prueba (`POST /asignaciones/{id}/intentos`) | ❌ | ❌ | ✅ |
| Revisar un intento (`GET /intentos/**`) | ❌ | ❌ | ✅ |
| Consultar asignaciones y avance (GET) | ✅ | ✅ | ✅ |
| Crear, editar o borrar asignaciones | ❌ | ✅ | ❌ |

### Endpoints de los microservicios

Todas las rutas se llaman a través del gateway (`http://localhost:9090`).

**auth-service**

| Método | Ruta | Descripción |
|---|---|---|
| POST | `/auth/login` | Valida correo y contraseña y devuelve el token JWT (401 si no calzan) |
| POST | `/auth/register` | Registra una cuenta de estudiante: `{nombre, email, password, curso}` (201; 400 si el curso no es `2° Básico A` ni `2° Básico B`; 409 si el correo ya existe) |
| POST | `/auth/recuperar` | Genera una contraseña temporal: `{email}` (404 si la cuenta no existe) |
| GET | `/auth/perfil` | Datos de la cuenta del token: `{email, nombre, role, curso}` (`curso` solo en estudiantes) |
| PUT | `/auth/perfil` | Cambia el nombre y, si se envía `claveNueva`, la contraseña (exige `claveActual`; 401 si es incorrecta) |

**contenidos-service**

| Método | Ruta | Descripción |
|---|---|---|
| GET, POST | `/asignaturas` | Lista y crea asignaturas |
| GET, PUT, DELETE | `/asignaturas/{id}` | Consulta, edita o elimina una asignatura |
| GET, POST | `/unidades` | Lista y crea unidades (siempre en Borrador) |
| GET, PUT, DELETE | `/unidades/{id}` | Consulta, edita o elimina una unidad (409 si está publicada) |
| PATCH | `/unidades/{id}/estado` | Cambia el estado. Solo lo usa `admin-service` por la red interna; el gateway lo bloquea |
| GET, POST | `/objetivos` | Lista y crea objetivos de aprendizaje |
| GET, PUT, DELETE | `/objetivos/{id}` | Consulta, edita o elimina un objetivo |
| PATCH | `/objetivos/{id}/estado` | Cambia el estado. Solo lo usa `admin-service` por la red interna; el gateway lo bloquea |
| GET | `/objetivos/{id}/exists` | Comprueba que el objetivo existe |
| GET, POST | `/contenidos` | Lista y crea contenidos didácticos |
| GET, PUT, DELETE | `/contenidos/{id}` | Consulta, edita o elimina un contenido |

**actividades-service**

| Método | Ruta | Descripción |
|---|---|---|
| GET, POST | `/pruebas` | Lista y crea pruebas finales (se filtran por `objetivoId`) |
| GET, PUT, DELETE | `/pruebas/{id}` | Consulta, edita o elimina una prueba |
| GET, POST | `/preguntas` | Lista y crea preguntas con sus alternativas |
| GET, PUT, DELETE | `/preguntas/{id}` | Consulta, edita o elimina una pregunta |
| GET, POST | `/desafios` | Lista y crea desafíos |
| GET, PUT, DELETE | `/desafios/{id}` | Consulta, edita o elimina un desafío |

**progreso-service**

| Método | Ruta | Descripción |
|---|---|---|
| GET, POST | `/asignaciones` | Lista y crea asignaciones de una unidad a un curso |
| GET, PUT, DELETE | `/asignaciones/{id}` | Consulta, edita o elimina una asignación |
| POST | `/asignaciones/{id}/intentos` | Registra y califica un intento (400 fuera de fecha, 409 sin intentos) |
| GET | `/intentos/{id}` | Revisión de un intento (solo el estudiante que lo rindió) |
| GET | `/progreso/estudiantes/{codigo}/avance` | Avance del estudiante (intentos, mejor nota, promedio) |
| GET | `/informes/asignaciones/{id}` | Informe de una asignación para el docente |
| GET, POST | `/observaciones` | Lista y crea observaciones del docente |

**admin-service**

| Método | Ruta | Descripción |
|---|---|---|
| POST | `/admin/aprobaciones` | Cambia el estado de una unidad u objetivo: `{tipo, referenciaId, estado, observacion}`. Lo aplica en `contenidos-service` y lo guarda en el historial con el correo de la UTP |
| GET | `/admin/historial` | Historial de cambios, el más reciente primero (filtros opcionales `tipo` y `referenciaId`) |

### Ejecutar el backend

Requisitos: **Docker Desktop** y **JDK 21**.

En Windows, desde la carpeta `backend`, un solo script compila los 6 servicios
y levanta todo con Docker Compose (MySQL incluido):

```powershell
cd backend
.\build-all.bat
```

También se puede hacer a mano: generar el `.jar` de cada servicio
(`api-gateway`, `auth-service`, `contenidos-service`, `actividades-service`,
`progreso-service` y `admin-service`) y después levantar Docker Compose:

```powershell
cd backend\auth-service
.\mvnw clean package -DskipTests -s ..\configuracion-maven\settings.xml
cd ..
docker compose up -d --build
```

Comprobar que los 7 contenedores estén arriba con `docker compose ps`. El
gateway queda en `http://localhost:9090`.

Para detener los servicios: `docker compose stop`. Para borrar también los
datos de MySQL: `docker compose down -v`.

La app Android usa la dirección `http://10.0.2.2:9090/`, que es como el
**emulador** de Android ve el `localhost` del computador. Está definida en
`RedMpaz.kt` (constante `URL_BASE`).

### Probar la API con Postman

En `docs/postman/MPAZ-PRO.postman_collection.json` está la colección con los
endpoints de los 6 servicios, todos a través del gateway
(`http://localhost:9090`), ordenados en carpetas: Auth, Contenidos, Actividades,
Progreso (Docente), Estudiante y Admin (UTP).

1. En Postman: **Import** y elegir el archivo.
2. Con el backend arriba, ejecutar los 3 **Login** de la carpeta *1. Auth*. Cada
   uno guarda su token en una variable de la colección (`tokenUtp`,
   `tokenDocente`, `tokenEstudiante`); el del estudiante guarda también su
   código y su curso.
3. Probar las demás carpetas: cada una usa el token del rol que corresponde.

## API externa

La tarjeta **"Conectando aprendo"** del perfil del estudiante consume la API REST
pública de **Wikipedia en español**. No usa el backend propio ni el token de la
sesión.

| Dato | Valor |
|---|---|
| URL base | `https://es.wikipedia.org/` |
| Endpoint | `GET api/rest_v1/page/summary/{titulo}` |
| Uso | Trae el título, un resumen corto y la foto de un tema |

La tarjeta tiene un botón por asignatura. Cada botón tiene una lista de temas
pensados para básica (por ejemplo "Cuento", "Suma", "Abeja") y cada día se
muestra uno distinto. Si no hay internet, la tarjeta muestra un mensaje de error
y el resto de la app sigue funcionando. La llamada está en `RedWikipedia.kt`, la
lógica en `RepositorioWikipedia` y `ConocimientoViewModel`, y la tarjeta en
`MiradaAlMundo.kt`.

## Persistencia de datos

La fuente de los datos es el backend (MySQL). Además, la app guarda una copia en
una base de datos **Room** (SQLite), `BaseDatosMpaz`, versión 5. Cada vez que
los paneles de UTP y Docente cargan desde el servidor, la copia se actualiza.
Si después el servidor no responde, la app muestra esos datos con un aviso.

| Tabla | Contenido |
|---|---|
| `unidades` | Unidades didácticas y su estado |
| `preguntas` | Preguntas de cada unidad |
| `asignaciones` | Unidad asignada a un curso, con fechas, máximo de intentos y permiso para revisar respuestas |

La versión 4 borró la tabla `usuarios` del login local antiguo: el inicio de
sesión lo hace `auth-service`, así que el teléfono no guarda cuentas ni
contraseñas. La versión 5 borró la tabla `observaciones`: las observaciones del
docente se leen y se guardan siempre en `progreso-service`. Las migraciones
conservan los datos de las demás tablas.

Los intentos, las notas y la configuración de cada prueba (máximo de intentos y
si se pueden revisar las respuestas) se guardan en `progreso-service`.

## Tecnologías

- Kotlin
- Android Studio
- Jetpack Compose (toda la interfaz se escribe en Kotlin, sin XML de pantallas)
- Material Design 3
- Animaciones de Compose (`AnimatedContent`, `AnimatedVisibility`)
- Arquitectura MVVM (`StateFlow` y estado de Compose)
- Retrofit, OkHttp y Gson para consumir el backend y la API externa
- Corrutinas de Kotlin
- Room (SQLite) con KSP para la persistencia local
- Backend: Java 21, Spring Boot, Spring Cloud Gateway, JWT, Liquibase, MySQL y Docker
- JUnit 4, MockK y JaCoCo para las pruebas unitarias
- Postman para probar los endpoints
- Git, GitHub y Trello para el control de versiones y la planificación

## Arquitectura

```text
app/src/main/java/com/example/mpaz_pro_app_movil/
├── MainActivity.kt     Punto de entrada, acceso según el perfil y sesión guardada
├── auth/               Perfiles (RolUsuario), clase Cuenta y sus subclases, inicio de sesión
├── components/         Componentes reutilizables (campo validado, etiqueta de estado, saludo, aviso de error, transiciones)
├── datos/              Base de datos Room y datos de prueba
│   ├── dao/            Consultas a cada tabla
│   ├── entidad/        Tablas de Room
│   ├── model/          Modelos que usa la interfaz
│   └── repositorio/    Almacén compartido de listas y repositorio local
├── informes/           Dibuja el informe del docente en PDF (GeneradorPdfInforme)
├── notificaciones/     Aviso al asignar una unidad
├── pruebas/            Prueba de cada unidad (se arma con las preguntas de la UTP) y su pantalla compartida
├── red/                Retrofit, sesión con el token y repositorios del backend y de Wikipedia
├── screens/            Pantallas: login, cuenta (registro, recuperar, Mi perfil), estudiante, docente y UTP
├── ui/theme/           Colores y tipografía
├── validacion/         Validadores centrales y manejo de fechas
└── viewmodel/          Estado y reglas de cada perfil y de la cuenta
```

Flujo de los datos:

```text
Pantalla  →  ViewModel  →  Repositorio (red)  →  Retrofit  →  API Gateway  →  Microservicio  →  MySQL
 (muestra)   (reglas)      (traduce datos)                    (puerto 9090)

                   └──→  AlmacenMpaz (listas que se redibujan)  →  Room (copia local)
```

- **screens y components:** muestran el estado y envían los eventos del usuario.
- **viewmodel:** contiene las reglas (bloqueos, estados, qué unidades ve el
  estudiante) y devuelve el motivo cuando una acción no se puede realizar.
- **red:** los repositorios hablan con el backend y traducen los errores del
  servidor (400, 401, 403, 404, 409...) a mensajes que entiende la persona.
- **datos:** `AlmacenMpaz` mantiene las listas compartidas, de modo que lo que
  publica la UTP aparece en el perfil docente y lo que asigna el docente aparece
  en el estudiante sin reiniciar la aplicación.
- **validacion:** reúne todas las validaciones en un solo lugar.

## Pruebas unitarias

La lógica de la aplicación se prueba con **JUnit 4** y **MockK** (para simular
el servidor), con corrutinas de prueba. Hay **255 pruebas** en `app/src/test/`,
todas pasando, que cubren:

- los ViewModels de UTP, Docente, Estudiante, Cuenta y Conocimiento;
- los repositorios de `red` (contenidos, pruebas, asignaciones, evaluaciones,
  observaciones, informes, cuenta y Wikipedia);
- la clase `Cuenta` y sus subclases;
- los validadores de formularios y de cuenta (incluido el curso), el manejo de
  fechas, el formato y el promedio de las notas y los estados de las unidades;
- el inicio de sesión, el código y el curso del estudiante y la sesión guardada;
- el texto y el resumen del informe en PDF (promedios y porcentaje de logro).

Ejecutar las pruebas desde la carpeta del proyecto:

```powershell
.\gradlew.bat testDebugUnitTest
```

![Resultado de las pruebas unitarias](docs/tests.png)

### Cobertura (JaCoCo)

El reporte mide solo la lógica (ViewModels, repositorios, validaciones,
autenticación y modelos). Las pantallas y componentes visuales (Compose) no se
incluyen porque no son lógica de negocio.

```powershell
.\gradlew.bat jacocoReporteLogica
```

El reporte queda en `app/build/reports/jacoco/jacocoReporteLogica/html/index.html`.

| Paquete | Instrucciones cubiertas | Ramas cubiertas |
|---|---|---|
| `viewmodel` | 95 % | 81 % |
| `red` (repositorios) | 97 % | 75 % |
| `datos.model` | 97 % | 100 % |
| `auth` | 96 % | 83 % |
| `validacion` | 100 % | 99 % |
| `datos` (notas) | 100 % | 100 % |
| **Total** | **96 %** | **83 %** |

![Reporte de cobertura de JaCoCo](docs/cobertura.png)

## Pasos para ejecutar

### Requisitos

- Android Studio instalado.
- Emulador o dispositivo con Android 7.0 (API 24) o superior.
- El backend corriendo (ver [Ejecutar el backend](#ejecutar-el-backend)).

### Instalación

1. Clonar el repositorio:

```bash
git clone https://github.com/amaturanaa/Mpaz-pro-app_movil.git
```

2. Levantar el backend (ver sección anterior).
3. Abrir Android Studio y seleccionar **File > Open**.
4. Elegir la carpeta `Mpaz-pro-app_movil` y presionar **OK**.
5. Esperar a que termine **Gradle Sync**.
6. Seleccionar un emulador y presionar **Run** para ejecutar el módulo `app`.
7. Iniciar sesión con una de las cuentas de prueba, o crear una cuenta nueva.
8. En Android 13 o superior, aceptar el permiso de notificaciones.

### APK firmada

La APK de entrega (versión **2.1**, `versionCode 3`) está firmada con el archivo
`mpaz-release.jks`, que está en la raíz del repositorio. La firma está
configurada en `app/build.gradle.kts` (bloque `signingConfigs`).

| Dato de la firma | Valor |
|---|---|
| Archivo | `mpaz-release.jks` (raíz del repositorio) |
| Alias | `mpaz` |
| Contraseña del keystore y de la llave | `mpaz2026` |
| Certificado | `CN=Alejandro Maturana, OU=DuocUC, O=MPAZ PRO, L=Santiago, ST=RM, C=CL` |

**Captura del `.jks` en la raíz del repositorio:**

![Llave de firma mpaz-release.jks](docs/firma-jks.png)

**Captura de la APK firmada en `app/release`:**

![APK firmada app-release.apk](docs/firma-apk.png)

**Verificación de la firma con `apksigner`:**

![Verificación de la firma con apksigner](docs/firma-verificacion.png)

La APK firmada está en `app/release/app-release.apk`. Para generarla de nuevo:

```powershell
.\gradlew.bat assembleRelease
```

El resultado queda en `app\build\outputs\apk\release\app-release.apk`. Para
comprobar la firma:

```powershell
& "$env:LOCALAPPDATA\Android\Sdk\build-tools\36.0.0\apksigner.bat" verify --print-certs app\release\app-release.apk
```

> La APK se conecta a `http://10.0.2.2:9090/`, la dirección del emulador.
> Para usarla en un teléfono físico hay que cambiar `URL_BASE` en `RedMpaz.kt`
> por la IP del computador donde corre el backend, y volver a generar la APK.

### Recorrido sugerido para probar

1. Entrar como **UTP** (`utp@mpaz.cl`), crear una unidad con preguntas y
   pasarla hasta **Publicado**. Revisar el **historial de cambios** en el
   detalle de la unidad. También se puede filtrar por asignatura.
2. Entrar como **Docente** (`docente@mpaz.cl`), asignar la unidad a
   **2° Básico B** con fechas que incluyan hoy y revisar la notificación.
3. Entrar como **Estudiante** (`estudiante@mpaz.cl`, de 2° Básico B): la unidad
   asignada aparece dentro de su asignatura, con su explicación y el botón para
   escucharla. Su prueba aparece en la pestaña **Pruebas**. Rendirla y revisar
   la nota en **Avance**. Probar también la tarjeta "Conectando aprendo".
4. Volver como **Docente**, revisar el informe, descargarlo en PDF con
   **Descargar informe en PDF** y dejar una observación al estudiante que
   rindió la prueba.
5. Cerrar sesión y **crear una cuenta** eligiendo **2° Básico A**: esa cuenta no
   ve la prueba asignada a 2° Básico B, y en **Mi perfil** aparece su curso.
   Probar también **¿Olvidaste tu contraseña?** y cambiar el nombre.

## Limitaciones conocidas

Es un MVP y estas partes quedan para una siguiente versión:

- La contraseña temporal se muestra en pantalla porque los usuarios son
  ficticios; en un sistema real se enviaría al correo de la persona.
- Las contraseñas se guardan con hash SHA-1. Para producción se usaría un
  algoritmo con sal y costo (por ejemplo BCrypt).
- El token dura una hora y no se renueva solo: al vencer, hay que cerrar sesión
  y volver a entrar.
- El curso se elige al crear la cuenta y no se puede cambiar después; aún no
  hay una pantalla para mover a un estudiante de curso.
- Las notificaciones son locales: el aviso aparece en el dispositivo donde el
  docente asigna la unidad. Enviarlo al teléfono de cada estudiante requeriría un
  servidor con notificaciones push.
- La app necesita el backend en marcha para iniciar sesión; la tarjeta de
  Wikipedia necesita internet.
- No hay conexión con sistemas del colegio.

## Datos y privacidad

Todos los usuarios, cursos, respuestas e informes de la aplicación son
ficticios. No se utilizan nombres, RUT ni credenciales reales de estudiantes o
de la institución. Los informes del docente muestran solo el código del
estudiante. La aplicación no se conecta con sistemas del colegio ni genera
diagnósticos automáticos con inteligencia artificial.

## Control de versiones y planificación

- Repositorio: https://github.com/amaturanaa/Mpaz-pro-app_movil
- Tablero Trello: https://trello.com/b/lSow9Qaa/mapaz

La planificación del proyecto se llevó en Trello, con las tareas repartidas
entre los integrantes (AM: Alejandro Maturana, SM: Sofía Mellado). El código
se versionó en GitHub con ramas por funcionalidad y pull requests a `main`.


![Tablero de Trello del proyecto (1)](docs/trello-1.png)

![Tablero de Trello del proyecto (2)](docs/trello-2.png)

![Tablero de Trello del proyecto (3)](docs/trello-3.png)

![Tablero de Trello del proyecto (4)](docs/trello-4.png)
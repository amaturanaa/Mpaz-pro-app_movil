# auth-service

Microservicio de cuentas de MPAZ PRO 2.º: inicio de sesión, registro,
recuperar contraseña y Mi perfil. Entrega el token JWT que el API Gateway
revisa en cada petición.

## Datos

- Puerto interno: `9094` (no se publica al PC; se llama a través del gateway,
  `http://localhost:9090`).
- Base de datos MySQL `bd_users`, tabla `users` (correo, nombre, contraseña con
  hash y rol). La crea JPA con `ddl-auto=update`; este servicio no usa
  Liquibase.
- Al arrancar crea las cuentas de prueba si no existen (`DatosIniciales`):
  `utp@mpaz.cl`, `docente@mpaz.cl` y `estudiante@mpaz.cl`, todas con la clave
  `123456`.

## Token JWT

Firmado con HS256 y válido por una hora. Lleva:

- `sub`: el correo de la cuenta.
- `role`: `UTP`, `DOCENTE` o `ESTUDIANTE`.
- `codigo`: solo en cuentas de estudiante, su código a partir del id (id 4 →
  `EST-004`). Así cada estudiante tiene sus propios intentos y notas, y el
  docente nunca ve su nombre ni su correo.

## Endpoints

| Método | Ruta | Cuerpo | Respuesta |
|---|---|---|---|
| POST | `/auth/login` | `{email, password}` | 200 `{status, token}` o 401 si no calzan |
| POST | `/auth/register` | `{nombre, email, password}` | 201; 400 si faltan datos; 409 si el correo ya existe |
| POST | `/auth/recuperar` | `{email}` | 200 con `claveTemporal`; 404 si la cuenta no existe |
| GET | `/auth/perfil` | — (token en `Authorization`) | 200 `{email, nombre, role}`; 401 sin token válido |
| PUT | `/auth/perfil` | `{nombre, claveActual, claveNueva}` | 200; 401 si `claveActual` es incorrecta |

Reglas:

- El correo se guarda sin espacios y en minúsculas, así que `UTP@Mpaz.cl` y
  `utp@mpaz.cl` son la misma cuenta.
- Las cuentas registradas son siempre de estudiante.
- Nombre de 3 a 60 caracteres; contraseña de 6 a 30 caracteres, sin espacios.
- En Mi perfil el correo sale del token, nunca del cuerpo: cada persona solo
  puede ver y cambiar su propia cuenta.
- Los errores devuelven `{message}` con el motivo.

## Compilar

Desde la carpeta `backend`:

```powershell
cd auth-service
.\mvnw clean package -DskipTests -s ..\configuracion-maven\settings.xml
cd ..
docker compose up -d --build auth-service
```
# Proyecto de Desarrollo 2026 - Grupo 4

Plataforma de control de accesos para barrios privados.

| Parte | Tecnologías |
|---|---|
| `backend/` | Java 17, Spring Boot 4, Spring Data JPA, Spring Security, Flyway, PostgreSQL, springdoc-openapi |
| `frontend/` | React 19, TypeScript, Vite, Ant Design 6, React Router 7, TanStack Query, Axios |

## Requisitos

- JDK 17 o superior
- Node.js 20.19 o superior (o 22.12+), lo que pide Vite
- Docker con Docker Compose 2.24 o más nuevo (`docker compose version`; el `docker-compose` antiguo con guion no
  sirve). Para el desarrollo alcanza con la base en Docker. Alternativa: PostgreSQL 15+ instalado, con una base vacía
  `accesos_db`
- Solo para usar la app sin desarrollar: alcanza con Docker (ver "Ambientes")

## Ramas (gitflow)

- `main`: solo recibe merges desde `dev` en los hitos (demo interna, entregas). Nadie commitea directo.
- `dev`: integración. Cada US sale de acá y vuelve acá por pull request revisado por otro integrante.
- `feature/US-xx-descripcion`: una rama por 1 o 2 US, menos de una semana de vida. Traer `dev` a diario.

## Ambientes (Docker)

Un archivo de variables por ambiente, todos con la misma imagen (T-12). Para todo en Docker la máquina **solo
necesita Docker**: el backend y el frontend se compilan adentro de Docker, no hace falta Java ni Node.

| Ambiente | Para qué | Comando |
|---|---|---|
| **Prueba, con datos** | Ejecutar los casos de prueba | `docker compose --env-file docker/prueba.env up -d --build` |
| **Prueba, vacía** | Camino feliz desde cero: activar el primer Administrador (US-01) | `docker compose --env-file docker/prueba-vacia.env up -d --build` |
| **Producción** | Instalación real | `docker compose --env-file docker/produccion.env up -d --build` |
| **Desarrollo** | Programar: solo la base; backend y frontend desde el IDE | `docker compose --env-file backend/.env up -d postgres` |

Qué tiene cada uno:

| | Desarrollo | Prueba, con datos | Prueba, vacía | Producción |
|---|---|---|---|---|
| Archivo | `backend/.env` | `docker/prueba.env` | `docker/prueba-vacia.env` | `docker/produccion.env` |
| Dónde corre | Base en Docker; backend y front en el IDE | Todo en Docker | Todo en Docker | Todo en Docker |
| Base | `accesos_db` o `accesos_vacia`, a elección | `accesos_db` | `accesos_vacia` | `accesos_db` |
| Datos de prueba (seed) | Opcional (`dev,seed`) | ✅ | — | — |
| Primer Administrador | El del seed, o se activa | El del seed | Se activa con `GRUPO4-ACTIVAR-2026` | Se activa con un código propio |
| Credenciales (base, JWT) | Las de ejemplo | Las de ejemplo | Las de ejemplo | Propias: **no arranca con las de ejemplo** |
| Swagger | ✅ | ✅ | ✅ | — |
| SQL en el log | ✅ | — | — | — |
| Archivos subidos | `STORAGE_PATH` (`./uploads`) | Volumen `archivos` | Volumen `archivos` | Volumen `archivos` o la carpeta de `ARCHIVOS_DIR` |
| Log en archivo | Opcional (`LOG_FILE`) | Volumen `logs` | Volumen `logs` | Volumen `logs` o la carpeta de `LOGS_DIR` |
| Correo (T-04) | `MAIL_HOST` o, vacío, al log | Mailpit | Mailpit | SMTP real (`MAIL_HOST`) |

- **Sin `--env-file`**, `docker compose up -d --build` levanta Prueba con datos.
- La app queda en http://localhost:5173, la API en http://localhost:8080 y Swagger en
  http://localhost:8080/swagger-ui.html. La activación está en http://localhost:5173/activar.
- **Correos de prueba (T-04):** en los dos ambientes de prueba los correos que manda el sistema (recuperar contraseña,
  US-06) no salen a internet: los recibe Mailpit y se leen en http://localhost:8025. Sin `--env-file` Mailpit no se
  levanta y el contenido del correo queda en el log del backend (`docker compose logs backend`).
- **Pasar de una prueba a la otra:** ejecutar el otro comando. Usan bases distintas en el mismo contenedor y cada
  una conserva sus datos.
- **Repetir el camino feliz desde cero:** `docker compose --env-file docker/prueba.env down -v` y volver a levantar.
  Borra las dos bases; la del seed se vuelve a cargar sola. Apagar siempre con el mismo `--env-file` con el que se
  levantó: sin él, el buzón de correo (Mailpit) queda prendido y aparece "network accesos_default ... still in use".
- **Producción:** copiar `docker/produccion.env.example` como `docker/produccion.env` (no se versiona) y reemplazar
  los valores `CAMBIAR-...`. Va en su propia máquina; si ahí se usó un ambiente de prueba, antes `docker compose
  --env-file docker/prueba.env down -v` (la base conserva la contraseña con la que se creó).
- **Este compose es para instalaciones de prueba o locales: no exponerlo a internet.** No tiene HTTPS y publica los
  puertos de la base y del backend.
- Otros comandos: `docker compose ps` (estado), `docker compose logs -f backend` (logs en vivo), `docker compose
  down` (apagar), `docker compose rm -sf backend frontend` (apagar la app y dejar la base para el IDE).
- Los archivos subidos quedan en el volumen `archivos` y los logs en el volumen `logs` (`/data/logs/accesos.log`),
  salvo que se elija otra carpeta (ver "Archivos y logs en otra carpeta").
- **Cómo llega el frontend al backend:** el frontend no tiene la dirección del backend. Llama a `/api` en su misma
  dirección y nginx reenvía esos pedidos al contenedor del backend (`BACKEND_URL` en `docker-compose.yml`). En
  desarrollo hace lo mismo Vite (`frontend/vite.config.ts`). Así la misma compilación sirve en cualquier máquina.
- La primera vez tarda varios minutos (descarga las imágenes y las dependencias); después, `--build` solo
  recompila lo que cambió.

### Archivos y logs en otra carpeta (file server)

Dónde se guardan los archivos subidos (constancias, pólizas y fotos) es configuración de la instalación (RNF-12): no
hace falta tocar el código ni el `docker-compose.yml`.

- **Con Docker:** en el archivo del ambiente (por ejemplo `docker/produccion.env`) poner `ARCHIVOS_DIR` con la carpeta
  de la máquina donde se guardan. Para un file server, montar antes su carpeta compartida en el servidor y poner esa
  ruta. Lo mismo con `LOGS_DIR` para los logs. Vacías, se usan los volúmenes `archivos` y `logs`.
  La ruta tiene que ser **absoluta** (`/srv/...`, `C:/...`) o empezar con `./`: un nombre solo (`archivos2`) Docker lo
  toma como un volumen que no existe y no levanta ("refers to undefined volume").
  ```bash
  # docker/produccion.env
  ARCHIVOS_DIR=/mnt/fileserver/accesos/archivos     # Linux
  ARCHIVOS_DIR=C:/accesos/archivos                  # Windows (con barras /)
  ```
  Después, `docker compose --env-file docker/produccion.env up -d`. La carpeta se crea si no existe.
- **Desde el IDE:** `STORAGE_PATH` en `backend/.env` (por defecto `./uploads`).
- En la base solo se guarda la ruta **relativa** de cada archivo (por ejemplo `trabajadores/42/documentos/<id>.pdf`).
  Para mudar los archivos existentes alcanza con copiar la carpeta entera a la nueva ubicación, respetando las
  subcarpetas, y cambiar la variable.
- `docker compose down -v` no borra una carpeta elegida con `ARCHIVOS_DIR`: solo los volúmenes de Docker.
- El backend guarda y lee los archivos a través de `FileStorageService` (implementado en disco por
  `DiscoFileStorageService`). Para un almacenamiento que no sea una carpeta (por ejemplo S3), se agrega otra
  implementación de esa interfaz sin cambiar el resto del sistema.

### Desarrollo

```bash
cp backend/.env.example backend/.env                   # una sola vez; DB_PASSWORD puede quedar como está
docker compose --env-file backend/.env up -d postgres  # PostgreSQL 17 en el puerto DB_PORT (5432 por defecto)
```

- Si ya tenés PostgreSQL instalado usando el 5432, poné `DB_PORT=5433` en `backend/.env`.
- **Ojo:** `docker compose up -d` sin `postgres` levanta todo (Prueba, con datos) y ocupa los puertos 8080 y 5173
  del backend y el frontend del IDE.
- Para levantar un ambiente de prueba en tu máquina con tu puerto y tu contraseña, agregar tu `.env` antes:
  `docker compose --env-file backend/.env --env-file docker/prueba.env up -d --build`. Apagar antes el backend y el
  frontend del IDE.
- Base vacía en desarrollo: `DB_NAME=accesos_vacia` en `backend/.env`. La activación del Administrador (US-01)
  carga al arrancar el código de `ACTIVACION_TOKEN` (`GRUPO4-ACTIVAR-2026`), que vence a los
  `ACTIVACION_VIGENCIA_DIAS` y sirve una sola vez. Para probarlo de nuevo, usar otro valor y reiniciar (o borrar los
  datos de `accesos_vacia`).

## Backend

```bash
cd backend
./mvnw spring-boot:run # en Windows: mvnw.cmd spring-boot:run
```

Al arrancar, Flyway aplica los scripts de `src/main/resources/db/migration` y Hibernate valida
las entidades contra las tablas (`ddl-auto: validate`). Prueba rápida: abrir Swagger (abajo) y ver que carga la lista de endpoints.

Contrato de la API (Swagger; no está con el perfil `prod`): http://localhost:8080/swagger-ui.html

Perfiles (`SPRING_PROFILES_ACTIVE` en `backend/.env`):

| Perfil | Para qué |
|---|---|
| `dev` | Por defecto. Muestra el SQL y tolera migraciones mergeadas fuera de orden |
| `dev,seed` | `dev` + datos de prueba del camino feliz (`db/seed`) |
| `prod` | Credenciales de la BD obligatorias, sin Swagger |

### Migraciones

- Un cambio de esquema es un script nuevo en `db/migration`. Un script ya aplicado **nunca** se edita.
- Nombre con fecha y hora: `V202610201030__crear_tabla_x.sql`.
- Las bases con seed ya tienen filas: una columna nueva `NOT NULL` necesita un `DEFAULT` o completar los datos
  en el mismo script.

### Datos de prueba (seed)

Con `SPRING_PROFILES_ACTIVE=dev,seed`, Flyway también aplica `src/main/resources/db/seed`. Sin ese perfil la
base queda sin usuarios. Todos los usuarios tienen la contraseña **`Prueba123`**.

| Usuario | Rol / estado | Qué permite probar |
|---|---|---|
| `admin@seed.test` | Administrador | Gestión de barrios, Operadores y solicitudes |
| `operador@seed.test` | Operador de *Barrio Los Álamos* (Activo) | Guardias, habilitaciones, historial |
| `operador.libre@seed.test` | Operador sin barrio ("Disponible") | Asignar Operador a *Barrio San Jorge* (Inactivo). No puede iniciar sesión hasta tener barrio: "No tenés un barrio asignado…" (RN-15) |
| `guardia@seed.test` | Guardia de *Barrio Los Álamos* | Garita |
| `empresa@seed.test` | Empresa aprobada y habilitada en *Los Álamos* | Trabajadores, documentación, historial |
| `mono@seed.test` | Monotributista aprobado, **no** habilitado en *Los Álamos* | Motivo "no habilitado en el barrio" |
| `mono.pendiente@seed.test` | Solicitud pendiente | Aprobar / ver estado de la solicitud |
| `mono.rechazado@seed.test` | Solicitud rechazada con motivo | Ver motivo / corregir y reenviar |
| `mono.suspendido@seed.test` | Monotributista suspendido | Login rechazado: "Tu cuenta se encuentra suspendida" (US-04) |
| `guardia.deshabilitado@seed.test` | Guardia deshabilitado de *Los Álamos* | Login rechazado: "Tu usuario se encuentra deshabilitado" (US-04) |
| `guardia.inactivo@seed.test` | Guardia de *San Jorge* (Inactivo) | Login rechazado: "Tu barrio se encuentra inactivo" (US-04) |
| `operador.inactivo@seed.test` | Operador de *Barrio Las Lomas* (Inactivo) | Login rechazado: "Tu barrio se encuentra inactivo" (RN-15) |
| `operador.robles@seed.test` | Operador de *Barrio Los Robles* (Activo, segundo barrio) | Aislamiento entre barrios (US-42) |
| `guardia.robles@seed.test` | Guardia de *Los Robles* | Garita de otro barrio: no ve lo de *Los Álamos* (US-42). Sofía Sur (DNI 31222333) entra habilitada |
| `empresa.sur@seed.test` | Empresa aprobada (*Jardines del Sur S.R.L.*), habilitada solo en *Los Robles*, con un trabajador | Aislamiento entre Empresas (US-41): no ve los trabajadores de *Limpiezas del Norte* |

Trabajadores de la Empresa (DNI → caso): `30111222` vigente y **con ingreso abierto** (mismo DNI que el
Monotributista: dos vínculos), `30777888` vigente listo para ingresar (sin foto), `30333444` ART vencida,
`30555666` pendiente de carga, `30999000` dado de baja.

#### Datos para la demo: paginado, filtros y motivos

Dos seeds más (`V202612031200__seed_paginado` y `V202612032100__seed_egresos_automaticos`) con cuentas `*.demo`
aparte, para que cada listado tenga 2 o 3 páginas y haya egresos automáticos con motivo. Misma contraseña.

| Usuario | Qué mostrar |
|---|---|
| `admin@seed.test` | Barrios (16), Operadores (16) y Empresas y Monotributistas con varias páginas y filtros; *Servicios Generales del Plata* aparece Suspendida |
| `operador@seed.test` | Guardias (13), Empresas del barrio y el historial de *Los Álamos* con varias páginas; egresos automáticos **por suspensión** (botón "+" en Motivo) |
| `empresa.demo@seed.test` | 28 trabajadores (vigentes, vencidos, sin documentación y bajas) e historial con varias páginas; egresos automáticos **por desactivación** de *Barrio El Molino* |
| `mono.demo@seed.test` | Historial propio con varias páginas (Monotributista) |
| `guardia@seed.test` | DNI `42000101` (Claudio Vera): 5 vínculos, cada uno con un resultado distinto (ver tabla de Garita) |

Volver de Editar a un listado mantiene la página y los filtros: en `empresa.demo`, ir a la página 2 de Trabajadores,
editar uno y tocar "Descartar cambios".

Para agregar datos: un archivo nuevo y fechado por US (`V<fecha>__seed_<tema>.sql`), sin `id` escritos a mano
(son `GENERATED ALWAYS`): las relaciones se arman buscando por email, CUIT o DNI. Ver el seed base como ejemplo.

### 📋 Datos de Prueba de Garita (Seed Oficial - Barrio Los Álamos)

**Usuario Guardia de prueba:**
- **Email:** `guardia@seed.test`
- **Contraseña:** `Prueba123` (la misma de todos los usuarios de prueba)
- **Barrio:** Barrio Los Álamos (ID: 1)

| DNI | Nombre y Apellido | Vínculo / Empresa | Documentación | Estado Inicial | Caso de prueba que cubre |
|---|---|---|---|---|---|
| `30444555` | **Luis Habilitado** | Limpiezas del Norte S.A. | ART y Seguro vigentes (nov 2027) | Habilitado (Afuera) | **Ingreso exitoso (US-39 Caso 1)** y concurrencia. Pantalla verde `ACCESO HABILITADO`. |
| `30111222` | **Juan Pérez** | 1. Limpiezas del Norte S.A.<br>2. Juan Pérez (Monotributista) | ART y Seguro vigentes | Con ingreso activo (Adentro) | **Egreso exitoso (US-40 Caso 1)** y bloqueo por doble ingreso activo (US-39 Caso 3). Pantalla amarilla directa `REGISTRAR EGRESO`. |
| `30333444` | **Carlos Vencido** | Limpiezas del Norte S.A. | ART vencida (expiró hace 10 días) | Inhabilitado | **Rechazo por documentación vencida (US-39 Caso 2)**. Pantalla roja: *"documentación vencida (ART)"*. |
| `30777888` | **Ana Vigente** | Limpiezas del Norte S.A. | ART y Seguro vigentes | Habilitada (Sin foto) | **Múltiples ingresos en el día (US-39 Caso 4)** y aviso de **DNI físico por falta de foto (US-39 Caso 6)**. |
| `30555666` | **Marta Pendiente** | Limpiezas del Norte S.A. | Sin documentación | Inhabilitada | **Rechazo por falta de papeles (US-38)**. Pantalla roja: *"documentación pendiente de carga"*. |
| `30999000` | **Bruno Baja** | Limpiezas del Norte S.A. | Documentos vigentes | Dado de baja en vínculo | **Rechazo por trabajador dado de baja (US-38)**. Pantalla roja: *"baja en ese vínculo"*. |
| `32555661` | **Sergio Suspendido** | Sergio Suspendido (Monotributista) | Documentos vigentes | Perfil Suspendido | **Rechazo por empleador suspendido (US-38)**. Pantalla roja: *"Monotributista suspendido"*. |
| `31222333` | **Sofía Sur** | Jardines del Sur S.R.L. | Documentos vigentes | Pertenece a Los Robles | **Rechazo por aislamiento de barrios (US-38 / US-42)**. Pantalla roja: *"no habilitada en el barrio"*. |
| `42000101` | **Claudio Vera** | 1. Claudio Vera (Monotributista)<br>2. Mantenimiento Integral S.R.L.<br>3. Jardines del Oeste S.A.<br>4. Piletas y Riego S.R.L.<br>5. Construcciones Delta S.A. | Vigente, salvo la ART en Jardines del Oeste | 5 vínculos (Afuera) | **Elegir vínculo**: ingresa por 1 y 2; rechazado por *documentación vencida (ART)* en 3, *baja en ese vínculo* en 4 y *no habilitada en el barrio* en 5. Después de un ingreso, registrar el egreso. |

## Autenticación

- JWT **stateless** firmado (RNF-01). Contraseñas con bcrypt (RF-21).
- El frontend guarda el token en **`localStorage`** (compartido entre pestañas del mismo navegador, no con
  otro navegador ni con incógnito) y lo envía en cada petición con el header `Authorization: Bearer <token>`
  (interceptor de Axios en `shared/lib/httpClient.ts`). Sin cookies.
- El token sobrevive al cierre del navegador: cerrar sesión (RF-25) siempre borra el token. En dispositivos
  compartidos (garita), cada Guardia debe cerrar sesión al terminar su turno.
- Nunca usar `dangerouslySetInnerHTML` con datos del usuario: un XSS podría leer el token.
- **Headers de seguridad** (`frontend/nginx/seguridad.conf`): en Docker, nginx manda una Content-Security-Policy
  que solo deja cargar scripts, estilos, imágenes y llamadas de la propia app (si algo inyectara un script, el
  navegador no lo ejecuta), prohíbe meter la app en un iframe de otro sitio (clickjacking) y no muestra la versión de
  nginx. Si se agrega algo que cargue de otro dominio (una fuente, un mapa), hay que sumarlo a la CSP o el navegador
  lo bloquea: se ve en la consola como "Content Security Policy".
- Sin cookies no hay CSRF (por eso está deshabilitado en `SecurityConfig`), y CORS solo acepta los orígenes de
  `CORS_ALLOWED_ORIGINS`. La API igual se puede llamar sin el frontend (Postman, scripts): por eso sesión, rol,
  pertenencia de los datos, validaciones y reglas se controlan siempre en el backend.
- **Política de contraseñas (US-44):** todo DTO que **define** una contraseña (registro, alta de Operador y Guardia,
  cambio, recupero, activación) la marca con `@PasswordSegura` (`common/security`): mínimo 8 caracteres, una
  mayúscula, una minúscula y un número, y como máximo 72 bytes (límite de bcrypt). El login no la usa.
- Duración: **8 horas** (`JWT_EXPIRATION_SECONDS=28800`), una jornada de trabajo. No hay refresh token:
  al vencer, el backend responde 401 y el usuario vuelve a iniciar sesión.
- El estado del usuario (suspendido, Guardia deshabilitado, barrio inactivo) se valida en la BD en cada
  petición (US-43), así que un token vigente no permite operar a quien fue dado de baja.

## Errores de la API (formato único)

Todos los errores salen por `common/exception/GlobalExceptionHandler` con el mismo formato
(RFC 9457, `application/problem+json`):

```json
{
  "status": 422,
  "code": "BARRIO_SIN_OPERADOR",
  "detail": "No se puede activar un barrio sin Operador.",
  "instance": "/api/barrios/3/activar",
  "timestamp": "2026-10-22T22:30:00Z",
  "errors": [{ "field": "nombre", "message": "no debe estar vacío" }]
}
```

| Caso | Status | `code` |
|---|---|---|
| Bean Validation (`@Valid`) | 400 | `VALIDATION_ERROR` (+ `errors` por campo) |
| JSON mal formado | 400 | `MALFORMED_REQUEST` |
| Orden por un campo no permitido (`?sort=`) | 400 | `ORDEN_INVALIDO` |
| Sin token / token vencido | 401 | `UNAUTHORIZED` |
| Sin permiso para la acción | 403 | `FORBIDDEN` |
| No existe | 404 | `NOT_FOUND` |
| Regla de negocio | 422 (por defecto) | el que defina la `BusinessException` |
| Archivo demasiado grande | 413 | `FILE_TOO_LARGE` |
| Método o tipo de contenido no soportado | 405 / 415 | `METHOD_NOT_ALLOWED` / `UNSUPPORTED_MEDIA_TYPE` |
| Error no previsto | 500 | `INTERNAL_ERROR` (el detalle queda solo en el log) |

Reglas del equipo:
- **Backend:** los Services lanzan `BusinessException("CODIGO", "Mensaje para el usuario")` o
  `NotFoundException`. Nunca se arma una respuesta de error a mano en un Controller.
- **Listados paginados (RNF-08):** recibir `Pageable` y devolver `PageResponse<T>` (`common/paging`);
  en el frontend, el tipo `PageResponse<T>` de `shared/types/page.ts`. `page` empieza en 0.
- **Frontend:** usar `shared/lib/apiError.ts`: `getErrorMessage(error)` para mostrar el mensaje y
  `form.setFields(toFormFieldErrors(error))` para marcar los campos de un formulario de Ant Design.

## Correo (T-04)

`common/correo/CorreoService` manda los correos del sistema por SMTP, configurado con variables de entorno
(`MAIL_HOST`, `MAIL_PORT`, `MAIL_USERNAME`, `MAIL_PASSWORD`, `MAIL_SMTP_AUTH`, `MAIL_SMTP_STARTTLS`, `MAIL_FROM`).

- **Pruebas en Docker:** Mailpit (`COMPOSE_PROFILES=correo` y `MAIL_HOST=mailpit` en `docker/prueba*.env`). Bandeja en
  http://localhost:8025, sin credenciales.
- **Desarrollo desde el IDE:** `docker compose --env-file backend/.env up -d postgres mailpit` y `MAIL_HOST=localhost`
  en `backend/.env`. Con `MAIL_HOST` vacío no se envía nada y el contenido del correo se muestra en el log.
- **Producción:** el SMTP real (ver `docker/produccion.env.example`; con Gmail, una contraseña de aplicación). Con el
  perfil `prod` el contenido de un correo que no se pudo enviar no va al log, porque puede traer un enlace de un
  solo uso.
- Los enlaces de los correos se arman con `APP_URL` (en Docker sale de `FRONTEND_PORT`).

## Logs (T-10)

Sirven para saber qué pasó en una instalación sin tener que reproducir el problema. Quedan activos también en `prod`;
lo que cambia es el nivel de detalle, con variables de `backend/.env` (`LOG_LEVEL`, `LOG_LEVEL_APP`, `LOG_LEVEL_SQL`,
`LOG_FILE`; ver `.env.example`).

```
WARN [6ecc564d u:5] ... GlobalExceptionHandler : Acceso denegado por permisos
WARN [6ecc564d u:5] ... RegistroPeticionesFilter : GET /api/barrios -> 403 (15 ms)
```

- Cada línea lleva `[número de pedido u:id de usuario]`: así se siguen todas las líneas de un mismo pedido y se sabe
  quién lo hizo. Cada pedido a la API termina con una línea de método, ruta (sin parámetros), estado y duración; los
  401 y 403 van como WARN.
- Ya se registran: login rechazado con el motivo, sesión rechazada con el motivo (token vencido o alterado, sesión
  cerrada, cuenta sin acceso), acceso denegado por permisos, login, logout, cambio de contraseña, aprobación y rechazo
  de perfiles, y los errores inesperados (500) con la causa completa.
- **Nunca se registran** contraseñas, tokens, códigos de activación ni datos personales (email, DNI, nombre): para
  identificar a alguien, su id. Tampoco el contenido de los pedidos.
- Niveles: `ERROR` solo para errores inesperados, `WARN` para rechazos de seguridad, `INFO` para acciones que cambian
  datos importantes (aprobar, dar de baja, activar...). Usar `private static final Logger log` (o `@Slf4j`) y
  parámetros con `{}`, nunca concatenando texto.

## Tipos de la API (generados desde Swagger)

Los tipos de TypeScript de los DTO del backend **no se escriben a mano**: se generan desde Swagger.

```bash
# con el backend corriendo en el 8080
cd frontend
npm run api:types      # regenera src/shared/api/schema.d.ts
```

- Correrlo cada vez que se crea o cambia un DTO en el backend, y **commitear `schema.d.ts`** junto con ese
  cambio (así el build no necesita el backend levantado).
- Uso: `import type { ApiSchema } from 'shared/api/types'` y `ApiSchema<'BarrioResponse'>`.
- Si alguien cambia un DTO, al regenerar los tipos el frontend marca en rojo cada lugar que quedó desactualizado.
- Los `XxxResponse` tienen todos sus campos obligatorios (`OpenApiConfig`). Si un campo puede venir `null`,
  declararlo en el record con `@Schema(types = {"string", "null"})`. En los `XxxRequest`, lo obligatorio sale de
  Bean Validation (`@NotNull`, `@NotBlank`...).

## Pruebas de la API con Postman (T-08)

La carpeta `postman/` tiene la colección `accesos.postman_collection.json`, el environment
`local.postman_environment.json` y los archivos que se suben en las pruebas (`archivos/`).

1. Levantar la app con los datos de prueba (`docker compose --env-file docker/prueba.env up -d`).
2. En Postman: **Import** → elegir los dos `.json` de `postman/` → arriba a la derecha elegir el environment
   **Local (Docker)**.
3. Para que encuentre los archivos que se suben: **Settings → General → Working directory** = la carpeta `postman/`
   del repo (si no, en esos pedidos hay que volver a elegir el archivo en la pestaña Body).
4. Correr la colección entera con **Run collection**, en orden. La carpeta "1. Inicio de sesión" guarda el token de
   cada rol y las siguientes lo usan.

- Son 134 pedidos con sus tests: camino feliz de cada rol (Administrador, Operador, Guardia, Empresa, Monotributista),
  listados con búsqueda y filtros, y los errores
  esperados: sin sesión (401), rol equivocado (403), datos inválidos (400), reglas de negocio (422 con su `code`)
  y token usado después de cerrar sesión.
- Cada corrida crea datos nuevos con un sufijo, así que se puede repetir sin reiniciar la base.
- Si el backend está en otra dirección, cambiar `baseUrl` en el environment.
- Desde la terminal (sin abrir Postman), con Node instalado:
  `npx newman run postman/accesos.postman_collection.json -e postman/local.postman_environment.json --working-dir postman`
- Si se agrega o cambia un endpoint, sumar el pedido en la carpeta del rol que lo usa, con al menos un test del
  código de respuesta.

## Frontend

```bash
cd frontend
npm install
npm run dev            # http://localhost:5173
```

No hace falta `frontend/.env`: el frontend llama a `/api` y Vite lo reenvía a `http://localhost:8080`. Si el backend
corre en otra dirección o puerto, copiar `.env.example` a `.env` y cambiar `BACKEND_URL` (ver el archivo).

```bash
# o, sin crear el archivo, solo para esta vez:
BACKEND_URL=http://localhost:8081 npm run dev
```

Estructura de `src/`:

- `app/`: providers globales (TanStack Query, Ant Design), `theme.ts` (paleta y estilos: **único lugar con
  colores**) y `layout/`: `PublicLayout` (login, activación, registro: tarjeta sobre fondo gris) y `AppLayout`
  (pantallas con sesión: menú lateral por rol; cada feature agrega su opción en `layout/menuItems.tsx`)
- `features/<dominio>/`: `api/` (llamadas HTTP + hooks de TanStack Query), `components/`, `pages/`.
  Dominios: `auth`, `barrios`, `operadores`, `guardias`, `perfiles`, `monotributista`, `trabajadores`, `garita`,
  `reportes`, `ubicaciones`
- `shared/`: `lib/` (cliente HTTP, token, errores), `components/` (tabla genérica, confirmaciones, filtros),
  `hooks/` y `types/`
- `routes/`: definición de rutas (React Router), constantes de paths y guards por rol y por estado del perfil

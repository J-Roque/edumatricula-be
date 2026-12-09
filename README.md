# EduMatrícula – Backend

API REST de **EduMatrícula**, el sistema de matrícula y registro de notas del Instituto de Educación Superior Privado Computron (Los Olivos, Lima).

Proyecto del curso IS303 Open Source Software (UPC, ciclo 2026-25).

- Frontend (SPA en Angular): [edumatricula-fe](https://github.com/J-Roque/edumatricula-fe)
- Licencia: [Apache 2.0](LICENSE)

## Tecnologías

| Tecnología | Versión | Uso |
|---|---|---|
| Java (Eclipse Temurin) | 25 LTS | Lenguaje |
| Spring Boot | 4.1.3 | Web, Data JPA, Security y Validation |
| Spring Security OAuth2 Resource Server | Gestionada por Spring Boot | Firma y validación de tokens JWT |
| springdoc-openapi | 3.2.1 | Documentación con Swagger UI |
| PostgreSQL | 18 | Base de datos (se levanta con Docker) |
| H2 | Gestionada por Spring Boot | Base de datos en memoria para las pruebas |
| Testcontainers | Gestionada por Spring Boot | PostgreSQL real en la prueba de concurrencia |
| Maven | 3.9.x (incluido con `mvnw`) | Build y dependencias |

## Requisitos

- JDK 25 (por ejemplo, Eclipse Temurin 25). En IntelliJ, elegir ese SDK en *Project Structure*
- Docker Desktop (para la base de datos y el despliegue)
- Git

No hace falta instalar Maven: el proyecto trae el Maven Wrapper (`mvnw`).

## Cómo levantar el proyecto

1. Clonar el repositorio y entrar a la carpeta:

   ```bash
   git clone https://github.com/J-Roque/edumatricula-be.git
   cd edumatricula-be
   ```

2. Levantar PostgreSQL con Docker:

   ```bash
   docker compose up -d
   ```

3. Iniciar la API en `http://localhost:8080`:

   ```bash
   ./mvnw spring-boot:run
   ```

   En Windows (CMD o PowerShell) se usa `mvnw.cmd` en lugar de `./mvnw`.

Otros comandos:

| Comando | Qué hace |
|---|---|
| `./mvnw test` | Ejecuta las pruebas (usan H2 en memoria, no necesitan Docker) |
| `./mvnw package` | Genera el `.jar` en `target/` |
| `docker compose down` | Detiene PostgreSQL (los datos se conservan) |

La documentación de la API queda en `http://localhost:8080/swagger-ui.html`.

### Sistema completo con Docker

Levanta la base de datos, la API y el frontend en contenedores. Necesita el repositorio del frontend clonado al lado, en `../edumatricula-fe` (si está en otra carpeta, definir `FRONT_DIR` en el `.env`):

```bash
docker compose --profile completo up -d --build
```

El sistema queda en `http://localhost:8081` y Swagger en `http://localhost:8081/swagger-ui.html`. El frontend llama a la API por `/api` y nginx la redirige al contenedor de la API, así que no se usa el puerto 8080. Para usar otro puerto, definir `PUERTO_WEB` en el `.env`.

`docker compose --profile completo down` detiene todo (los datos se conservan).

### Base de datos

`docker compose` crea la base `edumatricula` con usuario y contraseña `edumatricula`. Esos valores son solo para desarrollo local. Para usar otros, crear un archivo `.env` en la raíz del proyecto (no se sube al repositorio):

```
DB_USERNAME=otro_usuario
DB_PASSWORD=otra_contraseña
```

La API lee los mismos valores de las variables de entorno `DB_URL`, `DB_USERNAME` y `DB_PASSWORD`.

### Inicio de sesión y token JWT

Todas las rutas piden un token, excepto `POST /api/auth/login` y Swagger. Al arrancar por primera vez, la API crea una cuenta de secretaría para poder entrar:

| Dato | Valor por defecto (solo desarrollo) | Variable de entorno |
|---|---|---|
| Correo | `secretaria@edumatricula.local` | `SECRETARIA_CORREO` |
| Contraseña | `Secretaria2026!` | `SECRETARIA_CONTRASENA` |

Para probar en Swagger:

1. Ejecutar `POST /api/auth/login` con el correo y la contraseña. La respuesta trae `token` y `rol`.
2. Presionar **Authorize**, pegar el token y confirmar. Desde ahí, Swagger envía el token en cada petición.

El token dura 8 horas. Otras variables de seguridad:

| Variable | Valor por defecto | Para qué sirve |
|---|---|---|
| `JWT_SECRETO` | Clave de desarrollo | Firma de los tokens. En un servidor real debe cambiarse (mínimo 32 caracteres) |
| `JWT_EXPIRACION_MINUTOS` | `480` | Duración del token |
| `CORS_ORIGENES` | `http://localhost:4200` | Direcciones del frontend que pueden llamar a la API |

## Manejo de errores

Todas las respuestas de error usan el formato **Problem Details** (`application/problem+json`). El `GlobalExceptionHandler` (paquete `excepcion`) arma la respuesta; los servicios solo lanzan la excepción que corresponde:

| Código | Cuándo | Qué lanzar en el servicio |
|---|---|---|
| 400 | Datos inválidos, JSON mal formado o parámetro con tipo incorrecto | Nada: basta con `@Valid` en el controlador y las anotaciones de Bean Validation en el DTO |
| 401 | Credenciales incorrectas, o petición sin token o con un token vencido | Nada: lo maneja Spring Security |
| 403 | El rol del usuario no tiene permiso para esa ruta | Nada: lo maneja Spring Security |
| 403 | El rol sí tiene permiso, pero el recurso es de otro usuario (un docente con una sección ajena, un estudiante que pide las notas de otro) | `AccessDeniedException` de Spring Security, lanzada en el servicio |
| 404 | El recurso no existe | `RecursoNoEncontradoException` |
| 409 | Registro duplicado (DNI, correo, código de curso, etc.) | `RecursoDuplicadoException` |
| 409 | Dos usuarios modificaron el mismo registro a la vez (por ejemplo, el último cupo de una sección) | Nada: lo lanza JPA cuando la entidad tiene `@Version` |
| 422 | Se incumple una regla de negocio (sin vacantes, cruce de horario, prerrequisito, límite de créditos, plazo vencido) | `ReglaNegocioException` |
| 500 | Error no previsto | Nada: se registra en el log y el usuario recibe un mensaje genérico |

Ejemplo en un servicio:

```java
Estudiante estudiante = estudianteRepository.findById(id)
        .orElseThrow(() -> new RecursoNoEncontradoException("No existe el estudiante con id " + id));

if (estudianteRepository.existsByDni(dni)) {
    throw new RecursoDuplicadoException("Ya existe un estudiante con el DNI " + dni);
}

if (!seccion.getDocente().getCorreo().equals(correoDelUsuario)) {
    throw new AccessDeniedException("La sección no pertenece al docente");
}
```

El mensaje de `AccessDeniedException` no se muestra: el usuario siempre recibe "No tiene permiso para realizar esta operación.", para no dar pistas sobre datos ajenos.

Respuesta 404:

```json
{ "status": 404, "title": "Not Found", "detail": "No existe el estudiante con id 7", "instance": "/api/estudiantes/7" }
```

En los errores de validación (400) se agrega `errores`, con el mensaje de cada campo. El frontend puede mostrarlos junto a cada campo del formulario:

```json
{ "status": 400, "title": "Bad Request", "detail": "Los datos enviados no son válidos.", "errores": { "dni": "El DNI debe tener 8 dígitos" } }
```

El mensaje del campo `detail` es el que ve el usuario, así que debe estar en español y ser claro.

## Estructura de paquetes

El código está en `edu.upc.sistemas.edumatricula`. Cada módulo del dominio (iam, académico, matrícula, evaluación y reportes) usa las mismas capas:

```
edu.upc.sistemas.edumatricula.<modulo>/
├── interfaces/rest/   Controladores REST
│   └── dto/           Datos de entrada y salida (record) validados con Bean Validation
├── aplicacion/        Servicios con las reglas de negocio y @Transactional
├── dominio/           Entidades JPA y objetos de valor
└── infraestructura/   Repositorios Spring Data JPA
```

Los nombres de los módulos van sin tildes: `iam`, `academico`, `matricula`, `evaluacion` y `reportes`.

Lo común a todos los módulos (configuración, seguridad y manejo de errores) va en los paquetes `config` y `excepcion`.

## Registro de eventos (logs)

La API escribe sus eventos en la consola y en `logs/edumatricula.log`. El archivo rota cada día o al llegar a 10 MB y guarda 30 días de historial (configurado en `src/main/resources/logback-spring.xml`). La carpeta se cambia con la variable de entorno `LOG_PATH`. La carpeta `logs/` no se sube al repositorio.

## Flujo de trabajo con Git

Ramas:

- `main`: versiones estables. Solo el Scrum Master integra `develop` en `main` al cierre de cada sprint.
- `develop`: integra el trabajo del sprint.
- `feature/HUxx-nombre`: una rama por historia de usuario, creada desde `develop`. Ejemplo: `feature/HU02-estudiantes`.
- `chore/nombre`: configuración o tareas que no son una historia. Ejemplo: `chore/jacoco-sonarqube`.

Pasos para trabajar una historia:

1. Actualizar `develop` y crear la rama de la historia:

   ```bash
   git checkout develop
   git pull
   git checkout -b feature/HU02-estudiantes
   ```

2. Programar y hacer commits pequeños (ver la convención más abajo):

   ```bash
   git add .
   git commit -m "feat: agrega registro de estudiantes"
   git push -u origin feature/HU02-estudiantes
   ```

3. Cuando la historia funcione y sus pruebas pasen, integrarla en `develop`:

   ```bash
   git checkout develop
   git pull
   git merge feature/HU02-estudiantes
   git push
   ```

   Si aparece un conflicto, avisar al equipo antes de resolverlo para no borrar el trabajo de otro integrante.

## Convención de commits

Cada mensaje empieza con un prefijo que indica el tipo de cambio:

| Prefijo | Cuándo se usa | Ejemplo |
|---|---|---|
| `feat:` | Nueva funcionalidad | `feat: agrega endpoint de matrícula` |
| `fix:` | Corrección de un error | `fix: corrige validación de cruce de horario` |
| `test:` | Pruebas | `test: agrega pruebas de MatriculaService` |
| `docs:` | Documentación | `docs: actualiza README` |
| `chore:` | Configuración o mantenimiento | `chore: agrega JaCoCo` |
| `ci:` | Integración continua | `ci: agrega análisis de SonarQube` |

## Reglas del equipo

- No subir `target/`, `logs/`, el archivo `.env`, contraseñas, claves ni URLs reales de servidores.
- Antes de integrar en `develop`, ejecutar `./mvnw test` y comprobar que todas las pruebas pasen.

## Equipo

| Integrante | Rol | Historias de usuario |
|---|---|---|
| Villafuerte Rosales, Camila | Product Owner y desarrolladora backend | HU02, HU03, HU12 |
| Roque Ccoa, Johel | Scrum Master y desarrollador backend | HU04, HU05, HU06 |
| Utrilla Mestanza, Stephano Matías | Desarrollador frontend | HU01, HU07, HU10 |
| Prado Tenorio, Alvaro | Desarrollador full stack y QA | HU08, HU09, HU11 |

## Licencia

Este proyecto se distribuye bajo la licencia [Apache 2.0](LICENSE).

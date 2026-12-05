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
- Docker Desktop (para la base de datos)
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

Respuestas de error de seguridad (formato Problem Details):

| Código | Cuándo |
|---|---|
| 401 | Correo o contraseña incorrectos, o petición sin token o con un token vencido |
| 403 | El rol del usuario no tiene permiso para esa ruta |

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

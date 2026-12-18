# Sistema de Scouting de Vóley

Aplicación académica para registrar equipos, jugadores, partidos, sets, rotaciones y acciones técnico-tácticas.

## Requisitos

- Docker Desktop con Docker Compose.

## Levantar el sistema

Desde la raíz del repositorio:

```powershell
docker compose up --build
```

La primera ejecución descarga las imágenes y dependencias. Cuando los servicios estén listos:

- Frontend Angular: <http://localhost:4200>
- API Spring Boot: <http://localhost:8080/api/health>
- Documentación OpenAPI: <http://localhost:8080/swagger-ui/index.html>
- MySQL: `localhost:3306`

Los datos de MySQL persisten en el volumen `mysql_data` entre reinicios.

### Registro, ingreso y cuenta

Al abrir `http://localhost:4200` como visitante, la portada presenta la planilla y el scouting con ejemplos animados. **Iniciar sesión** abre `/ingresar`, donde también podés crear una cuenta o recuperar la contraseña. La aplicación guarda los equipos y partidos separados por usuario. Para una prueba rápida local, el ingreso ya aparece precargado con `demo@scouting.local` / `demo-local-only`. Esa cuenta tiene tres equipos de prueba listos: Cóndores del Plata, Marea Azul y Tormenta Andina, cada uno con plantel.

### Scouting de acciones

La pestaña **Scouting de acciones** permite elegir un partido y set, seleccionar una zona de cualquiera de los campos y registrar equipo, jugador, acción, evaluación y una observación opcional. El historial permite editar o anular acciones; las anuladas permanecen visibles. Una acción no cambia el tanteador. Es posible corregir acciones de sets ya cerrados.

El origen usa las seis posiciones de rotación; el destino usa una cuadrícula táctica independiente. Las evaluaciones históricas se conservan, pero la carga en vivo ya no las solicita.

Para registrar una jugada, tocá una camiseta o zona, elegí jugador y acción, y marcá el destino en la cancha o como pelota afuera. Seleccioná 9 zonas para carga rápida o 36 subzonas para más detalle. Cada contacto se guarda al elegir el destino; el rally sigue abierto hasta asignar el punto a un equipo. El sistema actualiza el saque y las rotaciones al cerrar el rally.

En **Lectura del partido** podés consultar todos los sets o uno en particular, filtrar por equipo ejecutor, jugador y habilidad, y ver cuántas acciones activas corresponden a cada zona y evaluación. Las correcciones actualizan los recuentos. El historial de registro conserva las anulaciones.

Las zonas tácticas se numeran desde detrás de cada equipo mirando hacia la red: 4-3-2 cerca de la red, 7-8-9 en el centro y 5-6-1 en el fondo. Cada una puede dividirse en cuatro subzonas; las letras son una convención de la aplicación. Se guardan las coordenadas del centro de la celda elegida y la resolución (3 o 6 divisiones por eje), por lo que no representan un punto exacto. Los destinos históricos sin coordenadas se mantienen sin atribuirles una zona táctica precisa.

La API autenticada expone `GET /api/scouting/catalogos` y, para un set propio, `GET` y `POST /api/scouting/sets/{setId}/acciones`, `PUT /api/scouting/sets/{setId}/acciones/{id}` y `POST /api/scouting/sets/{setId}/acciones/{id}/anular`.

Para consultar el partido completo usá `GET /api/scouting/partidos/{partidoId}/acciones`. Devuelve las acciones propias ordenadas por set, fecha de registro e identificador. Cada elemento incluye `setId`, equipo, jugador, habilidad, evaluación, zona, lado, observación, fechas y `activa`.

Ejemplo de cuerpo de alta o corrección (los identificadores se obtienen de los planteles y catálogos de la cuenta):

```json
{"equipoId":2,"jugadorId":8,"habilidadId":3,"evaluacionId":1,"zonaId":4,"ladoCancha":"VISITANTE","observacion":"Ataque paralelo"}
```

El alta devuelve HTTP 201. La consulta, corrección y anulación devuelven HTTP 200. Un campo obligatorio ausente devuelve 400, un partido, set o acción inaccesible devuelve 404 y una combinación incompatible o una segunda anulación devuelve 409. Cuando corresponde a un campo, el detalle incluye el mapa `errores`.

El perfil permite editar nombre, email y paleta, cambiar la contraseña y cerrar sesión. El enlace **Olvidé mi contraseña** requiere un servidor SMTP. Copiá las variables de correo de `.env.example` a `.env`, configurá `MAIL_HOST`, usuario y contraseña, y activá `APP_MAIL_ENABLED=true`. Para pedir verificación obligatoria al registrarse, activá también `APP_REQUIRE_EMAIL_VERIFICATION=true`.

Para un despliegue público, desactivá la cuenta y los datos demo (`APP_SEED_DATA=false`), usá contraseñas propias y HTTPS (`APP_AUTH_COOKIE_SECURE=true`). El modo local mantiene `APP_AUTH_COOKIE_SECURE=false` porque el navegador accede por HTTP.

Para detener los servicios sin borrar los datos:

```powershell
docker compose down
```

## Estructura

```text
backend/    API REST Spring Boot, arquitectura por capas y persistencia JPA
frontend/   Aplicación Angular independiente
docs/       Diagrama y decisiones iniciales del modelo de datos
compose.yaml  MySQL, API y frontend para desarrollo local
```

## Desarrollo sin contenedor de aplicación

Docker Compose es el procedimiento recomendado para iniciar todo junto. Para trabajar con recarga rápida, se puede iniciar MySQL con `docker compose up mysql`, luego ejecutar el backend con `cd backend; .\mvnw.cmd spring-boot:run` y el frontend con `cd frontend; npm start`. El proxy de Angular reenvía `/api` al backend local en el puerto 8080.

Las credenciales por defecto están destinadas únicamente al entorno local. Se pueden sobrescribir con variables del archivo `.env` (ver `.env.example`). No se deben reutilizar en producción.

## Modelo de datos

El diagrama inicial y las relaciones se describen en [docs/modelo-datos.md](docs/modelo-datos.md). Los catálogos iniciales y el alcance de sus valores se describen en Scouting de acciones.

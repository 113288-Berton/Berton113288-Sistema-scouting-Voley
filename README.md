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

El frontend muestra el estado que recibe de la API. En el primer inicio se cargan dos equipos y doce jugadores de demostración por equipo. Los datos de MySQL persisten en el volumen `mysql_data` entre reinicios.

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

El diagrama inicial y las relaciones se describen en [docs/modelo-datos.md](docs/modelo-datos.md). Los catálogos se crean sin valores precargados para que el equipo defina sus escalas y zonas antes de registrar partidos reales.

# Modelo de datos inicial

Este modelo cubre el alcance de Jira SSVB-7 y SSVB-20 a SSVB-23: equipos, jugadores, partidos, sets, rotaciones, acciones y los catálogos usados para clasificar las acciones.

```mermaid
erDiagram
    EQUIPO ||--o{ JUGADOR : integra
    EQUIPO ||--o{ PARTIDO_LOCAL : juega_como_local
    EQUIPO ||--o{ PARTIDO_VISITANTE : juega_como_visitante
    PARTIDO ||--|{ SET_PARTIDO : contiene
    SET_PARTIDO ||--o{ ROTACION : registra
    EQUIPO ||--o{ ROTACION : realiza
    JUGADOR o|--o{ ROTACION : libero_elegido
    ROTACION ||--|{ POSICION_ROTACION : distribuye
    JUGADOR ||--o{ POSICION_ROTACION : ocupa
    SET_PARTIDO ||--o{ ACCION : registra
    EQUIPO ||--o{ ACCION : ejecuta
    JUGADOR o|--o{ ACCION : participa
    HABILIDAD ||--o{ ACCION : clasifica
    EVALUACION ||--o{ ACCION : califica
    ZONA_CANCHA o|--o{ ACCION : ubica

    EQUIPO {
        bigint id PK
        varchar nombre UK
    }
    JUGADOR {
        bigint id PK
        varchar nombre
        int numero_camiseta
        varchar posicion
        bigint equipo_id FK
    }
    PARTIDO {
        bigint id PK
        datetime fecha_hora
        bigint equipo_local_id FK
        bigint equipo_visitante_id FK
        varchar estado
    }
    SET_PARTIDO {
        bigint id PK
        int numero
        int puntos_local
        int puntos_visitante
        varchar estado
        bigint partido_id FK
    }
    ROTACION {
        bigint id PK
        int numero
        bigint set_partido_id FK
        bigint equipo_id FK
        bigint jugador_libero_id FK
    }
    POSICION_ROTACION {
        bigint id PK
        int posicion
        bigint rotacion_id FK
        bigint jugador_id FK
    }
    ACCION {
        bigint id PK
        datetime registrada_en
        bigint set_partido_id FK
        bigint equipo_id FK
        bigint jugador_id FK
        bigint habilidad_id FK
        bigint evaluacion_id FK
        bigint zona_cancha_id FK
        varchar observacion
    }
    HABILIDAD {
        bigint id PK
        varchar nombre UK
        varchar descripcion
        boolean activa
    }
    EVALUACION {
        bigint id PK
        varchar nombre UK
        int valor
        boolean activa
    }
    ZONA_CANCHA {
        bigint id PK
        varchar codigo UK
        varchar nombre
        boolean activa
    }
```

## Decisiones y límites del primer modelo

- Un jugador pertenece a un equipo y la combinación equipo/número de camiseta es única.
- Un partido guarda dos equipos con roles local y visitante; sus sets guardan el tanteador propio de cada parcial.
- Una rotación pertenece a un set y a un equipo. Cada asignación de cancha se guarda en `posiciones_rotacion`, con posiciones 1 a 6 y sin repetir jugador ni posición en la misma rotación. La rotación inicial también puede identificar al líbero elegido aunque no ocupe uno de esos seis lugares.
- Una acción pertenece a un set, equipo, habilidad y evaluación. El jugador puede quedar sin asignar cuando el analista registra una acción colectiva o no identifica al participante; la zona también es opcional.
- `Habilidad`, `Evaluacion` y `ZonaCancha` son catálogos editables por datos. No se precargan valores arbitrarios: la escala de evaluación y la división táctica de zonas deben definirse con los entrenadores/analistas.
- Hibernate crea/actualiza las tablas automáticamente para el entorno de desarrollo. Cuando el esquema se estabilice, conviene pasar a migraciones versionadas antes de desplegar a producción.

[![License: MIT](https://img.shields.io/badge/License-MIT-yellow.svg)](https://opensource.org/licenses/MIT)

# Sistema de almacenamiento de Pokémon

Challenge técnico construido sobre [pokeapi-reactor](https://github.com/SirSkaro/pokeapi-reactor) de **SirSkaro**
(licencia MIT, ver [LICENSE](LICENSE)). El historial de git conserva los commits originales: el trabajo del challenge
empieza después de `d6d372b`.

| Módulo | Qué es |
|--------|--------|
| [`pokeapi-client`](pokeapi-client/README.md) | La librería original: cliente reactivo de PokéAPI. Migrada a Java 21 y Spring Boot 3.5, con los bugs corregidos. Sigue siendo usable por separado. |
| `trainer-service` | Aplicación nueva: captura, almacenamiento y evolución de los Pokémon de un entrenador. |

**Por qué dos módulos.** El repositorio base no era una aplicación sino una librería publicada como paquete Maven.
Mezclar ahí controllers y persistencia la habría roto para sus usuarios. Como módulos del mismo proyecto, la librería
conserva su propósito y el servicio es un consumidor más.

## Contenido

- [Cómo levantarlo](#cómo-levantarlo)
- [Arquitectura](#arquitectura)
- [Decisiones principales](#decisiones-principales)
- [API](#api)
- [Configuración](#configuración)
- [Bugs encontrados en el código heredado](#bugs-encontrados-en-el-código-heredado)
- [Interpretaciones del enunciado](#interpretaciones-del-enunciado)
- [Mantenibilidad](#mantenibilidad)
- [Guía para nuevos integrantes](#guía-para-nuevos-integrantes)
- [Tests](#tests)
- [Alternativas evaluadas y evolución futura](#alternativas-evaluadas-y-evolución-futura)
- [Herramientas utilizadas](#herramientas-utilizadas)

Las decisiones están justificadas en [docs/adr](docs/adr) y el relevamiento previo en
[docs/analisis-inicial.md](docs/analisis-inicial.md).

## Cómo levantarlo

Requisitos: JDK 21 y Docker.

```bash
docker compose up -d
./mvnw install -DskipTests                  # instala pokeapi-client, del que depende el servicio
./mvnw spring-boot:run -pl trainer-service
```

- API: `http://localhost:8080/api/v1/trainers/{trainerId}`
- Swagger UI: `http://localhost:8080/swagger-ui.html`

Los tests levantan su propio Postgres con Testcontainers (Docker tiene que estar corriendo) y no usan la PokéAPI real:

```bash
./mvnw verify                                # cobertura en <módulo>/target/site/jacoco/index.html
```

## Arquitectura

Hexagonal, con puertos de salida solo en los bordes reales: persistencia y PokéAPI. Del lado HTTP no hay puertos de
entrada: los controllers llaman directo al caso de uso.

```mermaid
flowchart LR
    client([Cliente HTTP])
    subgraph infraIn[infrastructure - entrada]
        web[web<br/>controllers, DTOs, errores]
    end
    subgraph app[application]
        usecases[usecase<br/>CapturePokemon, GetPokemonDetail,<br/>GetActiveTeam, GetBox,<br/>MovePokemon, EvolvePokemon]
        ports{{port.out<br/>SpeciesCatalog, ItemCatalog,<br/>TrainerRepository, PokemonRepository,<br/>UnitOfWork}}
    end
    subgraph dom[domain - Java plano]
        model[Trainer, PokemonInstance,<br/>SpeciesInfo, value objects]
    end
    subgraph infraOut[infrastructure - salida]
        pokeapi[pokeapi<br/>caché, timeout, reintentos]
        persistence[persistence<br/>R2DBC]
    end
    lib[[pokeapi-client]]
    api[(PokéAPI)]
    db[(PostgreSQL)]

    client --> web --> usecases
    usecases --> model
    usecases --> ports
    pokeapi -. implementa .-> ports
    persistence -. implementa .-> ports
    pokeapi --> lib --> api
    persistence --> db
```

Recorrido de una captura:

```mermaid
sequenceDiagram
    actor C as Cliente
    participant W as PokemonController
    participant U as CapturePokemon
    participant K as SpeciesCatalog / ItemCatalog
    participant D as PokemonInstance / Trainer
    participant T as UnitOfWork
    participant R as Repositorios

    C->>W: POST /pokemon
    W->>W: valida el formato (400) y arma los value objects (422)
    W->>U: execute(command)
    par en paralelo
        U->>K: especie
        U->>K: pokébola
        U->>K: objeto equipado
    end
    K-->>U: modelo propio, desde caché o PokéAPI
    U->>D: PokemonInstance.capture(...) valida habilidad, género y movimientos
    U->>T: execute(...)
    Note over T,R: transacción, se repite si hubo colisión
    T->>R: busca al entrenador, o lo registra
    T->>D: trainer.capture(...) decide slot o baúl
    T->>R: guarda el ejemplar y el entrenador (control de versión)
    T-->>W: ejemplar y ubicación
    W-->>C: 201 + Location
```

Las llamadas a PokéAPI ocurren **antes** de abrir la transacción, para no retener una conexión a la base mientras se
espera a un servicio externo.

| Paquete | Contenido | Puede depender de |
|---------|-----------|-------------------|
| `domain` | Reglas de negocio. Java puro, inmutable salvo `Trainer`. | nada más |
| `application` | Casos de uso y puertos de salida. | `domain`, Reactor |
| `infrastructure` | Web, persistencia, PokéAPI y configuración de Spring. | todo, salvo que `web` no conoce `persistence` ni `pokeapi`, y solo `pokeapi` y `config` usan la librería |

Dentro de cada capa, las clases se agrupan por tipo. El dominio es la excepción: se agrupa por concepto, porque sus
reglas internas (como `StatRange`) no son públicas.

```
com.betwarrior.trainer
├── domain
│   ├── pokemon          PokemonInstance y sus value objects
│   ├── species          SpeciesInfo, cadenas evolutivas
│   ├── trainer          Trainer, ubicaciones y límites
│   └── exception        reglas violadas
├── application
│   ├── usecase          un caso de uso por clase (los que reciben muchos datos, con su Command)
│   ├── dto              resultados (StoredPokemon, ActiveTeam, Page) y el destino de un movimiento
│   ├── exception        fallas de infraestructura que los casos de uso conocen
│   └── port/out         puertos de salida
└── infrastructure
    ├── web
    │   ├── controller   PokemonController, StorageController
    │   ├── dto          requests y responses
    │   ├── error        ApiExceptionHandler (RFC 7807)
    │   ├── openapi      configuración de springdoc y @Problem
    │   └── validation   @Slug
    ├── persistence
    │   ├── entity       filas de las tablas (*Row)
    │   ├── repository   adaptadores R2DBC de los repositorios
    │   └── transaction  UnitOfWork con reintentos
    ├── pokeapi
    │   ├── catalog      adaptadores de SpeciesCatalog e ItemCatalog
    │   ├── client       PokeApiGateway: timeout, reintentos, errores
    │   ├── mapper       de los POJOs de la librería al modelo propio
    │   └── cache        caché con Caffeine
    └── config           beans y propiedades (las de concurrencia están junto a UnitOfWork)
```

`ArchitectureTest` hace cumplir estas reglas con ArchUnit, incluida la ubicación de controllers, DTOs y filas.

### Por qué hexagonal

El enunciado pide mantenibilidad y que sea fácil sumar gente. Las reglas del dominio (límites del equipo y del baúl,
evoluciones, IVs, EVs, habilidades) son la parte que más vale y la que más cambia. Las tecnologías que la rodean
(WebFlux, Postgres, PokéAPI) pueden cambiar por motivos ajenos al negocio. Hexagonal separa las dos cosas:

- **Las reglas no dependen de la tecnología.** El dominio es Java puro: no conoce Spring, Reactor, la base ni los POJOs
  de PokéAPI. Se prueba en milisegundos y se lee sin conocer el framework.
- **Los bordes se pueden cambiar.** Pasar de PokéAPI a otra fuente, o de Postgres a otra base, toca un solo adaptador de
  `infrastructure`, más su configuración (y, para la base, las migraciones). El dominio y los casos de uso no cambian.
- **Los casos de uso se prueban sin infraestructura.** Usan fakes en memoria de los mismos puertos, y los tests de
  integración prueban los adaptadores reales por separado.

Se aplica con criterio, sin ceremonia: hay puertos solo donde hay un borde real, y los controllers llaman directo al
caso de uso porque nunca tendría otra implementación. El detalle está en el
[ADR 0001](docs/adr/0001-arquitectura-hexagonal.md).

### Principios SOLID

| Principio | Dónde se ve |
|-----------|-------------|
| **Responsabilidad única** | Un caso de uso por clase (`CapturePokemon`, `MovePokemon`, `EvolvePokemon`…). Cada adaptador hace una sola cosa: `PokeApiGateway` resiliencia, `PokeApiMapper` traducción, `CatalogCache` caché, `ApiExceptionHandler` errores HTTP. |
| **Abierto/cerrado** | Una regla nueva es un `RuleViolationException` con otro código, o una subclase de `StorageConflictException`, más su texto en `messages.properties`. El handler de errores no se modifica. |
| **Sustitución de Liskov** | Cada puerto tiene el adaptador real y un fake de los tests (`FakeCatalog`, `InMemoryTrainerRepository`…) que cumplen el mismo contrato, así que los casos de uso no saben cuál reciben. |
| **Segregación de interfaces** | Puertos chicos y separados: `SpeciesCatalog` e `ItemCatalog` por un lado, `TrainerRepository` y `PokemonRepository` por otro, `UnitOfWork` aparte. Cada caso de uso recibe solo los que usa. |
| **Inversión de dependencias** | `application` define los puertos y `infrastructure` los implementa: las dependencias apuntan hacia el dominio. Los casos de uso no tienen anotaciones de Spring y se arman por constructor en `UseCaseConfiguration`. |

## Decisiones principales

| Regla o necesidad | Decisión | Detalle |
|-------------------|----------|---------|
| Cada ejemplar es único y sus valores tienen rangos | Los valores con rango (IVs, EVs, nivel, movimientos) son value objects que no se pueden construir inválidos. Las reglas que dependen del catálogo o del reloj se validan en las fábricas (`CaptureMetadata.register`, `PokemonInstance.capture`). Cada regla se escribe una sola vez | `domain/pokemon` |
| Límites de equipo y baúl, slots explícitos | El agregado `Trainer` decide dónde vive cada ejemplar | [ADR 0001](docs/adr/0001-arquitectura-hexagonal.md) |
| Dos capturas simultáneas no pueden romper esos límites | Versión optimista, slot único en la base y reintento acotado | [ADR 0005](docs/adr/0005-concurrencia.md) |
| Habilidad, movimientos y género dependen de la especie | El dominio valida contra un modelo propio, sin conocer los POJOs de PokéAPI | [ADR 0001](docs/adr/0001-arquitectura-hexagonal.md) |
| La evolución conserva identidad y slot | `PokemonInstance` es inmutable: evolucionar devuelve el mismo ejemplar con otra especie y habilidad. La ubicación no se toca | `PokemonInstance.evolveTo` |
| PokéAPI es externa y puede fallar | Caché, timeout y reintentos. Se degrada al leer, se rechaza al escribir | [ADR 0004](docs/adr/0004-cache-y-resiliencia-pokeapi.md) |
| La vista del equipo combina varias fuentes | Llamadas en paralelo y sin repetir especies | [ADR 0002](docs/adr/0002-reactor-en-los-bordes.md) |
| Los límites pueden cambiar | Configuración, no constantes | [Configuración](#configuración) |
| El cliente necesita errores predecibles | RFC 7807 con `code` estable, en un único handler | [Errores](#api) |

## API

Base: `/api/v1/trainers/{trainerId}`, con `trainerId` UUID. Hay una colección lista en [requests.http](requests.http).

| Método | Ruta | Descripción | Respuestas |
|--------|------|-------------|------------|
| POST | `/pokemon` | Captura un ejemplar y lo ubica | 201, 400, 409, 422, 503 |
| GET | `/pokemon/{pokemonId}` | Detalle completo | 200, 400, 404 |
| GET | `/team` | Equipo combinado con los datos de cada especie | 200, 400 |
| GET | `/box?page=0&size=20` | Baúl paginado | 200, 400 |
| PUT | `/pokemon/{pokemonId}/location` | Mueve entre equipo y baúl | 200, 400, 404, 409, 422 |
| POST | `/pokemon/{pokemonId}/evolutions` | Evoluciona un miembro del equipo | 200, 400, 404, 409, 422, 503 |

```bash
BASE=http://localhost:8080/api/v1/trainers/7c9e6679-7425-40de-944b-e07fc1f90ae7
```

**Capturar.** `effortValues`, `heldItem` y `shiny` son opcionales. `species` acepta nombre o id.

```bash
curl -i -X POST $BASE/pokemon -H 'Content-Type: application/json' -d '{
  "species": "magikarp",
  "ability": "swift-swim",
  "nature": "JOLLY",
  "gender": "FEMALE",
  "shiny": true,
  "individualValues": {"hp": 31, "attack": 31, "defense": 20, "specialAttack": 5, "specialDefense": 12, "speed": 31},
  "effortValues": {"hp": 4, "attack": 252, "defense": 0, "specialAttack": 0, "specialDefense": 0, "speed": 252},
  "moves": ["splash", "tackle"],
  "heldItem": "leftovers",
  "origin": {"pokeball": "ultra-ball", "capturedAt": "2024-05-01T10:30:00Z", "level": 15, "location": "kanto-route-22"}
}'
```

```
HTTP/1.1 201 Created
Location: /api/v1/trainers/7c9e6679-7425-40de-944b-e07fc1f90ae7/pokemon/9b3fa2f2-ed46-421e-bc4f-eb2dfc5dae1f
```

**Consultar.**

```bash
POKEMON=<id devuelto por la captura>

curl $BASE/pokemon/$POKEMON
curl $BASE/team
curl "$BASE/box?page=0&size=20"
```

`/team` agrega a cada ejemplar los tipos, stats base y sprite de su especie (el shiny si corresponde), más las **stats
reales** calculadas con la fórmula oficial. Si PokéAPI no responde, devuelve 200 igualmente con `species: null`,
`stats: null` y `degraded: true`.

**Mover.** Sin `slot` se usa el primero libre. Es idempotente: mover a donde ya está no falla.

```bash
curl -X PUT $BASE/pokemon/$POKEMON/location -H 'Content-Type: application/json' -d '{"location": "BOX"}'
curl -X PUT $BASE/pokemon/$POKEMON/location -H 'Content-Type: application/json' -d '{"location": "TEAM", "slot": 2}'
```

**Evolucionar.** `ability` es opcional.

```bash
curl -X POST $BASE/pokemon/$POKEMON/evolutions -H 'Content-Type: application/json' -d '{"targetSpecies": "gyarados"}'
```

**Errores.** Siempre [RFC 7807](https://www.rfc-editor.org/rfc/rfc7807) (`application/problem+json`). Los de la tabla
llevan un `code` estable para que el cliente no dependa del texto. Los que resuelve el framework (ruta inexistente, 405,
413, 415) no lo llevan: alcanza con el estado.

Los textos (`detail` y los mensajes de `errors`) están en inglés y salen de
[`messages.properties`](trainer-service/src/main/resources/messages.properties), incluidos los de Bean Validation y los
que arma Spring. `detail` se resuelve con el `Accept-Language` del request, así que para traducirlo alcanza con agregar
`messages_<idioma>.properties`. Los mensajes de Bean Validation dentro de `errors` usan, en cambio, el idioma por defecto
del servidor: WebFlux no expone el idioma del request al validar. Con un solo idioma no hay diferencia; con más, habría
que resolverlos en el handler. Sin traducción, la respuesta queda en inglés aunque el servidor corra en otro idioma.

El mismo archivo guarda los textos de las excepciones internas (`InvariantViolationException`: datos corruptos o bugs,
que nunca llegan al cliente) y de los logs. Esos se leen siempre en inglés con `ErrorMessages`, que usa
`java.util.ResourceBundle` para que el dominio siga sin depender de Spring. `ErrorMessagesTest` falla si un `throw`, un
`super(...)` o un log del código tienen texto escrito a mano en lugar de una clave.

```json
{
  "type": "about:blank",
  "title": "Unprocessable Entity",
  "status": 422,
  "detail": "magikarp cannot have the ability levitate",
  "instance": "/api/v1/trainers/7c9e6679-7425-40de-944b-e07fc1f90ae7/pokemon",
  "code": "ABILITY_NOT_ALLOWED"
}
```

| Estado | Cuándo | Códigos |
|--------|--------|---------|
| 400 | Payload o parámetros mal formados. Incluye `errors` con el campo y el problema (en un enum, los valores válidos), salvo que el JSON ni siquiera se pueda leer | `MALFORMED_REQUEST` |
| 404 | El entrenador no tiene ese Pokémon | `POKEMON_NOT_FOUND` |
| 409 | Estado actual incompatible | `STORAGE_FULL`, `TEAM_FULL`, `BOX_FULL`, `SLOT_OCCUPIED`, `CONCURRENT_UPDATE` |
| 422 | Regla de dominio violada | `UNKNOWN_SPECIES`, `UNKNOWN_ITEM`, `ABILITY_NOT_ALLOWED`, `GENDER_NOT_ALLOWED`, `MOVE_NOT_LEARNABLE`, `INVALID_MOVES`, `INVALID_INDIVIDUAL_VALUES`, `INVALID_EFFORT_VALUES`, `INVALID_LEVEL`, `NOT_A_POKEBALL`, `CAPTURE_IN_THE_FUTURE`, `CAPTURE_BEFORE_THE_FIRST_GAMES`, `INVALID_SLOT`, `NOT_IN_TEAM`, `INVALID_EVOLUTION` |
| 503 | PokéAPI no responde. Incluye `Retry-After` | `CATALOG_UNAVAILABLE` |
| 500 | Error inesperado. El detalle queda en el log, nunca en la respuesta | `UNEXPECTED_ERROR` |

## Configuración

Cualquier propiedad puede definirse como variable de entorno (`trainer.team.max-size` → `TRAINER_TEAM_MAXSIZE`).

| Propiedad | Default | Descripción |
|-----------|---------|-------------|
| `trainer.team.max-size` | `6` | Máximo de miembros del equipo activo. Los slots válidos van de 1 a este valor |
| `trainer.box.max-size` | `30` | Capacidad del baúl. 30 es lo que entra en una caja de PC de los juegos |
| `trainer.concurrency.max-retries` | `5` | Reintentos ante colisión de escrituras |
| `trainer.concurrency.backoff` / `max-backoff` | `20ms` / `500ms` | Espera inicial y máxima entre reintentos |
| `trainer.pokeapi.cache.ttl` | `24h` | Vida de las especies, cadenas e ítems en caché |
| `trainer.pokeapi.cache.max-size` | `2000` | Entradas máximas por caché |
| `trainer.pokeapi.resilience.timeout` | `3s` | Timeout por intento |
| `trainer.pokeapi.resilience.max-retries` / `backoff` | `2` / `200ms` | Reintentos ante fallas transitorias |
| `skaro.pokeapi.base-uri` | `https://pokeapi.co/api/v2/` | URL de PokéAPI. Debe terminar en `/` |
| `skaro.pokeapi.max-bytes-to-buffer` | `2000000` | Tamaño máximo de respuesta |
| `DB_HOST`, `DB_PORT`, `DB_NAME`, `DB_USER`, `DB_PASSWORD` | `localhost`, `5432`, `trainer` | Conexión a Postgres, compartida con `docker-compose.yml`. Los defaults son solo para desarrollo local |

## Bugs encontrados en el código heredado

Cada corrección tiene un test que fallaba antes y pasa después.

- **Los listados de distintos recursos compartían la entrada de caché: pedir `Ability` y después `Berry` devolvía abilities.** La key incluye el tipo de recurso.\
  Test: `ReactiveCachingPokeApiClientListCacheTest`.
- **`Region` apuntaba a `pokemon-region` (400).** Apunta a `region`.\
  Test: `PokeApiReactorEndpointConfigurationTest`.
- **`CacheMono` está deprecado y además cacheaba errores: una falla transitoria se repetía hasta expirar.** Se reemplazó por operadores de Reactor. Se quitó la dependencia `reactor-extra`.\
  Test: `ReactiveCacheManagerCacheFacadeTest`.
- **`Item.category` era una lista y PokéAPI devuelve un objeto: ningún ítem se podía leer.** Es un único recurso.\
  Test: `RealPayloadDeserializationTest`.
- **`EvolutionChain` y otros cinco recursos tenían endpoint pero no implementaban `PokeApiResource`: no se podían pedir.** Lo implementan, y el registro ahora lo exige en compilación.\
  Test: `RealPayloadDeserializationTest`.
- **El buffer por defecto (565 KB) no alcanzaba para `/pokemon/mew` (743 KB).** Pasa a 2 MB.\
  Test: `PokeApiReactorBaseConfigurationTest`.
- **`@Valid` en un `@Bean` no validaba: sin `base-uri` había un `NullPointerException`.** `@Validated` en la clase de propiedades.\
  Test: `PokeApiReactorBaseConfigurationTest`.
- **El README documentaba `max-buffer-size`, que no existe.** Es `max-bytes-to-buffer`.

También se migraron `javax.validation` → `jakarta.validation` y `PropertyNamingStrategy` → `PropertyNamingStrategies`.

## Interpretaciones del enunciado

| Tema | Decisión |
|------|----------|
| **IVs** ("6 estadísticas arrancando desde el valor 1 + genética de 0 a 31") | Las stats base son de la especie y vienen de PokéAPI. Los IVs (0–31) son el componente genético de cada ejemplar. El "desde 1" describe las stats base: no las elige el cliente ni se guardan, así que se confía en PokéAPI y no se validan. Las stats finales se calculan en la vista del equipo, la única que combina el ejemplar con su especie. |
| **Límites** | Equipo 6, como en los juegos. Baúl 30, el tamaño de una caja. Ambos configurables. Si se reduce un límite, nadie pierde Pokémon: solo se bloquean nuevos ingresos. |
| **Equipo y baúl llenos** | No se puede mover entre ambos: el destino tiene que tener menos ejemplares que su límite. El enunciado pide trasladar, no intercambiar. Un intercambio atómico sería la primera operación a agregar; requiere hacer diferible la constraint del slot. |
| **Historial** | Es la metadata de captura (OT, Pokéball, fecha, nivel y ubicación), que la evolución no toca. Las especies anteriores no se guardan. Si hicieran falta, sería una tabla de evoluciones propia: no cambia el ejemplar. |
| **Fecha de captura** | La informa el cliente, porque permite cargar capturas pasadas. Se rechaza el futuro y lo anterior al 27/02/1996, el lanzamiento de los primeros juegos. Se guarda con precisión de microsegundos, la de PostgreSQL. A diferencia del OT, la informa el cliente; no hace falta protegerla porque no da derechos sobre el ejemplar. |
| **Set de movimientos** | De 1 a 4, sin repetir. El enunciado solo fija el máximo: el mínimo es como en los juegos. Se valida que la especie pueda aprenderlos por algún método, sin mirar el nivel. |
| **Objeto equipado** | Cualquier ítem que exista en PokéAPI. No se valida si tiene sentido equiparlo. |
| **Entrenador** | Se crea implícitamente en su primera captura. Sin autenticación, `trainerId` viene en el path. Un entrenador desconocido tiene equipo y baúl vacíos (200). |
| **Equipo vacío** | Permitido: el enunciado no lo prohíbe. |
| **OT** | Es quien captura, no un dato del request: así no se puede falsificar, y queda separado del dueño actual si en el futuro hay intercambios. |
| **Naturalezas** | Enum en el dominio. Son 25 desde 2002 y las reglas dependen de ellas: consultarlas agregaría una falla posible sin aportar información. |
| **Pokéball** | Además de existir como ítem, tiene que ser una pokébola según su categoría. Capturar con una poción es 422. |
| **Ubicación de origen** | Texto libre (hasta 100 caracteres). El enunciado no pide validarla. |
| **Especies con varias formas** | Se usa la variedad por defecto (`wormadam` → `wormadam-plant`). Las formas regionales no se modelan. |
| **Especie o ítem inexistente** | 422: el formato es correcto, el contenido no. |
| **Género al evolucionar** | Se preserva. Si la especie destino no lo admite (Kirlia hembra → Gallade), es 422: es una invariante del ejemplar, no un requisito situacional. Por eso Nincada → Shedinja no es posible. |
| **Condiciones de evolución** | No se validan nivel, ítem ni otro disparador: alcanza con que el destino sea el paso siguiente en la cadena. El enunciado pide validar la cadena, y las condiciones de PokéAPI son muy variadas (hora del día, amistad, intercambio). |
| **Movimientos al evolucionar** | Se conservan aunque la nueva especie no pueda aprenderlos, como en los juegos. |

## Mantenibilidad

| Cambio probable | Qué se toca |
|-----------------|-------------|
| Otro límite de equipo o baúl | Configuración |
| Una regla de captura o evolución | Una clase de `domain` y su test |
| Un endpoint nuevo | Un caso de uso, su bean y un método de controller |
| Otra base de datos | `infrastructure/persistence`, su configuración y las migraciones |
| PokéAPI cambia su formato | Los POJOs de `pokeapi-client` y `pokeapi/mapper/PokeApiMapper` |
| Un código de error nuevo | Quien lo lanza y su texto en `messages.properties` |
| Un texto de error o un idioma nuevo | `messages.properties` o un `messages_<idioma>.properties` |

Lo que evita que esto se degrade con el tiempo:

- **ArchUnit** rompe el build si una capa depende de la que no debe.
- **Cambios chicos en el código heredado.** Cada corrección de la librería es puntual y tiene un test de regresión. Los
  POJOs que no fallaban no se tocaron.
- **Tests de comportamiento**, con fakes y respuestas grabadas en vez de mocks, así refactorizar no los rompe.
- **Commits por tema** (Conventional Commits) y **ADRs** con el porqué de cada decisión.

## Guía para nuevos integrantes

Para entender qué hace el sistema, empezá por `application/usecase`: cada clase es una operación.

Ejemplo: agregar "liberar un Pokémon".

1. **Regla.** Escribí el test en `TrainerTest` y después `trainer.release(pokemonId)`. Las reglas viven en el dominio, no en el caso de uso.
2. **Puerto**, solo si hace falta algo nuevo del exterior. Por ejemplo `PokemonRepository.remove(id)`, con su implementación en `persistence/repository/R2dbcPokemonRepository` y su test en `PersistenceTest`. Actualizá también el fake de `application/port`.
3. **Caso de uso.** `ReleasePokemon` en `application/usecase`, sin Spring, con su test sobre los fakes. Si modifica datos, usá `unitOfWork.execute(...)` y **volvé a leer adentro** todo lo que vas a modificar: el bloque puede repetirse. Acá, primero `trainers.save(trainer)`, que quita de `storage` lo que el entrenador ya no tiene, y después `remove`: la clave foránea exige ese orden.
4. **Bean.** Declaralo en `UseCaseConfiguration`.
5. **Endpoint.** Método en `web/controller/PokemonController`, request y response en `web/dto`, y test en `*ApiTest`. Documentá los errores con `@Problem`.
6. **Errores.** Usá `RuleViolationException` con un código nuevo (422) o extendé `StorageConflictException` (409), y agregá su texto en `messages.properties`. El handler no cambia, y `ErrorMessagesTest` falla si falta el texto.
7. `./mvnw verify`.

## Tests

| Nivel | Cómo | Dónde |
|-------|------|-------|
| Dominio | JUnit puro, con los valores de borde | `domain/**` |
| Casos de uso | Fakes en memoria y `StepVerifier` | `application/usecase` |
| PokéAPI | MockWebServer con respuestas reales grabadas, recortadas en los campos que no se usan | `infrastructure/pokeapi/**` |
| Persistencia y concurrencia | Testcontainers | `PersistenceTest` |
| HTTP de punta a punta | `WebTestClient` + Testcontainers + MockWebServer | `infrastructure/web/controller` |
| Arquitectura | ArchUnit | `ArchitectureTest` |

### Revisión adversarial

Con el servicio terminado, se lo atacó a propósito para buscar lo que los tests no cubrían:

- **Entradas maliciosas o absurdas:** JSON roto, tipos equivocados, enums inexistentes, caracteres de control, fechas
  imposibles.
- **Respuestas falsas o corruptas de PokéAPI:** campos faltantes, nombres vacíos, gigantes o con caracteres de control.
- **Secuencias que rompen invariantes:** cambiar los límites con datos ya guardados, mover y evolucionar a la vez.
- **Acceso a Pokémon de otro entrenador.**
- **Agotamiento de recursos:** miles de requests cancelados a mitad de la transacción.

En paralelo se revisó el código contra el enunciado, punto por punto. De ahí salió la sección
[Interpretaciones del enunciado](#interpretaciones-del-enunciado).

Cada hallazgo real se corrigió con un test que fallaba antes y pasa después:

- **Si se bajaba el límite del equipo (de 6 a 2) con 5 Pokémon en los slots 2 a 6, una captura ocupaba el slot 1 libre y el equipo quedaba con 6.** El límite cuenta miembros, no números de slot: con tantos miembros como el límite o más, las capturas van al baúl y no entra nadie desde el baúl. Reordenar el equipo sigue permitido.\
  Tests: `TrainerTest.aCaptureGoesToTheBoxEvenWhenALowSlotIsFree`, `aBoxedPokemonCannotEnterAFullTeam`.
- **La tabla de ubicaciones conservaba Pokémon que el entrenador ya no tenía.** Al guardar, se borran las ubicaciones que el agregado ya no tiene.\
  Test: `PersistenceTest.forgetsThePokemonATrainerNoLongerHas`.
- **Una respuesta incompleta de PokéAPI daba 500, y un nombre corrupto podía llegar a la base.** Se trata como catálogo no disponible (503), y el equipo se muestra degradado.\
  Tests: `PokeApiSpeciesCatalogTest.reportsIncompleteSpeciesAsUnavailable`, `reportsNamesThatCannotBeStoredAsUnavailable`, `StorageApiTest.theTeamDegradesWhenPokeApiSendsIncompleteData`.
- **La ubicación de captura aceptaba caracteres de control.** Se rechazan con 400.\
  Test: `CaptureApiTest.reportsTheMalformedFields`.
- **Se aceptaban capturas fechadas antes de que existiera Pokémon.** 422 si la fecha es anterior al 27/02/1996.\
  Test: `CaptureMetadataTest.rejectsACaptureBeforeTheFirstGames`.
- **Algunos 400 no decían qué campo estaba mal.** Todo 400 con un campo identificable lo nombra, y los enums listan los valores válidos. Un JSON ilegible no lleva `errors`.\
  Tests: `CaptureApiTest.namesTheAcceptedValuesOfAnInvalidEnum`, `anUnreadableBodyBlamesNoField`.
- **Nada impedía consultar PokéAPI dentro de una transacción, ni probaba la carrera entre mover y evolucionar.** Los fakes fallan si el catálogo se consulta con una transacción abierta, y la evolución se revalida dentro de ella.\
  Test: `EvolvePokemonTest.rejectsAPokemonMovedToTheBoxWhileTheCatalogAnswered`.
- **Las caídas simuladas de PokéAPI de un test podían afectar al siguiente.** Los tests de captura y evolución simulan la caída solo en la ruta que usan, y cada test reinicia la simulación antes de empezar.\
  Tests: `isUnavailableWhenPokeApiDoesNotRespond` en `CaptureApiTest` y `EvolutionApiTest`.

Lo que se sospechó y resultó no ser un problema también queda registrado:

- **Pokémon de otro entrenador:** responde 404, sin revelar que el Pokémon existe (`GetPokemonDetailTest.doesNotRevealPokemonOfOtherTrainers`).
- **Agotamiento del pool de conexiones:** con 12.000 requests cancelados a mitad de la transacción, el pool no perdió ninguna conexión (verificado a mano, sin test automatizado).
- **Ítem sin categoría:** ya respondía 503, no 500 (verificado a mano).

Queda fuera de alcance la suplantación de entrenadores. No hay autenticación: el `trainerId` viaja en el path y quien lo
conoce puede operar con él. En producción iría detrás de un proveedor de identidad, y el id saldría del token.

## Alternativas evaluadas y evolución futura

| Alternativa | Por qué no ahora |
|-------------|------------------|
| Spring MVC + virtual threads (Java 21) | Código más simple, y una muy buena opción para un servicio nuevo desde cero. Pero la librería base ya es reactiva, así que WebFlux evita bloquear en cada llamada. Como el dominio no conoce Reactor, migrar afectaría solo a los bordes. |
| Spring Boot 4 | Se eligió la última 3.x. Saltar a 4 implica Jackson 3, y la librería está construida sobre los codecs de Jackson 2. Sería la próxima migración. |
| Formas regionales, intercambio y liberación de Pokémon | Fuera del enunciado. El OT ya está separado del dueño, así que el intercambio no cambia el modelo: alcanza con guardar primero a quien entrega y después a quien recibe. |
| MongoDB reactivo | El ejemplar encaja bien como documento, pero los límites y slots se protegen mejor con constraints y transacciones relacionales. |
| Redis como caché distribuida | Con una instancia alcanza Caffeine. Con varias, evita que cada una caliente su caché. |
| JWT | Fuera de alcance. El `trainerId` saldría del token en vez del path. |
| Eventos de dominio (`PokemonCaptured`, `PokemonEvolved`) a Kafka | Sin consumidores todavía. Se publicarían con un outbox en la misma transacción. |
| Observabilidad (Micrometer, tracing) | Lo primero que agregaría: métricas de aciertos de caché, latencia de PokéAPI y colisiones. |
| Circuit breaker y rate limiting hacia PokéAPI | El caché y los reintentos acotados ya limitan la carga. Con más tráfico, Resilience4j en `PokeApiGateway`. |

## Herramientas utilizadas

| Para | Herramienta |
|------|-------------|
| Lenguaje y build | Java 21, Maven multi-módulo con wrapper |
| Aplicación | Spring Boot 3.5 (WebFlux, Validation), Project Reactor |
| Persistencia | PostgreSQL 17, R2DBC, Spring Data R2DBC, Flyway |
| Caché | Caffeine |
| Documentación de API | springdoc-openapi (Swagger UI), `requests.http` |
| Tests | JUnit 5, AssertJ, reactor-test, MockWebServer, Testcontainers, Mockito (tests de la librería) |
| Calidad | ArchUnit, JaCoCo |
| Entorno y CI | Docker Compose, GitHub Actions |
| Asistencia de IA | Claude Code, como indican los commits (`Co-Authored-By`) |

## Historia del proyecto

El repositorio nació como **pokeapi-reactor**: *a non-blocking, reactive API client for
[PokeAPI](https://pokeapi.co/) with caching for Spring Boot projects*. Su documentación de uso se conserva en
[pokeapi-client/README.md](pokeapi-client/README.md).

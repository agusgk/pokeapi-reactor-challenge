# Análisis inicial de pokeapi-reactor

Relevamiento hecho sobre el commit `d6d372b` antes de modificar nada. Línea de base: la suite
original pasa completa con JDK 11. Además se deserializó una respuesta real de cada uno de los 45
endpoints registrados usando el decoder de la propia librería.

## Bugs conocidos de antemano, verificados

| # | Hallazgo | Verificación |
|---|----------|--------------|
| 1 | **Colisión de caché en listados.** `ReactiveCachingPokeApiClient` usa `NamedApiResourceList` como nombre de caché y una key (`collection`, `collection-offset..-limit..`) que no incluye el tipo de recurso. | Lectura del código. El listado de `Berry` devuelve el de `Ability` si éste se pidió antes. |
| 2 | **Endpoint de `Region` mal mapeado** a `pokemon-region`. | `GET /region` → 200, `GET /pokemon-region` → 400. |
| 3 | **APIs obsoletas**: `CacheMono`, `PropertyNamingStrategy.SNAKE_CASE`, `javax.validation`. | Lectura del código. |

## Hallazgos adicionales

| # | Hallazgo | Impacto |
|---|----------|---------|
| 4 | **`Item.category` está tipado como lista** y PokéAPI devuelve un objeto. | Ningún `Item` real se puede deserializar. Bloquea validar Pokéball y objeto equipado. |
| 5 | **`EvolutionChain` no implementa `PokeApiResource`** (tampoco `Characteristic`, `ContestEffect`, `Gender`, `Machine` ni `SuperContestEffect`), aunque tienen endpoint registrado. | `getResource(EvolutionChain.class, ..)` no compila. Bloquea la evolución. |
| 6 | **`CacheMono` guarda señales, no valores**: los errores también quedan cacheados. | Un 500 transitorio de PokéAPI se repite hasta que expire la entrada. |
| 7 | **Buffer por defecto insuficiente** (565.000 bytes). | `/pokemon/mew` pesa hoy 743.004 bytes y falla con `DataBufferLimitException`. |
| 8 | **`@Valid` sobre un método `@Bean` no valida nada** (hace falta `@Validated` en la clase). | Sin `base-uri` falla con un `NullPointerException` en vez de un error de configuración. |
| 9 | El README documenta `skaro.pokeapi.max-buffer-size`; la propiedad real es `max-bytes-to-buffer`. | La configuración documentada se ignora en silencio. |
| 10 | Tests con `org.junit.Assert` (JUnit 4, llega por transitividad de MockWebServer). | Dependencia accidental. |

## Observaciones que no se corrigen

- Hay campos nuevos de PokéAPI sin mapear (`Pokemon.cries`, `PokemonSprites.other`, `EvolutionDetail.min_steps`…).
  Se ignoran sin error y el servicio no los necesita.
- `followResources` usa `Flux.merge`: el orden del resultado no está garantizado. Es el contrato actual
  de la librería y cambiarlo afectaría a sus usuarios.
- `base-uri` debe terminar en `/`. Se documenta.

# ADR 0004: Caché y resiliencia frente a PokéAPI

**Estado:** aceptada

## Contexto
PokéAPI es externa, gratuita y sus datos casi no cambian. Una captura necesita hasta cuatro llamadas. Las respuestas son
grandes: `/pokemon/pikachu` pesa 350 KB y `/pokemon/mew` 743 KB.

## Decisión
**Caché (Caffeine, TTL 24 h):**
- Se cachea **el modelo propio**, no los POJOs de la librería. `SpeciesInfo` guarda lo que el dominio usa, una fracción
  mínima del payload. Por eso el servicio usa el cliente **sin** caché de la librería.
- Los pedidos simultáneos de la misma clave comparten una sola llamada.
- No se cachean fallas ni inexistentes.

**Resiliencia (`PokeApiGateway`):**
- Timeout por intento, y reintentos con backoff exponencial y jitter solo para fallas transitorias: red, timeout, 5xx y
  429. Un 404 es una respuesta válida ("no existe").
- Cualquier otra falla se traduce a `CatalogUnavailableException`. El resto del sistema no conoce WebClient.

**Degradación:**
- Escrituras (captura, evolución): **503**. No se puede validar, así que no se guarda.
- Vista del equipo: **200** con `species: null` y `degraded: true`. Los datos propios del entrenador no dependen de un
  tercero.

## Alternativas
- **Usar `ReactiveCachingPokeApiClient`:** corregido y disponible, pero retiene payloads enteros y no unifica pedidos
  simultáneos.
- **Persistir las especies en Postgres:** más robusto, pero hay que sincronizarlas.
- **Circuit breaker (Resilience4j):** siguiente paso si crece el tráfico.
- **Redis:** útil con varias instancias.

## Consecuencias
- Un dato corregido en PokéAPI puede tardar hasta 24 h en verse.
- Tras un reinicio el caché está frío.
- En el peor caso, dos llamadas encadenadas con reintentos demoran cerca de 20 s antes del 503. Es configurable.

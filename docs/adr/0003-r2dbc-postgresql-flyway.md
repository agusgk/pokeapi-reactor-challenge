# ADR 0003: R2DBC + PostgreSQL + Flyway

**Estado:** aceptada

## Contexto
Hay que guardar ejemplares y ubicaciones, con límites y slots que no se pueden violar aun con requests simultáneos.

## Decisión
- **PostgreSQL con R2DBC:** driver no bloqueante, transacciones y constraints.
- **Tres tablas.** `trainer` (id y versión), `pokemon` (rasgos del ejemplar) y `storage` (dónde vive cada uno). La
  separación refleja los dos agregados: mover toca `storage`, evolucionar toca `pokemon`.
- IVs y EVs en columnas propias, no JSON: son un conjunto fijo y consultable. Los movimientos son `TEXT[]`.
- En la base van las constraints que protegen contra concurrencia (slot único, slot solo en el equipo). Los rangos de
  negocio quedan en el dominio para no duplicar reglas.
- `storage` se guarda en dos pasos: se borra lo que el entrenador ya no tiene y un único upsert toca solo las filas que
  cambiaron. Así lo guardado siempre coincide con el agregado.
- **Flyway** usa JDBC solo al arrancar. Por eso conviven ambos drivers.

## Alternativas
- **MongoDB reactivo:** el ejemplar es un buen documento, pero el slot único y los límites entre documentos exigen más
  trabajo.
- **JPA:** bloqueante, no encaja con WebFlux.

## Consecuencias
- Spring Data R2DBC no mapea objetos anidados: `PokemonRow` es plana y tiene un mapeo explícito.
- Cambios de esquema versionados y reproducibles en los tests.

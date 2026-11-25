# ADR 0002: Reactor en los bordes, dominio en Java plano

**Estado:** aceptada

## Contexto
La librería base es reactiva y una vista del equipo puede requerir varias llamadas a PokéAPI. Pero las reglas de negocio
son cálculos en memoria: no hay nada que esperar.

## Decisión
- Controllers, casos de uso, puertos y adaptadores usan `Mono`/`Flux`.
- El dominio es Java puro. Un método recibe datos ya resueltos y devuelve un valor o lanza una excepción.
- **Los puertos exponen tipos de Reactor.** Es una concesión: un puerto puro devolvería `CompletionStage` o valores, y
  habría que convertir en cada adaptador para terminar en el mismo lugar.
- `GetActiveTeam` pide las especies en paralelo con `flatMap` y sin repetir: seis Pikachu son un solo pedido.

## Alternativas
- **Spring MVC + virtual threads:** más simple de leer y depurar. Se descartó porque la librería heredada ya es
  reactiva, y es la base que propone el enunciado. El dominio no cambiaría al migrar.
- **Reactor también en el dominio:** contamina las reglas con un detalle técnico y complica los tests.

## Consecuencias
- El flujo no bloquea de punta a punta.
- `application` depende de Reactor. ArchUnit acepta esa dependencia y ninguna otra.
- Las trazas son menos directas que en código imperativo.

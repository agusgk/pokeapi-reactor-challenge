# ADR 0001: Arquitectura hexagonal aplicada con criterio

**Estado:** aceptada

## Contexto
El enunciado pide mantenibilidad, escalabilidad y que sea fácil sumar gente al equipo. Hay tres fronteras reales: HTTP, la
base de datos y PokéAPI. También existe el riesgo opuesto: llenar un servicio chico de capas que no aportan.

## Decisión
- Tres capas: `domain`, `application` e `infrastructure`. ArchUnit verifica las dependencias.
- Puertos **de salida** como interfaces (`SpeciesCatalog`, `ItemCatalog`, `TrainerRepository`, `PokemonRepository`,
  `UnitOfWork`). Cada uno tiene dos implementaciones con el mismo contrato: el adaptador y el fake de los tests.
- **Sin puertos de entrada.** Los controllers usan directamente la clase del caso de uso: nunca habría una segunda
  implementación.
- Las reglas viven en el dominio: `trainer.capture(...)`, `pokemon.evolveTo(...)` y value objects con rango que no se
  pueden construir inválidos. Lo que depende del catálogo o del reloj se valida en las fábricas.
- Dos agregados. `Trainer` decide dónde vive cada ejemplar y solo conoce ids. `PokemonInstance` conoce los rasgos del
  ejemplar e ignora dónde está. Mover no obliga a cargar 36 ejemplares completos.
- El dominio no conoce los POJOs de PokéAPI: el adaptador los traduce a `SpeciesInfo`, `EvolutionChain` e `Item`.
- Los casos de uso no llevan anotaciones de Spring: se declaran en `UseCaseConfiguration`.

## Alternativas
- **Capas clásicas (controller/service/repository):** menos archivos, pero las reglas terminan en los services y
  dependen de los POJOs externos.
- **Hexagonal completa** (puertos de entrada, mappers entre cada capa): más ceremonia sin beneficio a esta escala.
- **Ejemplares dentro del agregado `Trainer`:** más simple de guardar, pero carga todo en cada operación.

## Consecuencias
- El dominio se prueba en milisegundos y sin Spring.
- Cambiar de base o de fuente de datos afecta a un solo paquete.
- Agregar un caso de uso obliga a declarar su bean a mano.
- Los paquetes del dominio se referencian entre sí (`pokemon`, `species`, `trainer`): organizan el modelo, no son módulos.

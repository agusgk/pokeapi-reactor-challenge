# ADR 0005: Concurrencia en slots y límites

**Estado:** aceptada

## Contexto
Dos capturas simultáneas del mismo entrenador leen el mismo estado y eligen el mismo slot, o superan juntas el límite.
El conflicto es raro: un entrenador casi nunca escribe en paralelo.

## Decisión
1. **Bloqueo optimista sobre el agregado.** `trainer.version` (`@Version`) aumenta en cada escritura, incluso al
   evolucionar. Quien leyó una versión vieja falla. Esto protege los **límites**, que ninguna constraint simple expresa,
   y serializa las evoluciones del mismo ejemplar.
2. **`UNIQUE (trainer_id, slot)`** en `storage`. Segunda defensa, independiente del código. Los `NULL` del baúl no chocan.
3. **Reintento acotado** en `UnitOfWork`, con backoff exponencial, jitter y tope. Cada intento es una transacción nueva
   que vuelve a leer. Al agotarse: 409 `CONCURRENT_UPDATE`.

Dos primeras capturas simultáneas chocan por la clave primaria de `trainer` y siguen el mismo camino.

El reintento está en el adaptador y no en cada caso de uso: es un detalle de persistencia y así nadie puede olvidarlo.

## Alternativas
- **Bloqueo pesimista (`SELECT … FOR UPDATE`):** también correcto, pero la fila no existe en la primera captura y penaliza
  el caso común.
- **Aislamiento `SERIALIZABLE`:** mismo efecto con más falsos conflictos, y también exige reintentos.
- **Lock en memoria:** no sirve con más de una instancia.

## Consecuencias
- Quien escriba un caso de uso debe releer dentro de `unitOfWork.execute(...)`. Está en el contrato del puerto.
- `PersistenceTest` lanza capturas en paralelo contra un Postgres real y verifica slots y límites.

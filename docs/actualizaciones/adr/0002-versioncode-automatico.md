# ADR 0002 — versionCode derivado del número de commits

- **Estado:** propuesta
- **Fecha:** 28 nov 2026

## Contexto
El Mazo necesita comparar por `versionCode`, pero hoy casi nunca se sube a mano, así que no sirve como señal.

## Decisión
El CI calcula `versionCode = git rev-list --count HEAD` (número de commits de `main`) al compilar. `versionName` se mantiene a mano solo para mostrar.

## Consecuencias
- `versionCode` monótono y automático; el manifiesto siempre refleja algo nuevo tras cada push.
- No se puede reordenar el historial de `main` sin bajar el conteo (no se hace).
- Alternativa descartada: `github.run_number` (reinicia si se recrea el workflow).

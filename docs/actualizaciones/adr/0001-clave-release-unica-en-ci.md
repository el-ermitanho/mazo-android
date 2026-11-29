# ADR 0001 — Una clave de release fija, guardada como secreto en CI

- **Estado:** propuesta
- **Fecha:** 28 nov 2026

## Contexto
Para actualizar sin desinstalar, todos los APKs de una app deben firmarse con la misma clave. Hoy el CI usa el `debug.keystore` público del repo y Android Studio usa otra clave local.

## Decisión
Firmar los APKs distribuidos con una **clave de release** guardada como **secreto de GitHub Actions** (base64), nunca en el repo. Se evalúa **una clave común para todas las apps** (un solo secreto que administrar) frente a **una por app** (más aislada).

## Consecuencias
- Actualizaciones en sitio sin perder datos, tras una **reinstalación única** por app.
- Hay que custodiar la clave como secreto real; si se filtra o se rota, toca reinstalar.
- Recomendación inicial: **una clave común** por simplicidad (apps personales); se puede separar luego.

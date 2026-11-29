# ADR 0003 — Manifiesto versions.json público en github.io

- **Estado:** propuesta
- **Fecha:** 28 nov 2026

## Contexto
El Mazo puede consultar la API de GitHub por cada app (gasta cupo, no cubre privados sin token). Se quiere una fuente única y barata.

## Decisión
Un `versions.json` público en `el-ermitanho.github.io`, actualizado por cada `apk.yml`. El Mazo hace **una** petición a un archivo estático (sin cupo de API) y obtiene `versionCode` y URL del APK de todas las apps.

## Consecuencias
- Una sola llamada, sin límite de API, funciona para apps de código privado (publicando solo el binario).
- Hay que mantener el paso de CI que actualiza el manifiesto en el repo de Pages.
- Para apps privadas que no quieran publicar el binario: quedan fuera del manifiesto y se actualizan desde el PC.

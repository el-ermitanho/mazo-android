# Actualización de apps desde El Mazo (OTA)

Cómo una app de los Arcanos se actualiza sola en el celular, sin PC: yo hago push, GitHub la compila y publica, y **El Mazo** detecta la versión nueva, la descarga y la instala.

> Diseño del 28 nov 2026. Centrado en El Mazo (0 · El Loco), que ya es el tablero de todas las apps.

## Índice
1. [Flujo completo](01-flujo.md)
2. [Firma unificada](02-firma.md) — la pieza crítica
3. [Manifiesto `versions.json`](03-manifiesto.md)
4. [Cambios en El Mazo](04-el-mazo.md)
5. [Riesgos y operación](05-riesgos-y-operacion.md)
- [Decisiones (ADR)](adr/README.md)

## En una frase
`push` → **GitHub Actions compila y firma** con una clave fija → publica el APK y actualiza un **`versions.json`** en `el-ermitanho.github.io` → **El Mazo** lo lee, compara el `versionCode` con lo instalado y, si hay versión nueva, **descarga e instala** (con tu confirmación).

```mermaid
flowchart LR
    Y(["Claude / tú"]) -- "push" --> G["GitHub Actions<br/>compila + firma"]
    G -- "APK firmado" --> R[("Release «ultima»<br/>o Pages")]
    G -- "versionCode + URL" --> M[("versions.json<br/>en github.io")]
    M -- "lee y compara" --> Z["El Mazo (celular)"]
    R -- "descarga APK" --> Z
    Z -- "instala (con tu OK)" --> A["App actualizada"]
```

## Qué ya existe (28 nov)
- CI que compila y publica el APK al release `ultima` (`apk.yml`).
- `Versiones.kt` en El Mazo: compara **fecha de instalación vs. último commit** (API pública de GitHub, dueño `el-ermitanho`, margen 10 min).
- El catálogo en `el-ermitanho.github.io`.

## Qué cambia
- El CI firma con una **clave de release fija** (secreto), no con el `debug.keystore` público → actualizar **sin desinstalar**.
- Se publica un **manifiesto** y El Mazo compara por **`versionCode`** (más confiable que la fecha).
- El Mazo **descarga e instala** en vez de solo mandar al navegador.

## Estado (3 dic 2026)
Implementado en El Mazo: `nucleo/Manifiesto.kt` (lógica pura + `ManifiestoTest`), `datos/Actualizador.kt`,
FileProvider (`res/xml/ota_file_paths.xml`), `apk.yml` firmado y `herramientas/upsert-versions.sh`.
El asset sigue llamándose `el-mazo.apk` para no romper los enlaces del catálogo.

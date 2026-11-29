# 4. Cambios en El Mazo

## Comparar por versionCode
Hoy `Versiones.kt` compara **fecha de instalación vs. último commit**. Se agrega una comparación por **`versionCode`** (más exacta) usando el manifiesto:

- **Instalado:** `PackageManager.getPackageInfo(pkg).longVersionCode`.
- **Publicado:** `versions.json` → `apps[pkg].versionCode`.
- **Hay actualización** si `publicado > instalado`.

La comparación por fecha de commit queda como **respaldo** para apps que no estén en el manifiesto (repos privados sin binario público).

```kotlin
sealed interface Estado {
    data object AlDia : Estado
    data class HayActualizacion(val versionName: String, val versionCode: Long, val apk: String) : Estado
    data class SinDato(val motivo: String) : Estado   // privada, sin internet, no instalada
}
```

## Descargar e instalar
1. `DownloadManager` (o `HttpURLConnection`) baja el APK a la carpeta de la app.
2. Se abre el instalador del sistema con `ACTION_VIEW` + `FileProvider` (content://), `FLAG_GRANT_READ_URI_PERMISSION`.
3. Android pide **«Instalar apps desconocidas»** para El Mazo (`REQUEST_INSTALL_PACKAGES` en el manifiesto; se concede una vez) y **tú confirmas** cada instalación. No puede ser silencioso sin root/propietario del dispositivo ([ADR 0004](adr/0004-actualizacion-asistida-no-silenciosa.md)).

## En la pantalla
- En cada carta: chip **«↑ 0.2.1 disponible»** cuando hay versión nueva; al tocar, **«Actualizar»** (descarga + instala).
- Botón global **«Buscar actualizaciones»** (relee el manifiesto).
- Si la app necesita la migración de firma: **«Requiere reinstalar una vez (se pierde el progreso)»** en vez de actualizar directo.
- Estados claros: al día / disponible / privada (desde el PC) / sin internet.

## Permisos y seguridad
- `REQUEST_INSTALL_PACKAGES`: necesario para instalar; se explica por qué.
- Verificar que el APK descargado corresponde al `applicationId` esperado antes de abrir el instalador.
- Nunca descargar de una URL que no sea la del manifiesto oficial.
- El registro de El Mazo anota `ACTUALIZAR buscar/encontrada/descarga/instala`, sin datos sensibles.

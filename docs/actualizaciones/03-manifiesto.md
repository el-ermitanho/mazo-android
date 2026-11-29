# 3. Manifiesto `versions.json`

Un solo archivo público en `el-ermitanho.github.io/versions.json`. El Mazo hace **una** petición y sabe el estado de todas las apps.

## Formato
```json
{
  "generado": "2026-11-28T20:40:00Z",
  "apps": {
    "com.davidsant7e.enamorados": {
      "nombre": "VI · Los Enamorados",
      "versionCode": 8,
      "versionName": "0.2.1",
      "apk": "https://github.com/el-ermitanho/los-enamorados-android/releases/download/ultima/los-enamorados.apk",
      "sha": "1ff6ba8",
      "fecha": "2026-11-28T20:38:00Z",
      "minSdk": 26
    }
  }
}
```
- La clave es el **applicationId** (lo que El Mazo ya conoce de cada app instalada).
- `versionCode` es lo que se compara; `versionName` y `nombre` son para mostrar.

## Quién lo escribe: el CI
Cada `apk.yml`, al publicar, **actualiza su entrada** en el repo de Pages (`el-ermitanho.github.io`), con un paso que hace *checkout* del repo de Pages, modifica su propia clave en `versions.json` y hace commit. Así cada app se encarga de su línea sin pisar a las demás.

## `versionCode` automático (que no se olvide subirlo)
Hoy el `versionCode` casi nunca se sube a mano. Para que el manifiesto sea fiable, el CI lo **deriva solo** (ver [ADR 0002](adr/0002-versioncode-automatico.md)):
```
versionCode = número de commits de main  (git rev-list --count HEAD)
```
Monótono y sin tocar nada a mano. `versionName` se mantiene a mano para mostrar.

## Apps de repos privados
El manifiesto es público, pero el **APK de un release privado no se puede descargar** sin token. Dos salidas (elegir por app, [ADR 0003](adr/0003-manifiesto-en-github-io.md)):
- **Publicar solo el binario:** el CI copia el APK al repo público de Pages (el código sigue privado). El Mazo lo descarga normal.
- **Dejar «actualizar desde el PC»:** no se incluye en el manifiesto; El Mazo lo marca como hoy.

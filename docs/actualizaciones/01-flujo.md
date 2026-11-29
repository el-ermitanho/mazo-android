# 1. Flujo completo

```mermaid
sequenceDiagram
    participant Y as Claude / tú
    participant GH as GitHub (repo)
    participant CI as Actions (apk.yml)
    participant IO as github.io (versions.json)
    participant M as El Mazo (celular)
    participant U as Tú (celular)

    Y->>GH: push a main
    GH->>CI: dispara el workflow
    CI->>CI: pruebas + assembleRelease
    CI->>CI: firma con la clave de release (secreto)
    CI->>GH: sube el APK al release "ultima"
    CI->>IO: actualiza versions.json (versionCode, versionName, url, sha)
    Note over M: Al abrir El Mazo (o con un botón "Buscar")
    M->>IO: GET versions.json
    M->>M: compara versionCode publicado vs instalado
    alt Hay versión nueva
        M->>U: "Los Enamorados: 7 a 8. Actualizar"
        U->>M: Actualizar
        M->>GH: descarga el APK
        M->>U: abre el instalador (permiso "apps desconocidas")
        U->>M: Instalar
    else Al día
        M->>U: muestra "al día"
    end
```

## Piezas
| Pieza | Dónde | Qué hace |
|---|---|---|
| `apk.yml` | cada repo con CI | compila, **firma con clave fija**, publica APK + actualiza el manifiesto |
| `versions.json` | `el-ermitanho.github.io` | lista por app: `versionCode`, `versionName`, URL del APK, sha, fecha |
| `Versiones.kt` / `Actualizador` | El Mazo | lee el manifiesto, compara por `versionCode`, descarga e instala |

## Cambio clave frente a hoy
Hoy El Mazo compara por **fecha de commit** y manda al navegador a instalar a mano. El diseño pasa a comparar por **`versionCode`** (dato exacto de la app) y a **descargar/instalar desde El Mazo**.

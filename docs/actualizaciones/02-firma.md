# 2. Firma unificada (la pieza crítica)

De esto depende que la actualización **no borre el progreso**.

## El problema
Android solo instala una versión nueva **encima** de otra si **ambas están firmadas con la misma clave**. Si no, falla con «paquete en conflicto» y toca **desinstalar** (se pierden los datos).

Hoy:
- El CI firma con `firma/debug.keystore` (clave `android`, **pública en el repo**).
- Android Studio firma con **tu** clave de depuración local (otra).
- Por eso instalar el APK de CI encima del de Android Studio obliga a desinstalar.

## La solución: una clave de release fija, en secreto
1. Generar **una** clave de release (`.jks`) por app, o **una común** para todas (ver [ADR 0001](adr/0001-clave-release-unica-en-ci.md)).
2. Guardarla como **secreto de GitHub Actions** (base64), nunca en el repo:
   - `FIRMA_JKS_BASE64`, `FIRMA_PASS`, `FIRMA_ALIAS`, `FIRMA_ALIAS_PASS`.
3. El `apk.yml` la decodifica, firma `assembleRelease` y borra el `.jks` al terminar.

```kotlin
// app/build.gradle.kts — firma de release desde variables de entorno (CI); sin secretos en el repo
signingConfigs {
    create("release") {
        val jks = System.getenv("FIRMA_JKS")            // ruta al .jks decodificado en el runner
        if (jks != null) {
            storeFile = file(jks)
            storePassword = System.getenv("FIRMA_PASS")
            keyAlias = System.getenv("FIRMA_ALIAS")
            keyPassword = System.getenv("FIRMA_ALIAS_PASS")
        }
    }
}
```

## La migración (una sola vez por app)
Al pasar de la firma vieja a la de release:
1. La **primera** instalación del APK firmado con la clave de release exige **desinstalar** la versión actual → **se pierde el progreso esa vez**.
2. Desde entonces, **todas** las actualizaciones son **en sitio, sin perder nada**.

Conviene hacer la migración app por app, avisando antes (El Mazo puede marcar «requiere reinstalar una vez»).

## Seguridad
- La clave de release **jamás** en el repo (el barrido del 28 nov confirmó que los `debug.keystore` están públicos: sirven para depurar, **no** como clave de release).
- Si la clave se filtra, cualquiera puede publicar un APK que Android acepte como actualización legítima → tratarla como un secreto de verdad (rotarla implica otra reinstalación única).
- Desde el 14 dic 2026 ya no hay `debug.keystore` en los repos (auditoría del 6 dic: una llave pública con el mismo `applicationId` permitía pasar un APK ajeno por «actualización» de una instalación firmada con ella). Cada equipo firma la depuración con su propia llave; el release nunca la usó.
- Pasa por `auditoria-seguridad` antes de distribuir.

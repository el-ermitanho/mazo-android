# Llave de firma de PRUEBA (debug)

`debug.keystore` es una llave de **depuración** compartida (contraseña `android`, alias `androiddebugkey`).
Con ella firman el APK tanto Android Studio en el PC como GitHub Actions, así que se puede instalar
uno encima del otro sin desinstalar ni perder datos.

No es secreta ni sirve para publicar en Play Store: para eso se usaría otra llave, guardada aparte.

## Desde la OTA (dic 2026)
El APK **publicado** (Release «ultima», el que actualiza El Mazo) ya no usa esta llave: lo firma el CI
con la **llave de publicación** (`mazo-release`), que vive solo en los secretos de GitHub Actions.
Esta llave de prueba queda para los builds *debug* (Android Studio y los PR).

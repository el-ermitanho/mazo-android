@echo off
rem ===========================================================================
rem  Arcanos - migrar los datos de las apps viejas a las nuevas (OTA)
rem
rem  Las apps cambiaron de paquete: com.davidsant7e.* pasa a io.github.el_ermitanho.*
rem  y de firma: de debug a release. Android las ve como apps distintas, asi que
rem  sus datos no pasan solos. Este script, por cada app:
rem    1. Respalda en el PC los datos de la app vieja (run-as: era debug).
rem    2. Descarga e instala la app nueva (la misma URL que usa El Mazo).
rem    3. Deja la copia en Android/data/PAQUETE-NUEVO/files/migracion + LISTO.
rem    4. Abre la app nueva: Migracion.kt importa la copia al arrancar.
rem    5. Al final, si quieres, desinstala las viejas que quedaron migradas.
rem
rem  Requisitos: Windows 10/11, adb (Android SDK platform-tools), el celular
rem  conectado por USB con depuracion USB autorizada.
rem  Uso:  migrar-apps.bat              (todo)
rem        migrar-apps.bat respaldo     (solo respaldar en el PC, no toca el celular)
rem  Los respaldos quedan en .\respaldo-arcanos\FECHA\ (un .tar por app).
rem ===========================================================================
setlocal EnableExtensions EnableDelayedExpansion
title Arcanos - migrar datos de las apps
cd /d "%~dp0"

set "MODO=%~1"
set "GH=https://github.com/el-ermitanho/el-ermitanho.github.io/releases/download"

rem ---------------------------------------------------------------- adb
set "ADB="
where adb >nul 2>&1 && set "ADB=adb"
if not defined ADB if exist "%LOCALAPPDATA%\Android\Sdk\platform-tools\adb.exe" set "ADB=%LOCALAPPDATA%\Android\Sdk\platform-tools\adb.exe"
if not defined ADB if exist "%~dp0platform-tools\adb.exe" set "ADB=%~dp0platform-tools\adb.exe"
if not defined ADB (
  echo No encuentro adb. Instala "Android SDK platform-tools" o copia la carpeta
  echo platform-tools junto a este .bat y vuelve a correrlo.
  pause
  exit /b 1
)
"%ADB%" start-server >nul 2>&1

set /a EQUIPOS=0
for /f "skip=1 tokens=1,2" %%a in ('call "%ADB%" devices') do (
  if "%%b"=="device" set /a EQUIPOS+=1
  if "%%b"=="unauthorized" echo El celular %%a no ha autorizado esta PC: acepta el aviso en la pantalla.
)
if not "%EQUIPOS%"=="1" (
  echo Necesito exactamente UN celular conectado y autorizado. Hay %EQUIPOS%.
  pause
  exit /b 1
)

for /f %%t in ('powershell -NoProfile -Command "Get-Date -Format yyyyMMdd-HHmmss"') do set "ID=%%t"
set "RESP=%~dp0respaldo-arcanos\%ID%"
mkdir "%RESP%" >nul 2>&1
set "RESUMEN=%RESP%\resumen.txt"
set "VIEJAS_OK="
echo Migracion Arcanos %ID% > "%RESUMEN%"

echo.
echo Respaldos en: %RESP%
if /i "%MODO%"=="respaldo" (
  echo Modo SOLO RESPALDO: no se instala ni se cambia nada en el celular.
) else (
  echo Se instalaran las apps nuevas y se importaran los datos de las viejas.
  echo Las apps viejas NO se borran salvo que lo confirmes al final.
)
echo.
pause

rem          viejo                       nuevo                                    nombre            apk                                                                tipo     versionCode minimo con importador
call :migrar com.davidsant7e.mazo        io.github.el_ermitanho.mazo              "El Mazo"         "https://github.com/el-ermitanho/mazo-android/releases/download/ultima/el-mazo.apk" sin-datos 0
call :migrar com.davidsant7e.enamorados  io.github.el_ermitanho.losenamorados.app "Los Enamorados"  "%GH%/los-enamorados-ultima/los-enamorados.apk"                     datos    13
call :migrar com.davidsant7e.carro       io.github.el_ermitanho.elcarro.app       "El Carro"        "%GH%/el-carro-ultima/el-carro.apk"                                 datos    8
call :migrar com.davidsant7e.emperador   io.github.el_ermitanho.emperador.app     "El Emperador"    "%GH%/el-emperador-ultima/el-emperador.apk"                         datos    6
call :migrar com.davidsant7e.emperatriz  io.github.el_ermitanho.emperatriz.app    "La Emperatriz"   "%GH%/la-emperatriz-ultima/la-emperatriz.apk"                       datos    8
call :migrar com.davidsant7e.luna        io.github.el_ermitanho.laluna.app        "La Luna"         "%GH%/la-luna-ultima/la-luna.apk"                                   datos    5
call :migrar com.codelock.app            io.github.el_ermitanho.codelock.app      "CodeLock"        "%GH%/codelock-ultima/codelock.apk"                                 datos    8
call :migrar com.dseu1.miccheck          io.github.el_ermitanho.eljuicio.app      "El Juicio"       "%GH%/el-juicio-ultima/el-juicio.apk"                               musica   9
call :migrar com.audionovel.app          io.github.el_ermitanho.laestrella.app    "La Estrella"     "%GH%/la-estrella-ultima/audionovel.apk"                            datos    19

echo.
echo ======================= RESUMEN =======================
type "%RESUMEN%"
echo ========================================================

if /i "%MODO%"=="respaldo" goto :fin
if not defined VIEJAS_OK goto :fin
echo.
echo Apps viejas ya migradas: %VIEJAS_OK%
echo Revisa en el celular que cada app nueva tenga tus datos.
set "RESP_BORRAR="
set /p "RESP_BORRAR=Escribe SI para desinstalar esas apps viejas (Enter para dejarlas): "
if /i not "%RESP_BORRAR%"=="SI" goto :fin
for %%p in (%VIEJAS_OK%) do (
  echo Desinstalando %%p ...
  "%ADB%" uninstall %%p
)

:fin
echo.
echo Listo. Respaldos y resumen en: %RESP%
pause
exit /b 0


rem ===========================================================================
:migrar
set "VIEJO=%~1"
set "NUEVO=%~2"
set "NOMBRE=%~3"
set "URL=%~4"
set "TIPO=%~5"
set /a MINVC=%~6
set "TAR=%RESP%\%VIEJO%.tar"
set "DEST=/sdcard/Android/data/%NUEVO%/files/migracion"
echo.
echo ---------- %NOMBRE% ----------

set "VIEJA=0"
"%ADB%" shell pm path %VIEJO% 2>nul | findstr /b "package:" >nul && set "VIEJA=1"
if "%VIEJA%"=="0" echo   App vieja %VIEJO% no esta instalada.
if "%VIEJA%"=="0" if "%TIPO%"=="sin-datos" goto :instalar
if "%VIEJA%"=="0" (
  echo %NOMBRE%: sin app vieja, nada que migrar >> "%RESUMEN%"
  if /i "%MODO%"=="respaldo" goto :eof
  goto :instalar
)
if "%TIPO%"=="sin-datos" goto :instalar

rem ---- 1. respaldo de la vieja
set "RA="
for /f "delims=" %%r in ('call "%ADB%" shell "run-as %VIEJO% echo ok 2>&1"') do set "RA=%%r"
if not "!RA!"=="ok" (
  echo   No puedo leer los datos de %VIEJO%: !RA!
  echo   Solo se puede con apps debug. Exporta los datos desde la app vieja si tiene esa opcion.
  echo %NOMBRE%: NO MIGRADA, la app vieja no permite run-as >> "%RESUMEN%"
  goto :eof
)
"%ADB%" shell am force-stop %VIEJO%
"%ADB%" exec-out "run-as %VIEJO% tar cf - files shared_prefs databases 2>/dev/null" > "%TAR%"
set "TAM=0"
for %%f in ("%TAR%") do set "TAM=%%~zf"
if %TAM% LSS 1024 (
  echo   La app vieja no tiene datos guardados.
  del "%TAR%" >nul 2>&1
  echo %NOMBRE%: app vieja sin datos >> "%RESUMEN%"
  set "VIEJAS_OK=!VIEJAS_OK! %VIEJO%"
  if /i "%MODO%"=="respaldo" goto :eof
  goto :instalar
)
set /a ARCH=0
for /f %%n in ('tar -tf "%TAR%" 2^>nul ^| find /c /v ""') do set /a ARCH=%%n
echo   Respaldo: %TAR% - %TAM% bytes, %ARCH% entradas
if "%TIPO%"=="musica" (
  "%ADB%" shell "ls /sdcard/Android/data/%VIEJO%/files/Music" >nul 2>&1 && "%ADB%" pull /sdcard/Android/data/%VIEJO%/files/Music "%RESP%\%VIEJO%-Music" >nul && echo   Grabaciones respaldadas en %VIEJO%-Music
)
if /i "%MODO%"=="respaldo" (
  echo %NOMBRE%: respaldada, %TAM% bytes >> "%RESUMEN%"
  goto :eof
)

:instalar
if /i "%MODO%"=="respaldo" goto :eof
rem ---- 2. instalar la nueva desde el mismo enlace que usa El Mazo
echo   Descargando la app nueva...
curl.exe -fsSL -o "%RESP%\%NUEVO%.apk" "%URL%"
if errorlevel 1 (
  echo   No pude descargar %URL%
  echo %NOMBRE%: NO MIGRADA, fallo la descarga del APK >> "%RESUMEN%"
  goto :eof
)
"%ADB%" install -r "%RESP%\%NUEVO%.apk" > "%RESP%\%NUEVO%-install.txt" 2>&1
findstr /c:"Success" "%RESP%\%NUEVO%-install.txt" >nul
if errorlevel 1 (
  echo   Fallo la instalacion:
  type "%RESP%\%NUEVO%-install.txt"
  echo %NOMBRE%: NO MIGRADA, fallo la instalacion >> "%RESUMEN%"
  goto :eof
)
set /a VC=0
for /f "tokens=2 delims== " %%v in ('call "%ADB%" shell dumpsys package %NUEVO% ^| findstr /c:"versionCode="') do if !VC!==0 set /a VC=%%v
echo   Instalada %NUEVO% versionCode !VC!
if "%TIPO%"=="sin-datos" (
  echo %NOMBRE%: instalada, versionCode !VC! >> "%RESUMEN%"
  if "%VIEJA%"=="1" set "VIEJAS_OK=!VIEJAS_OK! %VIEJO%"
  goto :eof
)
if not exist "%TAR%" goto :eof
if !VC! LSS %MINVC% (
  echo   Esta version aun no trae el importador, se necesita versionCode %MINVC% o mayor.
  echo   Fusiona el PR de migracion de %NOMBRE%, espera el CI y vuelve a correr el script.
  echo %NOMBRE%: respaldada pero NO importada, falta la version con importador >> "%RESUMEN%"
  goto :eof
)

rem ---- 3. dejar la copia donde la app nueva la busca
"%ADB%" shell monkey -p %NUEVO% -c android.intent.category.LAUNCHER 1 >nul 2>&1
timeout /t 4 /nobreak >nul
"%ADB%" shell am force-stop %NUEVO%
"%ADB%" shell "rm -rf %DEST%; mkdir -p %DEST%"
"%ADB%" push "%TAR%" /data/local/tmp/arcanos-migracion.tar >nul
"%ADB%" shell "tar -xmf /data/local/tmp/arcanos-migracion.tar -C %DEST% 2>/dev/null; rm -f /data/local/tmp/arcanos-migracion.tar"
set /a EN_CEL=0
for /f %%n in ('call "%ADB%" shell "find %DEST% -type f | wc -l"') do set /a EN_CEL=%%n
if !EN_CEL!==0 (
  echo   No se pudo copiar a %DEST%
  echo %NOMBRE%: respaldada pero NO importada, no se pudo copiar al celular >> "%RESUMEN%"
  goto :eof
)
if "%TIPO%"=="musica" (
  "%ADB%" shell "ls /sdcard/Android/data/%VIEJO%/files/Music" >nul 2>&1 && "%ADB%" shell "mkdir -p /sdcard/Android/data/%NUEVO%/files/Music; cp -r /sdcard/Android/data/%VIEJO%/files/Music/. /sdcard/Android/data/%NUEVO%/files/Music/" && echo   Grabaciones copiadas
)
"%ADB%" shell "echo %ID% > %DEST%/LISTO"

rem ---- 4. abrir la nueva: Migracion.kt importa al arrancar
"%ADB%" shell monkey -p %NUEVO% -c android.intent.category.LAUNCHER 1 >nul 2>&1
timeout /t 6 /nobreak >nul
set "QUEDA="
for /f "delims=" %%q in ('call "%ADB%" shell "ls %DEST%/LISTO 2>/dev/null"') do set "QUEDA=%%q"
if defined QUEDA (
  echo   La app abrio pero la carpeta de migracion sigue ahi: revisa la app.
  echo %NOMBRE%: copiada !EN_CEL! archivos, SIN CONFIRMAR importacion - revisa la app >> "%RESUMEN%"
  goto :eof
)
echo   Importados !EN_CEL! archivos.
echo %NOMBRE%: MIGRADA, !EN_CEL! archivos >> "%RESUMEN%"
set "VIEJAS_OK=!VIEJAS_OK! %VIEJO%"
goto :eof

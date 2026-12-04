package io.github.el_ermitanho.mazo.datos

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.content.pm.PackageInfo
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.content.FileProvider
import io.github.el_ermitanho.mazo.nucleo.EntradaApp
import io.github.el_ermitanho.mazo.nucleo.Manifiesto
import io.github.el_ermitanho.mazo.registro.Registro
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest

/**
 * OTA: lee el manifiesto, descarga el APK, lo verifica y abre el instalador de Android.
 * La instalación es asistida: Android siempre pide confirmar (ADR 0004).
 */
class Actualizador(private val ctx: Context) {
    private val pm = ctx.packageManager
    private val carpeta = File(ctx.cacheDir, "ota") // la única carpeta que expone el FileProvider

    sealed interface Lectura {
        data class Ok(val apps: Map<String, EntradaApp>) : Lectura
        data class Falla(val motivo: String) : Lectura
    }

    sealed interface Resultado {
        /** Se abrió el instalador; falta que el usuario confirme. */
        data object InstaladorAbierto : Resultado

        /** Falta «Instalar apps desconocidas» para El Mazo: se abrió el ajuste. */
        data object FaltaPermiso : Resultado

        /** El APK nuevo está firmado con otra llave: hay que desinstalar y reinstalar una vez. */
        data object FirmaDistinta : Resultado

        data class Falla(val motivo: String) : Resultado
    }

    fun leerManifiesto(): Lectura = try {
        val c = conexion(Manifiesto.URL)
        val codigo = c.responseCode
        if (codigo != 200) {
            Lectura.Falla(if (codigo == 404) "Aún no hay manifiesto publicado" else "github.io respondió $codigo")
        } else {
            val texto = c.inputStream.bufferedReader().use { it.readText() }
            Manifiesto.parsear(texto)?.let { Lectura.Ok(it) } ?: Lectura.Falla("Manifiesto ilegible")
        }
    } catch (e: Exception) {
        Lectura.Falla("Sin conexión con github.io")
    }

    /** versionCode instalado; null si no está. */
    fun instalado(paquete: String): Long? = try {
        val info = pm.getPackageInfo(paquete, 0)
        if (Build.VERSION.SDK_INT >= 28) info.longVersionCode else @Suppress("DEPRECATION") info.versionCode.toLong()
    } catch (e: PackageManager.NameNotFoundException) {
        null
    }

    /** Descarga, verifica y abre el instalador. Se llama fuera del hilo principal. */
    fun actualizar(e: EntradaApp): Resultado {
        Registro.evento("ACTUALIZAR", "descarga", "app" to e.appId, "version" to e.versionCode)
        if (Build.VERSION.SDK_INT >= 26 && !pm.canRequestPackageInstalls()) {
            abrir(Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, Uri.parse("package:${ctx.packageName}")))
            return Resultado.FaltaPermiso
        }
        if (!Manifiesto.urlPermitida(e.apkUrl)) return Resultado.Falla("URL no permitida")

        carpeta.mkdirs()
        carpeta.listFiles()?.forEach { it.delete() } // solo se guarda la última descarga
        val parcial = File(carpeta, "descarga.part")
        val apk = File(carpeta, "${e.appId}-${e.versionCode}.apk")
        try {
            val c = conexion(e.apkUrl)
            if (c.responseCode != 200) return Resultado.Falla("GitHub respondió ${c.responseCode}")
            val largo = c.contentLengthLong
            if (largo > MAX_BYTES) return Resultado.Falla("APK demasiado grande")
            val sha = MessageDigest.getInstance("SHA-256")
            var total = 0L
            c.inputStream.use { ent ->
                parcial.outputStream().use { sal ->
                    val buf = ByteArray(64 * 1024)
                    while (true) {
                        val n = ent.read(buf)
                        if (n < 0) break
                        total += n
                        if (total > MAX_BYTES) return Resultado.Falla("APK demasiado grande")
                        sha.update(buf, 0, n)
                        sal.write(buf, 0, n)
                    }
                }
            }
            if (!Manifiesto.descargaCompleta(total, largo)) return falla(parcial, "Descarga incompleta")
            if (!Manifiesto.shaCoincide(Manifiesto.hex(sha.digest()), e.sha256)) {
                return falla(parcial, "El APK no coincide con el manifiesto (SHA-256). Puede que se esté publicando uno nuevo: intenta en unos minutos.")
            }
            if (!parcial.renameTo(apk)) return falla(parcial, "No se pudo guardar el APK")
        } catch (ex: Exception) {
            Registro.error("ACTUALIZAR", ex, "app" to e.appId)
            return falla(parcial, "Falló la descarga")
        }

        // El APK debe ser la app y la versión que dice el manifiesto.
        val archivo = archivoInfo(apk) ?: return falla(apk, "El archivo descargado no es un APK válido")
        val codeArchivo = if (Build.VERSION.SDK_INT >= 28) archivo.longVersionCode else @Suppress("DEPRECATION") archivo.versionCode.toLong()
        if (archivo.packageName != e.appId || codeArchivo != e.versionCode) {
            return falla(apk, "El APK no corresponde a ${e.nombre} ${e.versionName}")
        }
        if (instalado(e.appId) != null && !mismaFirma(e.appId, archivo)) {
            Registro.evento("ACTUALIZAR", "firma_distinta", "app" to e.appId)
            return Resultado.FirmaDistinta
        }

        val uri = FileProvider.getUriForFile(ctx, "${ctx.packageName}.ota", apk)
        val i = Intent(Intent.ACTION_VIEW)
            .setDataAndType(uri, "application/vnd.android.package-archive")
            .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
        return if (abrir(i)) {
            Registro.evento("ACTUALIZAR", "instala", "app" to e.appId, "version" to e.versionCode)
            Resultado.InstaladorAbierto
        } else {
            Resultado.Falla("No se pudo abrir el instalador")
        }
    }

    /** Para «requiere reinstalar una vez»: abre los ajustes de la app (desde ahí se desinstala). */
    fun ajustesDe(paquete: String): Boolean =
        abrir(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:$paquete")))

    @Suppress("DEPRECATION")
    private fun archivoInfo(apk: File): PackageInfo? {
        val flags = if (Build.VERSION.SDK_INT >= 28) PackageManager.GET_SIGNING_CERTIFICATES else PackageManager.GET_SIGNATURES
        return pm.getPackageArchiveInfo(apk.absolutePath, flags)
    }

    /** ¿El APK descargado está firmado con la misma llave que la app instalada? */
    @Suppress("DEPRECATION")
    private fun mismaFirma(paquete: String, archivo: PackageInfo): Boolean = runCatching {
        if (Build.VERSION.SDK_INT >= 28) {
            val inst = pm.getPackageInfo(paquete, PackageManager.GET_SIGNING_CERTIFICATES).signingInfo ?: return false
            val nuevo = archivo.signingInfo ?: return false
            val a = inst.apkContentsSigners.map { huella(it.toByteArray()) }.toSet()
            val b = nuevo.apkContentsSigners.map { huella(it.toByteArray()) }.toSet()
            a.isNotEmpty() && a == b
        } else {
            val a = pm.getPackageInfo(paquete, PackageManager.GET_SIGNATURES).signatures.orEmpty().map { huella(it.toByteArray()) }.toSet()
            val b = archivo.signatures.orEmpty().map { huella(it.toByteArray()) }.toSet()
            a.isNotEmpty() && a == b
        }
    }.getOrDefault(true) // si Android no deja saberlo, que decida el instalador

    private fun huella(b: ByteArray) = Manifiesto.hex(MessageDigest.getInstance("SHA-256").digest(b))

    private fun falla(f: File, motivo: String): Resultado {
        f.delete()
        Registro.evento("ACTUALIZAR", "falla", "motivo" to motivo)
        return Resultado.Falla(motivo)
    }

    private fun conexion(url: String): HttpURLConnection = (URL(url).openConnection() as HttpURLConnection).apply {
        connectTimeout = 10_000
        readTimeout = 30_000
        instanceFollowRedirects = true // GitHub redirige el asset a su CDN (https → https)
        setRequestProperty("User-Agent", "ElMazo")
        setRequestProperty("Cache-Control", "no-cache")
    }

    private fun abrir(i: Intent): Boolean = try {
        ctx.startActivity(i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        true
    } catch (e: ActivityNotFoundException) {
        false
    }

    private companion object {
        const val MAX_BYTES = 200L * 1024 * 1024
    }
}

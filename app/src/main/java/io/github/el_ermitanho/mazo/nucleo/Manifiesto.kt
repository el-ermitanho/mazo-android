package io.github.el_ermitanho.mazo.nucleo

import java.security.MessageDigest

/**
 * OTA: lógica pura del manifiesto `versions.json` publicado en el-ermitanho.github.io.
 * Sin Android, para probarla en la JVM. Diseño: docs/actualizaciones/03-manifiesto.md.
 *
 * Forma:
 * ```
 * { "schemaVersion": 1, "generatedAt": "…",
 *   "apps": { "<appId>": { "appId", "nombre", "versionCode", "versionName", "apkUrl",
 *                          "sha256", "minSdk", "commitDate", "notas"? } } }
 * ```
 */
data class EntradaApp(
    val appId: String,
    val nombre: String,
    val versionCode: Long,
    val versionName: String,
    val apkUrl: String,
    val sha256: String,
    val minSdk: Int,
    val commitDate: String?,
    val notas: String?,
)

/** Qué hacer con una app instalada según el manifiesto. */
sealed interface Decision {
    /** Lo instalado es igual o más nuevo que lo publicado. */
    data object AlDia : Decision

    /** Hay una versión publicada más nueva. */
    data class Disponible(val entrada: EntradaApp) : Decision

    /** Lo publicado pide un Android más nuevo que el del celular. */
    data class Incompatible(val minSdk: Int) : Decision

    /** La app no está en el manifiesto (privada, «desde el PC», o aún sin CI firmado). */
    data object NoPublicada : Decision
}

object Manifiesto {
    const val URL = "https://el-ermitanho.github.io/versions.json"

    /** Solo se descarga de aquí (nunca de una URL que el manifiesto invente). */
    private val prefijosPermitidos = listOf(
        "https://github.com/el-ermitanho/",
        "https://el-ermitanho.github.io/",
    )

    /**
     * Lee el manifiesto. Descarta (sin fallar) las entradas mal formadas o peligrosas:
     * clave distinta al appId, versionCode ≤ 0, URL fuera de el-ermitanho, SHA-256 inválido.
     * Devuelve null si el JSON en sí no se entiende o el esquema no es el 1.
     */
    fun parsear(json: String): Map<String, EntradaApp>? {
        val raiz = runCatching { Json.parse(json) }.getOrNull() ?: return null
        if (raiz.num("schemaVersion")?.toInt() != 1) return null
        val apps = raiz.obj("apps") ?: return null
        return apps.mapNotNull { (clave, v) -> entrada(clave, v)?.let { clave to it } }.toMap()
    }

    private fun entrada(clave: String, v: Any?): EntradaApp? {
        val appId = v.texto("appId") ?: return null
        if (appId != clave) return null
        val code = v.num("versionCode") ?: return null
        if (code <= 0 || code != Math.rint(code)) return null
        val url = v.texto("apkUrl") ?: return null
        if (!urlPermitida(url)) return null
        val sha = v.texto("sha256")?.lowercase() ?: return null
        if (!esSha256(sha)) return null
        return EntradaApp(
            appId = appId,
            nombre = v.texto("nombre") ?: appId,
            versionCode = code.toLong(),
            versionName = v.texto("versionName") ?: code.toLong().toString(),
            apkUrl = url,
            sha256 = sha,
            minSdk = v.num("minSdk")?.toInt() ?: 1,
            commitDate = v.texto("commitDate"),
            notas = v.texto("notas")?.takeIf { it.isNotBlank() },
        )
    }

    fun urlPermitida(url: String): Boolean =
        prefijosPermitidos.any { url.startsWith(it) } && ".." !in url && url.none { it.isWhitespace() || it == '@' }

    fun esSha256(s: String): Boolean = s.length == 64 && s.all { it in '0'..'9' || it in 'a'..'f' }

    /**
     * @param instalado versionCode instalado (`longVersionCode`); null si no está instalada.
     * @param sdk `Build.VERSION.SDK_INT` del celular.
     */
    fun decidir(instalado: Long?, entrada: EntradaApp?, sdk: Int): Decision = when {
        entrada == null -> Decision.NoPublicada
        entrada.minSdk > sdk -> Decision.Incompatible(entrada.minSdk)
        instalado == null -> Decision.Disponible(entrada)
        entrada.versionCode > instalado -> Decision.Disponible(entrada)
        else -> Decision.AlDia // igual o downgrade: nunca se baja de versión
    }

    /**
     * «Actualizar todo»: los paquetes con versión nueva, en el orden del mazo. El Mazo va de último
     * porque al instalarse se cierra y cortaría la cola.
     */
    fun pendientes(ota: Map<String, Decision>, propio: String = PROPIO): List<String> {
        val disponibles = ota.filterValues { it is Decision.Disponible }.keys
        val orden = Catalogo.paquetes.filter { it in disponibles } + (disponibles - Catalogo.paquetes.toSet()).sorted()
        return orden.filter { it != propio } + listOfNotNull(propio.takeIf { it in disponibles })
    }

    /** Compara el SHA-256 calculado con el del manifiesto (sin importar mayúsculas, tiempo ~constante). */
    fun shaCoincide(calculado: String, esperado: String): Boolean {
        val a = calculado.lowercase().toByteArray()
        val b = esperado.lowercase().toByteArray()
        return MessageDigest.isEqual(a, b)
    }

    /** La descarga está completa si coincide con Content-Length (cuando el servidor lo envía). */
    fun descargaCompleta(bytes: Long, contentLength: Long): Boolean = contentLength < 0 || bytes == contentLength

    fun hex(bytes: ByteArray): String = bytes.joinToString("") { "%02x".format(it) }
}

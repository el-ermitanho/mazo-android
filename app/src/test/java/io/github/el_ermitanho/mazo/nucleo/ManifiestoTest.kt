package io.github.el_ermitanho.mazo.nucleo

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ManifiestoTest {
    private val sha = "a".repeat(64)
    private val url = "https://github.com/el-ermitanho/mazo-android/releases/download/ultima/el-mazo.apk"

    private fun app(id: String = "io.github.el_ermitanho.mazo", code: Any = 42, u: String = url, s: String = sha, minSdk: Int = 26, clave: String = id) =
        "\"$clave\":{\"appId\":\"$id\",\"nombre\":\"0 · El Mazo\",\"versionCode\":$code,\"versionName\":\"0.3.0\"," +
            "\"apkUrl\":\"$u\",\"sha256\":\"$s\",\"minSdk\":$minSdk,\"commitDate\":\"2026-12-03T16:00:00Z\"}"

    private fun manifiesto(vararg apps: String, esquema: Int = 1) =
        "{\"schemaVersion\":$esquema,\"generatedAt\":\"2026-12-03T16:00:00Z\",\"apps\":{${apps.joinToString(",")}}}"

    private fun entrada(code: Long = 42, minSdk: Int = 26) = Manifiesto.parsear(manifiesto(app(code = code, minSdk = minSdk)))!!.values.single()

    @Test fun `actualizar todo solo toma las disponibles y deja El Mazo de ultimo`() {
        val e = entrada()
        val ota = mapOf(
            PROPIO to Decision.Disponible(e),
            "io.github.el_ermitanho.laluna.app" to Decision.Disponible(e),
            "com.davidsant7e.mago" to Decision.Disponible(e),
            "io.github.el_ermitanho.elcarro.app" to Decision.AlDia,
            "io.github.el_ermitanho.lafuerza.app" to Decision.Incompatible(99),
            "io.github.el_ermitanho.elcolgado.app" to Decision.NoPublicada,
        )
        assertEquals(
            listOf("com.davidsant7e.mago", "io.github.el_ermitanho.laluna.app", PROPIO),
            Manifiesto.pendientes(ota),
        )
        assertEquals(emptyList<String>(), Manifiesto.pendientes(mapOf("x" to Decision.AlDia)))
    }

    @Test fun `lee una entrada valida`() {
        val e = entrada()
        assertEquals("io.github.el_ermitanho.mazo", e.appId)
        assertEquals(42L, e.versionCode)
        assertEquals("0.3.0", e.versionName)
        assertEquals(url, e.apkUrl)
        assertEquals(26, e.minSdk)
        assertNull(e.notas)
    }

    @Test fun `json roto o esquema desconocido da null`() {
        assertNull(Manifiesto.parsear("{no es json"))
        assertNull(Manifiesto.parsear(manifiesto(app(), esquema = 2)))
        assertNull(Manifiesto.parsear("{\"schemaVersion\":1}"))
    }

    @Test fun `descarta entradas peligrosas o mal formadas sin tumbar las demas`() {
        val m = Manifiesto.parsear(
            manifiesto(
                app(),
                app(id = "com.otra", clave = "io.github.el_ermitanho.laluna.app"), // clave ≠ appId
                app(id = "com.a", u = "https://evil.example.com/x.apk"),
                app(id = "com.b", u = "http://github.com/el-ermitanho/x.apk"),
                app(id = "com.c", u = "https://github.com/el-ermitanho/../otro/x.apk"),
                app(id = "com.d", s = "xyz"),
                app(id = "com.e", code = 0),
                app(id = "com.f", code = 1.5),
                app(id = "com.g", s = "A".repeat(64)), // mayúsculas: válido, se normaliza
            ),
        )!!
        assertEquals(setOf("io.github.el_ermitanho.mazo", "com.g"), m.keys)
        assertEquals("a".repeat(64), m.getValue("com.g").sha256)
    }

    @Test fun `url permitida solo de el-ermitanho por https`() {
        assertTrue(Manifiesto.urlPermitida(url))
        assertTrue(Manifiesto.urlPermitida("https://el-ermitanho.github.io/apks/x.apk"))
        assertFalse(Manifiesto.urlPermitida("https://github.com/el-ermitanhoX/x.apk"))
        assertFalse(Manifiesto.urlPermitida("https://github.com/el-ermitanho@evil.com/x.apk"))
        assertFalse(Manifiesto.urlPermitida("https://el-ermitanho.github.io.evil.com/x.apk"))
    }

    @Test fun `decidir cubre los casos`() {
        val e = entrada(code = 42)
        assertEquals(Decision.NoPublicada, Manifiesto.decidir(5, null, 34))
        assertEquals(Decision.Disponible(e), Manifiesto.decidir(5, e, 34))
        assertEquals(Decision.Disponible(e), Manifiesto.decidir(41, e, 34))
        assertEquals(Decision.AlDia, Manifiesto.decidir(42, e, 34)) // igual
        assertEquals(Decision.AlDia, Manifiesto.decidir(50, e, 34)) // nunca downgrade
        assertEquals(Decision.Disponible(e), Manifiesto.decidir(null, e, 34)) // no instalada
        assertEquals(Decision.Incompatible(30), Manifiesto.decidir(5, entrada(minSdk = 30), 29))
        assertEquals(Decision.Disponible(entrada(minSdk = 30)), Manifiesto.decidir(5, entrada(minSdk = 30), 30))
    }

    @Test fun `sha coincide sin importar mayusculas`() {
        assertTrue(Manifiesto.shaCoincide("ABCDEF" + "0".repeat(58), "abcdef" + "0".repeat(58)))
        assertFalse(Manifiesto.shaCoincide("a".repeat(64), "b".repeat(64)))
        assertFalse(Manifiesto.shaCoincide("a".repeat(63), "a".repeat(64)))
    }

    @Test fun `descarga parcial por content-length`() {
        assertTrue(Manifiesto.descargaCompleta(100, 100))
        assertFalse(Manifiesto.descargaCompleta(99, 100))
        assertTrue(Manifiesto.descargaCompleta(99, -1)) // sin Content-Length: decide el SHA
    }

    @Test fun `hex del sha-256`() {
        val d = java.security.MessageDigest.getInstance("SHA-256").digest("abc".toByteArray())
        assertEquals("ba7816bf8f01cfea414140de5dae2223b00361a396177a9cb410ff61f20015ad", Manifiesto.hex(d))
    }
}

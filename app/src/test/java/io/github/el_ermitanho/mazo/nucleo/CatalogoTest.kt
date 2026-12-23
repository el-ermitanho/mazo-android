package io.github.el_ermitanho.mazo.nucleo

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CatalogoTest {

    @Test fun `los 22 arcanos en orden y sin paquetes repetidos`() {
        assertEquals((0..21).toList(), Catalogo.cartas.map { it.numero })
        assertEquals(Catalogo.paquetes.size, Catalogo.paquetes.toSet().size)
        assertTrue(Catalogo.cartas.filter { it.plataforma == Plataforma.ANDROID }.all { it.paquete != null })
        assertTrue(Catalogo.cartas.filter { it.plataforma != Plataforma.ANDROID }.all { it.paquete == null })
    }

    @Test fun romanos() {
        assertEquals(listOf("0", "I", "IV", "IX", "XIV", "XVIII", "XIX", "XXI"), listOf(0, 1, 4, 9, 14, 18, 19, 21).map { Romanos.de(it) })
        assertEquals("VII · El Carro", Catalogo.cartas[7].titulo)
    }

    @Test fun `vista segun lo instalado`() {
        val v = Catalogo.vista(
            mapOf(
                "io.github.el_ermitanho.elcarro.app" to Instalada("0.3.0", 1L),
                "io.github.el_ermitanho.laestrella.app" to Instalada("0.5.0", 2L),
                PROPIO to Instalada("0.1.0", 3L),
                "com.otra.app" to Instalada("1", 4L),
            ),
        )
        assertEquals(listOf(7, 17), v.enEsteCelular.map { it.numero })
        // El Mazo no se lista a sí mismo.
        assertTrue(v.sinInstalar.none { it.numero == 0 })
        assertEquals(listOf(1, 2, 3, 4, 5, 6, 8, 12, 14, 18, 20), v.sinInstalar.map { it.numero })
        assertEquals(listOf(9, 10, 11, 19, 21), v.otrasPlataformas.map { it.numero })
        assertEquals(listOf(13, 15, 16), v.libres.map { it.numero })
    }

    @Test fun `las mas usadas van primero y el empate respeta el numero`() {
        val instaladas = listOf(
            "com.davidsant7e.mago", "io.github.el_ermitanho.elcarro.app",
            "io.github.el_ermitanho.laestrella.app", "io.github.el_ermitanho.laluna.app",
        ).associateWith { Instalada("1", 1L) }
        val usos = mapOf(
            "io.github.el_ermitanho.laluna.app" to 9,
            "io.github.el_ermitanho.elcarro.app" to 3,
            "io.github.el_ermitanho.laestrella.app" to 3,
            "com.otra.app" to 50,
        )
        val v = Catalogo.vista(instaladas, usos = usos)
        assertEquals(listOf(18, 7, 17, 1), v.enEsteCelular.map { it.numero })
    }

    @Test fun `apk solo en apps publicadas por el CI`() {
        val conApk = Catalogo.cartas.filter { it.apk != null }.map { it.numero }
        assertEquals(listOf(0, 3, 4, 5, 6, 7, 8, 12, 14, 17, 18, 20), conApk)
        assertTrue(Catalogo.cartas.mapNotNull { it.apk }.all { it.startsWith("https://github.com/el-ermitanho/") && it.endsWith(".apk") })
        assertEquals("El Juicio", Catalogo.cartas[20].proyecto)
        assertEquals("io.github.el_ermitanho.eljuicio.app", Catalogo.cartas[20].paquete)
    }

    @Test fun `toda app publicada por OTA tiene enlace para instalarla`() {
        // Sin «apk», una app que no está instalada no muestra «Descargar APK» (pasó con XII y XIV).
        val sinApk = Catalogo.cartas.filter { it.paquete.orEmpty().startsWith("io.github.el_ermitanho.") && it.apk == null }
        assertTrue("Sin enlace al APK: ${sinApk.map { it.titulo }}", sinApk.isEmpty())
    }

    @Test fun `el paquete de cada carta coincide con la clave de versions_json`() {
        // El Mazo busca la decisión OTA por paquete: si no coincide, la app nunca se actualiza.
        assertEquals("io.github.el_ermitanho.laestrella.app", Catalogo.cartas[17].paquete)
        assertEquals("io.github.el_ermitanho.lafuerza.app", Catalogo.cartas[8].paquete)
        assertEquals("io.github.el_ermitanho.latemplanza.app", Catalogo.cartas[14].paquete)
        assertEquals("io.github.el_ermitanho.elcolgado.app", Catalogo.cartas[12].paquete)
    }

    @Test fun `el manifest deja ver todos los paquetes del catalogo`() {
        // Android 11+ esconde los paquetes que no están en <queries>: El Mazo los vería
        // «sin instalar» y no podría actualizarlos por OTA (pasó al migrar a io.github.*).
        val manifest = listOf("src/main/AndroidManifest.xml", "app/src/main/AndroidManifest.xml")
            .map { java.io.File(it) }.first { it.isFile }.readText()
        val declarados = Regex("""<package android:name="([^"]+)"""").findAll(manifest).map { it.groupValues[1] }.toSet()
        val faltan = Catalogo.paquetes.filter { it != PROPIO && it !in declarados }
        assertTrue("Faltan en <queries>: $faltan", faltan.isEmpty())
    }
}

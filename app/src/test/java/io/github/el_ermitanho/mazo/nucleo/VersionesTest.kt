package io.github.el_ermitanho.mazo.nucleo

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class VersionesTest {
    private val cambio = UltimoCambio("abc1234", 1_000_000_000L, "arreglo")

    @Test fun `url del ultimo commit con y sin barra final`() {
        val esperada = "https://api.github.com/repos/el-ermitanho/el-mago/commits/main"
        assertEquals(esperada, Versiones.url("https://github.com/el-ermitanho/el-mago"))
        assertEquals(esperada, Versiones.url("https://github.com/el-ermitanho/el-mago/"))
        assertEquals(esperada, Versiones.url("el-mago"))
    }

    @Test fun `lee el commit y se queda con la primera linea del mensaje`() {
        val u = Versiones.leer("""{"sha":"0123456789","commit":{"message":"Uno\n\nDos","committer":{"date":"1970-01-02T00:00:00Z"}}}""")
        assertEquals(UltimoCambio("0123456", 86_400_000L, "Uno"), u)
    }

    @Test fun `sin fecha del committer usa la del autor`() {
        val u = Versiones.leer("""{"sha":"0123456789","commit":{"message":"Uno","author":{"date":"1970-01-01T00:00:01Z"}}}""")
        assertEquals(1_000L, u?.fechaMs)
    }

    @Test fun `una respuesta rara no tumba la app`() {
        listOf("", "[]", "{}", "{\"message\":\"API rate limit exceeded\"}", """{"commit":{"committer":{"date":"ayer"}}}""")
            .forEach { assertNull(it, Versiones.leer(it)) }
    }

    @Test fun `hay cambios solo despues del margen de diez minutos`() {
        val margen = 10 * 60_000L
        assertEquals(Comparacion.AlDia, Versiones.comparar(cambio.fechaMs, cambio))
        assertEquals(Comparacion.AlDia, Versiones.comparar(cambio.fechaMs - margen, cambio))
        assertEquals(Comparacion.HayCambios(cambio), Versiones.comparar(cambio.fechaMs - margen - 1, cambio))
        assertEquals(Comparacion.SinDato("privado"), Versiones.comparar(0L, null, "privado"))
    }
}

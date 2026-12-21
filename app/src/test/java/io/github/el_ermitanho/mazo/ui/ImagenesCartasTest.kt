package io.github.el_ermitanho.mazo.ui

import io.github.el_ermitanho.mazo.nucleo.Catalogo
import io.github.el_ermitanho.mazo.nucleo.Plataforma
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ImagenesCartasTest {
    @Test fun `toda carta con proyecto tiene ilustracion`() {
        // Al agregar un proyecto: correr herramientas/cartas.sh y sumarlo a ImagenesCartas.
        val sinImagen = Catalogo.cartas.filter { it.plataforma != Plataforma.LIBRE && ImagenesCartas.de(it.numero) == null }
        assertEquals(emptyList<Int>(), sinImagen.map { it.numero })
    }

    @Test fun `las libres no tienen`() {
        Catalogo.cartas.filter { it.plataforma == Plataforma.LIBRE }.forEach { assertNull(ImagenesCartas.de(it.numero)) }
    }
}

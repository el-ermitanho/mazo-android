package io.github.el_ermitanho.mazo.ui

import androidx.annotation.DrawableRes
import io.github.el_ermitanho.mazo.R

/**
 * La ilustración de cada carta (PNG generado con herramientas/cartas.sh desde los SVG del catálogo).
 * Las cartas libres no tienen.
 */
object ImagenesCartas {
    /** Proporción de las ilustraciones: el viewBox de 280 × 460 de los SVG. */
    const val PROPORCION = 280f / 460f

    private val porNumero = mapOf(
        0 to R.drawable.carta_00, 1 to R.drawable.carta_01, 2 to R.drawable.carta_02, 3 to R.drawable.carta_03,
        4 to R.drawable.carta_04, 5 to R.drawable.carta_05, 6 to R.drawable.carta_06, 7 to R.drawable.carta_07,
        8 to R.drawable.carta_08, 9 to R.drawable.carta_09, 10 to R.drawable.carta_10, 11 to R.drawable.carta_11,
        12 to R.drawable.carta_12, 14 to R.drawable.carta_14, 17 to R.drawable.carta_17, 18 to R.drawable.carta_18,
        19 to R.drawable.carta_19, 20 to R.drawable.carta_20, 21 to R.drawable.carta_21,
    )

    @DrawableRes
    fun de(numero: Int): Int? = porNumero[numero]
}

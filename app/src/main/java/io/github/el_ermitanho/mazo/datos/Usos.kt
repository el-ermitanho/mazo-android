package io.github.el_ermitanho.mazo.datos

import android.content.Context

/** Cuántas veces se abrió cada app desde El Mazo (solo en este celular, sin permisos extra). */
class Usos(ctx: Context) {
    private val prefs = ctx.getSharedPreferences("usos", Context.MODE_PRIVATE)

    fun todos(): Map<String, Int> = prefs.all.mapNotNull { (k, v) -> (v as? Int)?.let { k to it } }.toMap()

    /** Suma un uso y devuelve el mapa actualizado. */
    fun sumar(paquete: String): Map<String, Int> {
        prefs.edit().putInt(paquete, prefs.getInt(paquete, 0) + 1).apply()
        return todos()
    }
}

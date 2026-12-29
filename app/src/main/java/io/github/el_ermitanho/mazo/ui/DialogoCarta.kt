package io.github.el_ermitanho.mazo.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import io.github.el_ermitanho.arcanos.ui.Arcanos
import io.github.el_ermitanho.arcanos.ui.ArcanosEspacios
import io.github.el_ermitanho.mazo.nucleo.Ajuste
import io.github.el_ermitanho.mazo.nucleo.Carta
import io.github.el_ermitanho.mazo.nucleo.Comparacion
import io.github.el_ermitanho.mazo.nucleo.Decision
import io.github.el_ermitanho.mazo.nucleo.EstadoReq
import io.github.el_ermitanho.mazo.nucleo.Instalada
import io.github.el_ermitanho.mazo.nucleo.Requisito
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val fecha = SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault())

@Composable
internal fun DialogoCarta(
    c: Carta, instalada: Instalada?, reqs: List<Requisito>, version: Comparacion?,
    ota: Decision?, descargando: Boolean, a: Acciones, cerrar: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = cerrar,
        title = { Text(c.titulo) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(ArcanosEspacios.Esp2)) {
                if (c.proyecto.isNotBlank()) Text(c.proyecto, fontWeight = FontWeight.Bold)
                if (c.descripcion.isNotBlank()) Text(c.descripcion)
                c.donde?.let { Text("Dónde: $it", style = MaterialTheme.typography.bodySmall) }
                if (instalada != null) {
                    Text(
                        "Versión ${instalada.version ?: "?"} · actualizada el ${fecha.format(Date(instalada.actualizada))}",
                        style = MaterialTheme.typography.bodySmall,
                    )
                } else if (c.paquete != null) {
                    Text(
                        if (c.apk != null) "No está instalada. Puedes bajar el APK de GitHub o instalarla desde el PC."
                        else "No está instalada. Se instala desde el PC: compilar-todo.bat → I.",
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
                when (ota) {
                    is Decision.Disponible -> Text(
                        "↑ Versión ${ota.entrada.versionName} lista para instalar desde aquí." + (ota.entrada.notas?.let { " $it" } ?: ""),
                        style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.secondary,
                    )
                    is Decision.Incompatible -> Text(
                        "La versión nueva necesita Android con API ${ota.minSdk} o superior.",
                        style = MaterialTheme.typography.bodySmall,
                    )
                    else -> {}
                }
                if (ota !is Decision.Disponible) when (version) {
                    is Comparacion.HayCambios -> Text(
                        "↑ Hay cambios en GitHub del ${fecha.format(Date(version.cambio.fechaMs))} (${version.cambio.sha}: ${version.cambio.mensaje}). " +
                            if (c.apk != null) "Baja el APK nuevo." else "Actualízala desde el PC: actualizar-todo.bat y compilar-todo.bat → I.",
                        style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.secondary,
                    )
                    is Comparacion.AlDia -> Text("Al día con GitHub.", style = MaterialTheme.typography.bodySmall)
                    is Comparacion.SinDato -> Text(version.motivo, style = MaterialTheme.typography.bodySmall)
                    null -> {}
                }
                if (reqs.isNotEmpty() && c.paquete != null) {
                    Text("Permisos", fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = ArcanosEspacios.Esp1))
                    reqs.forEach { r -> FilaRequisito(c.paquete, r, a) }
                }
                Spacer(Modifier.height(ArcanosEspacios.Esp1))
                val p = c.paquete
                if (p != null && ota is Decision.Disponible) {
                    Boton(if (descargando) "Descargando…" else "Actualizar a ${ota.entrada.versionName}") { if (!descargando) a.actualizar(p) }
                }
                if (p != null && instalada != null) {
                    Boton("Abrir") { a.abrir(p); cerrar() }
                    Boton("Enviar registro") { a.registro(p); cerrar() }
                    Boton("Ajustes de la app") { a.ajustes(p); cerrar() }
                }
                if (ota !is Decision.Disponible && (instalada == null || version is Comparacion.HayCambios)) c.apk?.let { url -> Boton("Descargar APK") { a.enlace(url); cerrar() } }
                c.repo?.let { url -> Boton("Ver en GitHub") { a.enlace(url); cerrar() } }
            }
        },
        confirmButton = { TextButton(onClick = cerrar) { Text("Cerrar") } },
    )
}

@Composable
private fun Boton(texto: String, alTocar: () -> Unit) {
    Row(Modifier.fillMaxWidth()) {
        TextButton(onClick = alTocar) { Text(texto) }
        Spacer(Modifier.width(1.dp))
    }
}

@Composable
private fun FilaRequisito(paquete: String, r: Requisito, a: Acciones) {
    val (signo, color) = when (r.estado) {
        EstadoReq.OK -> "✓" to Arcanos.colores.exito
        EstadoReq.FALTA -> (if (r.opcional) "○" else "!") to (if (r.opcional) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.error)
        EstadoReq.DESCONOCIDO -> "?" to MaterialTheme.colorScheme.onSurfaceVariant
    }
    Column {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(signo, color = color, fontWeight = FontWeight.Bold, modifier = Modifier.width(22.dp))
            Text(r.nombre + if (r.opcional) " (opcional)" else "", Modifier.weight(1f))
            if (r.estado != EstadoReq.OK && r.ajuste != Ajuste.ADB) TextButton(onClick = { a.ajuste(paquete, r.ajuste) }) { Text("Abrir") }
        }
        if (r.estado != EstadoReq.OK) {
            val extra = when {
                r.ajuste == Ajuste.ADB -> "\nadb shell pm grant $paquete android.permission.WRITE_SECURE_SETTINGS"
                r.estado == EstadoReq.DESCONOCIDO -> "\nAndroid no deja verlo desde El Mazo: revísalo con «Abrir»."
                else -> ""
            }
            Text(r.ayuda + extra, style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(start = 22.dp))
        }
    }
}

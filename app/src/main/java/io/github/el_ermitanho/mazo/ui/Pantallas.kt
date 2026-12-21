package io.github.el_ermitanho.mazo.ui

import android.graphics.drawable.Drawable
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyGridScope
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.graphics.drawable.toBitmap
import io.github.el_ermitanho.arcanos.ui.Arcanos
import io.github.el_ermitanho.arcanos.ui.ArcanosColores
import io.github.el_ermitanho.arcanos.ui.ArcanosEspacios
import io.github.el_ermitanho.arcanos.ui.ArcanosRadios
import io.github.el_ermitanho.mazo.nucleo.Ajuste
import io.github.el_ermitanho.mazo.nucleo.Carta
import io.github.el_ermitanho.mazo.nucleo.Catalogo
import io.github.el_ermitanho.mazo.nucleo.PROPIO
import io.github.el_ermitanho.mazo.nucleo.Comparacion
import io.github.el_ermitanho.mazo.nucleo.Decision
import io.github.el_ermitanho.mazo.nucleo.Depuracion
import io.github.el_ermitanho.mazo.nucleo.EstadoReq
import io.github.el_ermitanho.mazo.nucleo.Instalada
import io.github.el_ermitanho.mazo.nucleo.Manifiesto
import io.github.el_ermitanho.mazo.nucleo.Requisito
import io.github.el_ermitanho.mazo.nucleo.Requisitos
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun Mazo(
    datos: DatosMazo,
    icono: (String) -> Drawable?,
    acciones: Acciones,
) {
    val vista = datos.vista
    var elegida by remember { mutableStateOf<Carta?>(null) }
    var verLibres by rememberSaveable { mutableStateOf(false) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("0 · El Mazo") },
                actions = {
                    TextButton(onClick = acciones.buscarVersiones, enabled = !datos.buscando) {
                        Text(if (datos.buscando) "Buscando…" else "Buscar versiones", color = Arcanos.colores.durazno)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Arcanos.colores.noche, titleContentColor = Arcanos.colores.durazno),
            )
        },
    ) { pad ->
        LazyVerticalGrid(
            columns = GridCells.Adaptive(minSize = 104.dp),
            modifier = Modifier.fillMaxSize().padding(pad),
            contentPadding = PaddingValues(ArcanosEspacios.Esp3),
            horizontalArrangement = Arrangement.spacedBy(ArcanosEspacios.Esp2),
            verticalArrangement = Arrangement.spacedBy(ArcanosEspacios.Esp2),
        ) {
            (datos.ota[PROPIO] as? Decision.Disponible)?.let { d ->
                item(span = { GridItemSpan(maxLineSpan) }, key = "ota-propia") {
                    AvisoPropio(d, datos.actualizando == PROPIO) { acciones.actualizar(PROPIO) }
                }
            }
            val pendientes = Manifiesto.pendientes(datos.ota)
            // Si solo falta El Mazo, basta con su propio aviso.
            if (datos.progreso != null || pendientes.any { it != PROPIO }) {
                item(span = { GridItemSpan(maxLineSpan) }, key = "actualizar-todo") {
                    AvisoActualizarTodo(pendientes.size, datos.progreso, datos.buscando || datos.actualizando != null, acciones.actualizarTodo)
                }
            }
            item(span = { GridItemSpan(maxLineSpan) }, key = "depuracion") { AvisoDepuracion(datos.depuracion, acciones.desarrollador) }
            titulo("En este celular · ${vista.enEsteCelular.size}")
            if (vista.enEsteCelular.isEmpty()) {
                texto("Todavía no hay apps de los Arcanos instaladas. Instálalas desde el PC con compilar-todo.bat.")
            }
            items(vista.enEsteCelular, key = { it.numero }) { c ->
                val p = c.paquete.orEmpty()
                CartaApp(
                    carta = c,
                    icono = c.paquete?.let(icono),
                    faltan = Requisitos.faltan(datos.requisitos[p].orEmpty()),
                    nueva = datos.ota[p] is Decision.Disponible || datos.versiones[p] is Comparacion.HayCambios,
                    alTocar = { c.paquete?.let(acciones.abrir) },
                    alMantener = { elegida = c },
                )
            }
            texto("Las que más abres desde aquí van primero. Toca una carta para abrirla; mantenla presionada para ver sus permisos, la versión, enviar su registro o abrir sus ajustes. «!» = le falta un permiso · «↑» = hay versión nueva o cambios en GitHub.")

            if (vista.sinInstalar.isNotEmpty()) {
                titulo("Sin instalar · ${vista.sinInstalar.size}")
                items(vista.sinInstalar, key = { it.numero }) { c ->
                    // Se ve con su ilustración (no en gris): la app existe, solo falta instalarla.
                    CartaOIlustracion(c, apagada = false) { elegida = c }
                }
            }

            titulo("En otras plataformas · ${vista.otrasPlataformas.size}")
            items(vista.otrasPlataformas, key = { it.numero }) { c ->
                CartaOIlustracion(c, apagada = true) { elegida = c }
            }

            item(span = { GridItemSpan(maxLineSpan) }, key = "libres") {
                TextButton(onClick = { verLibres = !verLibres }) {
                    Text((if (verLibres) "▾ " else "▸ ") + "Cartas libres · ${vista.libres.size}")
                }
            }
            if (verLibres) {
                items(vista.libres, key = { it.numero }) { c ->
                    CartaApp(carta = c, icono = null, apagada = true, alTocar = {}, alMantener = {})
                }
            }
        }
    }

    elegida?.let { c ->
        val p = c.paquete
        DialogoCarta(
            c, p?.let { datos.instaladas[it] }, p?.let { datos.requisitos[it] }.orEmpty(), p?.let { datos.versiones[it] },
            p?.let { datos.ota[it] }, p != null && datos.actualizando == p, acciones,
        ) { elegida = null }
    }

    datos.reinstalar?.let { p -> AvisoReinstalar(p, Catalogo.porPaquete(p)?.titulo ?: p, acciones.reinstalar) }
}


/** Hay versión nueva de El Mazo mismo. */
@Composable
private fun AvisoPropio(d: Decision.Disponible, descargando: Boolean, actualizar: () -> Unit) {
    Column(
        Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.secondaryContainer, RoundedCornerShape(ArcanosRadios.RadioM)).padding(ArcanosEspacios.Esp4),
        verticalArrangement = Arrangement.spacedBy(ArcanosEspacios.Esp1),
    ) {
        Text("↑ El Mazo ${d.entrada.versionName} disponible", fontWeight = FontWeight.Bold)
        d.entrada.notas?.let { Text(it, style = MaterialTheme.typography.bodyMedium) }
        TextButton(onClick = actualizar, enabled = !descargando) { Text(if (descargando) "Descargando…" else "Actualizar") }
    }
}

/** Hay apps con versión nueva: «Actualizar todo» las instala una por una (Android pide confirmar cada una). */
@Composable
private fun AvisoActualizarTodo(pendientes: Int, progreso: Progreso?, ocupado: Boolean, actualizarTodo: () -> Unit) {
    Column(
        Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.secondaryContainer, RoundedCornerShape(ArcanosRadios.RadioM)).padding(ArcanosEspacios.Esp4),
        verticalArrangement = Arrangement.spacedBy(ArcanosEspacios.Esp1),
    ) {
        if (progreso != null) {
            Text("↑ Actualizando ${minOf(progreso.hechas, progreso.total)} de ${progreso.total}…", fontWeight = FontWeight.Bold)
            Text("Confirma cada instalación; al volver sigue con la próxima.", style = MaterialTheme.typography.bodyMedium)
        } else {
            Text("↑ ${if (pendientes == 1) "1 app tiene" else "$pendientes apps tienen"} versión nueva", fontWeight = FontWeight.Bold)
            Text("Android pide confirmar cada una.", style = MaterialTheme.typography.bodyMedium)
            TextButton(onClick = actualizarTodo, enabled = !ocupado) { Text("Actualizar todo") }
        }
    }
}

/** La versión nueva viene firmada con otra llave: Android no la deja instalar encima. */
@Composable
private fun AvisoReinstalar(paquete: String, nombre: String, responder: (String?) -> Unit) {
    val propio = paquete == PROPIO
    AlertDialog(
        onDismissRequest = { responder(null) },
        title = { Text("Requiere reinstalar una vez") },
        text = {
            Text(
                "La versión nueva de $nombre está firmada con la llave de publicación y la instalada no. " +
                    "Android no deja instalarla encima: hay que desinstalar la actual (se pierde su progreso esta única vez) " +
                    "e instalar la nueva. Desde ahí, las actualizaciones serán en sitio sin perder nada." +
                    if (propio) "\n\nComo es El Mazo mismo, después de desinstalar baja el APK desde el catálogo (el-ermitanho.github.io)." else "",
            )
        },
        confirmButton = { TextButton(onClick = { responder(paquete) }) { Text("Abrir ajustes para desinstalar") } },
        dismissButton = { TextButton(onClick = { responder(null) }) { Text("Ahora no") } },
    )
}

private fun LazyGridScope.titulo(t: String) {
    item(span = { GridItemSpan(maxLineSpan) }, key = "t-$t") {
        Text(t, Modifier.padding(top = ArcanosEspacios.Esp2), style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
    }
}

private fun LazyGridScope.texto(t: String) {
    item(span = { GridItemSpan(maxLineSpan) }, key = "x-$t") {
        Text(t, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

/** Una carta del tarot: número romano arriba, ícono de la app (o el número grande) y el nombre abajo. */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun CartaApp(
    carta: Carta, icono: Drawable?, apagada: Boolean = false, faltan: Int = 0, nueva: Boolean = false,
    alTocar: () -> Unit, alMantener: () -> Unit,
) {
    // Instalada o sin instalar: carta en azul noche fijo (en claro y en oscuro) con tinta durazno.
    val fondo = if (apagada) MaterialTheme.colorScheme.surfaceVariant else Arcanos.colores.noche
    val tinta = if (apagada) MaterialTheme.colorScheme.onSurfaceVariant else Arcanos.colores.durazno
    Box {
    Column(
        Modifier
            .fillMaxWidth()
            .aspectRatio(0.62f)
            .background(fondo, RoundedCornerShape(ArcanosRadios.RadioM))
            .border(1.dp, tinta.copy(alpha = 0.6f), RoundedCornerShape(ArcanosRadios.RadioM))
            .combinedClickable(onClick = alTocar, onLongClick = alMantener, onLongClickLabel = "Opciones")
            .padding(ArcanosEspacios.Esp2),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(carta.romano, color = tinta, style = Arcanos.estilos.cartaNumero)
        Box(Modifier.size(56.dp), contentAlignment = Alignment.Center) {
            val bmp = remember(icono) { icono?.toBitmap(144, 144)?.asImageBitmap() }
            if (bmp != null) {
                Image(bmp, contentDescription = null, Modifier.size(56.dp))
            } else {
                Text(carta.romano, color = tinta.copy(alpha = 0.5f), style = Arcanos.estilos.cartaNombre)
            }
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                carta.nombre.uppercase(), color = tinta, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center, maxLines = 2, overflow = TextOverflow.Ellipsis,
            )
            if (carta.proyecto.isNotBlank() && carta.proyecto != carta.nombre) {
                Text(
                    carta.proyecto, color = if (apagada) tinta else ArcanosColores.oscuro.tinta, style = MaterialTheme.typography.labelSmall,
                    maxLines = 1, overflow = TextOverflow.Ellipsis, textAlign = TextAlign.Center,
                )
            }
        }
    }
    // Marcas en la esquina: «!» le falta un permiso; «↑» hay cambios en GitHub.
    // Solo salen en cartas instaladas, que son azul noche: por eso el rojo es el del tema oscuro.
    Row(Modifier.align(Alignment.TopEnd).padding(ArcanosEspacios.Esp1), horizontalArrangement = Arrangement.spacedBy(2.dp)) {
        if (nueva) Marca("↑", Arcanos.colores.durazno, Arcanos.colores.noche)
        if (faltan > 0) Marca("!", ArcanosColores.oscuro.error, ArcanosColores.oscuro.noche)
    }
    }
}

/** La carta con su ilustración; si no tiene, la carta dibujada (en gris si [apagada]). */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun CartaOIlustracion(carta: Carta, apagada: Boolean, alTocar: () -> Unit) {
    val imagen = ImagenesCartas.de(carta.numero)
    if (imagen == null) {
        CartaApp(carta = carta, icono = null, apagada = apagada, alTocar = alTocar, alMantener = alTocar)
        return
    }
    val forma = RoundedCornerShape(ArcanosRadios.RadioM)
    Image(
        painterResource(imagen),
        contentDescription = carta.titulo + if (carta.proyecto.isNotBlank() && carta.proyecto != carta.nombre) " · ${carta.proyecto}" else "",
        modifier = Modifier
            .fillMaxWidth()
            .aspectRatio(ImagenesCartas.PROPORCION)
            .clip(forma)
            .combinedClickable(onClick = alTocar, onLongClick = alTocar, onLongClickLabel = "Opciones"),
        contentScale = ContentScale.Fit,
    )
}

@Composable
private fun Marca(texto: String, fondo: Color, tinta: Color) {
    Box(
        Modifier.sizeIn(minWidth = 20.dp, minHeight = 20.dp).background(fondo, RoundedCornerShape(ArcanosRadios.RadioPill)),
        contentAlignment = Alignment.Center,
    ) {
        Text(texto, color = tinta, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun AvisoDepuracion(d: Depuracion, abrir: () -> Unit) {
    val color = if (d.activa) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.surfaceVariant
    Column(
        Modifier.fillMaxWidth().background(color, RoundedCornerShape(ArcanosRadios.RadioM)).padding(ArcanosEspacios.Esp4),
        verticalArrangement = Arrangement.spacedBy(ArcanosEspacios.Esp1),
    ) {
        Text(if (d.activa) "Depuración activa" else "Depuración apagada", fontWeight = FontWeight.Bold)
        Text(d.aviso, style = MaterialTheme.typography.bodyMedium)
        TextButton(onClick = abrir) { Text("Opciones de desarrollador") }
    }
}

private val fecha = SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault())

@Composable
private fun DialogoCarta(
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
        EstadoReq.FALTA -> (if (r.opcional) "○" else "✗") to (if (r.opcional) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.error)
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


package io.github.el_ermitanho.mazo.ui

import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.lifecycleScope
import io.github.el_ermitanho.arcanos.ui.ArcanosTema
import io.github.el_ermitanho.arcanos.ui.arcanosFamiliasGoogle
import io.github.el_ermitanho.mazo.R
import io.github.el_ermitanho.mazo.datos.Actualizador
import io.github.el_ermitanho.mazo.datos.Apps
import io.github.el_ermitanho.mazo.datos.Estado
import io.github.el_ermitanho.mazo.datos.GitHub
import io.github.el_ermitanho.mazo.datos.Usos
import io.github.el_ermitanho.mazo.nucleo.Ajuste
import io.github.el_ermitanho.mazo.nucleo.Catalogo
import io.github.el_ermitanho.mazo.nucleo.Comparacion
import io.github.el_ermitanho.mazo.nucleo.Decision
import io.github.el_ermitanho.mazo.nucleo.Depuracion
import io.github.el_ermitanho.mazo.nucleo.Instalada
import io.github.el_ermitanho.mazo.nucleo.Manifiesto
import io.github.el_ermitanho.mazo.nucleo.Requisito
import io.github.el_ermitanho.mazo.nucleo.Versiones
import io.github.el_ermitanho.mazo.registro.Registro
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class MainActivity : ComponentActivity() {
    private val apps by lazy { Apps(this) }
    private val estado by lazy { Estado(this) }
    private val actualizador by lazy { Actualizador(this) }
    private val contador by lazy { Usos(this) }
    /** Fuentes de Arcanos UI (Google Fonts); sin Play Services caen a las del sistema. */
    private val familias by lazy { arcanosFamiliasGoogle(R.array.arcanos_fuentes_certs) }

    private var instaladas by mutableStateOf<Map<String, Instalada>>(emptyMap())
    private var usos by mutableStateOf<Map<String, Int>>(emptyMap())
    private var requisitos by mutableStateOf<Map<String, List<Requisito>>>(emptyMap())
    private var depuracion by mutableStateOf(Depuracion(false, false, false))
    private var versiones by mutableStateOf<Map<String, Comparacion>>(emptyMap())
    private var buscando by mutableStateOf(false)
    private var ota by mutableStateOf<Map<String, Decision>>(emptyMap())
    private var actualizando by mutableStateOf<String?>(null)
    private var reinstalar by mutableStateOf<String?>(null)
    /** «Actualizar todo»: paquetes que faltan, cuántos eran y si se espera que vuelva del instalador. */
    private var cola by mutableStateOf<List<String>>(emptyList())
    private var totalCola by mutableStateOf(0)
    private var esperandoInstalador = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            ArcanosTema(familias = familias) {
                Mazo(
                    datos = DatosMazo(
                        Catalogo.vista(instaladas, usos = usos), instaladas, requisitos, depuracion, versiones, buscando, ota, actualizando, reinstalar,
                        progreso = if (totalCola > 0) Progreso(totalCola - cola.size, totalCola) else null,
                    ),
                    icono = apps::icono,
                    acciones = Acciones(
                        abrir = { p ->
                            if (apps.abrir(p)) usos = contador.sumar(p) else avisarSi(true, "No se pudo abrir la app.")
                        },
                        registro = { avisarSi(!apps.enviarRegistro(it), "Esta versión aún no tiene «Enviar registro»: actualízala desde el PC.") },
                        ajustes = { avisarSi(!apps.ajustes(it), "No se pudieron abrir los ajustes.") },
                        ajuste = { p, a -> avisarSi(!apps.ajuste(p, a), "No se pudo abrir ese ajuste.") },
                        desarrollador = { avisarSi(!apps.opcionesDesarrollador(), "No se pudieron abrir las opciones de desarrollador.") },
                        enlace = { avisarSi(!apps.enlace(it), "No hay un navegador para abrir el enlace.") },
                        buscarVersiones = { buscarVersiones() },
                        actualizar = ::actualizar,
                        actualizarTodo = ::actualizarTodo,
                        reinstalar = { p ->
                            reinstalar = null
                            if (p != null && actualizador.ajustesDe(p)) esperandoInstalador = totalCola > 0
                            else { avisarSi(p != null, "No se pudieron abrir los ajustes."); if (totalCola > 0) siguiente() }
                        },
                    ),
                )
            }
        }
        if (savedInstanceState == null) buscarVersiones()
    }

    /** Al volver (después de dar un permiso, instalar o desinstalar), se revisa todo de nuevo. */
    override fun onResume() {
        super.onResume()
        instaladas = apps.instaladas()
        usos = contador.todos()
        requisitos = estado.requisitos(instaladas.keys)
        depuracion = estado.depuracion()
        if (esperandoInstalador) {
            esperandoInstalador = false
            siguiente()
        }
        Registro.evento(
            "MAZO", "revision", "apps" to instaladas.size,
            "con_faltantes" to requisitos.count { (_, r) -> io.github.el_ermitanho.mazo.nucleo.Requisitos.faltan(r) > 0 },
            "depuracion_usb" to depuracion.usb,
        )
    }

    /**
     * Compara cada app instalada con el manifiesto OTA (versionCode) y, como respaldo,
     * con el último cambio de su repo público en GitHub.
     */
    private fun buscarVersiones(luego: () -> Unit = {}) {
        if (buscando) return
        buscando = true
        lifecycleScope.launch {
            val decisiones = withContext(Dispatchers.IO) {
                val lectura = actualizador.leerManifiesto()
                val publicadas = (lectura as? Actualizador.Lectura.Ok)?.apps.orEmpty()
                if (lectura is Actualizador.Lectura.Falla) Registro.evento("ACTUALIZAR", "buscar", "falla" to lectura.motivo)
                Catalogo.paquetes.mapNotNull { p ->
                    val inst = actualizador.instalado(p) ?: return@mapNotNull null
                    p to Manifiesto.decidir(inst, publicadas[p], android.os.Build.VERSION.SDK_INT)
                }.toMap()
            }
            ota = decisiones
            luego()
            Registro.evento("ACTUALIZAR", "encontrada", "disponibles" to decisiones.values.count { it is Decision.Disponible })
            val resultado = withContext(Dispatchers.IO) {
                val ahora = apps.instaladas()
                Catalogo.cartas.filter { it.paquete != null && it.paquete in ahora }.associate { c ->
                    val inst = ahora.getValue(c.paquete!!)
                    val comp = if (c.repo == null) {
                        Comparacion.SinDato("Repo privado: actualízala desde el PC")
                    } else {
                        val r = GitHub.ultimoCambio(c.repo)
                        Versiones.comparar(inst.actualizada, r.cambio, r.motivo)
                    }
                    c.paquete to comp
                }
            }
            versiones = resultado
            buscando = false
            Registro.evento("MAZO", "versiones", "con_cambios" to resultado.values.count { it is Comparacion.HayCambios })
        }
    }

    /**
     * «Actualizar todo»: busca versiones y actualiza una por una las que tienen versión nueva.
     * Android pide confirmar cada instalación; al volver del instalador sigue con la próxima.
     */
    private fun actualizarTodo() {
        if (totalCola > 0 || actualizando != null) return
        buscarVersiones {
            cola = Manifiesto.pendientes(ota)
            totalCola = cola.size
            Registro.evento("ACTUALIZAR", "todo", "apps" to totalCola)
            if (cola.isEmpty()) avisarSi(true, "Todas las apps están al día.") else siguiente()
        }
    }

    private fun siguiente() {
        val p = cola.firstOrNull()
        if (p == null) {
            if (totalCola > 0) avisarSi(true, "Listo: se revisaron las $totalCola apps con versión nueva.")
            totalCola = 0
            buscarVersiones()
            return
        }
        cola = cola.drop(1)
        actualizar(p)
    }

    /** Descarga y abre el instalador de la versión publicada (Android pide confirmar). */
    private fun actualizar(paquete: String) {
        val enCola = totalCola > 0
        val e = (ota[paquete] as? Decision.Disponible)?.entrada ?: return run { if (enCola) siguiente() }
        if (actualizando != null) return
        actualizando = paquete
        lifecycleScope.launch {
            val r = withContext(Dispatchers.IO) { actualizador.actualizar(e) }
            actualizando = null
            when (r) {
                Actualizador.Resultado.InstaladorAbierto -> esperandoInstalador = enCola
                Actualizador.Resultado.FaltaPermiso -> {
                    cola = emptyList()
                    totalCola = 0
                    avisarSi(true, "Permite «Instalar apps desconocidas» para El Mazo y vuelve a tocar «Actualizar».")
                }
                Actualizador.Resultado.FirmaDistinta -> reinstalar = paquete // al cerrar el aviso, sigue la cola
                is Actualizador.Resultado.Falla -> {
                    avisarSi(true, "${e.nombre}: ${r.motivo}")
                    if (enCola) siguiente()
                }
            }
        }
    }

    private fun avisarSi(condicion: Boolean, texto: String) {
        if (condicion) Toast.makeText(this, texto, Toast.LENGTH_LONG).show()
    }
}

/** Todo lo que la pantalla muestra. */
class DatosMazo(
    val vista: io.github.el_ermitanho.mazo.nucleo.Vista,
    val instaladas: Map<String, Instalada>,
    val requisitos: Map<String, List<Requisito>>,
    val depuracion: Depuracion,
    val versiones: Map<String, Comparacion>,
    val buscando: Boolean,
    /** OTA: decisión por paquete según versions.json. */
    val ota: Map<String, Decision> = emptyMap(),
    /** Paquete que se está descargando, si hay uno. */
    val actualizando: String? = null,
    /** Paquete cuya versión nueva viene con otra firma (reinstalar una vez). */
    val reinstalar: String? = null,
    /** «Actualizar todo» en curso. */
    val progreso: Progreso? = null,
)

/** Cuántas apps de la cola ya se pasaron al instalador, de cuántas. */
data class Progreso(val hechas: Int, val total: Int)

/** Lo que la pantalla le pide a la actividad (todo recibe el paquete, salvo enlace que recibe la URL). */
class Acciones(
    val abrir: (String) -> Unit,
    val registro: (String) -> Unit,
    val ajustes: (String) -> Unit,
    val ajuste: (String, Ajuste) -> Unit,
    val desarrollador: () -> Unit,
    val enlace: (String) -> Unit,
    val buscarVersiones: () -> Unit,
    val actualizar: (String) -> Unit = {},
    /** Busca versiones y actualiza todas las que tienen una nueva, una por una. */
    val actualizarTodo: () -> Unit = {},
    /** Cierra el aviso de reinstalación; con paquete, abre sus ajustes para desinstalar. */
    val reinstalar: (String?) -> Unit = {},
)

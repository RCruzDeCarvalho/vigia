package pt.ricardo.vigia

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.ZoneOffset
import java.util.Locale
import kotlin.math.asin
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Riscos aqui perto, com dados abertos do IPMA (sem chave nem API paga).
 * Avisos meteorológicos dos distritos de Setúbal e Lisboa, e sismos dos últimos 7 dias.
 */

private const val URL_AVISOS = "https://api.ipma.pt/open-data/forecast/warnings/warnings_www.json"
private const val URL_SISMOS = "https://api.ipma.pt/open-data/observation/seismic/7.json"
const val URL_IPMA = "https://www.ipma.pt"

/** Distritos seguidos, pela ordem em que aparecem no ecrã. */
val AREAS = linkedMapOf("STB" to "Setúbal", "LSB" to "Lisboa")

// Barreiro, para medir a distância aos sismos
private const val LAT_CASA = 38.663
private const val LON_CASA = -9.072

private val ZONA: ZoneId = ZoneId.of("Europe/Lisbon")
private val PT = Locale("pt", "PT")

data class Aviso(
    val area: String,
    val tipo: String,
    val nivel: Int,
    val inicio: LocalDateTime,
    val fim: LocalDateTime,
    val texto: String,
) {
    val chave get() = "a|$area|$tipo|$nivel|$inicio"
    val nomeArea get() = AREAS[area] ?: area

    fun periodo(agora: LocalDateTime = LocalDateTime.now(ZONA)): String =
        if (inicio.isAfter(agora)) "de ${inicio.relativa()} até ${fim.relativa()}"
        else "até ${fim.relativa()}"
}

data class Sismo(
    val hora: LocalDateTime,
    val magnitude: Double,
    val regiao: String,
    val km: Int,
    val sentido: Boolean,
    val intensidade: String?,
) {
    val chave get() = "s|$hora|$magnitude"
    val magTexto get() = String.format(PT, "%.1f", magnitude)

    /** Só os que justificam uma notificação. */
    fun mereceAlerta() =
        (sentido && km <= 100) ||
            (km <= 100 && magnitude >= 3.5) ||
            (km <= 300 && magnitude >= 4.5) ||
            magnitude >= 6.0
}

data class Local(
    val avisos: List<Aviso>,
    val sismos: List<Sismo>,
    val actualizado: Long,
    val temDados: Boolean,
)

fun nivelAviso(id: String) = when (id.lowercase(Locale.ROOT)) {
    "yellow" -> 1
    "orange" -> 2
    "red" -> 3
    else -> 0
}

fun lerAvisos(json: String, agora: LocalDateTime = LocalDateTime.now(ZONA)): List<Aviso> {
    val arr = JSONArray(json)
    val lista = mutableListOf<Aviso>()
    for (i in 0 until arr.length()) {
        val o = arr.optJSONObject(i) ?: continue
        val area = o.optString("idAreaAviso")
        if (!AREAS.containsKey(area)) continue
        val n = nivelAviso(o.optString("awarenessLevelID"))
        if (n == 0) continue
        val ini = runCatching { LocalDateTime.parse(o.optString("startTime")) }.getOrNull() ?: continue
        val fim = runCatching { LocalDateTime.parse(o.optString("endTime")) }.getOrNull() ?: continue
        if (!fim.isAfter(agora)) continue
        lista += Aviso(area, o.optString("awarenessTypeName"), n, ini, fim, o.optString("text").trim())
    }
    return lista.sortedWith(compareByDescending<Aviso> { it.nivel }.thenBy { it.inicio })
}

private fun kmAte(lat: Double, lon: Double): Int {
    val r = 6371.0
    val f1 = Math.toRadians(LAT_CASA)
    val f2 = Math.toRadians(lat)
    val df = Math.toRadians(lat - LAT_CASA)
    val dl = Math.toRadians(lon - LON_CASA)
    val a = sin(df / 2).pow(2) + cos(f1) * cos(f2) * sin(dl / 2).pow(2)
    return (2 * r * asin(sqrt(a))).roundToInt()
}

fun lerSismos(json: String, agora: LocalDateTime = LocalDateTime.now(ZONA)): List<Sismo> {
    val arr = JSONObject(json).optJSONArray("data") ?: return emptyList()
    val lista = mutableListOf<Sismo>()
    for (i in 0 until arr.length()) {
        val o = arr.optJSONObject(i) ?: continue
        val mag = o.optString("magnitud").toDoubleOrNull() ?: continue
        if (mag < 0) continue // o IPMA usa -99 enquanto não há magnitude
        val lat = o.optString("lat").toDoubleOrNull() ?: continue
        val lon = o.optString("lon").toDoubleOrNull() ?: continue
        // O IPMA dá a hora em UTC
        val utc = runCatching { LocalDateTime.parse(o.optString("time")) }.getOrNull() ?: continue
        val hora = utc.atZone(ZoneOffset.UTC).withZoneSameInstant(ZONA).toLocalDateTime()
        if (hora.isBefore(agora.minusDays(7))) continue
        val km = kmAte(lat, lon)
        val relevante = (km <= 150 && mag >= 2.0) || (km <= 400 && mag >= 3.0) || mag >= 4.5
        if (!relevante) continue
        lista += Sismo(
            hora = hora,
            magnitude = mag,
            regiao = o.optString("obsRegion").replace(Regex("\\s+"), " ").trim(),
            km = km,
            sentido = o.optBoolean("sensed", false),
            intensidade = if (o.isNull("degree")) null else o.optString("degree").ifBlank { null },
        )
    }
    return lista.sortedByDescending { it.hora }
}

object LocalRepo {
    private const val F_AVISOS = "ipma_avisos.json"
    private const val F_SISMOS = "ipma_sismos.json"
    private const val PREFS = "vigia"
    private const val K_ULTIMA = "local_actualizacao"

    fun cache(ctx: Context): Local {
        val fa = File(ctx.filesDir, F_AVISOS)
        val fs = File(ctx.filesDir, F_SISMOS)
        val avisos = if (fa.exists()) runCatching { lerAvisos(fa.readText()) }.getOrDefault(emptyList()) else emptyList()
        val sismos = if (fs.exists()) runCatching { lerSismos(fs.readText()) }.getOrDefault(emptyList()) else emptyList()
        val ultima = ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getLong(K_ULTIMA, 0L)
        return Local(avisos, sismos, ultima, temDados = fa.exists() || fs.exists())
    }

    /** Devolve null se as duas fontes falharem. Uma que falhe não apaga a cópia guardada. */
    suspend fun actualizar(ctx: Context): Local? = withContext(Dispatchers.IO) {
        val a = buscar(URL_AVISOS)?.takeIf { runCatching { lerAvisos(it) }.isSuccess }
        val s = buscar(URL_SISMOS)?.takeIf { runCatching { lerSismos(it) }.isSuccess }
        if (a == null && s == null) return@withContext null
        a?.let { File(ctx.filesDir, F_AVISOS).writeText(it) }
        s?.let { File(ctx.filesDir, F_SISMOS).writeText(it) }
        ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
            .putLong(K_ULTIMA, System.currentTimeMillis()).apply()
        cache(ctx)
    }

    private fun buscar(endereco: String): String? = runCatching {
        val c = URL(endereco).openConnection() as HttpURLConnection
        c.connectTimeout = 15000
        c.readTimeout = 20000
        try {
            if (c.responseCode != 200) null
            else c.inputStream.bufferedReader().use { it.readText() }
        } finally {
            c.disconnect()
        }
    }.getOrNull()
}

package pt.ricardo.vigia

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.time.LocalDate

/** Um dia da vigilância, igual ao que está no dados.json da página. */
data class Dia(
    val data: LocalDate,
    val grau: Int,
    val nota: String,
    val reconstituido: Boolean,
)

val NOMES_GRAU = listOf("Verde", "Amarelo", "Laranja", "Vermelho")
private val MESES = listOf("jan", "fev", "mar", "abr", "mai", "jun", "jul", "ago", "set", "out", "nov", "dez")

fun nomeGrau(n: Int) = NOMES_GRAU[n.coerceIn(0, 3)]
fun LocalDate.curta() = "$dayOfMonth ${MESES[monthValue - 1]}"

fun lerDias(json: String): List<Dia> {
    val arr = JSONArray(json)
    val lista = ArrayList<Dia>(arr.length())
    for (i in 0 until arr.length()) {
        val o = arr.getJSONObject(i)
        val d = runCatching { LocalDate.parse(o.getString("d")) }.getOrNull() ?: continue
        lista += Dia(
            data = d,
            grau = o.optInt("n", 0).coerceIn(0, 3),
            nota = o.optString("t", ""),
            reconstituido = o.optBoolean("r", false),
        )
    }
    return lista.sortedBy { it.data }.distinctBy { it.data }
}

/**
 * Guarda a última cópia boa em ficheiro. Se nunca houve ligação, usa o histórico
 * que veio dentro da app, para o calendário nunca abrir vazio.
 */
object Repositorio {
    private const val FICHEIRO = "dados.json"
    private const val PREFS = "vigia"
    private const val K_ULTIMA = "ultima_actualizacao"

    fun cache(ctx: Context): List<Dia> {
        val f = File(ctx.filesDir, FICHEIRO)
        val texto = if (f.exists()) f.readText()
        else ctx.assets.open(FICHEIRO).bufferedReader().use { it.readText() }
        return runCatching { lerDias(texto) }.getOrDefault(emptyList())
    }

    fun ultimaActualizacao(ctx: Context): Long =
        ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getLong(K_ULTIMA, 0L)

    /** Vai buscar o ficheiro ao GitHub. Devolve null se falhar, sem estragar a cópia guardada. */
    suspend fun actualizar(ctx: Context): List<Dia>? = withContext(Dispatchers.IO) {
        runCatching {
            // O parâmetro evita respostas antigas em cache intermédia
            val url = URL(BuildConfig.DADOS_URL + "?t=" + System.currentTimeMillis() / 60000)
            val c = url.openConnection() as HttpURLConnection
            c.connectTimeout = 15000
            c.readTimeout = 15000
            c.setRequestProperty("Cache-Control", "no-cache")
            try {
                if (c.responseCode != 200) return@runCatching null
                val texto = c.inputStream.bufferedReader().use { it.readText() }
                val dias = lerDias(texto)
                if (dias.isEmpty()) return@runCatching null
                File(ctx.filesDir, FICHEIRO).writeText(texto)
                ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
                    .putLong(K_ULTIMA, System.currentTimeMillis()).apply()
                dias
            } finally {
                c.disconnect()
            }
        }.getOrNull()
    }
}

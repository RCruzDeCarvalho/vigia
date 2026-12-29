package pt.ricardo.vigia

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.glance.appwidget.updateAll
import androidx.work.BackoffPolicy
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import androidx.work.workDataOf
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import java.net.HttpURLConnection
import java.net.URL
import pt.ricardo.vigia.widget.VigiaWidget
import java.time.Duration
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.util.concurrent.TimeUnit

const val CANAL_BOLETIM = "boletim"
const val CANAL_ALERTA = "alerta"
const val CANAL_LOCAL = "local"

/**
 * Horas a que a app começa a procurar o boletim, pouco depois das execuções da Kathy (7h43 e 17h43).
 * Se o registo desse turno ainda não chegou, a app volta a tentar de 15 em 15 minutos (até cerca de 2h30).
 */
private val HORAS = listOf("manha" to LocalTime.of(7, 55), "tarde" to LocalTime.of(17, 55))
private const val COMMITS_URL = "https://api.github.com/repos/RCruzDeCarvalho/vigia/commits?path=dados.json&per_page=1"

/**
 * O registo do turno já chegou? A Kathy faz commits "dados AAAA-MM-DD manhã" ou "dados AAAA-MM-DD fim de tarde".
 * Devolve null se não for possível perguntar ao GitHub.
 */
suspend fun turnoPublicado(turno: String): Boolean? = withContext(Dispatchers.IO) {
    runCatching {
        val c = URL(COMMITS_URL).openConnection() as HttpURLConnection
        c.connectTimeout = 15000
        c.readTimeout = 15000
        c.setRequestProperty("Accept", "application/vnd.github+json")
        try {
            if (c.responseCode != 200) return@runCatching null
            val arr = JSONArray(c.inputStream.bufferedReader().use { it.readText() })
            val msg = arr.optJSONObject(0)?.optJSONObject("commit")?.optString("message").orEmpty()
            val hoje = LocalDate.now().toString()
            msg.contains(hoje) && (if (turno == "manha") msg.contains("manh") else msg.contains("tarde"))
        } finally {
            c.disconnect()
        }
    }.getOrNull()
}

object Boletim {

    fun criarCanais(ctx: Context) {
        val nm = ctx.getSystemService(NotificationManager::class.java)
        nm.createNotificationChannel(
            NotificationChannel(CANAL_BOLETIM, "Boletim diário", NotificationManager.IMPORTANCE_DEFAULT)
                .apply { description = "O grau do dia, de manhã e ao fim da tarde" }
        )
        nm.createNotificationChannel(
            NotificationChannel(CANAL_ALERTA, "Alertas laranja e vermelho", NotificationManager.IMPORTANCE_HIGH)
                .apply { description = "Só quando o grau do dia chega a laranja ou vermelho" }
        )
        nm.createNotificationChannel(
            NotificationChannel(CANAL_LOCAL, "Tempo e sismos aqui perto", NotificationManager.IMPORTANCE_HIGH)
                .apply { description = "Avisos laranja ou vermelho do IPMA em Setúbal e Lisboa, e sismos fortes perto de casa" }
        )
    }

    /** Agenda os dois boletins diários. KEEP para não empurrar a hora cada vez que se abre a app. */
    fun agendar(ctx: Context) {
        val wm = WorkManager.getInstance(ctx)
        val rede = Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build()
        val agora = LocalDateTime.now()
        for ((nome, hora) in HORAS) {
            var alvo = agora.toLocalDate().atTime(hora)
            if (!alvo.isAfter(agora)) alvo = alvo.plusDays(1)
            val atraso = Duration.between(agora, alvo).toMinutes()
            val pedido = PeriodicWorkRequestBuilder<BoletimWorker>(24, TimeUnit.HOURS)
                .setInputData(workDataOf("turno" to nome))
                .setInitialDelay(atraso, TimeUnit.MINUTES)
                .setConstraints(rede)
                .setBackoffCriteria(BackoffPolicy.LINEAR, 15, TimeUnit.MINUTES)
                .addTag("boletim")
                .build()
            wm.enqueueUniquePeriodicWork("boletim2_$nome", ExistingPeriodicWorkPolicy.KEEP, pedido)
        }
        // Os trabalhos antigos (9h15 e 19h15) deixam de existir
        wm.cancelUniqueWork("boletim_manha")
        wm.cancelUniqueWork("boletim_tarde")
        val risco = PeriodicWorkRequestBuilder<RiscoWorker>(3, TimeUnit.HOURS)
            .setConstraints(rede)
            .addTag("risco")
            .build()
        wm.enqueueUniquePeriodicWork("risco_local", ExistingPeriodicWorkPolicy.KEEP, risco)
    }

    private fun podeNotificar(ctx: Context) = Build.VERSION.SDK_INT < 33 ||
        ContextCompat.checkSelfPermission(ctx, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED

    private fun abrirApp(ctx: Context) = PendingIntent.getActivity(
        ctx, 0,
        Intent(ctx, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP),
        PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
    )

    /** Avisos laranja ou vermelho e sismos fortes, cada um notificado uma só vez. */
    fun notificarLocal(ctx: Context, local: Local) {
        if (!podeNotificar(ctx)) return
        val prefs = ctx.getSharedPreferences("vigia", Context.MODE_PRIVATE)
        val vistos = prefs.getStringSet("avisados", emptySet())!!.toMutableSet()
        val agora = LocalDateTime.now()
        val avisos = local.avisos.filter { it.nivel >= 2 && it.chave !in vistos }
        val sismos = local.sismos.filter { it.mereceAlerta() && it.hora.isAfter(agora.minusHours(12)) && it.chave !in vistos }
        if (avisos.isEmpty() && sismos.isEmpty()) return

        val nm = NotificationManagerCompat.from(ctx)
        fun enviar(chave: String, titulo: String, texto: String, nivel: Int) {
            val n = NotificationCompat.Builder(ctx, CANAL_LOCAL)
                .setSmallIcon(R.drawable.ic_notificacao)
                .setColor(corGrau(nivel).toArgbInt())
                .setContentTitle(titulo)
                .setContentText(texto)
                .setStyle(NotificationCompat.BigTextStyle().bigText(texto))
                .setContentIntent(abrirApp(ctx))
                .setAutoCancel(true)
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .build()
            try { nm.notify(chave.hashCode(), n) } catch (_: SecurityException) { }
        }
        avisos.forEach { a ->
            enviar(
                a.chave,
                "Ricardo, aviso ${nomeGrau(a.nivel).lowercase()} em ${a.nomeArea}",
                "${a.tipo}, ${a.periodo()}." + (if (a.texto.isNotBlank()) " ${a.texto}" else "") + " Fonte IPMA.",
                a.nivel,
            )
        }
        sismos.forEach { s ->
            enviar(
                s.chave,
                "Ricardo, sismo de magnitude ${s.magTexto} a ${s.km} km",
                "${s.regiao}, ${s.hora.relativa()}." + (if (s.sentido) " Foi sentido." else "") + " Fonte IPMA.",
                if (s.magnitude >= 4.5) 3 else 2,
            )
        }
        vistos += avisos.map { it.chave } + sismos.map { it.chave }
        // Não deixar a lista crescer para sempre
        val guardar = if (vistos.size > 300) (local.avisos.map { it.chave } + local.sismos.map { it.chave }).toSet() + vistos.take(100) else vistos
        prefs.edit().putStringSet("avisados", guardar.toSet()).apply()
    }

    fun notificar(ctx: Context, dias: List<Dia>, semLigacao: Boolean) {
        if (!podeNotificar(ctx)) return
        val ult = dias.lastOrNull() ?: return
        val hoje = LocalDate.now()
        val deHoje = ult.data == hoje

        val titulo = when {
            deHoje -> "Ricardo, hoje ${nomeGrau(ult.grau).lowercase()}"
            else -> "Ricardo, ainda sem registo de hoje"
        }
        val texto = buildString {
            if (!deHoje) append("Último registo ${nomeGrau(ult.grau).lowercase()} a ${ult.data.curta()}. ")
            append(ult.nota)
            if (semLigacao) append(" (sem ligação, mostro o último que tenho)")
            LocalRepo.cache(ctx).avisos.firstOrNull()?.let {
                append(" Aqui perto, aviso ${nomeGrau(it.nivel).lowercase()} de ${it.tipo.lowercase()} em ${it.nomeArea}.")
            }
        }
        val alerta = deHoje && ult.grau >= 2
        val abrir = abrirApp(ctx)
        val n = NotificationCompat.Builder(ctx, if (alerta) CANAL_ALERTA else CANAL_BOLETIM)
            .setSmallIcon(R.drawable.ic_notificacao)
            .setColor(corGrau(ult.grau).toArgbInt())
            .setContentTitle(titulo)
            .setContentText(texto)
            .setStyle(NotificationCompat.BigTextStyle().bigText(texto))
            .setContentIntent(abrir)
            .setAutoCancel(true)
            .setPriority(if (alerta) NotificationCompat.PRIORITY_HIGH else NotificationCompat.PRIORITY_DEFAULT)
            .setCategory(if (alerta) NotificationCompat.CATEGORY_ALARM else NotificationCompat.CATEGORY_STATUS)
            .build()
        try {
            NotificationManagerCompat.from(ctx).notify(1, n)
        } catch (_: SecurityException) {
        }
    }
}

class BoletimWorker(ctx: Context, params: WorkerParameters) : CoroutineWorker(ctx, params) {
    override suspend fun doWork(): Result {
        val turno = inputData.getString("turno") ?: "manha"
        // Espera pelo registo deste turno (15, 30, 45, 60 min...), mas ao fim de cerca de 2h30 avisa com o que houver
        if (runAttemptCount < 5 && turnoPublicado(turno) == false) return Result.retry()
        val novos = Repositorio.actualizar(applicationContext)
        if (novos == null && runAttemptCount < 3) return Result.retry()
        LocalRepo.actualizar(applicationContext)?.let { Boletim.notificarLocal(applicationContext, it) }
        val dias = novos ?: Repositorio.cache(applicationContext)
        Boletim.notificar(applicationContext, dias, semLigacao = novos == null)
        runCatching { VigiaWidget().updateAll(applicationContext) }
        return Result.success()
    }
}

class RiscoWorker(ctx: Context, params: WorkerParameters) : CoroutineWorker(ctx, params) {
    override suspend fun doWork(): Result {
        val l = LocalRepo.actualizar(applicationContext) ?: return Result.success()
        Boletim.notificarLocal(applicationContext, l)
        runCatching { VigiaWidget().updateAll(applicationContext) }
        return Result.success()
    }
}

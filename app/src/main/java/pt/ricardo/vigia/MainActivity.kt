package pt.ricardo.vigia

import android.Manifest
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.appwidget.updateAll
import kotlinx.coroutines.launch
import pt.ricardo.vigia.widget.VigiaWidget
import java.text.SimpleDateFormat
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.temporal.TemporalAdjusters
import java.util.Date
import java.util.Locale

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent { TemaVigia { Ecra() } }
    }
}

// ---------- tema ----------

private val Serif = FontFamily.Serif

data class Paleta(val fundo: Color, val tinta: Color, val mudo: Color, val linha: Color, val celula: Color)

private val LocalPaleta = staticCompositionLocalOf {
    Paleta(Color.White, Color(0xFF10131A), Color(0xFF5B6170), Color(0xFFE3E5EA), Color(0xFFF2F3F5))
}

@Composable
fun TemaVigia(conteudo: @Composable () -> Unit) {
    val escuro = isSystemInDarkTheme()
    val p = if (escuro)
        Paleta(Color(0xFF0F1217), Color(0xFFE8EAEE), Color(0xFF9AA1AD), Color(0xFF252A33), Color(0xFF1A1E26))
    else
        Paleta(Color.White, Color(0xFF10131A), Color(0xFF5B6170), Color(0xFFE3E5EA), Color(0xFFF2F3F5))
    val esquema = if (escuro) darkColorScheme(background = p.fundo, surface = p.fundo, onBackground = p.tinta, onSurface = p.tinta, primary = p.tinta)
    else lightColorScheme(background = p.fundo, surface = p.fundo, onBackground = p.tinta, onSurface = p.tinta, primary = p.tinta)
    CompositionLocalProvider(LocalPaleta provides p) {
        MaterialTheme(colorScheme = esquema, content = conteudo)
    }
}

@Composable
private fun rememberReducedMotion(): Boolean {
    val ctx = LocalContext.current
    return remember {
        Settings.Global.getFloat(ctx.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) == 0f
    }
}

private val Desacelera = CubicBezierEasing(0.2f, 0f, 0f, 1f)

// ---------- ecrã ----------

@Composable
private fun Ecra() {
    val ctx = LocalContext.current
    val p = LocalPaleta.current
    val scope = rememberCoroutineScope()
    val haptic = LocalHapticFeedback.current

    var dias by remember { mutableStateOf(Repositorio.cache(ctx)) }
    var ultima by remember { mutableLongStateOf(Repositorio.ultimaActualizacao(ctx)) }
    var aCarregar by remember { mutableStateOf(false) }
    var falhou by remember { mutableStateOf(false) }
    var escolhido by remember { mutableStateOf<LocalDate?>(null) }

    val pedirNotif = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { }

    suspend fun refrescar(manual: Boolean) {
        aCarregar = true
        val novos = Repositorio.actualizar(ctx)
        aCarregar = false
        falhou = novos == null
        if (novos != null) {
            dias = novos
            ultima = Repositorio.ultimaActualizacao(ctx)
            runCatching { VigiaWidget().updateAll(ctx) }
            if (manual) haptic.performHapticFeedback(HapticFeedbackType.LongPress)
        }
    }

    LaunchedEffect(Unit) {
        if (Build.VERSION.SDK_INT >= 33) pedirNotif.launch(Manifest.permission.POST_NOTIFICATIONS)
        refrescar(false)
    }

    val ult = dias.lastOrNull()
    val sel = dias.firstOrNull { it.data == escolhido } ?: ult

    Surface(color = p.fundo, modifier = Modifier.fillMaxSize()) {
        Column(
            Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .windowInsetsPadding(WindowInsets.systemBars)
                .padding(horizontal = 16.dp, vertical = 12.dp)
        ) {
            // título e refrescar
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    "Vigia", fontFamily = Serif, fontWeight = FontWeight.SemiBold,
                    fontSize = 32.sp, color = p.tinta, modifier = Modifier.weight(1f)
                )
                Box(Modifier.size(48.dp), contentAlignment = Alignment.Center) {
                    if (aCarregar) CircularProgressIndicator(Modifier.size(22.dp), strokeWidth = 2.dp, color = p.mudo)
                    else IconButton(onClick = { scope.launch { refrescar(true) } }) {
                        Icon(Icons.Default.Refresh, contentDescription = "Actualizar agora", tint = p.tinta)
                    }
                }
            }
            Text(
                "Vigilância Rússia–NATO, um quadrado por dia",
                color = p.mudo, fontFamily = Serif, fontSize = 15.sp
            )
            Spacer(Modifier.height(20.dp))

            if (ult != null) Hoje(ult, ultima, falhou)
            Spacer(Modifier.height(24.dp))

            Calendario(dias, sel?.data) { escolhido = it }
            Spacer(Modifier.height(12.dp))
            if (sel != null) Detalhe(sel)

            Spacer(Modifier.height(28.dp))
            Titulo("Escala")
            Legenda()

            val assinalados = dias.filter { it.grau > 0 }.reversed()
            Spacer(Modifier.height(28.dp))
            Titulo("Dias assinalados")
            if (assinalados.isEmpty()) Text("Nenhum dia acima de verde até agora.", color = p.mudo, fontFamily = Serif)
            assinalados.forEach { d ->
                HorizontalDivider(color = p.linha)
                Row(
                    Modifier
                        .fillMaxWidth()
                        .clickable { escolhido = d.data }
                        .padding(vertical = 10.dp)
                ) {
                    Text(d.data.curta(), color = p.mudo, fontFamily = Serif, modifier = Modifier.width(64.dp))
                    Box(Modifier.padding(top = 5.dp).size(14.dp).clip(RoundedCornerShape(4.dp)).background(corGrau(d.grau)))
                    Spacer(Modifier.width(10.dp))
                    Text(d.nota, color = p.tinta, fontFamily = Serif, fontSize = 15.sp, lineHeight = 22.sp)
                }
            }

            Spacer(Modifier.height(24.dp))
            TextButton(onClick = {
                ctx.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(BuildConfig.PAGINA_URL)))
            }) { Text("Abrir a página com o histórico", fontFamily = Serif, color = p.tinta) }
            Text(
                "Os dias com um pequeno círculo foram reconstituídos depois, a partir de notícias. " +
                    "Recebes um boletim às 9h15 e às 19h15, seja qual for o grau. " +
                    "É um termómetro de tendência, não uma previsão.",
                color = p.mudo, fontSize = 13.sp, lineHeight = 19.sp, fontFamily = Serif
            )
            Text("Vigia ${BuildConfig.VERSION_NAME}", color = p.mudo, fontSize = 12.sp, modifier = Modifier.padding(top = 12.dp))
        }
    }
}

@Composable
private fun Titulo(t: String) {
    val p = LocalPaleta.current
    Text(t, fontFamily = Serif, fontWeight = FontWeight.SemiBold, fontSize = 20.sp, color = p.tinta,
        modifier = Modifier.padding(bottom = 10.dp))
}

@Composable
private fun Hoje(ult: Dia, ultima: Long, falhou: Boolean) {
    val p = LocalPaleta.current
    val reduzido = rememberReducedMotion()
    val cor by animateColorAsState(
        corGrau(ult.grau),
        animationSpec = if (reduzido) snap() else tween(250, easing = Desacelera), label = "cor"
    )
    val deHoje = ult.data == LocalDate.now()
    Row(verticalAlignment = Alignment.Top) {
        Box(
            Modifier
                .size(72.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(cor)
                .semantics { contentDescription = "Grau ${nomeGrau(ult.grau)}" }
        )
        Spacer(Modifier.width(16.dp))
        Column(Modifier.weight(1f)) {
            Text(
                if (deHoje) "${nomeGrau(ult.grau)} hoje" else "${nomeGrau(ult.grau)} a ${ult.data.curta()}",
                fontFamily = Serif, fontWeight = FontWeight.SemiBold, fontSize = 24.sp, color = p.tinta
            )
            Text(ult.nota, fontFamily = Serif, fontSize = 16.sp, lineHeight = 24.sp, color = p.tinta)
            val estado = when {
                falhou && ultima == 0L -> "Ainda sem ligação ao registo diário. Mostro o histórico que veio com a app."
                falhou -> "Sem ligação agora. Última actualização ${quando(ultima)}."
                !deHoje -> "Ainda não há registo de hoje. Última actualização ${quando(ultima)}."
                else -> "Actualizado ${quando(ultima)}."
            }
            Text(estado, fontSize = 13.sp, color = p.mudo, modifier = Modifier.padding(top = 6.dp))
        }
    }
}

private fun quando(ms: Long): String {
    if (ms == 0L) return "nunca"
    val d = Date(ms)
    val dia = SimpleDateFormat("yyyy-MM-dd", Locale.ROOT).format(d)
    val hora = SimpleDateFormat("H'h'mm", Locale.ROOT).format(d)
    return if (dia == LocalDate.now().toString()) "hoje às $hora" else "a ${LocalDate.parse(dia).curta()} às $hora"
}

@Composable
private fun Calendario(dias: List<Dia>, selec: LocalDate?, aoEscolher: (LocalDate) -> Unit) {
    val p = LocalPaleta.current
    if (dias.isEmpty()) return
    val mapa = remember(dias) { dias.associateBy { it.data } }
    val inicio = dias.first().data.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
    val fim = dias.last().data
    val gap = 5.dp

    Column(verticalArrangement = Arrangement.spacedBy(gap)) {
        Row(horizontalArrangement = Arrangement.spacedBy(gap)) {
            listOf("S", "T", "Q", "Q", "S", "S", "D").forEach {
                Text(it, color = p.mudo, fontSize = 13.sp, modifier = Modifier.weight(1f),
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center)
            }
        }
        var semana = inicio
        while (!semana.isAfter(fim)) {
            val s = semana
            Row(horizontalArrangement = Arrangement.spacedBy(gap)) {
                for (i in 0 until 7) {
                    val data = s.plusDays(i.toLong())
                    val d = mapa[data]
                    Box(Modifier.weight(1f).aspectRatio(1f)) {
                        if (d != null) Celula(d, d.data == selec) { aoEscolher(d.data) }
                    }
                }
            }
            semana = semana.plusWeeks(1)
        }
    }
}

@Composable
private fun Celula(d: Dia, selec: Boolean, aoTocar: () -> Unit) {
    val p = LocalPaleta.current
    Box(
        Modifier
            .fillMaxSize()
            .then(if (selec) Modifier.border(BorderStroke(3.dp, p.tinta), RoundedCornerShape(10.dp)).padding(4.dp) else Modifier)
            .clip(RoundedCornerShape(8.dp))
            .background(corGrau(d.grau))
            .clickable(onClickLabel = "Ver ${d.data.curta()}") { aoTocar() }
            .semantics { contentDescription = "${d.data.curta()}, ${nomeGrau(d.grau)}" }
    ) {
        Text(
            "${d.data.dayOfMonth}", color = TINTA_SOBRE_AVISO, fontSize = 12.sp,
            fontFamily = Serif, modifier = Modifier.padding(start = 5.dp, top = 2.dp)
        )
        if (d.reconstituido) Box(
            Modifier.align(Alignment.BottomEnd).padding(5.dp).size(6.dp)
                .border(1.5.dp, TINTA_SOBRE_AVISO.copy(alpha = .55f), CircleShape)
        )
    }
}

@Composable
private fun Detalhe(d: Dia) {
    val p = LocalPaleta.current
    val reduzido = rememberReducedMotion()
    AnimatedContent(
        targetState = d,
        transitionSpec = {
            if (reduzido) fadeIn(snap()) togetherWith fadeOut(snap())
            else fadeIn(tween(180, easing = Desacelera)) togetherWith fadeOut(tween(120))
        },
        label = "detalhe"
    ) { x ->
        Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min)) {
            Box(Modifier.width(4.dp).fillMaxHeight().background(corGrau(x.grau)))
            Column(Modifier.padding(start = 12.dp, top = 4.dp, bottom = 4.dp)) {
                Text("${x.data.curta()} · ${nomeGrau(x.grau)}", fontFamily = Serif, fontWeight = FontWeight.SemiBold,
                    color = p.tinta, fontSize = 16.sp)
                Text(x.nota + if (x.reconstituido) " (reconstituído)" else "", fontFamily = Serif,
                    color = p.tinta, fontSize = 16.sp, lineHeight = 24.sp)
            }
        }
    }
}

@Composable
private fun Legenda() {
    val p = LocalPaleta.current
    val linhas = listOf(
        "sem sinais de escalada. Guerra híbrida de rotina e retórica não contam.",
        "tensão acima do normal. Incidentes repetidos, alertas à população num país da NATO.",
        "incidente sério. Mísseis ou drones russos em território NATO, reunião extraordinária da NATO, ameaça formal.",
        "um indicador forte disparou. Artigo 4 ou 5, ataque deliberado, mobilização, retirada de embaixadas ou aviso da Protecção Civil. Altura de rever o kit.",
    )
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        linhas.forEachIndexed { i, t ->
            Row {
                Box(Modifier.padding(top = 2.dp).size(20.dp).clip(RoundedCornerShape(6.dp)).background(corGrau(i)))
                Spacer(Modifier.width(10.dp))
                Text(
                    buildString { append(nomeGrau(i)); append(", "); append(t) },
                    fontFamily = Serif, fontSize = 15.sp, lineHeight = 22.sp, color = p.tinta
                )
            }
        }
    }
}

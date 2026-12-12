package pt.ricardo.vigia

import android.content.Intent
import android.net.Uri
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import java.time.temporal.TemporalAdjusters

@Composable
fun EcraHistorico(dias: List<Dia>) {
    val p = LocalPaleta.current
    val ctx = LocalContext.current
    var escolhido by rememberSaveable { mutableStateOf<String?>(null) }
    val anos = remember(dias) { dias.map { it.data.year }.distinct().sorted() }
    var ano by rememberSaveable { mutableStateOf(dias.lastOrNull()?.data?.year ?: LocalDate.now().year) }
    val doAno = remember(dias, ano) { dias.filter { it.data.year == ano } }
    val sel = dias.firstOrNull { it.data.toString() == escolhido } ?: dias.lastOrNull()

    Column(Modifier.fillMaxSize().padding(horizontal = 16.dp)) {
        // Parte fixa, o dia escolhido e os anos ficam à vista enquanto os meses deslizam
        Spacer(Modifier.height(12.dp))
        if (sel != null) DetalheDia(sel)
        if (anos.size > 1) {
            Spacer(Modifier.height(12.dp))
            Row(
                Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                anos.forEach { a ->
                    val activo = a == ano
                    Box(
                        Modifier
                            .clip(RoundedCornerShape(22.dp))
                            .then(if (activo) Modifier.background(p.tinta) else Modifier.border(1.dp, p.linha, RoundedCornerShape(22.dp)))
                            .clickable(onClickLabel = "Ver $a") { ano = a }
                            .height(44.dp)
                            .padding(horizontal = 16.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text("$a", fontFamily = Texto, fontSize = 15.sp, color = if (activo) p.fundo else p.tinta)
                    }
                }
            }
        }
        Spacer(Modifier.height(10.dp))
        HorizontalDivider(color = p.linha)

    Column(
        Modifier
            .weight(1f)
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
    ) {
        Spacer(Modifier.height(16.dp))
        TituloEcra(
            "Histórico",
            dias.firstOrNull()?.let { "Um quadrado por dia, desde ${it.data.curta()} de ${it.data.year}. Toca num dia para ler a nota em cima." }
        )
        if (anos.size > 1) {
            val cont = IntArray(4).also { c -> doAno.forEach { c[it.grau]++ } }
            Spacer(Modifier.height(4.dp))
            Text(
                "${doAno.size} dias em $ano. ${cont[0]} verdes, ${cont[1]} amarelos, ${cont[2]} laranja, ${cont[3]} vermelhos.",
                fontFamily = Texto, fontSize = 14.sp, color = p.mudo
            )
        }

        val meses = remember(doAno) { doAno.groupBy { YearMonth.from(it.data) }.toSortedMap(compareByDescending { it }) }
        meses.forEach { (ym, ds) ->
            Spacer(Modifier.height(24.dp))
            Mes(ym, ds, sel?.data) { escolhido = it.toString() }
        }

        Spacer(Modifier.height(32.dp))
        Text("A escala", fontFamily = Display, fontWeight = FontWeight.SemiBold, fontSize = 22.sp, color = p.tinta)
        Spacer(Modifier.height(12.dp))
        Cartao { Legenda() }

        val assinalados = doAno.filter { it.grau > 0 }.reversed()
        Spacer(Modifier.height(32.dp))
        Text("Dias acima de verde em $ano", fontFamily = Display, fontWeight = FontWeight.SemiBold, fontSize = 22.sp, color = p.tinta)
        Spacer(Modifier.height(12.dp))
        Cartao(preenchimento = 0.dp) {
            if (assinalados.isEmpty()) Text(
                "Nenhum até agora.", fontFamily = Texto, fontSize = 15.sp, color = p.mudo,
                modifier = Modifier.padding(16.dp)
            )
            assinalados.forEachIndexed { i, d ->
                if (i > 0) HorizontalDivider(color = p.linha)
                Row(
                    Modifier
                        .fillMaxWidth()
                        .clickable(onClickLabel = "Ver ${d.data.curta()}") { escolhido = d.data.toString() }
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.Top,
                ) {
                    Text(d.data.curta(), fontFamily = Texto, fontSize = 14.sp, color = p.mudo, modifier = Modifier.width(60.dp))
                    EtiquetaGrau(d.grau)
                    Spacer(Modifier.width(10.dp))
                    Text(d.nota, fontFamily = Texto, fontSize = 15.sp, lineHeight = 21.sp, color = p.tinta, modifier = Modifier.weight(1f))
                }
            }
        }

        Spacer(Modifier.height(12.dp))
        TextButton(onClick = { ctx.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(BuildConfig.PAGINA_URL))) }) {
            Text("Abrir a página com o histórico", fontFamily = Texto, color = p.tinta)
        }
        Spacer(Modifier.height(24.dp))
    }
    }
}

@Composable
private fun DetalheDia(d: Dia) {
    val p = LocalPaleta.current
    val reduzido = rememberReducedMotion()
    Cartao {
        AnimatedContent(
            targetState = d,
            transitionSpec = {
                if (reduzido) fadeIn(snap()) togetherWith fadeOut(snap())
                else fadeIn(tween(180, easing = Desacelera)) togetherWith fadeOut(tween(100, easing = Acelera))
            },
            label = "detalhe",
        ) { x ->
            Row(verticalAlignment = Alignment.Top) {
                Quadrado(x.grau, 40.dp, 10.dp)
                Spacer(Modifier.width(14.dp))
                Column {
                    Text(x.data.longa().replaceFirstChar { it.uppercase() }, fontFamily = Texto, fontSize = 13.sp, color = p.mudo)
                    Text(nomeGrau(x.grau), fontFamily = Display, fontWeight = FontWeight.SemiBold, fontSize = 22.sp, color = p.tinta)
                    Spacer(Modifier.height(4.dp))
                    Text(x.nota, fontFamily = Texto, fontSize = 16.sp, lineHeight = 23.sp, color = p.tinta, minLines = 4)
                    if (x.reconstituido) Text(
                        "Reconstituído depois, a partir de notícias.",
                        fontFamily = Texto, fontSize = 12.sp, color = p.mudo, modifier = Modifier.padding(top = 6.dp)
                    )
                }
            }
        }
    }
}

private val INICIAIS = listOf("S", "T", "Q", "Q", "S", "S", "D")

@Composable
private fun Mes(ym: YearMonth, dias: List<Dia>, selec: LocalDate?, aoEscolher: (LocalDate) -> Unit) {
    val p = LocalPaleta.current
    val mapa = remember(dias) { dias.associateBy { it.data } }
    val hoje = LocalDate.now()
    val primeiro = ym.atDay(1)
    val ultimo = ym.atEndOfMonth()
    val inicio = primeiro.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
    val gap = 5.dp

    Text(
        "${MESES_LONGOS[ym.monthValue - 1]} ${ym.year}",
        fontFamily = Display, fontWeight = FontWeight.SemiBold, fontSize = 18.sp, color = p.tinta
    )
    Spacer(Modifier.height(10.dp))
    Column(verticalArrangement = Arrangement.spacedBy(gap)) {
        Row(horizontalArrangement = Arrangement.spacedBy(gap)) {
            INICIAIS.forEach {
                Text(it, fontFamily = Texto, fontSize = 12.sp, color = p.mudo, textAlign = TextAlign.Center, modifier = Modifier.weight(1f))
            }
        }
        var semana = inicio
        while (!semana.isAfter(ultimo)) {
            val s = semana
            Row(horizontalArrangement = Arrangement.spacedBy(gap)) {
                for (i in 0 until 7) {
                    val data = s.plusDays(i.toLong())
                    Box(Modifier.weight(1f).aspectRatio(1f)) {
                        val noMes = data.month == ym.month
                        val d = mapa[data]
                        when {
                            !noMes -> Unit
                            d != null -> Celula(d, d.data == selec) { aoEscolher(d.data) }
                            !data.isAfter(hoje) -> CelulaVazia(data)
                            else -> CelulaFutura(data)
                        }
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
    val forma = RoundedCornerShape(8.dp)
    Box(
        Modifier
            .fillMaxSize()
            .then(if (selec) Modifier.border(2.dp, p.tinta, RoundedCornerShape(10.dp)).padding(3.dp) else Modifier)
            .clip(forma)
            .background(corGrau(d.grau))
            .clickable(onClickLabel = "Ver ${d.data.curta()}") { aoTocar() }
            .semantics { contentDescription = "${d.data.curta()}, ${nomeGrau(d.grau)}" }
    ) {
        Text(
            "${d.data.dayOfMonth}", color = TINTA_SOBRE_AVISO, fontSize = 11.sp, fontFamily = Texto,
            fontWeight = FontWeight.Medium, modifier = Modifier.padding(start = 5.dp, top = 3.dp)
        )
        if (d.reconstituido) Box(
            Modifier.align(Alignment.BottomEnd).padding(5.dp).size(5.dp)
                .clip(CircleShape).background(TINTA_SOBRE_AVISO.copy(alpha = .45f))
        )
    }
}

@Composable
private fun CelulaVazia(data: LocalDate) {
    val p = LocalPaleta.current
    Box(
        Modifier.fillMaxSize().clip(RoundedCornerShape(8.dp)).background(p.vazio)
            .semantics { contentDescription = "${data.curta()}, sem registo" }
    ) {
        Text("${data.dayOfMonth}", color = p.mudo, fontSize = 11.sp, fontFamily = Texto, modifier = Modifier.padding(start = 5.dp, top = 3.dp))
    }
}

@Composable
private fun CelulaFutura(data: LocalDate) {
    val p = LocalPaleta.current
    Box(Modifier.fillMaxSize().clip(RoundedCornerShape(8.dp)).border(1.dp, p.linha, RoundedCornerShape(8.dp))) {
        Text("${data.dayOfMonth}", color = p.mudo.copy(alpha = .6f), fontSize = 11.sp, fontFamily = Texto, modifier = Modifier.padding(start = 5.dp, top = 3.dp))
    }
}

@Composable
private fun Legenda() {
    val p = LocalPaleta.current
    val linhas = listOf(
        "Sem sinais de escalada. Guerra híbrida de rotina e retórica não contam.",
        "Tensão acima do normal. Incidentes repetidos, alertas à população num país da NATO.",
        "Incidente sério. Mísseis ou drones russos em território NATO, reunião extraordinária da NATO, ameaça formal a um país concreto.",
        "Um indicador forte disparou. Artigo 4 ou 5, ataque deliberado, mobilização, retirada de embaixadas ou aviso da Protecção Civil. Altura de rever o kit.",
    )
    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        linhas.forEachIndexed { i, t ->
            Row(verticalAlignment = Alignment.Top) {
                Box(Modifier.width(84.dp)) { EtiquetaGrau(i) }
                Text(t, fontFamily = Texto, fontSize = 14.sp, lineHeight = 20.sp, color = p.tinta, modifier = Modifier.weight(1f))
            }
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.width(84.dp).padding(start = 4.dp)) {
                Box(Modifier.size(6.dp).clip(CircleShape).background(p.mudo))
            }
            Text("Dia reconstituído depois, a partir de notícias.", fontFamily = Texto, fontSize = 14.sp, color = p.mudo)
        }
    }
}

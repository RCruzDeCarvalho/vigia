package pt.ricardo.vigia

import android.content.Intent
import android.net.Uri
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.text.SimpleDateFormat
import java.time.LocalDate
import java.util.Date
import java.util.Locale

@Composable
fun EcraHoje(
    dias: List<Dia>,
    ultima: Long,
    falhou: Boolean,
    local: Local,
    prontos: Int,
    aCarregar: Boolean,
    aoRefrescar: () -> Unit,
    irHistorico: () -> Unit,
    irPreparar: () -> Unit,
) {
    val p = LocalPaleta.current
    val ctx = LocalContext.current
    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp)
    ) {
        Spacer(Modifier.height(12.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                TituloEcra("Vigia", LocalDate.now().longa().replaceFirstChar { it.uppercase() })
            }
            Box(Modifier.size(48.dp), contentAlignment = Alignment.Center) {
                if (aCarregar) CircularProgressIndicator(Modifier.size(22.dp), strokeWidth = 2.dp, color = p.mudo)
                else IconButton(onClick = aoRefrescar) {
                    Icon(Icons.Default.Refresh, contentDescription = "Actualizar agora", tint = p.tinta)
                }
            }
        }
        Spacer(Modifier.height(20.dp))

        CartaoRussia(dias, ultima, falhou, irHistorico)

        Spacer(Modifier.height(32.dp))
        Text("Aqui perto", fontFamily = Display, fontWeight = FontWeight.SemiBold, fontSize = 22.sp, color = p.tinta)
        Text(
            "Dados do IPMA para os distritos de Setúbal e Lisboa",
            fontFamily = Texto, fontSize = 14.sp, color = p.mudo
        )
        Spacer(Modifier.height(12.dp))
        CartaoTempo(local) {
            ctx.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(URL_IPMA)))
        }
        Spacer(Modifier.height(12.dp))
        CartaoSismos(local)

        Spacer(Modifier.height(32.dp))
        Text("Preparação", fontFamily = Display, fontWeight = FontWeight.SemiBold, fontSize = 22.sp, color = p.tinta)
        Spacer(Modifier.height(12.dp))
        Cartao(aoTocar = irPreparar, rotuloToque = "Abrir a preparação da família") {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(
                        "$prontos de $TOTAL_KIT itens prontos",
                        fontFamily = Display, fontSize = 20.sp, fontWeight = FontWeight.SemiBold, color = p.tinta
                    )
                    Text(
                        if (prontos >= TOTAL_KIT) "Kit completo. Revê as validades de seis em seis meses."
                        else "Kit para 72 horas em casa, contactos úteis e plano da família.",
                        fontFamily = Texto, fontSize = 14.sp, lineHeight = 20.sp, color = p.mudo
                    )
                }
                Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null, tint = p.mudo)
            }
        }

        Spacer(Modifier.height(24.dp))
        Text(
            "A Kathy actualiza o grau todos os dias às 7h43 e às 17h43, e a app traz o boletim logo que ele chega. " +
                "Os avisos do IPMA são vistos de três em três horas. É um termómetro de tendência, não uma previsão.\n\n" +
                "Créditos. A Alice criou a app e a Kathy faz o trabalho diário.",
            fontFamily = Texto, fontSize = 12.sp, lineHeight = 18.sp, color = p.mudo
        )
        Text(
            "Vigia ${BuildConfig.VERSION_NAME}", fontFamily = Texto, fontSize = 12.sp, color = p.mudo,
            modifier = Modifier.padding(top = 8.dp, bottom = 24.dp)
        )
    }
}

@Composable
private fun CartaoRussia(dias: List<Dia>, ultima: Long, falhou: Boolean, irHistorico: () -> Unit) {
    val p = LocalPaleta.current
    val ult = dias.lastOrNull()
    Cartao(aoTocar = irHistorico, rotuloToque = "Ver o histórico", preenchimento = 20.dp) {
        Rotulo("Rússia–NATO")
        Spacer(Modifier.height(14.dp))
        if (ult == null) {
            Text("Ainda sem registos.", fontFamily = Texto, fontSize = 16.sp, color = p.mudo)
            return@Cartao
        }
        val reduzido = rememberReducedMotion()
        val cor by animateColorAsState(
            corGrau(ult.grau),
            animationSpec = if (reduzido) snap() else tween(250, easing = Desacelera),
            label = "cor",
        )
        val deHoje = ult.data == LocalDate.now()
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier
                    .size(56.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(cor)
                    .semantics { contentDescription = "Grau ${nomeGrau(ult.grau)}" }
            )
            Spacer(Modifier.width(16.dp))
            Column {
                Text(
                    nomeGrau(ult.grau), fontFamily = Display, fontWeight = FontWeight.SemiBold,
                    fontSize = 40.sp, lineHeight = 42.sp, color = p.tinta
                )
                Text(
                    if (deHoje) "hoje" else "último registo a ${ult.data.curta()}",
                    fontFamily = Texto, fontSize = 14.sp, color = p.mudo
                )
            }
        }
        Spacer(Modifier.height(16.dp))
        Text(ult.nota, fontFamily = Texto, fontSize = 17.sp, lineHeight = 25.sp, color = p.tinta)

        Spacer(Modifier.height(20.dp))
        Faixa(dias)
        Spacer(Modifier.height(10.dp))
        Text(resumo(dias), fontFamily = Texto, fontSize = 14.sp, lineHeight = 20.sp, color = p.tinta)

        Spacer(Modifier.height(14.dp))
        HorizontalDivider(color = p.linha)
        Spacer(Modifier.height(10.dp))
        val estado = when {
            falhou && ultima == 0L -> "Ainda sem ligação ao registo. Mostro o histórico que veio com a app."
            falhou -> "Sem ligação agora. Última actualização ${quando(ultima)}."
            !deHoje -> "Ainda não há registo de hoje. Última actualização ${quando(ultima)}."
            else -> "Actualizado ${quando(ultima)}."
        }
        Text(estado, fontFamily = Texto, fontSize = 13.sp, color = p.mudo)
    }
}

/** Os últimos 14 dias de calendário, com o de hoje à direita. Dias sem registo ficam a cinzento. */
@Composable
private fun Faixa(dias: List<Dia>) {
    val p = LocalPaleta.current
    val mapa = dias.associateBy { it.data }
    val hoje = LocalDate.now()
    Row(horizontalArrangement = Arrangement.spacedBy(4.dp), modifier = Modifier.fillMaxWidth()) {
        for (i in 13 downTo 0) {
            val d = hoje.minusDays(i.toLong())
            val reg = mapa[d]
            Box(
                Modifier
                    .weight(1f)
                    .aspectRatio(1f)
                    .clip(RoundedCornerShape(5.dp))
                    .background(if (reg != null) corGrau(reg.grau) else p.vazio)
                    .semantics {
                        contentDescription = "${d.curta()}, " + (reg?.let { nomeGrau(it.grau) } ?: "sem registo")
                    }
            )
        }
    }
    Row(Modifier.fillMaxWidth().padding(top = 4.dp)) {
        Text(hoje.minusDays(13).curta(), fontFamily = Texto, fontSize = 11.sp, color = p.mudo, modifier = Modifier.weight(1f))
        Text("hoje", fontFamily = Texto, fontSize = 11.sp, color = p.mudo)
    }
}

private fun resumo(dias: List<Dia>): String {
    val ult = dias.last()
    val n = sequencia(dias)
    val dd = if (n == 1) "1 dia" else "$n dias"
    if (ult.grau == 0) {
        val acima = dias.lastOrNull { it.grau > 0 }
        return if (acima == null) "$dd seguidos em verde, desde o início do registo."
        else "$dd seguidos em verde. O último dia acima foi ${nomeGrau(acima.grau).lowercase()}, a ${acima.data.curta()}."
    }
    return "Em ${nomeGrau(ult.grau).lowercase()} há $dd."
}

private fun quando(ms: Long): String {
    if (ms == 0L) return "nunca"
    val d = Date(ms)
    val dia = SimpleDateFormat("yyyy-MM-dd", Locale.ROOT).format(d)
    val hora = SimpleDateFormat("H'h'mm", Locale.ROOT).format(d)
    return if (dia == LocalDate.now().toString()) "hoje às $hora" else "a ${LocalDate.parse(dia).curta()} às $hora"
}

@Composable
private fun CartaoTempo(local: Local, abrirIpma: () -> Unit) {
    val p = LocalPaleta.current
    Cartao(aoTocar = abrirIpma, rotuloToque = "Abrir o site do IPMA") {
        Rotulo("Avisos meteorológicos")
        Spacer(Modifier.height(8.dp))
        if (!local.temDados) {
            Text("Ainda sem dados do IPMA.", fontFamily = Texto, fontSize = 15.sp, color = p.mudo)
            return@Cartao
        }
        AREAS.entries.forEachIndexed { i, (id, nome) ->
            if (i > 0) HorizontalDivider(color = p.linha, modifier = Modifier.padding(vertical = 4.dp))
            val av = local.avisos.filter { it.area == id }
            Row(Modifier.padding(vertical = 8.dp), verticalAlignment = Alignment.Top) {
                Text(
                    nome, fontFamily = Texto, fontWeight = FontWeight.Medium, fontSize = 16.sp,
                    color = p.tinta, modifier = Modifier.width(88.dp)
                )
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    if (av.isEmpty()) Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.size(8.dp).clip(CircleShape).background(corGrau(0)))
                        Spacer(Modifier.width(8.dp))
                        Text("Sem avisos", fontFamily = Texto, fontSize = 15.sp, color = p.mudo)
                    }
                    av.forEach { a ->
                        Row(verticalAlignment = Alignment.Top) {
                            EtiquetaGrau(a.nivel, Modifier.padding(top = 1.dp))
                            Spacer(Modifier.width(10.dp))
                            Column {
                                Text(a.tipo, fontFamily = Texto, fontSize = 15.sp, color = p.tinta)
                                Text(a.periodo(), fontFamily = Texto, fontSize = 13.sp, color = p.mudo)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CartaoSismos(local: Local) {
    val p = LocalPaleta.current
    Cartao {
        Rotulo("Sismos, últimos 7 dias")
        Spacer(Modifier.height(8.dp))
        if (local.sismos.isEmpty()) {
            Text(
                if (local.temDados) "Nenhum sismo relevante perto de ti." else "Ainda sem dados do IPMA.",
                fontFamily = Texto, fontSize = 15.sp, color = p.tinta,
                modifier = Modifier.padding(vertical = 4.dp)
            )
        }
        local.sismos.take(4).forEachIndexed { i, s ->
            if (i > 0) HorizontalDivider(color = p.linha)
            Row(Modifier.padding(vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(
                    s.magTexto, fontFamily = Display, fontWeight = FontWeight.SemiBold, fontSize = 24.sp,
                    color = p.tinta, modifier = Modifier.width(56.dp)
                )
                Column(Modifier.weight(1f)) {
                    Text(s.regiao, fontFamily = Texto, fontSize = 15.sp, color = p.tinta)
                    Text(
                        "a ${s.km} km · ${s.hora.relativa()}" + if (s.sentido) " · sentido" else "",
                        fontFamily = Texto, fontSize = 13.sp, color = p.mudo
                    )
                }
            }
        }
        Text(
            "Magnitude na escala do IPMA. Entram os de 2 ou mais até 150 km, 3 ou mais até 400 km e qualquer um acima de 4,5.",
            fontFamily = Texto, fontSize = 12.sp, lineHeight = 17.sp, color = p.mudo,
            modifier = Modifier.padding(top = 6.dp)
        )
    }
}

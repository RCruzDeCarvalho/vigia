package pt.ricardo.vigia.widget

import android.content.Context
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.action.actionStartActivity
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.background
import androidx.glance.color.ColorProvider
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.size
import androidx.glance.layout.width
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import pt.ricardo.vigia.LocalRepo
import pt.ricardo.vigia.MainActivity
import pt.ricardo.vigia.Repositorio
import pt.ricardo.vigia.corGrau
import pt.ricardo.vigia.curta
import pt.ricardo.vigia.nomeGrau
import java.time.LocalDate

private val FUNDO = ColorProvider(day = Color(0xFFF5F3EE), night = Color(0xFF171A1F))
private val TINTA = ColorProvider(day = Color(0xFF16181D), night = Color(0xFFECEDEF))
private val MUDO = ColorProvider(day = Color(0xFF5E616A), night = Color(0xFF9DA2AC))
private val VAZIO = ColorProvider(day = Color(0xFFE3DFD6), night = Color(0xFF2A2E35))

class VigiaWidget : GlanceAppWidget() {
    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val dias = Repositorio.cache(context)
        val aviso = LocalRepo.cache(context).avisos.firstOrNull()
        val ult = dias.lastOrNull()
        val mapa = dias.associateBy { it.data }
        val hoje = LocalDate.now()
        provideContent {
            Column(
                modifier = GlanceModifier
                    .fillMaxSize()
                    .cornerRadius(20.dp)
                    .background(FUNDO)
                    .padding(14.dp)
                    .clickable(actionStartActivity<MainActivity>())
            ) {
                if (ult == null) {
                    Text("Sem dados", style = TextStyle(color = TINTA, fontSize = 15.sp))
                    return@Column
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(GlanceModifier.size(20.dp).cornerRadius(6.dp).background(corGrau(ult.grau))) {}
                    Spacer(GlanceModifier.width(8.dp))
                    Text(nomeGrau(ult.grau), style = TextStyle(color = TINTA, fontSize = 20.sp, fontWeight = FontWeight.Bold))
                }
                Text(
                    if (ult.data == hoje) "Rússia–NATO, hoje" else "Rússia–NATO, a ${ult.data.curta()}",
                    style = TextStyle(color = MUDO, fontSize = 12.sp)
                )
                Spacer(GlanceModifier.height(6.dp))
                Text(ult.nota, maxLines = 3, style = TextStyle(color = TINTA, fontSize = 13.sp))
                Spacer(GlanceModifier.defaultWeight())
                Row {
                    for (i in 6 downTo 0) {
                        val reg = mapa[hoje.minusDays(i.toLong())]
                        val m = GlanceModifier.size(12.dp).cornerRadius(3.dp)
                        Box(if (reg != null) m.background(corGrau(reg.grau)) else m.background(VAZIO)) {}
                        if (i > 0) Spacer(GlanceModifier.width(3.dp))
                    }
                }
                if (aviso != null) {
                    Spacer(GlanceModifier.height(6.dp))
                    Text(
                        "Aviso ${nomeGrau(aviso.nivel).lowercase()} · ${aviso.tipo} · ${aviso.nomeArea}",
                        maxLines = 1, style = TextStyle(color = TINTA, fontSize = 11.sp)
                    )
                }
            }
        }
    }
}

class VigiaWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = VigiaWidget()
}

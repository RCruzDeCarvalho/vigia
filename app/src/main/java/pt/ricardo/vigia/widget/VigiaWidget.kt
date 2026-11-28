package pt.ricardo.vigia.widget

import android.content.Context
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
import androidx.glance.layout.Column
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import pt.ricardo.vigia.MainActivity
import pt.ricardo.vigia.Repositorio
import pt.ricardo.vigia.TINTA_SOBRE_AVISO
import pt.ricardo.vigia.corGrau
import pt.ricardo.vigia.curta
import pt.ricardo.vigia.nomeGrau
import java.time.LocalDate

class VigiaWidget : GlanceAppWidget() {
    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val ult = Repositorio.cache(context).lastOrNull()
        provideContent {
            val tinta = ColorProvider(TINTA_SOBRE_AVISO)
            Column(
                modifier = GlanceModifier
                    .fillMaxSize()
                    .cornerRadius(20.dp)
                    .background(corGrau(ult?.grau ?: 0))
                    .padding(14.dp)
                    .clickable(actionStartActivity<MainActivity>())
            ) {
                if (ult == null) {
                    Text("Sem dados", style = TextStyle(color = tinta, fontSize = 16.sp))
                } else {
                    val hoje = ult.data == LocalDate.now()
                    Text(
                        nomeGrau(ult.grau),
                        style = TextStyle(color = tinta, fontSize = 22.sp, fontWeight = FontWeight.Bold)
                    )
                    Text(
                        if (hoje) "hoje, ${ult.data.curta()}" else "a ${ult.data.curta()}",
                        style = TextStyle(color = tinta, fontSize = 13.sp)
                    )
                    Spacer(GlanceModifier.height(6.dp))
                    Text(ult.nota, maxLines = 4, style = TextStyle(color = tinta, fontSize = 13.sp))
                }
            }
        }
    }
}

class VigiaWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = VigiaWidget()
}

package pt.ricardo.vigia

import android.content.Intent
import android.net.Uri
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.outlined.Phone
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.time.LocalDate
import java.time.temporal.ChronoUnit

@Composable
fun EcraPreparar(aoMudar: () -> Unit) {
    val p = LocalPaleta.current
    val ctx = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val reduzido = rememberReducedMotion()

    var marcados by remember { mutableStateOf(KitPrefs.marcados(ctx)) }
    var revisto by remember { mutableStateOf(KitPrefs.revisto(ctx)) }
    val ids = remember { KIT.flatMap { g -> g.itens.map { it.id } }.toSet() }
    val prontos = marcados.count { it in ids }
    val fraccao by animateFloatAsState(
        prontos / TOTAL_KIT.toFloat(),
        animationSpec = if (reduzido) snap() else tween(250, easing = Desacelera),
        label = "progresso",
    )

    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp)
    ) {
        Spacer(Modifier.height(12.dp))
        TituloEcra(
            "Preparar",
            "Kit para 72 horas em casa, na linha do que a Protecção Civil recomenda. Serve para qualquer crise, de um apagão a um sismo."
        )
        Spacer(Modifier.height(20.dp))

        Cartao {
            Text(
                if (prontos >= TOTAL_KIT) "Kit completo" else "$prontos de $TOTAL_KIT prontos",
                fontFamily = Display, fontWeight = FontWeight.SemiBold, fontSize = 24.sp, color = p.tinta
            )
            Spacer(Modifier.height(12.dp))
            LinearProgressIndicator(
                progress = { fraccao },
                modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(3.dp)),
                color = corGrau(0),
                trackColor = p.vazio,
                strokeCap = StrokeCap.Round,
                gapSize = 0.dp,
                drawStopIndicator = {},
            )
            Spacer(Modifier.height(12.dp))
            val r = revisto
            val dias = r?.let { ChronoUnit.DAYS.between(it, LocalDate.now()) }
            Text(
                when {
                    r == null -> "Ainda não marcaste nenhuma revisão do kit."
                    dias != null && dias > 182 -> "Revisto a ${r.curta()} de ${r.year}, há mais de seis meses. Altura de ver validades e pilhas."
                    else -> "Revisto a ${r.curta()}. Convém rever de seis em seis meses."
                },
                fontFamily = Texto, fontSize = 14.sp, lineHeight = 20.sp, color = p.mudo
            )
            TextButton(
                onClick = {
                    revisto = KitPrefs.marcarRevisto(ctx)
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                },
                modifier = Modifier.padding(top = 2.dp)
            ) { Text("Revi o kit hoje", fontFamily = Texto, color = p.tinta) }
        }

        KIT.forEach { g ->
            Spacer(Modifier.height(24.dp))
            Rotulo(g.nome, Modifier.padding(start = 4.dp, bottom = 8.dp))
            Cartao(preenchimento = 0.dp) {
                g.itens.forEachIndexed { i, item ->
                    if (i > 0) HorizontalDivider(color = p.linha, modifier = Modifier.padding(start = 56.dp))
                    val feito = item.id in marcados
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .toggleable(value = feito, role = Role.Checkbox) { v ->
                                marcados = KitPrefs.alternar(ctx, item.id, v)
                                if (v && marcados.count { it in ids } == TOTAL_KIT) {
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                }
                                aoMudar()
                            }
                            .padding(start = 4.dp, end = 16.dp, top = 6.dp, bottom = 6.dp),
                        verticalAlignment = Alignment.Top,
                    ) {
                        Checkbox(
                            checked = feito, onCheckedChange = null,
                            modifier = Modifier.padding(12.dp),
                            colors = CheckboxDefaults.colors(
                                checkedColor = p.tinta, uncheckedColor = p.mudo, checkmarkColor = p.cartao
                            ),
                        )
                        Column(Modifier.weight(1f).padding(top = 10.dp, bottom = 6.dp)) {
                            Text(
                                item.texto, fontFamily = Texto, fontSize = 16.sp, lineHeight = 22.sp,
                                color = if (feito) p.mudo else p.tinta,
                                textDecoration = if (feito) TextDecoration.LineThrough else null,
                            )
                            if (item.nota != null) Text(
                                item.nota, fontFamily = Texto, fontSize = 13.sp, lineHeight = 19.sp, color = p.mudo,
                                modifier = Modifier.padding(top = 2.dp)
                            )
                        }
                    }
                }
            }
        }

        Spacer(Modifier.height(32.dp))
        Text("Plano da família", fontFamily = Display, fontWeight = FontWeight.SemiBold, fontSize = 22.sp, color = p.tinta)
        Text(
            "Fica guardado só neste telemóvel. Combina-o com a família e escreve-o também em papel.",
            fontFamily = Texto, fontSize = 14.sp, lineHeight = 20.sp, color = p.mudo
        )
        Spacer(Modifier.height(12.dp))
        Cartao {
            CampoPlano("encontro", "Ponto de encontro", "Por exemplo, o jardim ao pé de casa")
            Spacer(Modifier.height(12.dp))
            CampoPlano("fora", "Contacto fora da zona", "Alguém longe que todos possam avisar")
            Spacer(Modifier.height(12.dp))
            CampoPlano("escolas", "Escolas e quem vai buscar quem", "Quem vai a cada escola se as linhas falharem", linhas = 3)
        }

        Spacer(Modifier.height(32.dp))
        Text("Contactos úteis", fontFamily = Display, fontWeight = FontWeight.SemiBold, fontSize = 22.sp, color = p.tinta)
        Spacer(Modifier.height(12.dp))
        Cartao(preenchimento = 0.dp) {
            CONTACTOS.forEachIndexed { i, c ->
                if (i > 0) HorizontalDivider(color = p.linha)
                Row(
                    Modifier
                        .fillMaxWidth()
                        .clickable(onClickLabel = if (c.numero != null) "Ligar" else "Abrir") {
                            val intent = if (c.numero != null) Intent(Intent.ACTION_DIAL, Uri.parse("tel:${c.numero}"))
                            else Intent(Intent.ACTION_VIEW, Uri.parse(c.url))
                            runCatching { ctx.startActivity(intent) }
                        }
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(c.nome, fontFamily = Texto, fontSize = 16.sp, fontWeight = FontWeight.Medium, color = p.tinta)
                        Text(c.nota, fontFamily = Texto, fontSize = 13.sp, color = p.mudo)
                    }
                    if (c.numero != null) {
                        Text(c.numeroVisivel ?: "", fontFamily = Display, fontSize = 18.sp, fontWeight = FontWeight.SemiBold, color = p.tinta)
                        Spacer(Modifier.width(10.dp))
                        Icon(Icons.Outlined.Phone, contentDescription = null, tint = p.mudo)
                    } else {
                        Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null, tint = p.mudo)
                    }
                }
            }
        }
        Spacer(Modifier.height(32.dp))
    }
}

@Composable
private fun CampoPlano(chave: String, rotulo: String, dica: String, linhas: Int = 1) {
    val p = LocalPaleta.current
    val ctx = LocalContext.current
    var valor by remember { mutableStateOf(KitPrefs.texto(ctx, chave)) }
    OutlinedTextField(
        value = valor,
        onValueChange = { valor = it; KitPrefs.guardarTexto(ctx, chave, it) },
        label = { Text(rotulo, fontFamily = Texto) },
        placeholder = { Text(dica, fontFamily = Texto, color = p.mudo) },
        minLines = linhas,
        modifier = Modifier.fillMaxWidth(),
        colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = p.tinta, unfocusedBorderColor = p.linha,
            focusedLabelColor = p.tinta, unfocusedLabelColor = p.mudo, cursorColor = p.tinta,
        ),
    )
}

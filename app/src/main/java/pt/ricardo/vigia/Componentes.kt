package pt.ricardo.vigia

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val FormaCartao = RoundedCornerShape(16.dp)

/** Superfície tonal, sem sombra. Em fundo escuro leva um contorno fino. Se for tocável, cede 2% ao toque. */
@Composable
fun Cartao(
    modifier: Modifier = Modifier,
    rotuloToque: String? = null,
    aoTocar: (() -> Unit)? = null,
    preenchimento: Dp = 16.dp,
    conteudo: @Composable ColumnScope.() -> Unit,
) {
    val p = LocalPaleta.current
    val fonte = remember { MutableInteractionSource() }
    val premido by fonte.collectIsPressedAsState()
    val reduzido = rememberReducedMotion()
    val escala by animateFloatAsState(
        if (premido && aoTocar != null) 0.98f else 1f,
        animationSpec = if (reduzido) snap() else spring(
            dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessMediumLow
        ),
        label = "escala",
    )
    Column(
        modifier
            .fillMaxWidth()
            .graphicsLayer { scaleX = escala; scaleY = escala }
            .clip(FormaCartao)
            .background(p.cartao)
            .then(if (p.escuro) Modifier.border(1.dp, p.linha, FormaCartao) else Modifier)
            .then(
                if (aoTocar != null) Modifier.clickable(
                    interactionSource = fonte,
                    indication = LocalIndication.current,
                    onClickLabel = rotuloToque,
                ) { aoTocar() } else Modifier
            )
            .padding(preenchimento),
        content = conteudo,
    )
}

/** Pequeno rótulo em maiúsculas espaçadas, por cima de cada bloco. */
@Composable
fun Rotulo(t: String, modifier: Modifier = Modifier) {
    val p = LocalPaleta.current
    Text(
        t.uppercase(),
        modifier = modifier,
        fontFamily = Texto,
        fontWeight = FontWeight.Medium,
        fontSize = 12.sp,
        letterSpacing = 1.4.sp,
        color = p.mudo,
    )
}

@Composable
fun TituloEcra(titulo: String, sub: String?) {
    val p = LocalPaleta.current
    Text(titulo, fontFamily = Display, fontWeight = FontWeight.SemiBold, fontSize = 32.sp, color = p.tinta)
    if (sub != null) Text(sub, fontFamily = Texto, fontSize = 15.sp, lineHeight = 22.sp, color = p.mudo)
}

/** Etiqueta com a cor do aviso, sempre com o nome escrito, para não depender só da cor. */
@Composable
fun EtiquetaGrau(nivel: Int, modifier: Modifier = Modifier) {
    Box(
        modifier
            .clip(RoundedCornerShape(6.dp))
            .background(corGrau(nivel))
            .padding(horizontal = 8.dp, vertical = 2.dp)
    ) {
        Text(nomeGrau(nivel), color = TINTA_SOBRE_AVISO, fontSize = 12.sp, fontWeight = FontWeight.Medium, fontFamily = Texto)
    }
}

@Composable
fun Quadrado(nivel: Int, tamanho: Dp, raio: Dp, modifier: Modifier = Modifier) {
    Box(modifier.size(tamanho).clip(RoundedCornerShape(raio)).background(corGrau(nivel)))
}

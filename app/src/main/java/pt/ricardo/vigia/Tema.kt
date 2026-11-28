package pt.ricardo.vigia

import android.provider.Settings
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily

/**
 * Consulta diária sobre um assunto sério, para quem quer calma e clareza.
 * Lente de contenção. Papel quente de dia, grafite de noite, e as quatro cores
 * de aviso como única cor viva do ecrã.
 */
data class Paleta(
    val fundo: Color,
    val cartao: Color,
    val tinta: Color,
    val mudo: Color,
    val linha: Color,
    val vazio: Color,
    val escuro: Boolean,
)

private val Claro = Paleta(
    fundo = Color(0xFFF5F3EE),
    cartao = Color(0xFFFFFFFF),
    tinta = Color(0xFF16181D),
    mudo = Color(0xFF5E616A),
    linha = Color(0xFFE3DFD6),
    vazio = Color(0xFFEBE8E1),
    escuro = false,
)

private val Escuro = Paleta(
    fundo = Color(0xFF0E1013),
    cartao = Color(0xFF171A1F),
    tinta = Color(0xFFECEDEF),
    mudo = Color(0xFF9DA2AC),
    linha = Color(0xFF272B32),
    vazio = Color(0xFF22262C),
    escuro = true,
)

val LocalPaleta = staticCompositionLocalOf { Claro }

/** Duas famílias só. Serifa para títulos e números, sem serifa para o resto. */
val Display = FontFamily.Serif
val Texto = FontFamily.SansSerif

val Desacelera = CubicBezierEasing(0.2f, 0f, 0f, 1f)
val Acelera = CubicBezierEasing(0.3f, 0f, 0.8f, 0.15f)

@Composable
fun TemaVigia(conteudo: @Composable () -> Unit) {
    val p = if (isSystemInDarkTheme()) Escuro else Claro
    val base = if (p.escuro) darkColorScheme() else lightColorScheme()
    val esquema = base.copy(
        background = p.fundo,
        surface = p.cartao,
        onBackground = p.tinta,
        onSurface = p.tinta,
        primary = p.tinta,
        onPrimary = p.cartao,
        surfaceVariant = p.vazio,
        onSurfaceVariant = p.mudo,
        outline = p.mudo,
        outlineVariant = p.linha,
        secondaryContainer = p.vazio,
        surfaceContainer = p.cartao,
    )
    CompositionLocalProvider(LocalPaleta provides p) {
        MaterialTheme(colorScheme = esquema, content = conteudo)
    }
}

@Composable
fun rememberReducedMotion(): Boolean {
    val ctx = LocalContext.current
    return remember {
        Settings.Global.getFloat(ctx.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) == 0f
    }
}

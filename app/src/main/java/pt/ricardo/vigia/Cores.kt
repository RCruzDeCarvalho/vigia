package pt.ricardo.vigia

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb

/** As mesmas quatro cores da página e dos avisos do IPMA. */
val COR_GRAU = listOf(
    Color(0xFF3FA34D),
    Color(0xFFF2C230),
    Color(0xFFF08A24),
    Color(0xFFD7263D),
)

fun corGrau(n: Int) = COR_GRAU[n.coerceIn(0, 3)]
fun Color.toArgbInt() = this.toArgb()

/** Texto escuro sobre todas as cores de aviso (contraste acima de 4.5 em todas). */
val TINTA_SOBRE_AVISO = Color(0xFF10131A)

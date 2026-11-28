package pt.ricardo.vigia

import android.Manifest
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.DateRange
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.dp
import androidx.glance.appwidget.updateAll
import kotlinx.coroutines.launch
import pt.ricardo.vigia.widget.VigiaWidget

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent { TemaVigia { App() } }
    }
}

private data class Separador(val rotulo: String, val cheio: ImageVector, val vazio: ImageVector)

private val SEPARADORES = listOf(
    Separador("Hoje", Icons.Filled.Home, Icons.Outlined.Home),
    Separador("Histórico", Icons.Filled.DateRange, Icons.Outlined.DateRange),
    Separador("Preparar", Icons.Filled.CheckCircle, Icons.Outlined.CheckCircle),
)

@Composable
private fun App() {
    val ctx = LocalContext.current
    val p = LocalPaleta.current
    val scope = rememberCoroutineScope()
    val haptic = LocalHapticFeedback.current
    val reduzido = rememberReducedMotion()

    var sep by rememberSaveable { mutableIntStateOf(0) }
    var dias by remember { mutableStateOf(Repositorio.cache(ctx)) }
    var ultima by remember { mutableLongStateOf(Repositorio.ultimaActualizacao(ctx)) }
    var local by remember { mutableStateOf(LocalRepo.cache(ctx)) }
    var prontos by remember { mutableIntStateOf(KitPrefs.prontos(ctx)) }
    var aCarregar by remember { mutableStateOf(false) }
    var falhou by remember { mutableStateOf(false) }

    val pedirNotif = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { }

    suspend fun refrescar(manual: Boolean) {
        aCarregar = true
        val novos = Repositorio.actualizar(ctx)
        val l = LocalRepo.actualizar(ctx)
        aCarregar = false
        falhou = novos == null
        if (novos != null) {
            dias = novos
            ultima = Repositorio.ultimaActualizacao(ctx)
        }
        if (l != null) local = l
        runCatching { VigiaWidget().updateAll(ctx) }
        if (manual && novos != null) haptic.performHapticFeedback(HapticFeedbackType.LongPress)
    }

    LaunchedEffect(Unit) {
        if (Build.VERSION.SDK_INT >= 33) pedirNotif.launch(Manifest.permission.POST_NOTIFICATIONS)
        refrescar(false)
    }

    Scaffold(
        containerColor = p.fundo,
        bottomBar = {
            Column {
                HorizontalDivider(color = p.linha)
                NavigationBar(containerColor = p.cartao, tonalElevation = 0.dp) {
                    SEPARADORES.forEachIndexed { i, s ->
                        NavigationBarItem(
                            selected = sep == i,
                            onClick = { sep = i },
                            icon = { Icon(if (sep == i) s.cheio else s.vazio, contentDescription = null) },
                            label = { Text(s.rotulo, fontFamily = Texto) },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = p.tinta,
                                selectedTextColor = p.tinta,
                                indicatorColor = p.vazio,
                                unselectedIconColor = p.mudo,
                                unselectedTextColor = p.mudo,
                            ),
                        )
                    }
                }
            }
        },
    ) { pad ->
        Box(Modifier.fillMaxSize().padding(pad).consumeWindowInsets(pad)) {
            // Troca de separador: só um cruzamento curto, sem deslizes
            AnimatedContent(
                targetState = sep,
                transitionSpec = {
                    if (reduzido) fadeIn(snap()) togetherWith fadeOut(snap())
                    else fadeIn(tween(200, easing = Desacelera)) togetherWith fadeOut(tween(120, easing = Acelera))
                },
                label = "separador",
            ) { s ->
                when (s) {
                    0 -> EcraHoje(
                        dias = dias, ultima = ultima, falhou = falhou, local = local, prontos = prontos,
                        aCarregar = aCarregar,
                        aoRefrescar = { scope.launch { refrescar(true) } },
                        irHistorico = { sep = 1 },
                        irPreparar = { sep = 2 },
                    )
                    1 -> EcraHistorico(dias)
                    else -> EcraPreparar(aoMudar = { prontos = KitPrefs.prontos(ctx) })
                }
            }
        }
    }
}

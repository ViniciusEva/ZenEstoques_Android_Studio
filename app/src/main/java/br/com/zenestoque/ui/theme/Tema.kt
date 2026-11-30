package br.com.zenestoque.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.sp
import br.com.zenestoque.util.Tom

// Paleta: o roxo da marca do sistema PHP (#6f42c1) com tons suaves.
// Tema e tamanho da fonte escolhidos em "Configurações" no menu do perfil
// (no PHP eram as classes dark-theme e large-font do <html>).
@Immutable
data class Cores(
    val purple: Color = Color(0xFF6F42C1),
    val purpleDark: Color = Color(0xFF5A32A3),
    val purpleLight: Color = Color(0xFFEFE9FB),
    val purpleSoft: Color = Color(0xFFF7F3FE),
    val background: Color = Color(0xFFF5F3FA),
    val backgroundAlt: Color = Color(0xFFF0EDF7),
    val card: Color = Color(0xFFFFFFFF),
    val text: Color = Color(0xFF1F1B2D),
    val textSecondary: Color = Color(0xFF5E5A72),
    val textMuted: Color = Color(0xFF8A869C),
    val border: Color = Color(0xFFE6E1F0),
    val borderLight: Color = Color(0xFFEFEBF6),
    val field: Color = Color(0xFFF8F6FC),
    val success: Color = Color(0xFF16A34A),
    val successLight: Color = Color(0xFFDCFCE7),
    val successText: Color = Color(0xFF166534),
    val danger: Color = Color(0xFFE11D48),
    val dangerLight: Color = Color(0xFFFFE4E6),
    val dangerText: Color = Color(0xFF9F1239),
    val warning: Color = Color(0xFFD97706),
    val warningLight: Color = Color(0xFFFEF3C7),
    val info: Color = Color(0xFF0284C7),
    val infoLight: Color = Color(0xFFE0F2FE),
    val secondaryBtn: Color = Color(0xFFEDEAF4),
    val secondaryText: Color = Color(0xFF3F3B52),
    val dot: Color = Color(0xFFE2DDEE),
    val dotActive: Color = Color(0xFF6F42C1),
    val overlay: Color = Color(0x73140C28),
    val shadow: Color = Color(0xFF2A1460),
    val header: Color = Color(0xFF6F42C1),
    val tabBar: Color = Color(0xFFFFFFFF),
    val escuro: Boolean = false,
)

val CLARO = Cores()

val ESCURO = CLARO.copy(
    purpleLight = Color(0xFF2B2245),
    purpleSoft = Color(0xFF211A36),
    background = Color(0xFF0F0B1A),
    backgroundAlt = Color(0xFF171225),
    card = Color(0xFF1A1529),
    text = Color(0xFFECE9F5),
    textSecondary = Color(0xFFBDB7D1),
    textMuted = Color(0xFF8D88A3),
    border = Color(0xFF2D2642),
    borderLight = Color(0xFF2A2340),
    field = Color(0xFF221C34),
    successLight = Color(0xFF123524),
    successText = Color(0xFF86EFAC),
    dangerLight = Color(0xFF3B1220),
    dangerText = Color(0xFFFDA4AF),
    warningLight = Color(0xFF3A2A0A),
    infoLight = Color(0xFF0B2A3D),
    secondaryBtn = Color(0xFF2B2540),
    secondaryText = Color(0xFFECE9F5),
    dot = Color(0xFF3A3352),
    dotActive = Color(0xFFA78BFA),
    overlay = Color(0x99000000),
    shadow = Color(0xFF000000),
    header = Color(0xFF2A1C4D),
    tabBar = Color(0xFF1A1529),
    escuro = true,
)

val LocalCores = staticCompositionLocalOf { CLARO }
val LocalEscalaFonte = staticCompositionLocalOf { 1f }

object Zen {
    val cores: Cores
        @Composable @ReadOnlyComposable get() = LocalCores.current
}

// fs(15) do app RN: tamanho da fonte respeitando a opção "Fonte grande"
@Composable
@ReadOnlyComposable
fun fs(tamanho: Float): TextUnit = (tamanho * LocalEscalaFonte.current).sp

@Composable
@ReadOnlyComposable
fun fs(tamanho: Int): TextUnit = fs(tamanho.toFloat())

// Cores de cada "tom" (fundo suave + cor forte)
data class CorTom(val cor: Color, val fundo: Color)

fun Cores.tom(t: Tom): CorTom = when (t) {
    Tom.PURPLE -> CorTom(purple, purpleLight)
    Tom.SUCCESS -> CorTom(success, successLight)
    Tom.DANGER -> CorTom(danger, dangerLight)
    Tom.WARNING -> CorTom(warning, warningLight)
    Tom.INFO -> CorTom(info, infoLight)
    Tom.NEUTRAL -> CorTom(textSecondary, backgroundAlt)
}

@Composable
fun ZenEstoqueTheme(escuro: Boolean, fonteGrande: Boolean, content: @Composable () -> Unit) {
    val cores = if (escuro) ESCURO else CLARO
    val esquema = if (escuro) {
        darkColorScheme(primary = cores.purple, background = cores.background, surface = cores.card, onSurface = cores.text)
    } else {
        lightColorScheme(primary = cores.purple, background = cores.background, surface = cores.card, onSurface = cores.text)
    }
    CompositionLocalProvider(LocalCores provides cores, LocalEscalaFonte provides if (fonteGrande) 1.15f else 1f) {
        MaterialTheme(colorScheme = esquema, content = content)
    }
}

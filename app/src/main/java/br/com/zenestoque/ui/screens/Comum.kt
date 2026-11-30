package br.com.zenestoque.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import br.com.zenestoque.ui.components.rememberLayout
import br.com.zenestoque.ui.theme.Zen
import br.com.zenestoque.ui.theme.fs
import br.com.zenestoque.ui.theme.tom
import br.com.zenestoque.util.Tom

// Peças repetidas entre as telas (os estilos "hero", "linha", "acao" etc.)

// Grade com número fixo de colunas no celular e no tablet
@Composable
fun <T> GradeN(itens: List<T>, celular: Int, tablet: Int = celular, espaco: Dp = 10.dp, conteudo: @Composable (T) -> Unit) {
    val n = if (rememberLayout().tablet) tablet else celular
    Column(verticalArrangement = Arrangement.spacedBy(espaco), modifier = Modifier.padding(bottom = 8.dp)) {
        itens.chunked(n).forEach { linha ->
            Row(horizontalArrangement = Arrangement.spacedBy(espaco), modifier = Modifier.height(IntrinsicSize.Min)) {
                linha.forEach { Box(Modifier.weight(1f).fillMaxHeight()) { conteudo(it) } }
                repeat(n - linha.size) { Spacer(Modifier.weight(1f)) }
            }
        }
    }
}

// Cartão roxo de destaque (valor do estoque, faturamento...)
@Composable
fun Hero(rotulo: String, valor: String, sub: String?, icone: ImageVector, direita: (@Composable () -> Unit)? = null) {
    val c = Zen.cores
    Row(
        Modifier.padding(bottom = 14.dp).fillMaxWidth()
            .shadow(6.dp, RoundedCornerShape(22.dp), ambientColor = c.purple, spotColor = c.purple)
            .clip(RoundedCornerShape(22.dp)).background(c.purpleDark).padding(20.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(rotulo, color = Color.White.copy(alpha = 0.75f), fontSize = fs(13), fontWeight = FontWeight.SemiBold)
            Text(valor, color = Color.White, fontSize = fs(28), fontWeight = FontWeight.ExtraBold, modifier = Modifier.padding(top = 4.dp))
            if (sub != null) Text(sub, color = Color.White.copy(alpha = 0.8f), fontSize = fs(13), modifier = Modifier.padding(top = 4.dp))
        }
        if (direita != null) direita()
        else Box(Modifier.size(62.dp).clip(RoundedCornerShape(20.dp)).background(Color.White.copy(alpha = 0.16f)), contentAlignment = Alignment.Center) {
            Icon(icone, null, tint = Color.White, modifier = Modifier.size(34.dp))
        }
    }
}

// Linha de lista dentro de um cartão, com borda em cima a partir da segunda
@Composable
fun LinhaLista(indice: Int, onClick: (() -> Unit)? = null, conteudo: @Composable RowScope.() -> Unit) {
    val c = Zen.cores
    Column {
        if (indice > 0) Box(Modifier.fillMaxWidth().height(1.dp).background(c.borderLight))
        Row(
            Modifier.fillMaxWidth().then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier).padding(vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            content = conteudo,
        )
    }
}

@Composable
fun TituloLinha(texto: String, modifier: Modifier = Modifier, linhas: Int = 1) =
    Text(texto, modifier = modifier, color = Zen.cores.text, fontSize = fs(15), fontWeight = FontWeight.Bold, maxLines = linhas, overflow = TextOverflow.Ellipsis)

@Composable
fun SubLinha(texto: String, modifier: Modifier = Modifier, cor: Color? = null) =
    Text(texto, modifier = modifier.padding(top = 2.dp), color = cor ?: Zen.cores.textMuted, fontSize = fs(12.5f))

// Ícone quadrado colorido à esquerda das linhas
@Composable
fun IconeQuadrado(icone: ImageVector, tom: Tom, tamanho: Dp = 38.dp, raio: Dp = 12.dp, iconeTam: Dp = 18.dp, fim: Dp = 12.dp) {
    val t = Zen.cores.tom(tom)
    Box(Modifier.padding(end = fim).size(tamanho).clip(RoundedCornerShape(raio)).background(t.fundo), contentAlignment = Alignment.Center) {
        Icon(icone, null, tint = t.cor, modifier = Modifier.size(iconeTam))
    }
}

// Atalho em forma de bloco (ações rápidas, tiles do "Mais")
@Composable
fun Atalho(titulo: String, sub: String?, icone: ImageVector, tom: Tom, modifier: Modifier = Modifier, onClick: () -> Unit) {
    val c = Zen.cores
    val t = c.tom(tom)
    Column(
        modifier.fillMaxWidth().fillMaxHeight().clip(RoundedCornerShape(18.dp)).background(c.card).border(1.dp, c.borderLight, RoundedCornerShape(18.dp))
            .clickable(onClick = onClick).padding(vertical = 14.dp, horizontal = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(Modifier.padding(bottom = 8.dp).size(48.dp).clip(RoundedCornerShape(16.dp)).background(t.fundo), contentAlignment = Alignment.Center) {
            Icon(icone, null, tint = t.cor, modifier = Modifier.size(24.dp))
        }
        Text(titulo, color = c.text, fontSize = fs(13.5f), fontWeight = FontWeight.ExtraBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
        if (sub != null) Text(sub, color = c.textMuted, fontSize = fs(11), maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(top = 2.dp))
    }
}

// Texto explicativo em caixa suave (dicas no topo das telas)
@Composable
fun Dica(texto: String, icone: ImageVector, tom: Tom = Tom.INFO) {
    val c = Zen.cores
    val t = c.tom(tom)
    Row(
        Modifier.fillMaxWidth().padding(bottom = 14.dp).clip(RoundedCornerShape(14.dp)).background(t.fundo).padding(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icone, null, tint = t.cor, modifier = Modifier.size(18.dp))
        Text(texto, color = c.textSecondary, fontSize = fs(13), modifier = Modifier.padding(start = 8.dp))
    }
}

fun capitalizar(s: String): String = s.replaceFirstChar { it.uppercase() }

fun Modifier.clickableSimples(onClick: () -> Unit): Modifier = this.clickable(onClick = onClick)

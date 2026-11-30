package br.com.zenestoque.ui.components

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Cancel
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Error
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import br.com.zenestoque.ui.theme.Zen
import br.com.zenestoque.ui.theme.fs
import br.com.zenestoque.ui.theme.tom
import br.com.zenestoque.util.Ordem
import br.com.zenestoque.util.Tom
import kotlinx.coroutines.delay

// Kit visual do app: cartões, botões, busca, filtros, modais, formulários.
// Mesmo visual dos componentes de src/components/ui.js do app React Native.

// ---------------------------------------------------------------------------
// Layout responsivo: celular (1 coluna), tablet (2) e telas largas (3)
// ---------------------------------------------------------------------------
val LARGURA_MAXIMA = 1100.dp

data class Layout(val largura: Int, val tablet: Boolean, val colunas: Int)

@Composable
fun rememberLayout(): Layout {
    val w = LocalConfiguration.current.screenWidthDp
    return Layout(w, w >= 700, if (w >= 1050) 3 else if (w >= 700) 2 else 1)
}

// Distribui os itens em colunas conforme a largura da tela
@Composable
fun <T> Grade(itens: List<T>, max: Int = 3, espaco: Dp = 12.dp, conteudo: @Composable (T) -> Unit) {
    val n = maxOf(1, minOf(rememberLayout().colunas, max))
    Column(verticalArrangement = Arrangement.spacedBy(0.dp)) {
        itens.chunked(n).forEach { linha ->
            Row(horizontalArrangement = Arrangement.spacedBy(espaco)) {
                linha.forEach { Box(Modifier.weight(1f)) { conteudo(it) } }
                repeat(n - linha.size) { Spacer(Modifier.weight(1f)) }
            }
        }
    }
}

// ---------------------------------------------------------------------------
// Cartão
// ---------------------------------------------------------------------------
@Composable
fun Cartao(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    padding: Dp = 16.dp,
    conteudo: @Composable ColumnScope.() -> Unit,
) {
    val c = Zen.cores
    val forma = RoundedCornerShape(18.dp)
    Column(
        modifier
            .padding(bottom = 14.dp)
            .fillMaxWidth()
            .shadow(2.dp, forma, ambientColor = c.shadow, spotColor = c.shadow)
            .clip(forma)
            .background(c.card)
            .border(1.dp, c.borderLight, forma)
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(padding),
        content = conteudo,
    )
}

@Composable
fun SectionTitle(titulo: String, acao: String? = null, onAcao: (() -> Unit)? = null) {
    val c = Zen.cores
    Row(
        Modifier.fillMaxWidth().padding(top = 6.dp, bottom = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(titulo, fontSize = fs(17), fontWeight = FontWeight.ExtraBold, color = c.text, modifier = Modifier.weight(1f))
        if (acao != null) {
            Text(acao, fontSize = fs(14), fontWeight = FontWeight.Bold, color = c.purple, modifier = Modifier.clickable { onAcao?.invoke() })
        }
    }
}

// ---------------------------------------------------------------------------
// Botões
// ---------------------------------------------------------------------------
enum class Variante { PURPLE, SUCCESS, DANGER, SECONDARY, OUTLINE, OUTLINE_DANGER, SOFT }

@Composable
fun Botao(
    titulo: String?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    variante: Variante = Variante.PURPLE,
    icone: ImageVector? = null,
    pequeno: Boolean = false,
    desabilitado: Boolean = false,
    corFundo: Color? = null,
    corTexto: Color? = null,
) {
    val c = Zen.cores
    val (bg, fg, borda) = when (variante) {
        Variante.PURPLE -> Triple(c.purple, Color.White, c.purple)
        Variante.SUCCESS -> Triple(c.success, Color.White, c.success)
        Variante.DANGER -> Triple(c.danger, Color.White, c.danger)
        Variante.SECONDARY -> Triple(c.secondaryBtn, c.secondaryText, c.secondaryBtn)
        Variante.OUTLINE -> Triple(Color.Transparent, c.purple, c.purple)
        Variante.OUTLINE_DANGER -> Triple(Color.Transparent, c.danger, c.danger)
        Variante.SOFT -> Triple(c.purpleLight, c.purple, c.purpleLight)
    }
    val fundo = corFundo ?: bg
    val texto = corTexto ?: fg
    val forma = RoundedCornerShape(if (pequeno) 12.dp else 14.dp)
    Row(
        modifier
            .clip(forma)
            .background(fundo)
            .border(BorderStroke(1.5.dp, corFundo ?: borda), forma)
            .clickable(enabled = !desabilitado, onClick = onClick)
            .alpha(if (desabilitado) 0.55f else 1f)
            .padding(vertical = if (pequeno) 8.dp else 12.dp, horizontal = if (pequeno) 12.dp else 18.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (icone != null) {
            Icon(icone, null, tint = texto, modifier = Modifier.size(if (pequeno) 16.dp else 18.dp))
            if (titulo != null) Spacer(Modifier.width(6.dp))
        }
        if (titulo != null) {
            Text(titulo, color = texto, fontSize = fs(if (pequeno) 13 else 15), fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
fun BotaoSubmit(titulo: String, onClick: () -> Unit, desabilitado: Boolean = false, icone: ImageVector = Icons.Rounded.CheckCircle) {
    Botao(
        titulo, onClick, Modifier.fillMaxWidth().padding(top = 8.dp).heightIn(min = 52.dp),
        icone = icone, desabilitado = desabilitado,
    )
}

// Botão redondo só com ícone (ações dentro dos cartões)
@Composable
fun IconeBotao(icone: ImageVector, tom: Tom = Tom.NEUTRAL, descricao: String? = null, tamanho: Dp = 38.dp, onClick: () -> Unit) {
    val t = Zen.cores.tom(tom)
    Box(
        Modifier.size(tamanho).clip(RoundedCornerShape(tamanho / 2.6f)).background(t.fundo).clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(icone, descricao, tint = t.cor, modifier = Modifier.size(tamanho * 0.5f))
    }
}

// Botão flutuante "+"
@Composable
fun Fab(icone: ImageVector = Icons.Rounded.Add, rotulo: String? = null, modifier: Modifier = Modifier, onClick: () -> Unit) {
    val c = Zen.cores
    Row(
        modifier
            .shadow(8.dp, RoundedCornerShape(30.dp), spotColor = c.purple)
            .clip(RoundedCornerShape(30.dp))
            .background(c.purple)
            .clickable(onClick = onClick)
            .padding(vertical = 14.dp, horizontal = 18.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icone, rotulo, tint = Color.White, modifier = Modifier.size(24.dp))
        if (rotulo != null) {
            Spacer(Modifier.width(6.dp))
            Text(rotulo, color = Color.White, fontWeight = FontWeight.ExtraBold, fontSize = fs(15))
        }
    }
}

// Grupo de opções em "pílulas" (escolha única)
data class OpcaoChip<T>(val valor: T, val rotulo: String, val icone: ImageVector? = null)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun <T> Chips(opcoes: List<OpcaoChip<T>>, valor: T?, modifier: Modifier = Modifier, onChange: (T) -> Unit) {
    val c = Zen.cores
    FlowRow(modifier, horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        opcoes.forEach { o ->
            val ativo = o.valor == valor
            Row(
                Modifier
                    .clip(RoundedCornerShape(12.dp))
                    .background(if (ativo) c.purple else c.field)
                    .border(1.dp, if (ativo) c.purple else c.border, RoundedCornerShape(12.dp))
                    .clickable { onChange(o.valor) }
                    .padding(horizontal = 12.dp, vertical = 9.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (o.icone != null) {
                    Icon(o.icone, null, tint = if (ativo) Color.White else c.textSecondary, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                }
                Text(o.rotulo, fontSize = fs(13.5f), fontWeight = FontWeight.Bold, color = if (ativo) Color.White else c.textSecondary)
            }
        }
    }
}

// Linha de valor (subtotal, desconto, total...)
@Composable
fun LinhaValor(rotulo: String, valor: String, forte: Boolean = false, cor: Color? = null) {
    val c = Zen.cores
    Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
        Text(rotulo, fontSize = if (forte) fs(18) else fs(14), color = if (forte) c.text else c.textSecondary, fontWeight = if (forte) FontWeight.ExtraBold else FontWeight.Normal)
        Text(valor, fontSize = if (forte) fs(18) else fs(14.5f), color = cor ?: c.text, fontWeight = if (forte) FontWeight.ExtraBold else FontWeight.Bold)
    }
}

// ---------------------------------------------------------------------------
// Etiquetas, indicadores e barras
// ---------------------------------------------------------------------------
@Composable
fun Etiqueta(texto: String, tom: Tom = Tom.PURPLE, icone: ImageVector? = null) {
    val t = Zen.cores.tom(tom)
    Row(
        Modifier.widthIn(max = 190.dp).clip(RoundedCornerShape(999.dp)).background(t.fundo).padding(horizontal = 9.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (icone != null) {
            Icon(icone, null, tint = t.cor, modifier = Modifier.size(12.dp))
            Spacer(Modifier.width(4.dp))
        }
        Text(texto, fontSize = fs(12), fontWeight = FontWeight.Bold, color = t.cor, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
fun StatCard(icone: ImageVector, rotulo: String, valor: String, tom: Tom = Tom.PURPLE, modifier: Modifier = Modifier, onClick: (() -> Unit)? = null) {
    val c = Zen.cores
    val t = c.tom(tom)
    val forma = RoundedCornerShape(18.dp)
    Column(
        modifier
            .shadow(2.dp, forma, ambientColor = c.shadow, spotColor = c.shadow)
            .clip(forma)
            .background(c.card)
            .border(1.dp, c.borderLight, forma)
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(14.dp),
    ) {
        Box(Modifier.size(40.dp).clip(RoundedCornerShape(12.dp)).background(t.fundo), contentAlignment = Alignment.Center) {
            Icon(icone, null, tint = t.cor, modifier = Modifier.size(22.dp))
        }
        Spacer(Modifier.height(10.dp))
        Text(valor, fontSize = fs(21), fontWeight = FontWeight.ExtraBold, color = c.text, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Text(rotulo, fontSize = fs(12.5f), color = c.textMuted, fontWeight = FontWeight.SemiBold, maxLines = 2, modifier = Modifier.padding(top = 2.dp))
    }
}

@Composable
fun BarraProgresso(valor: Double, maximo: Double, tom: Tom? = null) {
    val pct = if (maximo > 0) (valor / maximo).coerceIn(0.0, 1.0).toFloat() else 0f
    val t = Zen.cores.tom(tom ?: if (pct < 0.25f) Tom.DANGER else if (pct < 0.5f) Tom.WARNING else Tom.SUCCESS)
    Box(Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(4.dp)).background(t.fundo)) {
        Box(Modifier.fillMaxWidth(pct).fillMaxHeight().clip(RoundedCornerShape(4.dp)).background(t.cor))
    }
}

@Composable
fun Avatar(nome: String?, tamanho: Dp = 44.dp, tom: Tom = Tom.PURPLE) {
    val t = Zen.cores.tom(tom)
    val iniciais = (nome ?: "?").trim().split(Regex("\\s+")).take(2).mapNotNull { it.firstOrNull()?.toString() }.joinToString("").uppercase()
    Box(Modifier.size(tamanho).clip(CircleShape).background(t.fundo), contentAlignment = Alignment.Center) {
        Text(iniciais.ifEmpty { "?" }, color = t.cor, fontWeight = FontWeight.Bold, fontSize = (tamanho.value * 0.38f).let { androidx.compose.ui.unit.TextUnit(it, androidx.compose.ui.unit.TextUnitType.Sp) })
    }
}

// ---------------------------------------------------------------------------
// Busca e filtros
// ---------------------------------------------------------------------------
@Composable
fun CaixaBusca(valor: String, onChange: (String) -> Unit, placeholder: String = "Pesquisar", onSubmit: (() -> Unit)? = null) {
    val c = Zen.cores
    val forma = RoundedCornerShape(16.dp)
    Row(
        Modifier.fillMaxWidth().shadow(2.dp, forma, spotColor = c.shadow).clip(forma).background(c.card).border(1.dp, c.border, forma).padding(horizontal = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(Icons.Rounded.Search, null, tint = c.textMuted, modifier = Modifier.size(19.dp))
        Box(Modifier.weight(1f).padding(start = 10.dp, top = 13.dp, bottom = 13.dp)) {
            if (valor.isEmpty()) Text(placeholder, color = c.textMuted, fontSize = fs(15), maxLines = 1)
            BasicTextField(
                value = valor,
                onValueChange = onChange,
                singleLine = true,
                textStyle = TextStyle(color = c.text, fontSize = fs(15)),
                cursorBrush = SolidColor(c.purple),
                keyboardOptions = KeyboardOptions(imeAction = androidx.compose.ui.text.input.ImeAction.Search),
                keyboardActions = KeyboardActions(onSearch = { onSubmit?.invoke() }),
                modifier = Modifier.fillMaxWidth(),
            )
        }
        if (valor.isNotEmpty()) {
            Icon(Icons.Rounded.Cancel, "Limpar busca", tint = c.textMuted, modifier = Modifier.size(18.dp).clickable { onChange("") })
        }
    }
}

// Chips de ordenação + botão que alterna crescente/decrescente
@Composable
fun BarraOrdenacao(
    opcoes: List<Pair<String, String>>,
    valor: String,
    onChange: (String) -> Unit,
    ordem: Ordem,
    onInverter: () -> Unit,
) {
    val c = Zen.cores
    Row(Modifier.fillMaxWidth().padding(top = 12.dp, bottom = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        Row(Modifier.weight(1f).horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            opcoes.forEach { (v, rotulo) ->
                val ativo = v == valor
                Text(
                    rotulo,
                    fontSize = fs(13), fontWeight = FontWeight.SemiBold, color = if (ativo) Color.White else c.textSecondary,
                    modifier = Modifier.clip(RoundedCornerShape(999.dp)).background(if (ativo) c.purple else c.card)
                        .border(1.dp, if (ativo) c.purple else c.border, RoundedCornerShape(999.dp))
                        .clickable { onChange(v) }.padding(horizontal = 14.dp, vertical = 8.dp),
                )
            }
        }
        Row(
            Modifier.padding(start = 4.dp).clip(RoundedCornerShape(12.dp)).background(c.purpleLight).clickable(onClick = onInverter).padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(if (ordem == Ordem.ASC) Icons.Rounded.ArrowUpward else Icons.Rounded.ArrowDownward, "Inverter ordem", tint = c.purple, modifier = Modifier.size(16.dp))
            Text(if (ordem == Ordem.ASC) "Asc" else "Desc", color = c.purple, fontWeight = FontWeight.Bold, fontSize = fs(12), modifier = Modifier.padding(start = 4.dp))
        }
    }
}

// ---------------------------------------------------------------------------
// Select (lista que sobe de baixo)
// ---------------------------------------------------------------------------
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun <T> Select(valor: T?, opcoes: List<Pair<T, String>>, placeholder: String = "Selecione", icone: ImageVector? = null, onChange: (T) -> Unit) {
    val c = Zen.cores
    var aberto by remember { mutableStateOf(false) }
    val atual = opcoes.firstOrNull { it.first == valor }
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(c.field).border(1.5.dp, c.border, RoundedCornerShape(14.dp))
            .clickable { aberto = true }.padding(horizontal = 14.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (icone != null) {
            Icon(icone, null, tint = c.textMuted, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(10.dp))
        }
        Text(atual?.second ?: placeholder, color = if (atual != null) c.text else c.textMuted, fontSize = fs(15), maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
        Icon(Icons.Rounded.ExpandMore, null, tint = c.textMuted, modifier = Modifier.size(18.dp))
    }
    if (aberto) {
        ModalBottomSheet(
            onDismissRequest = { aberto = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = c.card,
            shape = RoundedCornerShape(topStart = 26.dp, topEnd = 26.dp),
        ) {
            Text(placeholder, fontSize = fs(17), fontWeight = FontWeight.ExtraBold, color = c.text, modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp))
            LazyColumn(Modifier.padding(horizontal = 12.dp).padding(bottom = 24.dp)) {
                items(opcoes) { (v, rotulo) ->
                    val ativo = v == valor
                    Row(
                        Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(if (ativo) c.purpleSoft else Color.Transparent)
                            .clickable { aberto = false; onChange(v) }.padding(horizontal = 12.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(rotulo, color = if (ativo) c.purple else c.text, fontWeight = if (ativo) FontWeight.Bold else FontWeight.Normal, fontSize = fs(15), modifier = Modifier.weight(1f))
                        if (ativo) Icon(Icons.Rounded.CheckCircle, null, tint = c.purple, modifier = Modifier.size(20.dp))
                    }
                }
            }
        }
    }
}

// ---------------------------------------------------------------------------
// Estados vazios, paginação e alertas
// ---------------------------------------------------------------------------
@Composable
fun EstadoVazio(titulo: String, texto: String? = null, icone: ImageVector = Icons.Rounded.Search) {
    val c = Zen.cores
    Column(Modifier.fillMaxWidth().padding(vertical = 36.dp, horizontal = 20.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Box(Modifier.size(76.dp).clip(CircleShape).background(c.purpleLight), contentAlignment = Alignment.Center) {
            Icon(icone, null, tint = c.purple, modifier = Modifier.size(34.dp))
        }
        Text(titulo, fontSize = fs(17), fontWeight = FontWeight.ExtraBold, color = c.text, textAlign = TextAlign.Center, modifier = Modifier.padding(top = 14.dp, bottom = 4.dp))
        if (texto != null) Text(texto, fontSize = fs(14), color = c.textMuted, textAlign = TextAlign.Center)
    }
}

@Composable
fun Paginacao(pagina: Int, totalPaginas: Int, total: Int?, onChange: (Int) -> Unit) {
    val c = Zen.cores
    if (totalPaginas <= 1) {
        if (total != null) Text("$total registro(s)", fontSize = fs(12), color = c.textMuted, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp))
        return
    }
    Row(
        Modifier.fillMaxWidth().padding(top = 6.dp, bottom = 8.dp).clip(RoundedCornerShape(16.dp)).background(c.card).border(1.dp, c.borderLight, RoundedCornerShape(16.dp)).padding(8.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        BotaoPagina(Icons.Rounded.ChevronLeft, "Página anterior", pagina > 1) { onChange(pagina - 1) }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text("Página $pagina de $totalPaginas", fontSize = fs(14), color = c.textSecondary)
            if (total != null) Text("$total registro(s)", fontSize = fs(12), color = c.textMuted)
        }
        BotaoPagina(Icons.Rounded.ChevronRight, "Próxima página", pagina < totalPaginas) { onChange(pagina + 1) }
    }
}

@Composable
private fun BotaoPagina(icone: ImageVector, descricao: String, ativo: Boolean, onClick: () -> Unit) {
    val c = Zen.cores
    Box(
        Modifier.size(40.dp).alpha(if (ativo) 1f else 0.35f).clip(RoundedCornerShape(12.dp)).background(c.purpleLight).clickable(enabled = ativo, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) { Icon(icone, descricao, tint = c.purple, modifier = Modifier.size(18.dp)) }
}

data class Alerta(val texto: String, val erro: Boolean = false, val ts: Long = System.nanoTime())

@Composable
fun AlertBanner(alerta: Alerta?) {
    if (alerta == null) return
    val t = Zen.cores.tom(if (alerta.erro) Tom.DANGER else Tom.SUCCESS)
    Row(
        Modifier.fillMaxWidth().padding(bottom = 12.dp).clip(RoundedCornerShape(14.dp)).background(t.fundo).padding(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(if (alerta.erro) Icons.Rounded.Error else Icons.Rounded.CheckCircle, null, tint = t.cor, modifier = Modifier.size(20.dp))
        Spacer(Modifier.width(8.dp))
        Text(alerta.texto, color = t.cor, fontSize = fs(14), fontWeight = FontWeight.SemiBold)
    }
}

// Guarda um alerta e o remove depois de 3,5 segundos
class EstadoAlerta {
    var atual by mutableStateOf<Alerta?>(null)
        private set

    fun mostrar(texto: String, erro: Boolean = false) {
        atual = Alerta(texto, erro)
    }

    fun limpar() {
        atual = null
    }
}

@Composable
fun rememberAlerta(): EstadoAlerta {
    val estado = remember { EstadoAlerta() }
    val a = estado.atual
    LaunchedEffect(a) {
        if (a != null) {
            delay(3500)
            estado.limpar()
        }
    }
    return estado
}

// ---------------------------------------------------------------------------
// Modais
// ---------------------------------------------------------------------------
@Composable
fun ModalDialogo(
    aberto: Boolean,
    onFechar: () -> Unit,
    titulo: String,
    subtitulo: String? = null,
    icone: ImageVector? = null,
    tom: Tom = Tom.PURPLE,
    rodape: (@Composable RowScope.() -> Unit)? = null,
    conteudo: @Composable ColumnScope.() -> Unit,
) {
    if (!aberto) return
    val c = Zen.cores
    val t = c.tom(tom)
    Dialog(onDismissRequest = onFechar, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Column(
            Modifier.padding(18.dp).widthIn(max = 560.dp).fillMaxWidth().clip(RoundedCornerShape(24.dp)).background(c.card),
        ) {
            Row(Modifier.padding(start = 18.dp, end = 18.dp, top = 18.dp, bottom = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                if (icone != null) {
                    Box(Modifier.size(46.dp).clip(RoundedCornerShape(14.dp)).background(t.fundo), contentAlignment = Alignment.Center) {
                        Icon(icone, null, tint = t.cor, modifier = Modifier.size(24.dp))
                    }
                    Spacer(Modifier.width(12.dp))
                }
                Column(Modifier.weight(1f)) {
                    Text(titulo, color = c.text, fontSize = fs(18), fontWeight = FontWeight.ExtraBold)
                    if (subtitulo != null) Text(subtitulo, color = c.textMuted, fontSize = fs(13), modifier = Modifier.padding(top = 2.dp))
                }
                Box(Modifier.size(34.dp).clip(CircleShape).background(c.backgroundAlt).clickable(onClick = onFechar), contentAlignment = Alignment.Center) {
                    Icon(Icons.Rounded.Close, "Fechar", tint = c.textSecondary, modifier = Modifier.size(20.dp))
                }
            }
            Column(Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState()).padding(start = 18.dp, end = 18.dp, top = 12.dp, bottom = 18.dp), content = conteudo)
            if (rodape != null) {
                Row(Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, bottom = 16.dp, top = 4.dp), horizontalArrangement = Arrangement.spacedBy(10.dp), content = rodape)
            }
        }
    }
}

@Composable
fun ModalExcluir(
    aberto: Boolean,
    onFechar: () -> Unit,
    onConfirmar: () -> Unit,
    titulo: String,
    pergunta: String,
    rotulo: String,
    nome: String,
    botao: String = "Sim, excluir",
) {
    val c = Zen.cores
    ModalDialogo(
        aberto, onFechar, titulo, icone = Icons.Rounded.DeleteOutline, tom = Tom.DANGER,
        rodape = {
            Botao("Cancelar", onFechar, Modifier.weight(1f), Variante.SECONDARY)
            Botao(botao, onConfirmar, Modifier.weight(1f), Variante.DANGER, Icons.Rounded.DeleteOutline)
        },
    ) {
        Text(pergunta, fontSize = fs(15), color = c.textSecondary, modifier = Modifier.padding(bottom = 12.dp))
        Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(c.dangerLight).padding(14.dp)) {
            Text(rotulo.uppercase(), fontSize = fs(12), color = c.danger, fontWeight = FontWeight.Bold)
            Text(nome, fontSize = fs(16), color = c.text, fontWeight = FontWeight.ExtraBold, modifier = Modifier.padding(top = 2.dp))
        }
        Text("Essa ação não pode ser desfeita.", fontSize = fs(12), color = c.textMuted, modifier = Modifier.padding(top = 10.dp))
    }
}

// "Sucesso!" no estilo do SweetAlert do PHP
@Composable
fun ToastSucesso(texto: String?, onFechar: () -> Unit) {
    if (texto == null) return
    val c = Zen.cores
    var mostrar by remember(texto) { mutableStateOf(false) }
    val escala by animateFloatAsState(if (mostrar) 1f else 0.8f, spring(dampingRatio = Spring.DampingRatioMediumBouncy), label = "escala")
    LaunchedEffect(texto) {
        mostrar = true
        delay(2000)
        onFechar()
    }
    Dialog(onDismissRequest = onFechar) {
        Column(
            Modifier.scale(escala).widthIn(max = 340.dp).fillMaxWidth(0.82f).clip(RoundedCornerShape(24.dp)).background(c.card).padding(28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Box(
                Modifier.size(72.dp).clip(CircleShape).background(c.successLight).padding(6.dp).clip(CircleShape).background(c.success),
                contentAlignment = Alignment.Center,
            ) { Icon(Icons.Rounded.Check, null, tint = Color.White, modifier = Modifier.size(40.dp)) }
            Text("Sucesso!", fontSize = fs(22), fontWeight = FontWeight.ExtraBold, color = c.text, modifier = Modifier.padding(top = 16.dp, bottom = 6.dp))
            Text(texto, fontSize = fs(15), color = c.textSecondary, textAlign = TextAlign.Center)
        }
    }
}

// ---------------------------------------------------------------------------
// Formulários
// ---------------------------------------------------------------------------
@Composable
fun GrupoCampo(rotulo: String?, dica: String? = null, conteudo: @Composable () -> Unit) {
    val c = Zen.cores
    Column(Modifier.fillMaxWidth().padding(bottom = 16.dp)) {
        if (rotulo != null) Text(rotulo, fontWeight = FontWeight.Bold, color = c.text, fontSize = fs(14), modifier = Modifier.padding(bottom = 8.dp))
        conteudo()
        if (dica != null) Text(dica, color = c.textMuted, fontSize = fs(12), modifier = Modifier.padding(top = 6.dp))
    }
}

@Composable
fun Campo(
    valor: String,
    onChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    placeholder: String = "",
    icone: ImageVector? = null,
    prefixo: String? = null,
    multilinha: Boolean = false,
    teclado: KeyboardType = KeyboardType.Text,
    senha: Boolean = false,
    habilitado: Boolean = true,
    onSubmit: (() -> Unit)? = null,
    direita: (@Composable () -> Unit)? = null,
) {
    val c = Zen.cores
    var foco by remember { mutableStateOf(false) }
    val forma = RoundedCornerShape(14.dp)
    Row(
        modifier.fillMaxWidth().alpha(if (habilitado) 1f else 0.7f).clip(forma).background(if (foco) c.card else c.field)
            .border(1.5.dp, if (foco) c.purple else c.border, forma).padding(start = 14.dp, end = if (direita != null) 4.dp else 14.dp),
        verticalAlignment = if (multilinha) Alignment.Top else Alignment.CenterVertically,
    ) {
        if (icone != null) {
            Icon(icone, null, tint = if (foco) c.purple else c.textMuted, modifier = Modifier.padding(top = if (multilinha) 14.dp else 0.dp).size(18.dp))
            Spacer(Modifier.width(10.dp))
        }
        if (prefixo != null) {
            Text(prefixo, color = c.textMuted, fontWeight = FontWeight.Bold, fontSize = fs(15), modifier = Modifier.padding(end = 6.dp))
        }
        Box(Modifier.weight(1f).padding(vertical = 13.dp).then(if (multilinha) Modifier.heightIn(min = 80.dp) else Modifier)) {
            if (valor.isEmpty()) Text(placeholder, color = c.textMuted, fontSize = fs(15), maxLines = 1)
            BasicTextField(
                value = valor,
                onValueChange = onChange,
                enabled = habilitado,
                singleLine = !multilinha,
                textStyle = TextStyle(color = c.text, fontSize = fs(15)),
                cursorBrush = SolidColor(c.purple),
                visualTransformation = if (senha) PasswordVisualTransformation() else VisualTransformation.None,
                keyboardOptions = KeyboardOptions(keyboardType = teclado),
                keyboardActions = KeyboardActions(onDone = { onSubmit?.invoke() }, onGo = { onSubmit?.invoke() }),
                modifier = Modifier.fillMaxWidth().onFocusChanged { foco = it.isFocused },
            )
        }
        direita?.invoke()
    }
}

// Campo numérico com botões − e + (quantidades)
@Composable
fun Stepper(valor: String, onChange: (String) -> Unit, minimo: Int = 0) {
    val c = Zen.cores
    val n = valor.toIntOrNull() ?: 0
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(c.field).border(1.5.dp, c.border, RoundedCornerShape(14.dp)).padding(4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        BotaoStep(Icons.Rounded.Remove, "Diminuir") { onChange(maxOf(minimo, n - 1).toString()) }
        BasicTextField(
            value = valor,
            onValueChange = { v -> onChange(v.filter { it.isDigit() }) },
            singleLine = true,
            textStyle = TextStyle(color = c.text, fontSize = fs(20), fontWeight = FontWeight.ExtraBold, textAlign = TextAlign.Center),
            cursorBrush = SolidColor(c.purple),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            modifier = Modifier.weight(1f).padding(vertical = 8.dp),
        )
        BotaoStep(Icons.Rounded.Add, "Aumentar") { onChange((n + 1).toString()) }
    }
}

@Composable
private fun BotaoStep(icone: ImageVector, descricao: String, onClick: () -> Unit) {
    val c = Zen.cores
    Box(Modifier.size(44.dp).clip(RoundedCornerShape(11.dp)).background(c.purpleLight).clickable(onClick = onClick), contentAlignment = Alignment.Center) {
        Icon(icone, descricao, tint = c.purple, modifier = Modifier.size(20.dp))
    }
}

@Composable
fun InfoLinha(icone: ImageVector?, rotulo: String, valor: Any?, forte: Boolean = false) {
    val c = Zen.cores
    Column {
        Row(Modifier.fillMaxWidth().padding(vertical = 9.dp), verticalAlignment = Alignment.CenterVertically) {
            if (icone != null) {
                Icon(icone, null, tint = c.textMuted, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(8.dp))
            }
            Text(rotulo, color = c.textMuted, fontSize = fs(14), modifier = Modifier.weight(1f))
            Text(
                if (valor == null || valor.toString().isEmpty()) "—" else valor.toString(),
                color = if (forte) c.purple else c.text,
                fontSize = fs(14),
                fontWeight = if (forte) FontWeight.ExtraBold else FontWeight.Bold,
                textAlign = TextAlign.End,
                maxLines = 2,
                modifier = Modifier.fillMaxWidth(0.6f),
            )
        }
        Box(Modifier.fillMaxWidth().height(1.dp).background(c.borderLight))
    }
}

// Bloco "Atual → Depois" dos modais de estoque
@Composable
fun Saldos(rotuloA: String, valorA: String, rotuloB: String, valorB: String, corB: Color) {
    val c = Zen.cores
    Row(Modifier.fillMaxWidth().padding(top = 10.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f).clip(RoundedCornerShape(12.dp)).background(c.card).padding(8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(rotuloA, fontSize = fs(11.5f), color = c.textMuted, fontWeight = FontWeight.SemiBold)
            Text(valorA, fontSize = fs(20), fontWeight = FontWeight.ExtraBold, color = c.text)
        }
        Icon(Icons.AutoMirrored.Rounded.ArrowForward, null, tint = c.textMuted, modifier = Modifier.padding(horizontal = 8.dp).size(18.dp))
        Column(Modifier.weight(1f).clip(RoundedCornerShape(12.dp)).background(c.card).padding(8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(rotuloB, fontSize = fs(11.5f), color = c.textMuted, fontWeight = FontWeight.SemiBold)
            Text(valorB, fontSize = fs(20), fontWeight = FontWeight.ExtraBold, color = corB)
        }
    }
}

// Folha que sobe de baixo, com alça (menu "Novo", carrinho, perfil)
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FolhaInferior(aberto: Boolean, onFechar: () -> Unit, conteudo: @Composable ColumnScope.() -> Unit) {
    if (!aberto) return
    val c = Zen.cores
    ModalBottomSheet(
        onDismissRequest = onFechar,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = c.card,
        scrimColor = c.overlay,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
    ) {
        Column(Modifier.padding(horizontal = 18.dp).navigationBarsPadding().padding(bottom = 16.dp), content = conteudo)
    }
}

// Seta de voltar usada nos cabeçalhos
val IconeVoltar = Icons.AutoMirrored.Rounded.ArrowBack

@Suppress("unused")
private val semIndicacao = MutableInteractionSource()

@Composable
fun Preenche(modifier: Modifier = Modifier) = Box(modifier.fillMaxSize())

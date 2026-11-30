package br.com.zenestoque.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import br.com.zenestoque.data.local.FormaPagamento
import br.com.zenestoque.data.repository.ItemPedido
import br.com.zenestoque.data.repository.LimiteDesconto
import br.com.zenestoque.data.repository.PedidoLinha
import br.com.zenestoque.data.repository.ProdutoVitrine
import br.com.zenestoque.data.repository.ehAdmin
import br.com.zenestoque.ui.components.*
import br.com.zenestoque.ui.navigation.LocalApp
import br.com.zenestoque.ui.theme.Zen
import br.com.zenestoque.ui.theme.fs
import br.com.zenestoque.util.LOCALE_BR
import br.com.zenestoque.util.Tom
import br.com.zenestoque.util.arred
import br.com.zenestoque.util.decimalBR
import br.com.zenestoque.util.dividirPorLotes
import br.com.zenestoque.util.formatarMoeda
import br.com.zenestoque.util.paraNumero
import kotlinx.coroutines.launch
import java.text.Collator
import kotlin.math.roundToInt

fun iconeForma(nome: String): ImageVector {
    val n = nome.lowercase()
    return when {
        "dinheiro" in n -> Icons.Outlined.Payments
        "pix" in n -> Icons.Outlined.Bolt
        Regex("cr[eé]dito|d[eé]bito|cart").containsMatchIn(n) -> Icons.Outlined.CreditCard
        else -> Icons.Outlined.AccountBalanceWallet
    }
}

private fun ehDinheiro(nome: String?) = nome?.lowercase()?.contains("dinheiro") == true

// Vender (caixa / PDV): escolhe os produtos, monta o carrinho e fecha a
// venda com desconto, forma de pagamento e troco. Gera um pedido com recibo.
@Composable
fun VenderScreen() {
    val c = Zen.cores
    val app = LocalApp.current
    val escopo = rememberCoroutineScope()
    val alerta = rememberAlerta()
    val usuario by app.sessao.usuario.collectAsState()
    val admin = ehAdmin(usuario)
    val largura = rememberLayout().largura

    var produtos by remember { mutableStateOf(listOf<ProdutoVitrine>()) }
    var formas by remember { mutableStateOf(listOf<FormaPagamento>()) }
    var busca by remember { mutableStateOf("") }
    var categoria by remember { mutableStateOf("todas") }
    var carrinho by remember { mutableStateOf(mapOf<Int, Int>()) } // id_produto -> quantidade
    var aberto by remember { mutableStateOf(false) }
    var desconto by remember { mutableStateOf("") }
    var idForma by remember { mutableStateOf<Int?>(null) }
    var recebido by remember { mutableStateOf("") }
    var erro by remember { mutableStateOf("") }
    var salvando by remember { mutableStateOf(false) }
    var recibo by remember { mutableStateOf<PedidoLinha?>(null) }

    suspend fun carregar() {
        val col = Collator.getInstance(LOCALE_BR)
        // Com estoque primeiro (em ordem alfabética); sem estoque no fim
        produtos = app.pedidos.vitrine().sortedWith(compareBy<ProdutoVitrine> { if (it.estoqueTotal > 0) 0 else 1 }.thenComparator { a, b -> col.compare(a.p.nome, b.p.nome) })
        formas = app.db.formaPagamentoDao().todos()
    }
    LaunchedEffect(Unit) { carregar() }

    val categorias = remember(produtos) { listOf("todas" to "Todas") + produtos.map { it.linha.categoria }.filter { it.isNotEmpty() }.distinct().sorted().map { it to it } }
    val termo = busca.trim().lowercase()
    val filtrados = produtos.filter { p ->
        (categoria == "todas" || p.linha.categoria == categoria) &&
            (termo.isEmpty() || p.p.nome.lowercase().contains(termo) || p.p.codigoBarras.contains(termo) || p.linha.marca.lowercase().contains(termo))
    }
    val porId = produtos.associateBy { it.p.idProduto }
    val itens = carrinho.mapNotNull { (id, qtd) -> porId[id]?.let { Triple(it, qtd, dividirPorLotes(it.lotes, qtd)) } }
    val qtdItens = itens.sumOf { it.second }
    val subtotal = arred(itens.sumOf { it.third.valor })
    val economia = itens.sumOf { it.second * it.first.p.preco - it.third.valor }
    val desc = minOf(paraNumero(desconto) ?: 0.0, subtotal)
    val total = maxOf(0.0, subtotal - desc)
    val forma = formas.firstOrNull { it.idFormaPagamento == idForma }
    val emDinheiro = ehDinheiro(forma?.nome)
    val valorRecebido = paraNumero(recebido)
    val troco = if (emDinheiro && valorRecebido != null) valorRecebido - total else 0.0

    fun adicionar(p: ProdutoVitrine, delta: Int = 1) {
        erro = ""
        val atual = carrinho[p.p.idProduto] ?: 0
        val novo = (atual + delta).coerceIn(0, p.estoqueTotal)
        if (atual + delta > p.estoqueTotal) alerta.mostrar("Só há ${p.estoqueTotal} unid. de ${p.p.nome} em estoque.", erro = true)
        carrinho = if (novo == 0) carrinho - p.p.idProduto else carrinho + (p.p.idProduto to novo)
    }

    fun definirQtd(p: ProdutoVitrine, v: String) {
        val n = minOf(v.toIntOrNull() ?: 0, p.estoqueTotal)
        carrinho = if (n <= 0) carrinho - p.p.idProduto else carrinho + (p.p.idProduto to n)
    }

    // Código de barras digitado/lido + Enter adiciona direto ao carrinho
    fun buscarCodigo() {
        val achado = produtos.firstOrNull { it.p.codigoBarras.isNotEmpty() && it.p.codigoBarras == busca.trim() }
        if (achado != null) {
            adicionar(achado)
            busca = ""
        }
    }

    fun limpar() {
        carrinho = emptyMap(); desconto = ""; idForma = null; recebido = ""; erro = ""
    }

    fun finalizar() = escopo.launch {
        erro = ""
        salvando = true
        try {
            val pedido = app.pedidos.finalizar(
                itens = itens.map { ItemPedido(it.first.p.idProduto, it.second) },
                desconto = desc,
                idFormaPagamento = idForma,
                valorRecebido = if (emDinheiro) valorRecebido ?: total else null,
                usuario = usuario,
            )
            aberto = false
            limpar()
            recibo = app.pedidos.selectById(pedido.idPedido)
            carregar()
        } catch (e: Exception) {
            erro = e.message ?: "Não foi possível finalizar a venda."
        } finally {
            salvando = false
        }
    }

    // Colunas da grade de produtos conforme a largura
    val colunas = if (largura >= 1050) 5 else if (largura >= 800) 4 else if (largura >= 560) 3 else 2
    val limiteDesc = if (admin) LimiteDesconto.ADMIN else LimiteDesconto.OPERADOR

    AppLayout(
        titulo = "Vender",
        subtitulo = if (qtdItens > 0) "$qtdItens item(ns) no carrinho" else "Toque nos produtos para adicionar",
        headerExtra = { CaixaBusca(busca, { busca = it }, "Buscar produto ou código de barras", onSubmit = { buscarCodigo() }) },
        fab = if (qtdItens > 0) {
            {
                Row(
                    Modifier.align(Alignment.BottomCenter).padding(14.dp).widthIn(max = 640.dp).fillMaxWidth()
                        .shadow(10.dp, RoundedCornerShape(20.dp), spotColor = c.purple)
                        .clip(RoundedCornerShape(20.dp)).background(c.purple).clickable { aberto = true }.padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box {
                        Box(Modifier.size(44.dp).clip(RoundedCornerShape(14.dp)).background(Color.White), contentAlignment = Alignment.Center) {
                            Icon(Icons.Rounded.ShoppingCart, "Abrir carrinho", tint = c.purple, modifier = Modifier.size(22.dp))
                        }
                        Box(
                            Modifier.align(Alignment.TopEnd).offset(x = 6.dp, y = (-6).dp).size(20.dp).clip(CircleShape).background(c.danger),
                            contentAlignment = Alignment.Center,
                        ) { Text("$qtdItens", color = Color.White, fontSize = fs(10.5f), fontWeight = FontWeight.ExtraBold) }
                    }
                    Column(Modifier.weight(1f).padding(start = 14.dp)) {
                        Text("Total", color = Color.White.copy(alpha = 0.8f), fontSize = fs(12))
                        Text(formatarMoeda(subtotal), color = Color.White, fontSize = fs(19), fontWeight = FontWeight.ExtraBold)
                    }
                    Text("Finalizar", color = Color.White, fontSize = fs(15), fontWeight = FontWeight.ExtraBold)
                    Icon(Icons.Rounded.ChevronRight, null, tint = Color.White, modifier = Modifier.size(20.dp))
                }
            }
        } else null,
    ) {
        Row(Modifier.horizontalScroll(rememberScrollState()).padding(bottom = 12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            categorias.forEach { (valor, rotulo) ->
                val ativo = categoria == valor
                Box(
                    Modifier.clip(RoundedCornerShape(999.dp)).background(if (ativo) c.purple else c.card)
                        .border(1.dp, if (ativo) c.purple else c.border, RoundedCornerShape(999.dp))
                        .clickable { categoria = valor }.padding(horizontal = 14.dp, vertical = 8.dp),
                ) { Text(rotulo, color = if (ativo) Color.White else c.textSecondary, fontSize = fs(13), fontWeight = FontWeight.Bold) }
            }
        }
        AlertBanner(alerta.atual)
        if (filtrados.isEmpty()) {
            Cartao { EstadoVazio("Nenhum produto encontrado", "Tente outro nome, marca ou código de barras.", Icons.Rounded.Search) }
        } else {
            GradeN(filtrados, celular = colunas, tablet = colunas) { p ->
                val noCarrinho = carrinho[p.p.idProduto] ?: 0
                val semEstoque = p.estoqueTotal <= 0
                Column(
                    Modifier.fillMaxSize().alpha(if (semEstoque) 0.5f else 1f).clip(RoundedCornerShape(18.dp)).background(c.card)
                        .border(if (noCarrinho > 0) 2.dp else 1.dp, if (noCarrinho > 0) c.purple else c.borderLight, RoundedCornerShape(18.dp))
                        .clickable(enabled = !semEstoque) { adicionar(p) }.padding(12.dp),
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.size(36.dp).clip(RoundedCornerShape(12.dp)).background(c.purpleLight), contentAlignment = Alignment.Center) {
                            Icon(Icons.Rounded.Sell, null, tint = c.purple, modifier = Modifier.size(18.dp))
                        }
                        Spacer(Modifier.weight(1f))
                        if (p.promocaoPct > 0 && !semEstoque) {
                            Text(
                                "−${p.promocaoPct}%", color = Color.White, fontSize = fs(11), fontWeight = FontWeight.ExtraBold,
                                modifier = Modifier.padding(end = 4.dp).clip(RoundedCornerShape(8.dp)).background(c.success).padding(horizontal = 6.dp, vertical = 2.dp),
                            )
                        }
                        if (noCarrinho > 0) {
                            Box(Modifier.size(26.dp).clip(CircleShape).background(c.purple), contentAlignment = Alignment.Center) {
                                Text("$noCarrinho", color = Color.White, fontSize = fs(12), fontWeight = FontWeight.ExtraBold)
                            }
                        }
                    }
                    Text(p.p.nome, color = c.text, fontSize = fs(14), fontWeight = FontWeight.Bold, maxLines = 2, minLines = 2, modifier = Modifier.padding(top = 8.dp))
                    if (p.precoPromocional != null && !semEstoque) {
                        Row(verticalAlignment = Alignment.Bottom) {
                            Text(formatarMoeda(p.precoPromocional), color = c.success, fontSize = fs(16), fontWeight = FontWeight.ExtraBold)
                            Text(
                                formatarMoeda(p.p.preco), color = c.textMuted, fontSize = fs(11.5f), textDecoration = TextDecoration.LineThrough,
                                modifier = Modifier.padding(start = 6.dp),
                            )
                        }
                    } else {
                        Text(formatarMoeda(p.p.preco), color = c.purple, fontSize = fs(16), fontWeight = FontWeight.ExtraBold)
                    }
                    Text(
                        when {
                            semEstoque -> if (p.vencidos > 0) "Só lotes vencidos" else "Sem estoque"
                            p.qtdPromocao > 0 -> "${p.estoqueTotal} em estoque · ${p.qtdPromocao} na promoção"
                            else -> "${p.estoqueTotal} em estoque"
                        },
                        color = when {
                            semEstoque -> c.danger
                            p.estoqueTotal < p.p.estoqueMinimo -> c.warning
                            else -> c.textMuted
                        },
                        fontSize = fs(11.5f), modifier = Modifier.padding(top = 4.dp),
                    )
                }
            }
        }
        if (qtdItens > 0) Spacer(Modifier.height(70.dp))
    }

    // Carrinho / pagamento
    FolhaInferior(aberto, { aberto = false }) {
        Row(Modifier.fillMaxWidth().padding(bottom = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            Text("Carrinho", color = c.text, fontSize = fs(20), fontWeight = FontWeight.ExtraBold, modifier = Modifier.weight(1f))
            Text("Esvaziar", color = c.danger, fontSize = fs(14), fontWeight = FontWeight.Bold, modifier = Modifier.clickable { limpar() }.padding(6.dp))
        }
        Column(Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState())) {
            itens.forEach { (p, quantidade, div) ->
                Row(Modifier.fillMaxWidth().padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f).padding(end = 10.dp)) {
                        Text(p.p.nome, color = c.text, fontSize = fs(15), fontWeight = FontWeight.Bold, maxLines = 1)
                        Text("${formatarMoeda(p.p.preco)} · ${formatarMoeda(div.valor)}", color = c.textMuted, fontSize = fs(12.5f))
                        if (div.valor < p.p.preco * quantidade - 0.001) {
                            Text(
                                "Promoção de validade: economia de ${formatarMoeda(p.p.preco * quantidade - div.valor)}",
                                color = c.success, fontSize = fs(12), fontWeight = FontWeight.SemiBold,
                            )
                        }
                    }
                    Box(Modifier.width(140.dp)) { Stepper("$quantidade", { definirQtd(p, it) }, 0) }
                }
            }
            GrupoCampo("Forma de pagamento") {
                Chips(formas.map { OpcaoChip(it.idFormaPagamento, it.nome, iconeForma(it.nome)) }, idForma) { idForma = it; erro = "" }
            }
            GrupoCampo("Desconto", dica = "Até ${(limiteDesc * 100).roundToInt()}% ${if (admin) "(administrador)" else "para operador"}.") {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Campo(
                        desconto, { v -> desconto = v.filter { it.isDigit() || it == '.' || it == ',' } },
                        Modifier.weight(1f), placeholder = "0,00", prefixo = "R$", teclado = KeyboardType.Decimal,
                    )
                    listOf(5, 10).forEach { pct ->
                        BotaoPct("$pct%") { desconto = decimalBR(subtotal * pct / 100) }
                    }
                }
            }
            if (emDinheiro) {
                GrupoCampo("Valor recebido") {
                    Column {
                        Campo(
                            recebido, { v -> recebido = v.filter { it.isDigit() || it == '.' || it == ',' } },
                            placeholder = decimalBR(total), prefixo = "R$", teclado = KeyboardType.Decimal,
                        )
                        Row(Modifier.padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            BotaoPct("Exato") { recebido = decimalBR(total) }
                            listOf(20, 50, 100).forEach { v -> BotaoPct("R$ $v") { recebido = "$v" } }
                        }
                    }
                }
            }
            Column(Modifier.fillMaxWidth().padding(vertical = 8.dp).clip(RoundedCornerShape(16.dp)).background(c.backgroundAlt).padding(horizontal = 14.dp, vertical = 8.dp)) {
                LinhaValor("Subtotal", formatarMoeda(subtotal + economia))
                if (economia > 0.009) LinhaValor("Promoção de validade", "− ${formatarMoeda(economia)}", cor = c.success)
                if (desc > 0) LinhaValor("Desconto", "− ${formatarMoeda(desc)}", cor = c.danger)
                LinhaValor("Total", formatarMoeda(total), forte = true)
                if (emDinheiro && valorRecebido != null) {
                    LinhaValor("Troco", formatarMoeda(maxOf(0.0, troco)), cor = if (troco < 0) c.danger else c.success)
                }
            }
        }
        if (erro.isNotEmpty()) {
            Row(
                Modifier.fillMaxWidth().padding(vertical = 8.dp).clip(RoundedCornerShape(12.dp)).background(c.dangerLight).padding(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(Icons.Rounded.Error, null, tint = c.danger, modifier = Modifier.size(18.dp))
                Text(erro, color = c.dangerText, fontSize = fs(13), modifier = Modifier.padding(start = 8.dp))
            }
        }
        Botao(
            if (salvando) "Finalizando..." else "Confirmar venda · ${formatarMoeda(total)}", { finalizar() },
            Modifier.fillMaxWidth().padding(top = 6.dp), Variante.SUCCESS, Icons.Outlined.CheckCircle, desabilitado = salvando || itens.isEmpty(),
        )
    }

    Recibo(
        pedido = recibo,
        aberto = recibo != null,
        onFechar = { recibo = null },
        rodape = { Botao("Nova venda", { recibo = null }, Modifier.weight(1f), icone = Icons.Outlined.AddCircleOutline) },
    )
}

@Composable
private fun BotaoPct(texto: String, onClick: () -> Unit) {
    val c = Zen.cores
    Box(
        Modifier.clip(RoundedCornerShape(12.dp)).background(c.purpleLight).clickable(onClick = onClick).padding(horizontal = 12.dp, vertical = 12.dp),
        contentAlignment = Alignment.Center,
    ) { Text(texto, color = c.purple, fontSize = fs(13), fontWeight = FontWeight.ExtraBold) }
}

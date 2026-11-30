package br.com.zenestoque.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ReceiptLong
import androidx.compose.material.icons.automirrored.rounded.ReceiptLong
import androidx.compose.material.icons.outlined.*
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import br.com.zenestoque.data.repository.Financeiro
import br.com.zenestoque.data.repository.PedidoLinha
import br.com.zenestoque.data.repository.ehAdmin
import br.com.zenestoque.ui.components.*
import br.com.zenestoque.ui.navigation.LocalApp
import br.com.zenestoque.ui.navigation.LocalNav
import br.com.zenestoque.ui.navigation.Rotas
import br.com.zenestoque.ui.theme.Zen
import br.com.zenestoque.ui.theme.fs
import br.com.zenestoque.util.Ordem
import br.com.zenestoque.util.Pagina
import br.com.zenestoque.util.Tom
import br.com.zenestoque.util.formatarData
import br.com.zenestoque.util.formatarDataHora
import br.com.zenestoque.util.formatarMoeda
import kotlinx.coroutines.launch

private val ORDENAR_VENDAS = listOf(
    "id_pedido" to "Recentes", "total" to "Valor", "quantidade_itens" to "Itens",
    "forma_pagamento" to "Pagamento", "usuario" to "Vendedor", "periodo" to "Período",
)

private val SITUACOES = listOf(
    OpcaoChip("todas", "Todas"),
    OpcaoChip("concluido", "Concluídas", Icons.Outlined.CheckCircle),
    OpcaoChip("cancelado", "Canceladas", Icons.Outlined.Cancel),
)

// Vendas (vendas.php): cada pedido do caixa em um cartão, com resumo
// financeiro, filtro por situação, recibo e cancelamento (administrador).
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun VendasScreen() {
    val c = Zen.cores
    val app = LocalApp.current
    val nav = LocalNav.current
    val escopo = rememberCoroutineScope()
    val alerta = rememberAlerta()
    val usuario by app.sessao.usuario.collectAsState()
    var busca by remember { mutableStateOf("") }
    var ordenarPor by remember { mutableStateOf("id_pedido") }
    var ordem by remember { mutableStateOf(Ordem.DESC) }
    var situacao by remember { mutableStateOf("todas") }
    var pagina by remember { mutableIntStateOf(1) }
    var dados by remember { mutableStateOf(Pagina<PedidoLinha>(emptyList(), 0, 1, 1)) }
    var totalVendas by remember { mutableIntStateOf(0) }
    var totalItens by remember { mutableIntStateOf(0) }
    var hoje by remember { mutableIntStateOf(0) }
    var fin by remember { mutableStateOf(Financeiro()) }
    var aberto by remember { mutableStateOf<PedidoLinha?>(null) }

    suspend fun carregar() {
        dados = app.pedidos.selectDashboard(busca, ordenarPor, ordem, pagina, if (situacao == "todas") null else situacao)
        totalItens = app.vendas.totalQuantidadeVendida()
        hoje = app.vendas.totalVendidoHoje()
        fin = app.vendas.financeiro()
        totalVendas = app.pedidos.selectComJoins().count { !it.cancelado }
    }
    LaunchedEffect(busca, ordenarPor, ordem, pagina, situacao) { carregar() }

    suspend fun cancelar(motivo: String) {
        val p = aberto ?: return
        try {
            app.pedidos.cancelar(p.p.idPedido, usuario, motivo)
            aberto = app.pedidos.selectById(p.p.idPedido)
            alerta.mostrar("Pedido #${p.p.idPedido} cancelado e estoque devolvido.")
            carregar()
        } catch (e: Exception) {
            aberto = null
            alerta.mostrar(e.message ?: "Erro", erro = true)
        }
    }

    val ticket = if (totalVendas > 0) fin.faturamento / totalVendas else 0.0
    AppLayout(
        titulo = "Vendas",
        subtitulo = "$totalVendas venda(s) · ticket médio ${formatarMoeda(ticket)}",
        onVoltar = { nav.voltar() },
        onRefresh = { carregar() },
        headerExtra = { CaixaBusca(busca, { busca = it; pagina = 1 }, "Buscar produto, pagamento, vendedor ou nº") },
        fab = { Fab(Icons.Rounded.ShoppingCart, "Vender", Modifier.align(Alignment.BottomEnd).padding(20.dp)) { nav.irPara(Rotas.VENDER) } },
    ) {
        Row(
            Modifier.padding(bottom = 14.dp).fillMaxWidth()
                .shadow(6.dp, RoundedCornerShape(22.dp), ambientColor = c.purple, spotColor = c.purple)
                .clip(RoundedCornerShape(22.dp)).background(c.purpleDark).padding(20.dp).height(IntrinsicSize.Min),
        ) {
            HeroMetade("Faturamento total", formatarMoeda(fin.faturamento), "Hoje: ${formatarMoeda(fin.faturamentoHoje)}")
            Box(Modifier.padding(horizontal = 14.dp).width(1.dp).fillMaxHeight().background(Color.White.copy(alpha = 0.2f)))
            HeroMetade("Lucro total", formatarMoeda(fin.lucro), "Hoje: ${formatarMoeda(fin.lucroHoje)}")
        }
        Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min).padding(bottom = 12.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            StatCard(Icons.AutoMirrored.Rounded.ReceiptLong, "Total de vendas", "$totalVendas", Tom.PURPLE, Modifier.weight(1f).fillMaxHeight())
            StatCard(Icons.Rounded.Inventory2, "Itens vendidos", "$totalItens", Tom.INFO, Modifier.weight(1f).fillMaxHeight())
            StatCard(Icons.Rounded.Today, "Vendido hoje", "$hoje", Tom.SUCCESS, Modifier.weight(1f).fillMaxHeight())
        }
        Chips(SITUACOES, situacao, Modifier.padding(bottom = 4.dp)) { situacao = it; pagina = 1 }
        BarraOrdenacao(ORDENAR_VENDAS, ordenarPor, { ordenarPor = it; pagina = 1 }, ordem, { ordem = ordem.inverter() })
        Spacer(Modifier.height(12.dp))
        AlertBanner(alerta.atual)
        if (dados.itens.isEmpty()) {
            Cartao {
                EstadoVazio(
                    "Nenhuma venda encontrada", "Use o botão Vender (no meio da barra de baixo) para registrar uma venda.",
                    Icons.AutoMirrored.Outlined.ReceiptLong,
                )
            }
        } else {
            Grade(dados.itens, max = 2) { p ->
                val cancelado = p.cancelado
                Cartao(onClick = { aberto = p }) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconeQuadrado(if (cancelado) Icons.Rounded.Cancel else Icons.Rounded.ShoppingBag, if (cancelado) Tom.DANGER else Tom.SUCCESS, 44.dp, 14.dp, 22.dp)
                        Column(Modifier.weight(1f)) {
                            Text("Pedido #${p.p.idPedido}", color = c.text, fontSize = fs(16), fontWeight = FontWeight.ExtraBold)
                            SubLinha(if (!p.p.createdAt.isNullOrEmpty()) formatarDataHora(p.p.createdAt) else formatarData(p.p.dataPedido))
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                formatarMoeda(p.p.total), color = if (cancelado) c.textMuted else c.text, fontSize = fs(17), fontWeight = FontWeight.ExtraBold,
                                textDecoration = if (cancelado) TextDecoration.LineThrough else null,
                            )
                            SubLinha("${p.p.quantidadeItens} item(ns)")
                        }
                    }
                    Text(p.resumoItens.ifEmpty { "Sem itens" }, color = c.textSecondary, fontSize = fs(13), maxLines = 2, modifier = Modifier.padding(top = 10.dp))
                    FlowRow(
                        Modifier.padding(top = 10.dp), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        if (cancelado) Etiqueta("Cancelada", Tom.DANGER, Icons.Outlined.Cancel)
                        if (p.formaPagamento.isNotEmpty()) Etiqueta(p.formaPagamento, Tom.SUCCESS, Icons.Outlined.CreditCard)
                        if (p.periodo.isNotEmpty()) Etiqueta(p.periodo, Tom.INFO, Icons.Outlined.Schedule)
                        if (p.p.desconto > 0) Etiqueta("−${formatarMoeda(p.p.desconto)}", Tom.WARNING, Icons.Outlined.Sell)
                        if (p.usuario.isNotEmpty()) {
                            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 3.dp)) {
                                Icon(Icons.Outlined.Person, null, tint = c.textMuted, modifier = Modifier.size(14.dp))
                                Text(p.usuario, color = c.textMuted, fontSize = fs(12), maxLines = 1, modifier = Modifier.padding(start = 3.dp))
                            }
                        }
                    }
                }
            }
        }
        Paginacao(dados.pagina, dados.totalPaginas, dados.total) { pagina = it }
    }

    Recibo(
        pedido = aberto, aberto = aberto != null, onFechar = { aberto = null },
        podeCancelar = ehAdmin(usuario), onCancelar = { motivo -> cancelar(motivo) },
    )
}

@Composable
private fun RowScope.HeroMetade(rotulo: String, valor: String, sub: String) {
    Column(Modifier.weight(1f)) {
        Text(rotulo, color = Color.White.copy(alpha = 0.75f), fontSize = fs(13), fontWeight = FontWeight.SemiBold)
        Text(valor, color = Color.White, fontSize = fs(22), fontWeight = FontWeight.ExtraBold, modifier = Modifier.padding(top = 4.dp), maxLines = 1)
        Text(sub, color = Color.White.copy(alpha = 0.8f), fontSize = fs(12.5f), modifier = Modifier.padding(top = 4.dp))
    }
}

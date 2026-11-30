package br.com.zenestoque.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ReceiptLong
import androidx.compose.material.icons.outlined.HourglassEmpty
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import br.com.zenestoque.data.repository.ResumoInicio
import br.com.zenestoque.ui.components.*
import br.com.zenestoque.ui.navigation.LocalApp
import br.com.zenestoque.ui.navigation.LocalNav
import br.com.zenestoque.ui.navigation.Rotas
import br.com.zenestoque.ui.theme.Zen
import br.com.zenestoque.ui.theme.fs
import br.com.zenestoque.util.Faixa
import br.com.zenestoque.util.Tom
import br.com.zenestoque.util.dataPorExtenso
import br.com.zenestoque.util.faixaPorDias
import br.com.zenestoque.util.formatarData
import br.com.zenestoque.util.formatarMoeda
import br.com.zenestoque.util.textoDias
import java.time.LocalTime

private data class Acao(val titulo: String, val sub: String, val icone: androidx.compose.ui.graphics.vector.ImageVector, val tom: Tom, val rota: String, val pilha: Boolean = false)

private val ACOES = listOf(
    Acao("Vender", "Caixa / PDV", Icons.Rounded.ShoppingCart, Tom.SUCCESS, Rotas.VENDER),
    Acao("Cadastro", "Novo produto", Icons.Rounded.AddCircle, Tom.PURPLE, Rotas.produtoForm(), true),
    Acao("Entrada", "Receber mercadoria", Icons.Rounded.Download, Tom.INFO, Rotas.cadastroEstoque(), true),
    Acao("Validades", "Vencimentos", Icons.Rounded.HourglassBottom, Tom.DANGER, Rotas.VALIDADES, true),
    Acao("Relatórios", "Lucro e gráficos", Icons.Rounded.BarChart, Tom.PURPLE, Rotas.RELATORIOS, true),
    Acao("Reposição", "O que comprar", Icons.Rounded.Autorenew, Tom.WARNING, Rotas.REPOSICAO, true),
)

private fun saudacao(): String {
    val h = LocalTime.now().hour
    return if (h < 12) "Bom dia" else if (h < 18) "Boa tarde" else "Boa noite"
}

// Início: resumo do estoque, atalhos e alertas.
// (No PHP era a index.php com os botões Cadastro, Consultar e Remover —
// eles continuam aqui, entre as ações rápidas.)
@Composable
fun HomeScreen() {
    val c = Zen.cores
    val app = LocalApp.current
    val nav = LocalNav.current
    val usuario by app.sessao.usuario.collectAsState()
    var r by remember { mutableStateOf<ResumoInicio?>(null) }
    suspend fun carregar() { r = app.dashboard.resumo() }
    LaunchedEffect(Unit) { carregar() }

    val nome = capitalizar((usuario?.nome ?: "Usuário").split(" ").first())
    AppLayout(titulo = "${saudacao()}, $nome!", subtitulo = dataPorExtenso(), onRefresh = { carregar() }) {
        val res = r
        // Destaque: valor do estoque
        Hero(
            "Valor do estoque (custo)",
            res?.let { formatarMoeda(it.valorEstoque) } ?: "—",
            res?.let { "${it.itensEstoque} itens guardados em ${it.totalLocais} locais" } ?: "Carregando...",
            Icons.Rounded.Inventory2,
        )

        // Indicadores
        val stats = listOf(
            Triple(Icons.Rounded.Sell, "Produtos cadastrados", res?.totalProdutos?.toString()) to Pair(Tom.PURPLE, Rotas.PRODUTOS),
            Triple(Icons.Rounded.Layers, "Itens em estoque", res?.itensEstoque?.toString()) to Pair(Tom.INFO, Rotas.ESTOQUE),
            Triple(Icons.Rounded.ShoppingCart, "Itens vendidos hoje", res?.vendasHoje?.toString()) to Pair(Tom.SUCCESS, Rotas.VENDAS),
            Triple(Icons.Rounded.Payments, "Faturamento hoje", res?.let { formatarMoeda(it.faturamentoHoje) }) to Pair(Tom.WARNING, Rotas.VENDAS),
        )
        GradeN(stats, celular = 2, tablet = 4) { (info, extra) ->
            StatCard(info.first, info.second, info.third ?: "—", extra.first, Modifier.fillMaxSize()) { nav.irPara(extra.second) }
        }

        // Ações rápidas
        SectionTitle("Ações rápidas")
        GradeN(ACOES, celular = 3, tablet = 6) { a ->
            Atalho(a.titulo, a.sub, a.icone, a.tom) { if (a.pilha) nav.abrir(a.rota) else nav.irPara(a.rota) }
        }

        // Estoque baixo
        SectionTitle(
            "Estoque baixo${if ((res?.totalBaixo ?: 0) > 0) " (${res!!.totalBaixo})" else ""}", "Ver todos",
        ) { nav.irPara("Estoque?filtro=baixo") }
        Cartao {
            if (res != null && res.estoqueBaixo.isEmpty()) {
                EstadoVazio("Tudo em ordem", "Nenhum item abaixo do estoque mínimo do produto.", Icons.Rounded.DoneAll)
            } else {
                res?.estoqueBaixo?.forEachIndexed { i, e ->
                    val critico = e.quantidade < e.estoqueMinimo / 2.0
                    LinhaLista(i) {
                        Column(Modifier.weight(1f)) {
                            TituloLinha(e.produtoNome)
                            SubLinha(e.local)
                            Box(Modifier.padding(top = 8.dp)) {
                                BarraProgresso(e.quantidade.toDouble(), maxOf(e.estoqueMinimo, 1).toDouble(), if (critico) Tom.DANGER else Tom.WARNING)
                            }
                        }
                        Column(Modifier.padding(start = 12.dp), horizontalAlignment = Alignment.End) {
                            Text("${e.quantidade}", color = if (critico) c.danger else c.warning, fontSize = fs(22), fontWeight = FontWeight.ExtraBold)
                            SubLinha("mín. ${e.estoqueMinimo}")
                        }
                    }
                }
            }
        }

        // Validade (novo na versão 2 do banco)
        SectionTitle(
            "Vencendo em breve${if ((res?.totalVencendo ?: 0) > 0) " (${res!!.totalVencendo})" else ""}", "Ver todos",
        ) { nav.abrir(Rotas.VALIDADES) }
        Cartao {
            if (res != null && res.vencendo.isEmpty()) {
                EstadoVazio("Nada vencendo", "Nenhum lote vence nos próximos 7 dias.", Icons.Outlined.HourglassEmpty)
            } else {
                res?.vencendo?.forEachIndexed { i, e ->
                    val f = faixaPorDias(e.diasParaVencer) ?: Faixa.AMARELO
                    val tom = if (f.tom == Tom.DANGER) Tom.DANGER else Tom.WARNING
                    LinhaLista(i, onClick = { nav.abrir("Validades?faixa=${f.name}") }) {
                        IconeQuadrado(if (f == Faixa.VENCIDO) Icons.Rounded.Cancel else Icons.Rounded.HourglassBottom, tom)
                        Column(Modifier.weight(1f)) {
                            TituloLinha(e.produtoNome)
                            SubLinha("${formatarData(e.e.dataValidade)} · ${e.e.quantidade} unid. · ${e.armazenamentoNome}")
                        }
                        Etiqueta(if (f == Faixa.VENCIDO) "Vencido" else textoDias(e.diasParaVencer).replace("Vence ", ""), f.tom)
                    }
                }
            }
        }

        // Últimas vendas
        SectionTitle("Últimas vendas", "Ver todas") { nav.irPara(Rotas.VENDAS) }
        Cartao {
            if (res != null && res.ultimasVendas.isEmpty()) {
                EstadoVazio(
                    "Nenhuma venda ainda", "As vendas aparecem aqui quando você registra uma saída no estoque.",
                    Icons.AutoMirrored.Outlined.ReceiptLong,
                )
            } else {
                res?.ultimasVendas?.forEachIndexed { i, v ->
                    LinhaLista(i) {
                        IconeQuadrado(Icons.Rounded.ArrowUpward, Tom.SUCCESS)
                        Column(Modifier.weight(1f)) {
                            TituloLinha(v.produto)
                            SubLinha("${formatarData(v.data)} · ${v.quantidade} unid.")
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text(formatarMoeda(v.valor), color = c.text, fontSize = fs(15), fontWeight = FontWeight.ExtraBold, modifier = Modifier.padding(bottom = 4.dp))
                            if (v.forma.isNotEmpty()) Etiqueta(v.forma, Tom.NEUTRAL)
                        }
                    }
                }
            }
        }
    }
}

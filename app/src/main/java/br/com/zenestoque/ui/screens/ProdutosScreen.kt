package br.com.zenestoque.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.TrendingUp
import androidx.compose.material.icons.outlined.*
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Sell
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import br.com.zenestoque.data.repository.ProdutoLinha
import br.com.zenestoque.ui.components.*
import br.com.zenestoque.ui.navigation.LocalApp
import br.com.zenestoque.ui.navigation.LocalNav
import br.com.zenestoque.ui.navigation.MensagemRota
import br.com.zenestoque.ui.navigation.Rotas
import br.com.zenestoque.ui.theme.Zen
import br.com.zenestoque.ui.theme.fs
import br.com.zenestoque.ui.theme.tom
import br.com.zenestoque.util.Ordem
import br.com.zenestoque.util.Pagina
import br.com.zenestoque.util.Tom
import br.com.zenestoque.util.formatarMoeda
import kotlinx.coroutines.launch

private val ORDENAR_POR = listOf(
    "id_produto" to "Recentes", "nome" to "Nome", "preco" to "Preço", "custo" to "Custo", "lucro" to "Lucro",
    "categoria" to "Categoria", "tipo" to "Tipo", "marca" to "Marca", "status" to "Status",
    "estoque_total" to "Em estoque", "fornecedor" to "Fornecedor",
)

// Produtos (produtos.php): lista em cartões com busca, ordenação,
// detalhes, edição, exclusão, atalho para estoque e menu "Novo".
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ProdutosScreen() {
    val c = Zen.cores
    val app = LocalApp.current
    val nav = LocalNav.current
    val escopo = rememberCoroutineScope()
    val alerta = rememberAlerta()
    var busca by remember { mutableStateOf("") }
    var ordenarPor by remember { mutableStateOf("id_produto") }
    var ordem by remember { mutableStateOf(Ordem.DESC) }
    var pagina by remember { mutableIntStateOf(1) }
    var dados by remember { mutableStateOf(Pagina<ProdutoLinha>(emptyList(), 0, 1, 1)) }
    var detalhe by remember { mutableStateOf<ProdutoLinha?>(null) }
    var excluir by remember { mutableStateOf<ProdutoLinha?>(null) }
    var menuNovo by remember { mutableStateOf(false) }
    var toast by remember { mutableStateOf<String?>(null) }

    suspend fun carregar() {
        try {
            dados = app.produtos.selectDashboard(busca, ordenarPor, ordem, pagina)
        } catch (e: Exception) {
            alerta.mostrar("Ocorreu um erro na operação.", erro = true)
        }
    }
    LaunchedEffect(busca, ordenarPor, ordem, pagina) { carregar() }
    MensagemRota { texto, _ -> toast = texto }

    fun confirmarExclusao() {
        val alvo = excluir ?: return
        excluir = null
        escopo.launch {
            try {
                app.produtos.delete(alvo.p.idProduto)
                toast = "Produto excluído com sucesso!"
                carregar()
            } catch (e: Exception) {
                alerta.mostrar(e.message ?: "Ocorreu um erro na operação.", erro = true)
            }
        }
    }

    fun abrirNovo(valor: String) {
        menuNovo = false
        if (valor == "produto") nav.abrir(Rotas.produtoForm()) else nav.abrir(Rotas.cadastroForm(valor))
    }

    AppLayout(
        titulo = "Produtos",
        subtitulo = "${dados.total} produto(s) cadastrado(s)",
        onRefresh = { carregar() },
        headerExtra = {
            CaixaBusca(busca, { busca = it; pagina = 1 }, "Buscar por nome, marca, categoria...")
        },
        fab = { Fab(Icons.Rounded.Add, "Novo", Modifier.align(Alignment.BottomEnd).padding(20.dp)) { menuNovo = true } },
    ) {
        BarraOrdenacao(ORDENAR_POR, ordenarPor, { ordenarPor = it; pagina = 1 }, ordem, { ordem = ordem.inverter() })
        Spacer(Modifier.height(12.dp))
        AlertBanner(alerta.atual)
        if (dados.itens.isEmpty()) {
            Cartao {
                EstadoVazio("Nenhum produto encontrado", "Tente outra busca ou cadastre um novo produto no botão Novo.", Icons.Outlined.Sell)
            }
        } else {
            dados.itens.forEach { linha ->
                val p = linha.p
                val m = linha.margem
                Cartao(onClick = { detalhe = linha }) {
                    Row(verticalAlignment = Alignment.Top) {
                        Box(Modifier.padding(end = 12.dp).size(46.dp).clip(RoundedCornerShape(14.dp)).background(c.purpleLight), contentAlignment = Alignment.Center) {
                            Icon(Icons.Rounded.Sell, null, tint = c.purple, modifier = Modifier.size(22.dp))
                        }
                        Column(Modifier.weight(1f)) {
                            Text(p.nome, color = c.text, fontSize = fs(16), fontWeight = FontWeight.ExtraBold, maxLines = 2)
                            FlowRow(Modifier.padding(top = 6.dp), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                if (linha.categoria.isNotEmpty()) Etiqueta(linha.categoria, Tom.PURPLE)
                                if (linha.marca.isNotEmpty()) Etiqueta(linha.marca, Tom.INFO)
                                if (linha.tipo.isNotEmpty()) Etiqueta(linha.tipo, Tom.NEUTRAL)
                                if (p.validadeDias != null && p.validadeDias > 0) {
                                    Etiqueta("Validade ${p.validadeDias}d", if (p.validadeDias <= 7) Tom.WARNING else Tom.NEUTRAL, Icons.Outlined.HourglassEmpty)
                                }
                                val baixo = linha.estoqueTotal < p.estoqueMinimo
                                Etiqueta(
                                    "${linha.estoqueTotal} em estoque", if (baixo) Tom.WARNING else Tom.SUCCESS,
                                    if (baixo) Icons.Outlined.WarningAmber else Icons.Outlined.Inventory2,
                                )
                            }
                        }
                        Column(Modifier.padding(start = 8.dp), horizontalAlignment = Alignment.End) {
                            Text(formatarMoeda(p.preco), color = c.purple, fontSize = fs(17), fontWeight = FontWeight.ExtraBold)
                            Text("preço", color = c.textMuted, fontSize = fs(11))
                        }
                    }
                    Row(
                        Modifier.fillMaxWidth().padding(top = 12.dp).clip(RoundedCornerShape(14.dp)).background(c.backgroundAlt).padding(vertical = 10.dp),
                    ) {
                        ValorBox("Custo", formatarMoeda(p.custo), c.text)
                        ValorBox("Lucro", formatarMoeda(linha.lucro), if (linha.lucro >= 0) c.success else c.danger)
                        ValorBox("Margem", "$m%", c.tom(if (m >= 30) Tom.SUCCESS else if (m >= 15) Tom.WARNING else Tom.DANGER).cor)
                    }
                    Row(Modifier.padding(top = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                        Botao("Estoque", { nav.abrir(Rotas.cadastroEstoque(p.idProduto)) }, Modifier.weight(1f), Variante.SOFT, Icons.Outlined.Inventory2, pequeno = true)
                        Spacer(Modifier.width(8.dp))
                        IconeBotao(Icons.Outlined.Edit, Tom.PURPLE, "Editar") { nav.abrir(Rotas.produtoForm(p.idProduto)) }
                        Spacer(Modifier.width(8.dp))
                        IconeBotao(Icons.Outlined.Delete, Tom.DANGER, "Excluir") { excluir = linha }
                    }
                }
            }
        }
        Paginacao(dados.pagina, dados.totalPaginas, dados.total) { pagina = it }
    }

    // Menu "Novo"
    FolhaInferior(menuNovo, { menuNovo = false }) {
        Text("O que você quer cadastrar?", color = c.text, fontSize = fs(18), fontWeight = FontWeight.ExtraBold, modifier = Modifier.padding(bottom = 14.dp))
        GradeN(MENU_NOVO_PRODUTOS, celular = 4, tablet = 4) { item ->
            val t = c.tom(item.tom)
            Column(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(c.field).clickableSimples { abrirNovo(item.valor) }.padding(vertical = 12.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Box(Modifier.size(48.dp).clip(RoundedCornerShape(16.dp)).background(t.fundo), contentAlignment = Alignment.Center) {
                    Icon(item.icone, null, tint = t.cor, modifier = Modifier.size(24.dp))
                }
                Text(item.rotulo, color = c.text, fontSize = fs(12.5f), fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = 6.dp))
            }
        }
    }

    // Detalhes do Produto
    val d = detalhe
    ModalDialogo(
        aberto = d != null,
        onFechar = { detalhe = null },
        titulo = d?.p?.nome ?: "",
        subtitulo = d?.let { "Produto #${it.p.idProduto}" },
        icone = Icons.Rounded.Sell,
        rodape = {
            if (d != null) {
                Botao("Editar", { detalhe = null; nav.abrir(Rotas.produtoForm(d.p.idProduto)) }, Modifier.weight(1f), Variante.SOFT, Icons.Outlined.Edit)
                Botao("Estoque", { detalhe = null; nav.abrir(Rotas.cadastroEstoque(d.p.idProduto)) }, Modifier.weight(1f), icone = Icons.Outlined.Inventory2)
            }
        },
    ) {
        if (d != null) {
            Row(Modifier.fillMaxWidth().padding(bottom = 14.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                DetalheBox("Custo", formatarMoeda(d.p.custo), c.backgroundAlt, c.text)
                DetalheBox("Preço", formatarMoeda(d.p.preco), c.purpleLight, c.purple)
                DetalheBox("Lucro", formatarMoeda(d.lucro), c.successLight, c.success)
            }
            InfoLinha(Icons.Outlined.Style, "Categoria", d.categoria)
            InfoLinha(Icons.Outlined.AccountTree, "Tipo", d.tipo)
            InfoLinha(Icons.Outlined.BookmarkBorder, "Marca", d.marca)
            InfoLinha(Icons.Outlined.LocalShipping, "Fornecedor", d.fornecedor)
            InfoLinha(Icons.Outlined.QrCode, "Código de barras", d.p.codigoBarras)
            InfoLinha(Icons.Outlined.Inventory2, "Em estoque (todos os locais)", "${d.estoqueTotal} unid.")
            InfoLinha(Icons.Outlined.ErrorOutline, "Estoque mínimo", "${d.p.estoqueMinimo} unid.")
            InfoLinha(Icons.Outlined.HourglassEmpty, "Validade padrão", if (d.p.validadeDias != null && d.p.validadeDias > 0) "${d.p.validadeDias} dia(s)" else "Não perecível")
            InfoLinha(Icons.Outlined.Circle, "Status", d.status)
            InfoLinha(Icons.AutoMirrored.Outlined.TrendingUp, "Margem de lucro", "${d.margem}%", forte = true)
            Text("Descrição", color = c.textMuted, fontSize = fs(12), fontWeight = FontWeight.ExtraBold, modifier = Modifier.padding(top = 14.dp, bottom = 4.dp))
            Text(d.p.descricao.ifEmpty { "Sem descrição" }, color = c.textSecondary, fontSize = fs(14))
        }
    }

    ModalExcluir(
        aberto = excluir != null,
        onFechar = { excluir = null },
        onConfirmar = { confirmarExclusao() },
        titulo = "Excluir produto",
        pergunta = "Deseja realmente excluir este produto?",
        rotulo = "Produto",
        nome = excluir?.p?.nome ?: "",
        botao = "Excluir",
    )
    ToastSucesso(toast) { toast = null }
}

@Composable
private fun RowScope.ValorBox(rotulo: String, valor: String, cor: Color) {
    val c = Zen.cores
    Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
        Text(rotulo, color = c.textMuted, fontSize = fs(11.5f), fontWeight = FontWeight.SemiBold)
        Text(valor, color = cor, fontSize = fs(14.5f), fontWeight = FontWeight.ExtraBold, modifier = Modifier.padding(top = 2.dp))
    }
}

@Composable
private fun RowScope.DetalheBox(rotulo: String, valor: String, fundo: Color, cor: Color) {
    val c = Zen.cores
    Column(Modifier.weight(1f).clip(RoundedCornerShape(14.dp)).background(fundo).padding(10.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Text(rotulo, color = c.textMuted, fontSize = fs(11.5f), fontWeight = FontWeight.SemiBold)
        Text(valor, color = cor, fontSize = fs(15), fontWeight = FontWeight.ExtraBold, modifier = Modifier.padding(top = 2.dp))
    }
}

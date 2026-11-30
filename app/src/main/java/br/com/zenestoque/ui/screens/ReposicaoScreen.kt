package br.com.zenestoque.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.HelpOutline
import androidx.compose.material.icons.outlined.AddCircleOutline
import androidx.compose.material.icons.outlined.Archive
import androidx.compose.material.icons.rounded.DoneAll
import androidx.compose.material.icons.rounded.LocalShipping
import androidx.compose.material.icons.rounded.ShoppingCart
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import br.com.zenestoque.data.repository.GrupoReposicao
import br.com.zenestoque.ui.components.*
import br.com.zenestoque.ui.navigation.LocalApp
import br.com.zenestoque.ui.navigation.LocalNav
import br.com.zenestoque.ui.navigation.Rotas
import br.com.zenestoque.ui.theme.Zen
import br.com.zenestoque.ui.theme.fs
import br.com.zenestoque.util.Tom
import br.com.zenestoque.util.formatarMoeda

// Reposição (lista de compras): produtos abaixo do estoque mínimo,
// agrupados por fornecedor, com quantidade sugerida e custo estimado.
@Composable
fun ReposicaoScreen() {
    val c = Zen.cores
    val app = LocalApp.current
    val nav = LocalNav.current
    var grupos by remember { mutableStateOf(listOf<GrupoReposicao>()) }
    suspend fun carregar() { grupos = app.relatorios.reposicao() }
    LaunchedEffect(Unit) { carregar() }
    val totalItens = grupos.sumOf { it.itens.size }
    val totalCusto = grupos.sumOf { it.custoTotal }

    AppLayout(titulo = "Reposição", subtitulo = "Lista de compras por fornecedor", onVoltar = { nav.voltar() }, onRefresh = { carregar() }) {
        Row(
            Modifier.padding(bottom = 12.dp).fillMaxWidth()
                .shadow(6.dp, RoundedCornerShape(22.dp), ambientColor = c.purple, spotColor = c.purple)
                .clip(RoundedCornerShape(22.dp)).background(c.purpleDark).padding(20.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(Icons.Rounded.ShoppingCart, null, tint = Color.White, modifier = Modifier.size(30.dp))
            Column(Modifier.weight(1f).padding(start = 14.dp)) {
                Text("$totalItens produto(s) para repor", color = Color.White, fontSize = fs(20), fontWeight = FontWeight.ExtraBold)
                Text("Custo estimado da compra: ${formatarMoeda(totalCusto)}", color = Color.White.copy(alpha = 0.8f), fontSize = fs(13), modifier = Modifier.padding(top = 2.dp))
            }
        }
        Text(
            "A sugestão completa o estoque até o dobro do mínimo de cada produto. O mínimo se ajusta no cadastro do produto.",
            color = c.textMuted, fontSize = fs(13), modifier = Modifier.padding(bottom = 14.dp),
        )
        if (grupos.isEmpty()) {
            Cartao { EstadoVazio("Nada para repor", "Todos os produtos estão acima do estoque mínimo.", Icons.Rounded.DoneAll) }
        } else {
            Grade(grupos, max = 2) { g ->
                Cartao {
                    Row(Modifier.padding(bottom = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                        IconeQuadrado(if (g.idFornecedor != 0) Icons.Rounded.LocalShipping else Icons.AutoMirrored.Rounded.HelpOutline, Tom.PURPLE, 44.dp, 14.dp, 22.dp)
                        Column(Modifier.weight(1f)) {
                            Text(g.fornecedor, color = c.text, fontSize = fs(16), fontWeight = FontWeight.ExtraBold, maxLines = 2)
                            SubLinha("${g.itens.size} item(ns) · ${formatarMoeda(g.custoTotal)}")
                        }
                    }
                    g.itens.forEachIndexed { i, item ->
                        LinhaLista(i) {
                            Column(Modifier.weight(1f)) {
                                TituloLinha(item.nome)
                                SubLinha("Tem ${item.atual} · mínimo ${item.minimo}")
                            }
                            Etiqueta("Comprar ${item.sugestao}", if (item.atual == 0) Tom.DANGER else Tom.WARNING, Icons.Outlined.AddCircleOutline)
                        }
                    }
                    Botao(
                        "Dar entrada", { nav.abrir(Rotas.cadastroEstoque(g.itens.first().idProduto)) },
                        Modifier.fillMaxWidth().padding(top = 10.dp), Variante.SOFT, Icons.Outlined.Archive, pequeno = true,
                    )
                }
            }
        }
    }
}

package br.com.zenestoque.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.List
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import br.com.zenestoque.data.repository.MovimentacaoLinha
import br.com.zenestoque.data.repository.ResumoMovimentacao
import br.com.zenestoque.data.repository.TipoMovimentacao
import br.com.zenestoque.ui.components.*
import br.com.zenestoque.ui.navigation.LocalApp
import br.com.zenestoque.ui.navigation.LocalNav
import br.com.zenestoque.ui.theme.Zen
import br.com.zenestoque.ui.theme.fs
import br.com.zenestoque.ui.theme.tom
import br.com.zenestoque.util.Ordem
import br.com.zenestoque.util.Pagina
import br.com.zenestoque.util.Tom
import br.com.zenestoque.util.formatarDataHora

fun iconeMovimentacao(t: TipoMovimentacao): ImageVector = when (t) {
    TipoMovimentacao.ENTRADA -> Icons.Rounded.ArrowDownward
    TipoMovimentacao.SAIDA -> Icons.Rounded.ArrowUpward
    TipoMovimentacao.AJUSTE -> Icons.Rounded.Build
    TipoMovimentacao.PERDA -> Icons.Rounded.DeleteOutline
    TipoMovimentacao.TRANSFERENCIA -> Icons.Rounded.SwapHoriz
    TipoMovimentacao.ESTORNO -> Icons.AutoMirrored.Rounded.Undo
}

// Histórico de movimentações do estoque (novo na versão 2 do banco):
// cada entrada e saída com o saldo antes/depois, quem fez e quando.
@Composable
fun MovimentacoesScreen() {
    val c = Zen.cores
    val app = LocalApp.current
    val nav = LocalNav.current
    var busca by remember { mutableStateOf("") }
    var tipo by remember { mutableStateOf<String?>(null) }
    var ordem by remember { mutableStateOf(Ordem.DESC) }
    var pagina by remember { mutableIntStateOf(1) }
    var dados by remember { mutableStateOf(Pagina<MovimentacaoLinha>(emptyList(), 0, 1, 1)) }
    var resumo by remember { mutableStateOf(ResumoMovimentacao()) }

    suspend fun carregar() {
        dados = app.movimentacoes.selectDashboard(busca, tipo, ordem, pagina)
        resumo = app.movimentacoes.resumo()
    }
    LaunchedEffect(busca, tipo, ordem, pagina) { carregar() }

    AppLayout(
        titulo = "Movimentações",
        subtitulo = "Histórico de entradas e saídas",
        onVoltar = { nav.voltar() },
        onRefresh = { carregar() },
        headerExtra = { CaixaBusca(busca, { busca = it; pagina = 1 }, "Buscar produto, local ou usuário...") },
    ) {
        Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min).padding(bottom = 12.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            StatCard(Icons.Rounded.SwapVert, "Registros", "${resumo.total}", Tom.PURPLE, Modifier.weight(1f).fillMaxHeight())
            StatCard(Icons.Rounded.ArrowDownward, "Unid. que entraram", "${resumo.entradas}", Tom.SUCCESS, Modifier.weight(1f).fillMaxHeight())
            StatCard(Icons.Rounded.ArrowUpward, "Unid. que saíram", "${resumo.saidas}", Tom.DANGER, Modifier.weight(1f).fillMaxHeight())
        }
        Row(Modifier.fillMaxWidth().padding(bottom = 12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            listOf(Triple<String?, String, ImageVector>(null, "Todas", Icons.AutoMirrored.Rounded.List), Triple("entrada", "Entradas", Icons.Rounded.ArrowDownward), Triple("saida", "Saídas", Icons.Rounded.ArrowUpward))
                .forEach { (v, t, i) ->
                    val ativo = tipo == v
                    Row(
                        Modifier.clip(RoundedCornerShape(999.dp)).background(if (ativo) c.purple else c.card)
                            .border(1.dp, if (ativo) c.purple else c.border, RoundedCornerShape(999.dp))
                            .clickable { tipo = v; pagina = 1 }.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(i, null, tint = if (ativo) Color.White else c.textSecondary, modifier = Modifier.size(15.dp))
                        Text(t, color = if (ativo) Color.White else c.textSecondary, fontSize = fs(13), fontWeight = FontWeight.Bold, modifier = Modifier.padding(start = 4.dp))
                    }
                }
            Spacer(Modifier.weight(1f))
            Row(
                Modifier.clip(RoundedCornerShape(999.dp)).background(c.purpleLight).clickable { ordem = ordem.inverter() }.padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(if (ordem == Ordem.DESC) Icons.Rounded.ArrowDownward else Icons.Rounded.ArrowUpward, "Inverter ordem", tint = c.purple, modifier = Modifier.size(16.dp))
                Text(if (ordem == Ordem.DESC) "Recentes" else "Antigas", color = c.purple, fontSize = fs(13), fontWeight = FontWeight.Bold, modifier = Modifier.padding(start = 4.dp))
            }
        }
        if (dados.itens.isEmpty()) {
            Cartao {
                EstadoVazio(
                    "Nenhuma movimentação", "Cada entrada ou saída feita na tela de Estoque aparece aqui, com quem fez e quando.", Icons.Rounded.SwapVert,
                )
            }
        } else {
            dados.itens.forEach { m ->
                val info = TipoMovimentacao.de(m.m.tipo)
                val t = c.tom(info.tom)
                Cartao(padding = 14.dp) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconeQuadrado(iconeMovimentacao(info), info.tom, 42.dp, 14.dp, 20.dp)
                        Column(Modifier.weight(1f)) {
                            TituloLinha(m.produto)
                            SubLinha("${m.armazenamento} · ${formatarDataHora(m.m.createdAt)}")
                        }
                        Text("${info.sinal}${m.m.quantidade}", color = t.cor, fontSize = fs(20), fontWeight = FontWeight.ExtraBold)
                    }
                    Row(Modifier.padding(top = 10.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Etiqueta(info.rotulo, info.tom)
                        Text(
                            buildAnnotatedString {
                                append("Saldo ${m.m.saldoAnterior} → ")
                                withStyle(SpanStyle(color = c.text, fontWeight = FontWeight.ExtraBold)) { append("${m.m.saldoAtual}") }
                            },
                            color = c.textMuted, fontSize = fs(12.5f),
                        )
                        if (m.usuario.isNotEmpty()) {
                            Row(Modifier.weight(1f), horizontalArrangement = Arrangement.End, verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Outlined.Person, null, tint = c.textMuted, modifier = Modifier.size(13.dp))
                                Text(m.usuario, color = c.textMuted, fontSize = fs(12), maxLines = 1, modifier = Modifier.padding(start = 3.dp))
                            }
                        }
                    }
                    if (m.m.observacao.isNotEmpty()) {
                        Text(m.m.observacao, color = c.textSecondary, fontSize = fs(12.5f), modifier = Modifier.padding(top = 8.dp))
                    }
                }
            }
        }
        Paginacao(dados.pagina, dados.totalPaginas, dados.total) { pagina = it }
    }
}

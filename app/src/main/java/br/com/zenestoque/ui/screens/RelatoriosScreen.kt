package br.com.zenestoque.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ReceiptLong
import androidx.compose.material.icons.automirrored.rounded.ReceiptLong
import androidx.compose.material.icons.automirrored.rounded.TrendingUp
import androidx.compose.material.icons.outlined.*
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import br.com.zenestoque.data.repository.Fatia
import br.com.zenestoque.data.repository.RelatorioGeral
import br.com.zenestoque.data.repository.ValorLocal
import br.com.zenestoque.ui.components.*
import br.com.zenestoque.ui.navigation.LocalApp
import br.com.zenestoque.ui.navigation.LocalNav
import br.com.zenestoque.ui.theme.Zen
import br.com.zenestoque.ui.theme.fs
import br.com.zenestoque.util.Tom
import br.com.zenestoque.util.exportarExcel
import br.com.zenestoque.util.exportarPDF
import br.com.zenestoque.util.formatarMoeda
import br.com.zenestoque.util.hojeISO
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

private val PERIODOS = listOf(OpcaoChip(7, "7 dias"), OpcaoChip(30, "30 dias"))

private val TIPOS_EXPORT = listOf(
    OpcaoChip("vendas", "Vendas (contador)", Icons.AutoMirrored.Outlined.ReceiptLong),
    OpcaoChip("resumo", "Resumo gerencial", Icons.Outlined.QueryStats),
    OpcaoChip("validades", "Validades", Icons.Outlined.HourglassEmpty),
)

private fun pct(n: Double?) = "${((n ?: 0.0) * 100).roundToInt()}%"

// Relatórios: faturamento por dia (gráfico de barras), indicadores,
// mais vendidos, formas de pagamento, categorias e valor parado por local.
@Composable
fun RelatoriosScreen() {
    val c = Zen.cores
    val app = LocalApp.current
    val nav = LocalNav.current
    val contexto = LocalContext.current
    val escopo = rememberCoroutineScope()
    val alerta = rememberAlerta()
    var dias by remember { mutableIntStateOf(7) }
    var r by remember { mutableStateOf<RelatorioGeral?>(null) }
    var locais by remember { mutableStateOf(listOf<ValorLocal>()) }
    var tipoExport by remember { mutableStateOf("vendas") }
    var exportando by remember { mutableStateOf(false) }

    suspend fun carregar() {
        r = app.relatorios.geral(dias)
        locais = app.relatorios.valorPorLocal()
    }
    LaunchedEffect(dias) { carregar() }

    fun exportar(excel: Boolean) = escopo.launch {
        exportando = true
        try {
            val ex = app.relatorios.montarExportacao(tipoExport, dias)
            val nome = "zenestoque-$tipoExport-${hojeISO()}"
            if (excel) {
                exportarExcel(contexto, nome, ex.titulo, ex.secoes)
                alerta.mostrar("Planilha $nome.csv pronta para compartilhar. Ela abre direto no Excel.")
            } else {
                exportarPDF(contexto, nome, ex.titulo, ex.subtitulo, ex.secoes)
                alerta.mostrar("Na janela de impressão, escolha \"Salvar como PDF\".")
            }
        } catch (e: Exception) {
            alerta.mostrar(e.message ?: "Não foi possível exportar.", erro = true)
        } finally {
            exportando = false
        }
    }

    val res = r
    val maxDia = maxOf(1.0, res?.porDia?.maxOfOrNull { it.total } ?: 0.0)
    val maxLocal = maxOf(1.0, locais.maxOfOrNull { it.valor } ?: 0.0)

    AppLayout(titulo = "Relatórios", subtitulo = "Resultados dos últimos $dias dias", onVoltar = { nav.voltar() }, onRefresh = { carregar() }) {
        Chips(PERIODOS, dias, Modifier.padding(bottom = 14.dp)) { dias = it }
        AlertBanner(alerta.atual)

        // Exportar (versão 4)
        Cartao {
            Row(Modifier.padding(bottom = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Outlined.Download, null, tint = c.purple, modifier = Modifier.size(20.dp))
                Text("Exportar relatório", color = c.text, fontSize = fs(16), fontWeight = FontWeight.ExtraBold, modifier = Modifier.padding(start = 8.dp))
            }
            Chips(TIPOS_EXPORT, tipoExport) { tipoExport = it }
            Text(
                if (tipoExport == "validades") "Posição de hoje de todos os lotes com validade." else "Últimos $dias dias.",
                color = c.textMuted, fontSize = fs(12.5f), modifier = Modifier.padding(top = 8.dp),
            )
            Row(Modifier.padding(top = 10.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Botao("Excel", { exportar(true) }, Modifier.weight(1f), Variante.SUCCESS, Icons.Outlined.GridOn, desabilitado = exportando)
                Botao("PDF", { exportar(false) }, Modifier.weight(1f), Variante.DANGER, Icons.Outlined.Description, desabilitado = exportando)
            }
        }

        val stats = listOf(
            listOf(Icons.Rounded.Payments, res?.let { formatarMoeda(it.faturamento) } ?: "—", "Faturamento", Tom.SUCCESS),
            listOf(Icons.AutoMirrored.Rounded.TrendingUp, res?.let { formatarMoeda(it.lucro) } ?: "—", "Lucro · margem ${pct(res?.margem)}", Tom.PURPLE),
            listOf(Icons.AutoMirrored.Rounded.ReceiptLong, res?.pedidos?.toString() ?: "—", "Vendas · ${res?.itensVendidos ?: 0} itens", Tom.INFO),
            listOf(Icons.Rounded.QueryStats, res?.let { formatarMoeda(it.ticketMedio) } ?: "—", "Ticket médio", Tom.WARNING),
        )
        GradeN(stats, celular = 2, tablet = 4) { s ->
            StatCard(s[0] as androidx.compose.ui.graphics.vector.ImageVector, s[2] as String, s[1] as String, s[3] as Tom, Modifier.fillMaxSize())
        }

        SectionTitle("Faturamento por dia")
        Cartao {
            if (res != null && res.faturamento == 0.0) {
                EstadoVazio("Sem vendas no período", "Assim que houver vendas, o gráfico aparece aqui.", Icons.Outlined.BarChart)
            } else {
                Row(Modifier.fillMaxWidth().height(190.dp), verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(if (dias <= 7) 6.dp else 2.dp)) {
                    res?.porDia?.forEach { d ->
                        val altura = maxOf(4.0, d.total / maxDia * 140).dp
                        Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Bottom) {
                            if (dias <= 7 && d.total > 0) {
                                Text(
                                    formatarMoeda(d.total).replace("R$ ", "").replace("R$ ", ""), color = c.textSecondary, fontSize = fs(9.5f),
                                    fontWeight = FontWeight.Bold, maxLines = 1, textAlign = TextAlign.Center, modifier = Modifier.padding(bottom = 3.dp),
                                )
                            }
                            Box(
                                Modifier.fillMaxWidth().height(altura).clip(RoundedCornerShape(topStart = 6.dp, topEnd = 6.dp))
                                    .background(if (d.total > 0) c.purple else c.border),
                            )
                            Text(d.rotulo, color = c.textMuted, fontSize = fs(if (dias <= 7) 11 else 8), maxLines = 1, modifier = Modifier.padding(top = 4.dp))
                        }
                    }
                }
            }
            if (res != null && (res.descontos > 0 || res.cancelados > 0)) {
                Column(Modifier.padding(top = 12.dp)) {
                    if (res.descontos > 0) SubLinha("Descontos dados: ${formatarMoeda(res.descontos)}")
                    if (res.cancelados > 0) SubLinha("Vendas canceladas: ${res.cancelados}")
                }
            }
        }

        val blocos: List<@Composable () -> Unit> = listOf(
            {
                Column {
                    SectionTitle("Mais vendidos")
                    Cartao {
                        if (res != null && res.maisVendidos.isEmpty()) EstadoVazio("Nada vendido ainda", icone = Icons.Outlined.EmojiEvents)
                        else res?.maisVendidos?.forEachIndexed { i, p ->
                            LinhaLista(i) {
                                Box(
                                    Modifier.padding(end = 12.dp).size(34.dp).clip(RoundedCornerShape(10.dp)).background(if (i == 0) c.warningLight else c.backgroundAlt),
                                    contentAlignment = Alignment.Center,
                                ) { Text("${i + 1}º", color = if (i == 0) c.warning else c.textSecondary, fontSize = fs(13), fontWeight = FontWeight.ExtraBold) }
                                Column(Modifier.weight(1f)) {
                                    TituloLinha(p.nome)
                                    SubLinha("${p.quantidade} unid.")
                                }
                                Text(formatarMoeda(p.total), color = c.text, fontSize = fs(14.5f), fontWeight = FontWeight.ExtraBold)
                            }
                        }
                    }
                }
            },
            { BlocoFatias("Formas de pagamento", res?.formasPagamento, Tom.SUCCESS, "Sem pagamentos no período", Icons.Outlined.CreditCard) },
            { BlocoFatias("Vendas por categoria", res?.categoriasVendidas, Tom.PURPLE, "Sem vendas no período", Icons.Outlined.Style) },
            {
                Column {
                    SectionTitle("Dinheiro parado por local (custo)")
                    Cartao {
                        locais.take(6).forEachIndexed { i, l ->
                            LinhaLista(i) {
                                Icon(Icons.Outlined.Business, null, tint = c.textMuted, modifier = Modifier.padding(end = 10.dp).size(18.dp))
                                Column(Modifier.weight(1f)) {
                                    TituloLinha(l.nome)
                                    Box(Modifier.padding(top = 6.dp)) { BarraProgresso(l.valor, maxLocal, Tom.INFO) }
                                }
                                Text(formatarMoeda(l.valor), color = c.text, fontSize = fs(14.5f), fontWeight = FontWeight.ExtraBold, modifier = Modifier.padding(start = 12.dp))
                            }
                        }
                    }
                }
            },
        )
        Grade(blocos, max = 2) { it() }
    }
}

@Composable
private fun BlocoFatias(titulo: String, fatias: List<Fatia>?, tom: Tom, vazio: String, icone: androidx.compose.ui.graphics.vector.ImageVector) {
    val c = Zen.cores
    Column {
        SectionTitle(titulo)
        Cartao {
            if (fatias != null && fatias.isEmpty()) EstadoVazio(vazio, icone = icone)
            else fatias?.forEach { f ->
                Column(Modifier.padding(bottom = 12.dp)) {
                    Row(Modifier.fillMaxWidth().padding(bottom = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text(f.nome, color = c.text, fontSize = fs(14.5f), fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                        Text("${formatarMoeda(f.total)} · ${pct(f.pct)}", color = c.textMuted, fontSize = fs(12.5f))
                    }
                    BarraProgresso(f.pct, 1.0, tom)
                }
            }
        }
    }
}

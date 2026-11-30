package br.com.zenestoque.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import br.com.zenestoque.data.repository.Contagens
import br.com.zenestoque.data.repository.Entidade
import br.com.zenestoque.data.repository.EstoqueLinha
import br.com.zenestoque.data.repository.MOTIVOS_AJUSTE
import br.com.zenestoque.ui.components.*
import br.com.zenestoque.ui.navigation.LocalApp
import br.com.zenestoque.ui.navigation.LocalNav
import br.com.zenestoque.ui.navigation.Rotas
import br.com.zenestoque.ui.navigation.rememberAlertaRota
import br.com.zenestoque.ui.theme.Zen
import br.com.zenestoque.ui.theme.fs
import br.com.zenestoque.util.Ordem
import br.com.zenestoque.util.Pagina
import br.com.zenestoque.util.Tom
import br.com.zenestoque.util.dataBRparaISO
import br.com.zenestoque.util.faixaPorDias
import br.com.zenestoque.util.formatarData
import br.com.zenestoque.util.formatarMoeda
import br.com.zenestoque.util.mascaraData
import br.com.zenestoque.util.textoDias
import br.com.zenestoque.util.validadePadrao
import kotlinx.coroutines.launch

private val ORDENAR_ESTOQUE = listOf(
    "id_estoque" to "Recentes", "produto_nome" to "Produto", "armazenamento_nome" to "Armazenamento",
    "quantidade" to "Quantidade", "data_validade" to "Validade", "id_status" to "Status",
)

private data class FiltroEstoque(val v: String?, val t: String, val i: ImageVector)

private val FILTROS = listOf(
    FiltroEstoque(null, "Todos", Icons.Outlined.Apps),
    FiltroEstoque("baixo", "Baixo", Icons.Outlined.WarningAmber),
    FiltroEstoque("vencendo", "Validade", Icons.Outlined.HourglassEmpty),
)

private const val MSG_ENTRADA = "Entrada adicionada ao estoque com sucesso!"
private const val MSG_SAIDA = "Saída registrada e venda lançada com sucesso!"

// Estoque (estoque.php): cartões com quantidade, ocupação do local,
// entrada (+) e saída (−). Cada saída registra uma venda.
// Versão 2: estoque baixo pelo mínimo do produto, filtro de validade,
// forma de pagamento na saída e atalho para o histórico.
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun EstoqueScreen(filtroInicial: String?) {
    val c = Zen.cores
    val app = LocalApp.current
    val nav = LocalNav.current
    val escopo = rememberCoroutineScope()
    val alerta = rememberAlertaRota()
    val usuario by app.sessao.usuario.collectAsState()
    val idUser = usuario?.idUser

    var busca by remember { mutableStateOf("") }
    var ordenarPor by remember { mutableStateOf("id_estoque") }
    var ordem by remember { mutableStateOf(Ordem.DESC) }
    var filtro by remember { mutableStateOf(filtroInicial) }
    var contagens by remember { mutableStateOf(Contagens()) }
    var pagina by remember { mutableIntStateOf(1) }
    var dados by remember { mutableStateOf(Pagina<EstoqueLinha>(emptyList(), 0, 1, 1)) }
    var periodos by remember { mutableStateOf(listOf<Pair<Int, String>>()) }
    var locais by remember { mutableStateOf(listOf<Pair<Int, String>>()) }
    var formas by remember { mutableStateOf(listOf<Pair<Int, String>>()) }

    var entrada by remember { mutableStateOf<EstoqueLinha?>(null) }
    var saida by remember { mutableStateOf<EstoqueLinha?>(null) }
    var transferir by remember { mutableStateOf<EstoqueLinha?>(null) }
    var ajustar by remember { mutableStateOf<EstoqueLinha?>(null) }
    var quantidade by remember { mutableStateOf("1") }
    var idPeriodo by remember { mutableStateOf<Int?>(null) }
    var idFormaPagamento by remember { mutableStateOf<Int?>(null) }
    var observacao by remember { mutableStateOf("") }
    var validadeEntrada by remember { mutableStateOf("") }
    var destino by remember { mutableStateOf<Int?>(null) }
    var contada by remember { mutableStateOf("0") }
    var motivo by remember { mutableStateOf("contagem") }

    suspend fun carregar() {
        dados = app.estoque.selectDashboard(busca, ordenarPor, ordem, pagina, filtro)
        contagens = app.estoque.contagens()
    }
    LaunchedEffect(busca, ordenarPor, ordem, pagina, filtro) { carregar() }
    LaunchedEffect(Unit) {
        periodos = app.cadastros.listar(Entidade.PERIODO).map { it.id to it.nome }
        locais = app.cadastros.listar(Entidade.ARMAZENAMENTO).map { it.id to if (it["local"].isNotEmpty()) "${it.nome} · ${it["local"]}" else it.nome }
        formas = app.cadastros.listar(Entidade.FORMA_PAGAMENTO).map { it.id to it.nome }
    }

    fun fecharModais() {
        entrada = null; saida = null; transferir = null; ajustar = null
        quantidade = "1"; idPeriodo = null; idFormaPagamento = null; observacao = ""
        validadeEntrada = ""; destino = null; motivo = "contagem"
    }

    // Executa a operação, fecha o modal, mostra a mensagem e recarrega
    fun operar(sucesso: String, prefixoErro: String = "", bloco: suspend () -> Unit) = escopo.launch {
        try {
            bloco()
            fecharModais()
            alerta.mostrar(sucesso)
            carregar()
        } catch (e: Exception) {
            fecharModais()
            alerta.mostrar("$prefixoErro${e.message ?: ""}".trim(), erro = true)
        }
    }

    fun confirmarEntrada() {
        val alvo = entrada ?: return
        operar(MSG_ENTRADA, "Ocorreu um erro na operação. ") {
            // Perecível com validade diferente do lote = lote novo no mesmo local
            val iso = dataBRparaISO(validadeEntrada)
            if (alvo.validadeDias != null && iso != null && iso != alvo.e.dataValidade) {
                app.estoque.salvar(alvo.e.idProduto, alvo.e.idArmazenamento, quantidade, dataValidade = iso, idUser = idUser, observacao = observacao)
            } else {
                app.estoque.adicionarQuantidade(alvo.e.idEstoque, quantidade, idUser, observacao)
            }
        }
    }

    fun confirmarSaida() {
        val alvo = saida ?: return
        operar(MSG_SAIDA, "Ocorreu um erro na operação. ") {
            app.estoque.removerQuantidade(alvo.e.idEstoque, quantidade, idPeriodo, idFormaPagamento, usuario, observacao)
        }
    }

    val qtd = quantidade.toIntOrNull() ?: 0
    val alvo = entrada ?: saida
    val novoSaldo = alvo?.let { it.e.quantidade + if (entrada != null) qtd else -qtd } ?: 0

    @Composable
    fun Resumo(item: EstoqueLinha, rotuloB: String = "Depois", valorB: String = "$novoSaldo", corB: Color = if (novoSaldo < 0) c.danger else c.purple) {
        Column(Modifier.fillMaxWidth().padding(bottom = 14.dp).clip(RoundedCornerShape(16.dp)).background(c.backgroundAlt).padding(14.dp)) {
            Text(item.produtoNome, color = c.text, fontSize = fs(16), fontWeight = FontWeight.ExtraBold)
            Row(Modifier.padding(top = 2.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Outlined.LocationOn, null, tint = c.textMuted, modifier = Modifier.size(14.dp))
                Text(item.armazenamentoNome, color = c.textMuted, fontSize = fs(13), modifier = Modifier.padding(start = 4.dp))
            }
            Box(Modifier.padding(top = 10.dp)) { Saldos("Atual", "${item.e.quantidade}", rotuloB, valorB, corB) }
        }
    }

    AppLayout(
        titulo = "Estoque",
        subtitulo = "${dados.total} registro(s) ${when (filtro) { "baixo" -> "abaixo do mínimo"; "vencendo" -> "vencendo em breve"; else -> "no estoque" }}",
        onRefresh = { carregar() },
        direita = {
            Box(
                Modifier.padding(start = 8.dp).size(42.dp).clip(RoundedCornerShape(14.dp)).background(Color.White.copy(alpha = 0.16f))
                    .clickable { nav.abrir(Rotas.MOVIMENTACOES) },
                contentAlignment = Alignment.Center,
            ) { Icon(Icons.Outlined.History, "Histórico de movimentações", tint = Color.White, modifier = Modifier.size(22.dp)) }
        },
        headerExtra = { CaixaBusca(busca, { busca = it; pagina = 1 }, "Buscar produto ou armazenamento...") },
    ) {
        // Filtro rápido
        Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(c.card).padding(4.dp), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            FILTROS.forEach { op ->
                val ativo = filtro == op.v
                val n = when (op.v) { "baixo" -> contagens.baixo; "vencendo" -> contagens.vencendo; else -> contagens.todos }
                Row(
                    Modifier.weight(1f).clip(RoundedCornerShape(12.dp)).background(if (ativo) c.purple else Color.Transparent)
                        .clickable { filtro = op.v; pagina = 1 }.padding(vertical = 9.dp),
                    horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(op.i, null, tint = if (ativo) Color.White else c.textSecondary, modifier = Modifier.size(16.dp))
                    Text(op.t, color = if (ativo) Color.White else c.textSecondary, fontSize = fs(13), fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 4.dp))
                    Box(Modifier.clip(RoundedCornerShape(999.dp)).background(if (ativo) Color.White else c.backgroundAlt).padding(horizontal = 6.dp, vertical = 1.dp)) {
                        Text("$n", color = if (ativo) c.purple else c.textSecondary, fontSize = fs(11), fontWeight = FontWeight.ExtraBold)
                    }
                }
            }
        }
        BarraOrdenacao(ORDENAR_ESTOQUE, ordenarPor, { ordenarPor = it; pagina = 1 }, ordem, { ordem = ordem.inverter() })
        Spacer(Modifier.height(12.dp))
        AlertBanner(alerta.atual)
        if (dados.itens.isEmpty()) {
            Cartao { EstadoVazio("Nenhum estoque encontrado", "Tente pesquisar outro item ou limpar os filtros.", Icons.Outlined.Inventory2) }
        } else {
            Grade(dados.itens, max = 2) { e ->
                val baixo = e.baixo
                val faixa = faixaPorDias(e.diasParaVencer)
                Cartao {
                    Row(verticalAlignment = Alignment.Top) {
                        Column(
                            Modifier.padding(end = 12.dp).size(64.dp).clip(RoundedCornerShape(18.dp)).background(if (baixo) c.warningLight else c.purpleLight),
                            horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center,
                        ) {
                            Text("${e.e.quantidade}", color = if (baixo) c.warning else c.purple, fontSize = fs(22), fontWeight = FontWeight.ExtraBold)
                            Text("unid.", color = if (baixo) c.warning else c.purple, fontSize = fs(11), fontWeight = FontWeight.SemiBold)
                        }
                        Column(Modifier.weight(1f)) {
                            Text(e.produtoNome, color = c.text, fontSize = fs(16), fontWeight = FontWeight.ExtraBold, maxLines = 2)
                            Row(Modifier.padding(top = 3.dp), verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Outlined.LocationOn, null, tint = c.textMuted, modifier = Modifier.size(14.dp))
                                Text(
                                    e.armazenamentoNome + if (e.armazenamentoLocal.isNotEmpty()) " · ${e.armazenamentoLocal}" else "",
                                    color = c.textMuted, fontSize = fs(13), maxLines = 1, modifier = Modifier.padding(start = 3.dp),
                                )
                            }
                            FlowRow(Modifier.padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Etiqueta("#${e.e.idEstoque}", Tom.NEUTRAL)
                                if (e.statusNome.isNotEmpty()) Etiqueta(e.statusNome, Tom.SUCCESS, Icons.Rounded.CheckCircle)
                                if (baixo) Etiqueta("Total ${e.totalProduto} · mín. ${e.estoqueMinimo}", Tom.WARNING, Icons.Rounded.Warning)
                                if (faixa != null) Etiqueta(textoDias(e.diasParaVencer), faixa.tom, Icons.Outlined.HourglassEmpty)
                            }
                        }
                    }
                    if (e.e.lote.isNotEmpty() || e.e.dataValidade != null) {
                        Row(
                            Modifier.fillMaxWidth().padding(top = 12.dp).clip(RoundedCornerShape(12.dp)).background(c.backgroundAlt).padding(horizontal = 12.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            if (e.e.lote.isNotEmpty()) TextoForte("Lote ", e.e.lote)
                            if (e.e.dataValidade != null) TextoForte("Validade ", formatarData(e.e.dataValidade))
                        }
                    }
                    if (e.capacidade > 0) {
                        Column(Modifier.padding(top = 12.dp)) {
                            Row(Modifier.fillMaxWidth().padding(bottom = 6.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("Ocupação do local", color = c.textMuted, fontSize = fs(12), fontWeight = FontWeight.SemiBold)
                                Text("${e.e.quantidade}/${e.capacidade}", color = c.textMuted, fontSize = fs(12), fontWeight = FontWeight.SemiBold)
                            }
                            BarraProgresso(e.e.quantidade.toDouble(), e.capacidade.toDouble(), Tom.PURPLE)
                        }
                    }
                    Row(Modifier.padding(top = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                        Botao(
                            "Entrada", {
                                entrada = e
                                validadeEntrada = e.validadeDias?.let { formatarData(validadePadrao(it)) } ?: ""
                            }, Modifier.weight(1f), Variante.SOFT, Icons.Outlined.AddCircleOutline, pequeno = true,
                            corFundo = c.successLight, corTexto = c.success,
                        )
                        Spacer(Modifier.width(10.dp))
                        Botao(
                            "Saída", { saida = e }, Modifier.weight(1f), Variante.SOFT, Icons.Outlined.RemoveCircleOutline, pequeno = true,
                            corFundo = c.dangerLight, corTexto = c.danger,
                        )
                        Spacer(Modifier.width(8.dp))
                        IconeBotao(Icons.Rounded.SwapHoriz, Tom.INFO, "Transferir ${e.produtoNome}") { quantidade = "1"; transferir = e }
                        Spacer(Modifier.width(8.dp))
                        IconeBotao(Icons.Outlined.Build, Tom.WARNING, "Ajustar ${e.produtoNome}") { contada = "${e.e.quantidade}"; ajustar = e }
                    }
                }
            }
        }
        Paginacao(dados.pagina, dados.totalPaginas, dados.total) { pagina = it }
    }

    // Entrada
    ModalDialogo(
        aberto = entrada != null, onFechar = { fecharModais() }, titulo = "Adicionar estoque", subtitulo = "Registre a entrada de mercadoria",
        icone = Icons.Rounded.AddCircle, tom = Tom.SUCCESS,
        rodape = {
            Botao("Cancelar", { fecharModais() }, Modifier.weight(1f), Variante.SECONDARY)
            Botao("Adicionar", { confirmarEntrada() }, Modifier.weight(1f), Variante.SUCCESS, Icons.Rounded.Check)
        },
    ) {
        entrada?.let { Resumo(it) }
        GrupoCampo("Quantidade para adicionar") { Stepper(quantidade, { quantidade = it }, 1) }
        entrada?.validadeDias?.let { dias ->
            GrupoCampo("Validade desta entrada", dica = "Prazo padrão do produto: $dias dia(s). Data diferente da do lote atual cria um lote novo.") {
                Campo(validadeEntrada, { validadeEntrada = mascaraData(it) }, placeholder = "dd/mm/aaaa", icone = Icons.Outlined.CalendarToday, teclado = KeyboardType.Number)
            }
        }
        GrupoCampo("Observação") {
            Campo(observacao, { observacao = it }, placeholder = "Ex.: nota fiscal 1234 (opcional)", icone = Icons.Outlined.ChatBubbleOutline)
        }
    }

    // Saída
    ModalDialogo(
        aberto = saida != null, onFechar = { fecharModais() }, titulo = "Remover estoque", subtitulo = "A saída é registrada como venda",
        icone = Icons.Rounded.RemoveCircle, tom = Tom.DANGER,
        rodape = {
            Botao("Cancelar", { fecharModais() }, Modifier.weight(1f), Variante.SECONDARY)
            Botao("Remover", { confirmarSaida() }, Modifier.weight(1f), Variante.DANGER, Icons.Rounded.Check)
        },
    ) {
        saida?.let { Resumo(it) }
        GrupoCampo("Quantidade para remover") { Stepper(quantidade, { quantidade = it }, 1) }
        GrupoCampo("Período da venda") { Select(idPeriodo, periodos, "Selecione o período", Icons.Outlined.Schedule) { idPeriodo = it } }
        GrupoCampo("Forma de pagamento") { Select(idFormaPagamento, formas, "Selecione a forma de pagamento", Icons.Outlined.CreditCard) { idFormaPagamento = it } }
        saida?.let { s ->
            Row(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(c.purpleLight).padding(14.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("Valor da venda", color = c.textSecondary, fontSize = fs(14), fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                Text(formatarMoeda(qtd * s.preco), color = c.purple, fontSize = fs(20), fontWeight = FontWeight.ExtraBold)
            }
        }
    }

    // Transferência entre locais
    ModalDialogo(
        aberto = transferir != null, onFechar = { fecharModais() }, titulo = "Transferir entre locais", subtitulo = "Move a mercadoria sem gerar venda",
        icone = Icons.Rounded.SwapHoriz, tom = Tom.INFO,
        rodape = {
            Botao("Cancelar", { fecharModais() }, Modifier.weight(1f), Variante.SECONDARY)
            Botao("Transferir", {
                val t = transferir
                if (t != null) operar("Transferência registrada com sucesso!") { app.estoque.transferir(t.e.idEstoque, destino, quantidade, idUser) }
            }, Modifier.weight(1f), icone = Icons.Rounded.Check)
        },
    ) {
        transferir?.let { t ->
            Resumo(t, "Depois", "${t.e.quantidade - qtd}", if (t.e.quantidade - qtd < 0) c.danger else c.purple)
        }
        GrupoCampo("Quantidade") { Stepper(quantidade, { quantidade = it }, 1) }
        GrupoCampo("Destino") {
            Select(destino, locais.filter { it.first != transferir?.e?.idArmazenamento }, "Selecione o local de destino", Icons.Outlined.Business) { destino = it }
        }
    }

    // Ajuste / perda
    ModalDialogo(
        aberto = ajustar != null, onFechar = { fecharModais() }, titulo = "Ajustar estoque", subtitulo = "Contagem física, perdas e avarias",
        icone = Icons.Rounded.Build, tom = Tom.WARNING,
        rodape = {
            Botao("Cancelar", { fecharModais() }, Modifier.weight(1f), Variante.SECONDARY)
            Botao("Salvar", {
                val a = ajustar
                if (a != null) operar("Ajuste registrado no histórico!") { app.estoque.ajustar(a.e.idEstoque, contada, motivo, idUser) }
            }, Modifier.weight(1f), icone = Icons.Rounded.Check)
        },
    ) {
        ajustar?.let { a ->
            val dif = (contada.toIntOrNull() ?: 0) - a.e.quantidade
            Column(Modifier.fillMaxWidth().padding(bottom = 14.dp).clip(RoundedCornerShape(16.dp)).background(c.backgroundAlt).padding(14.dp)) {
                Text(a.produtoNome, color = c.text, fontSize = fs(16), fontWeight = FontWeight.ExtraBold, modifier = Modifier.padding(bottom = 10.dp))
                Saldos("No sistema", "${a.e.quantidade}", "Diferença", (if (dif > 0) "+" else "") + dif, if (dif < 0) c.danger else c.success)
            }
        }
        GrupoCampo("Quantidade real (contada)") { Stepper(contada, { contada = it }, 0) }
        GrupoCampo("Motivo") { Chips(MOTIVOS_AJUSTE.map { OpcaoChip(it.valor, it.rotulo) }, motivo) { motivo = it } }
    }
}

@Composable
private fun TextoForte(rotulo: String, valor: String) {
    val c = Zen.cores
    Text(
        buildAnnotatedString {
            append(rotulo)
            withStyle(SpanStyle(color = c.text, fontWeight = FontWeight.ExtraBold)) { append(valor) }
        },
        color = c.textMuted, fontSize = fs(12.5f),
    )
}

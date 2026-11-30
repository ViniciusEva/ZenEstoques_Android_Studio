package br.com.zenestoque.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.Icon
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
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
import br.com.zenestoque.data.local.Configuracao
import br.com.zenestoque.data.repository.LoteValidade
import br.com.zenestoque.data.repository.ehAdmin
import br.com.zenestoque.ui.components.*
import br.com.zenestoque.ui.navigation.LocalApp
import br.com.zenestoque.ui.navigation.LocalNav
import br.com.zenestoque.ui.navigation.Rotas
import br.com.zenestoque.ui.theme.Zen
import br.com.zenestoque.ui.theme.fs
import br.com.zenestoque.ui.theme.tom
import br.com.zenestoque.util.Faixa
import br.com.zenestoque.util.Tom
import br.com.zenestoque.util.formatarData
import br.com.zenestoque.util.formatarMoeda
import br.com.zenestoque.util.textoDias
import kotlinx.coroutines.launch

private val OPCOES_PCT = listOf(0, 10, 15, 20, 25, 30, 40, 50)

fun iconeFaixa(f: Faixa): ImageVector = when (f) {
    Faixa.VENCIDO -> Icons.Rounded.Cancel
    Faixa.VERMELHO -> Icons.Rounded.Error
    Faixa.AMARELO -> Icons.Rounded.Schedule
    Faixa.VERDE -> Icons.Rounded.CheckCircle
}

private data class Aviso(val faixa: Faixa, val titulo: String, val texto: String)

// Validades (versão 4): central de avisos de vencimento dentro do app.
// Verde: mais de 7 dias · Amarelo: 3 a 7 dias · Vermelho: até 2 dias.
// Lotes perto de vencer entram sozinhos na promoção automática; lotes
// vencidos não podem ser vendidos e têm o botão de baixa como perda.
@Composable
fun ValidadesScreen(faixaInicial: String?) {
    val c = Zen.cores
    val app = LocalApp.current
    val nav = LocalNav.current
    val escopo = rememberCoroutineScope()
    val alerta = rememberAlerta()
    val usuario by app.sessao.usuario.collectAsState()
    val admin = ehAdmin(usuario)
    var lotes by remember { mutableStateOf(listOf<LoteValidade>()) }
    var cfg by remember { mutableStateOf<Configuracao?>(null) }
    var filtro by remember { mutableStateOf(Faixa.entries.firstOrNull { it.name == faixaInicial }) }
    var busca by remember { mutableStateOf("") }
    var baixa by remember { mutableStateOf<LoteValidade?>(null) }

    suspend fun carregar() {
        lotes = app.validades.lotes()
        cfg = app.configuracao.get()
    }
    LaunchedEffect(Unit) { carregar() }

    val resumo = remember(lotes) { app.validades.resumo(lotes) }
    val termo = busca.trim().lowercase()
    val visiveis = lotes.filter {
        (filtro == null || it.faixa == filtro) &&
            (termo.isEmpty() || "${it.linha.produtoNome} ${it.linha.armazenamentoNome} ${it.linha.e.lote}".lowercase().contains(termo))
    }

    fun confirmarBaixa() {
        val b = baixa ?: return
        escopo.launch {
            try {
                app.estoque.baixarVencido(b.linha.e.idEstoque, usuario?.idUser)
                alerta.mostrar("${b.linha.e.quantidade} unid. de ${b.linha.produtoNome} baixadas como perda (vencido).")
                baixa = null
                carregar()
            } catch (e: Exception) {
                baixa = null
                alerta.mostrar(e.message ?: "Erro", erro = true)
            }
        }
    }

    fun salvarPromo(novo: Configuracao) = escopo.launch {
        try {
            cfg = app.configuracao.salvarPromocao(usuario, novo.promoAtiva, novo.promoAmarelo, novo.promoVermelho)
            lotes = app.validades.lotes()
        } catch (e: Exception) {
            alerta.mostrar(e.message ?: "Erro", erro = true)
        }
    }

    val conf = cfg
    val avisos = buildList {
        val l = resumo.lotes
        if ((l[Faixa.VENCIDO] ?: 0) > 0) add(
            Aviso(
                Faixa.VENCIDO, "${l[Faixa.VENCIDO]} lote(s) vencido(s)",
                "${resumo.unidades[Faixa.VENCIDO]} unid. bloqueadas para venda · ${formatarMoeda(resumo.custo[Faixa.VENCIDO])} de custo. Dê baixa como perda.",
            ),
        )
        if ((l[Faixa.VERMELHO] ?: 0) > 0) add(
            Aviso(
                Faixa.VERMELHO, "${l[Faixa.VERMELHO]} lote(s) vencem em até 2 dias",
                if (conf?.promoAtiva == true) "Já estão com ${conf.promoVermelho}% de desconto no caixa. Coloque na vitrine ou em destaque."
                else "Promoção automática desligada. Considere um desconto para vender logo.",
            ),
        )
        if ((l[Faixa.AMARELO] ?: 0) > 0) add(
            Aviso(
                Faixa.AMARELO, "${l[Faixa.AMARELO]} lote(s) vencem de 3 a 7 dias",
                if (conf?.promoAtiva == true) "Promoção automática de ${conf.promoAmarelo}% no caixa." else "Fique de olho nestes lotes.",
            ),
        )
    }

    AppLayout(
        titulo = "Validades",
        subtitulo = "${lotes.size} lote(s) com validade · ${resumo.emPromocao} em promoção",
        onVoltar = { nav.voltar() },
        onRefresh = { carregar() },
        headerExtra = { CaixaBusca(busca, { busca = it }, "Buscar produto, local ou lote") },
    ) {
        AlertBanner(alerta.atual)
        // Avisos (no lugar de notificação pop-up)
        SectionTitle("Avisos")
        if (avisos.isEmpty()) {
            Cartao { EstadoVazio("Nenhum aviso", "Nenhum lote vencido ou vencendo nos próximos 7 dias.", Icons.Rounded.DoneAll) }
        } else {
            Grade(avisos, max = 3) { a ->
                val t = c.tom(a.faixa.tom)
                Row(
                    Modifier.padding(bottom = 10.dp).fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(t.fundo)
                        .border(1.dp, t.cor, RoundedCornerShape(16.dp)).clickable { filtro = a.faixa }.padding(14.dp),
                ) {
                    Icon(iconeFaixa(a.faixa), null, tint = t.cor, modifier = Modifier.size(24.dp))
                    Column(Modifier.weight(1f).padding(start = 10.dp)) {
                        Text(a.titulo, color = t.cor, fontSize = fs(14.5f), fontWeight = FontWeight.ExtraBold)
                        Text(a.texto, color = c.textSecondary, fontSize = fs(12.5f), modifier = Modifier.padding(top = 3.dp))
                    }
                }
            }
        }

        // Faixas de cor (também servem de filtro)
        GradeN(Faixa.entries, celular = 2, tablet = 4) { f ->
            val t = c.tom(f.tom)
            val ativo = filtro == f
            val verm = f == Faixa.VENCIDO && (resumo.lotes[Faixa.VENCIDO] ?: 0) > 0
            Column(
                Modifier.fillMaxSize().clip(RoundedCornerShape(16.dp)).background(if (verm) c.dangerLight else c.card)
                    .border(2.dp, if (ativo) t.cor else Color.Transparent, RoundedCornerShape(16.dp))
                    .clickable { filtro = if (ativo) null else f }.padding(14.dp),
            ) {
                Box(Modifier.size(10.dp).clip(CircleShape).background(t.cor))
                Text("${resumo.lotes[f] ?: 0}", color = c.text, fontSize = fs(24), fontWeight = FontWeight.ExtraBold, modifier = Modifier.padding(top = 6.dp))
                Text(f.titulo, color = c.text, fontSize = fs(13), fontWeight = FontWeight.Bold)
                Text("${resumo.unidades[f] ?: 0} unid.", color = c.textMuted, fontSize = fs(12))
            }
        }
        filtro?.let { f ->
            Row(Modifier.clickable { filtro = null }.padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.Cancel, null, tint = c.purple, modifier = Modifier.size(16.dp))
                Text("Mostrando: ${f.titulo} · ver todos", color = c.purple, fontSize = fs(13), fontWeight = FontWeight.Bold, modifier = Modifier.padding(start = 6.dp))
            }
        }

        // Lotes
        SectionTitle("Lotes por vencimento")
        if (visiveis.isEmpty()) {
            Cartao {
                EstadoVazio(
                    "Nenhum lote", "Nenhum lote nesta faixa. As validades aparecem aqui quando você dá entrada no estoque.", Icons.Outlined.HourglassEmpty,
                )
            }
        } else {
            Grade(visiveis, max = 2) { l ->
                val f = l.faixa
                val t = c.tom(f.tom)
                Row(Modifier.padding(bottom = 10.dp).fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(c.card).height(IntrinsicSize.Min)) {
                    Box(Modifier.width(5.dp).fillMaxHeight().background(t.cor))
                    Column(Modifier.weight(1f).padding(14.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                TituloLinha(l.linha.produtoNome)
                                SubLinha(l.linha.armazenamentoNome + if (l.linha.e.lote.isNotEmpty()) " · ${l.linha.e.lote}" else "")
                            }
                            Column(
                                Modifier.clip(RoundedCornerShape(12.dp)).background(t.fundo).padding(horizontal = 10.dp, vertical = 4.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                            ) {
                                Text("${l.linha.e.quantidade}", color = t.cor, fontSize = fs(18), fontWeight = FontWeight.ExtraBold)
                                Text("unid.", color = t.cor, fontSize = fs(10.5f))
                            }
                        }
                        @OptIn(ExperimentalLayoutApi::class)
                        FlowRow(Modifier.padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Etiqueta(textoDias(l.linha.diasParaVencer), f.tom, iconeFaixa(f))
                            Etiqueta(formatarData(l.linha.e.dataValidade), Tom.NEUTRAL, Icons.Outlined.CalendarToday)
                            if (l.promocaoPct > 0) Etiqueta("−${l.promocaoPct}% · ${formatarMoeda(l.precoPromocional)}", Tom.SUCCESS, Icons.Rounded.Sell)
                        }
                        when (f) {
                            Faixa.VENCIDO -> Botao(
                                "Dar baixa (perda)", { baixa = l }, Modifier.padding(top = 10.dp), Variante.DANGER, Icons.Outlined.Delete, pequeno = true,
                            )
                            Faixa.VERDE -> {}
                            else -> Botao(
                                "Vender agora", { nav.irPara(Rotas.VENDER) }, Modifier.padding(top = 10.dp), Variante.SOFT, Icons.Outlined.ShoppingCart, pequeno = true,
                            )
                        }
                    }
                }
            }
        }

        // Promoção automática
        SectionTitle("Promoção automática")
        Cartao {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconeQuadrado(Icons.Rounded.Sell, Tom.SUCCESS, 40.dp, iconeTam = 20.dp, fim = 0.dp)
                Column(Modifier.weight(1f).padding(horizontal = 12.dp)) {
                    Text("Desconto por validade no caixa", color = c.text, fontSize = fs(15), fontWeight = FontWeight.ExtraBold)
                    SubLinha("O preço nunca fica abaixo do custo.")
                }
                Switch(
                    checked = conf?.promoAtiva == true,
                    enabled = admin && conf != null,
                    onCheckedChange = { v -> conf?.let { salvarPromo(it.copy(promoAtiva = v)) } },
                    colors = SwitchDefaults.colors(checkedTrackColor = c.success, checkedThumbColor = Color.White, uncheckedTrackColor = c.border, uncheckedThumbColor = Color.White),
                )
            }
            if (conf?.promoAtiva == true) {
                listOf(Triple(true, "Até 2 dias", Tom.DANGER), Triple(false, "3 a 7 dias", Tom.WARNING)).forEach { (vermelho, rotulo, tm) ->
                    val atual = if (vermelho) conf.promoVermelho else conf.promoAmarelo
                    val cor = c.tom(tm).cor
                    Column(Modifier.padding(top = 14.dp)) {
                        Text(
                            buildAnnotatedString {
                                withStyle(SpanStyle(color = cor)) { append("●") }
                                append(" $rotulo: $atual% de desconto")
                            },
                            color = c.text, fontSize = fs(14), fontWeight = FontWeight.Bold,
                        )
                        if (admin) {
                            @OptIn(ExperimentalLayoutApi::class)
                            FlowRow(Modifier.padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                OPCOES_PCT.forEach { v ->
                                    val sel = atual == v
                                    Box(
                                        Modifier.clip(RoundedCornerShape(999.dp)).background(if (sel) cor else c.card)
                                            .border(1.dp, if (sel) cor else c.border, RoundedCornerShape(999.dp))
                                            .clickable { salvarPromo(if (vermelho) conf.copy(promoVermelho = v) else conf.copy(promoAmarelo = v)) }
                                            .padding(horizontal = 12.dp, vertical = 6.dp),
                                    ) { Text("$v%", color = if (sel) Color.White else c.textSecondary, fontSize = fs(13), fontWeight = FontWeight.Bold) }
                                }
                            }
                        }
                    }
                }
            }
            if (!admin) SubLinha("Só o administrador altera a promoção.", Modifier.padding(top = 10.dp))
        }
    }

    val b = baixa
    ModalExcluir(
        aberto = b != null,
        onFechar = { baixa = null },
        onConfirmar = { confirmarBaixa() },
        titulo = "Baixa de vencido",
        pergunta = "Zerar este lote e registrar como perda?",
        rotulo = "Lote",
        nome = b?.let { "${it.linha.produtoNome} · ${it.linha.e.quantidade} unid. · venceu ${formatarData(it.linha.e.dataValidade)}" } ?: "",
        botao = "Dar baixa",
    )
}

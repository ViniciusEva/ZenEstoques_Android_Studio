package br.com.zenestoque.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import br.com.zenestoque.data.local.Produto
import br.com.zenestoque.data.repository.Entidade
import br.com.zenestoque.data.repository.ResultadoEntrada
import br.com.zenestoque.ui.components.*
import br.com.zenestoque.ui.navigation.LocalApp
import br.com.zenestoque.ui.navigation.LocalNav
import br.com.zenestoque.ui.navigation.Rotas
import br.com.zenestoque.ui.theme.Zen
import br.com.zenestoque.ui.theme.fs
import br.com.zenestoque.util.ErroRegra
import br.com.zenestoque.util.dataBRparaISO
import br.com.zenestoque.util.dataBRparaISOouNull
import br.com.zenestoque.util.formatarData
import br.com.zenestoque.util.formatarMoeda
import br.com.zenestoque.util.mascaraData
import br.com.zenestoque.util.validadePadrao
import kotlinx.coroutines.launch

private data class Atual(val quantidade: Int, val novoLote: Boolean, val totalLocal: Int)

// Mensagens que a tela Estoque mostra depois da entrada
fun mensagemEntrada(r: ResultadoEntrada) = when (r) {
    ResultadoEntrada.SUCESSO -> "Estoque cadastrado com sucesso!"
    ResultadoEntrada.ENTRADA -> "Entrada adicionada ao estoque com sucesso!"
}

// Adicionar produto ao estoque (cadastro_estoque.php): escolhe o local e a
// quantidade. Se o produto já estiver no local, a quantidade é somada.
@Composable
fun CadastroEstoqueScreen(fixo: Int?) {
    val c = Zen.cores
    val app = LocalApp.current
    val nav = LocalNav.current
    val escopo = rememberCoroutineScope()
    val alerta = rememberAlerta()
    val usuario by app.sessao.usuario.collectAsState()
    // Vindo de um produto já chega escolhido; pelo atalho "Entrada" da tela
    // Início o usuário escolhe o produto aqui mesmo.
    var idProduto by remember { mutableStateOf(fixo) }
    var produtos by remember { mutableStateOf(listOf<Pair<Int, String>>()) }
    var produto by remember { mutableStateOf<Produto?>(null) }
    var locais by remember { mutableStateOf(listOf<Pair<Int, String>>()) }
    var idArmazenamento by remember { mutableStateOf<Int?>(null) }
    var quantidade by remember { mutableStateOf("1") }
    var atual by remember { mutableStateOf<Atual?>(null) }
    var salvando by remember { mutableStateOf(false) }
    var lote by remember { mutableStateOf("") }
    var validade by remember { mutableStateOf("") }

    LaunchedEffect(idProduto) {
        produto = idProduto?.let { app.produtos.selectById(it) }
        if (fixo == null && produtos.isEmpty()) produtos = app.produtos.selectTodos().map { it.p.idProduto to it.p.nome }
        locais = app.cadastros.listar(Entidade.ARMAZENAMENTO).map { it.id to if (it["local"].isNotEmpty()) "${it.nome} · ${it["local"]}" else it.nome }
        // Versão 4: perecível já vem com a validade padrão (hoje + prazo do produto)
        validade = produto?.validadeDias?.let { formatarData(validadePadrao(it)) } ?: ""
    }

    // Mostra quanto já existe desse produto no local escolhido
    LaunchedEffect(idProduto, idArmazenamento, validade) {
        val ip = idProduto
        val ia = idArmazenamento
        if (ip == null || ia == null) {
            atual = null
            return@LaunchedEffect
        }
        val iso = dataBRparaISOouNull(validade) ?: if (validade.isNotEmpty()) "invalida" else null
        val r = app.estoque.buscarLote(ip, ia, iso)
        atual = Atual(r.lote?.quantidade ?: 0, r.lote == null && r.totalLocal > 0, r.totalLocal)
    }

    fun salvar() = escopo.launch {
        salvando = true
        try {
            if (idProduto == null) throw ErroRegra("Selecione o produto.")
            val r = app.estoque.salvar(
                idProduto, idArmazenamento, quantidade, lote, dataBRparaISO(validade), usuario?.idUser,
            )
            nav.redirecionar(Rotas.ESTOQUE, mensagemEntrada(r))
        } catch (e: Exception) {
            alerta.mostrar(e.message ?: "Ocorreu um erro na operação.", erro = true)
            salvando = false
        }
    }

    val qtd = quantidade.toIntOrNull() ?: 0
    AppLayout(titulo = "Adicionar ao Estoque", subtitulo = "Entrada de produto", onVoltar = { nav.voltar() }) {
        AlertBanner(alerta.atual)
        if (fixo == null) {
            Cartao {
                GrupoCampo("Produto *") { Select(idProduto, produtos, "Selecione o produto", Icons.Outlined.Sell) { idProduto = it } }
            }
        }
        produto?.let { p ->
            Cartao {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.padding(end = 12.dp).size(52.dp).clip(RoundedCornerShape(16.dp)).background(c.purpleLight), contentAlignment = Alignment.Center) {
                        Icon(Icons.Rounded.Inventory2, null, tint = c.purple, modifier = Modifier.size(26.dp))
                    }
                    Column(Modifier.weight(1f)) {
                        Text("Produto", color = c.textMuted, fontSize = fs(12), fontWeight = FontWeight.SemiBold)
                        Text(p.nome, color = c.text, fontSize = fs(17), fontWeight = FontWeight.ExtraBold, maxLines = 2)
                    }
                    Text(formatarMoeda(p.preco), color = c.purple, fontSize = fs(16), fontWeight = FontWeight.ExtraBold)
                }
            }
        }
        Cartao {
            GrupoCampo("Armazenamento *") { Select(idArmazenamento, locais, "Selecione o armazenamento", Icons.Outlined.Business) { idArmazenamento = it } }
            GrupoCampo("Quantidade *") { Stepper(quantidade, { quantidade = it }, 1) }
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Box(Modifier.weight(1f)) {
                    GrupoCampo("Lote") { Campo(lote, { lote = it }, placeholder = "Opcional", icone = Icons.Outlined.QrCode) }
                }
                Box(Modifier.weight(1f)) {
                    GrupoCampo("Validade", dica = produto?.validadeDias?.let { "Padrão: $it dia(s)" }) {
                        Campo(validade, { validade = mascaraData(it) }, placeholder = "dd/mm/aaaa", icone = Icons.Outlined.CalendarToday, teclado = KeyboardType.Number)
                    }
                }
            }
            atual?.let { a ->
                Column(Modifier.fillMaxWidth().padding(bottom = 14.dp).clip(RoundedCornerShape(14.dp)).background(c.purpleSoft).padding(horizontal = 12.dp, vertical = 4.dp)) {
                    if (a.novoLote) InfoLinha(Icons.Outlined.CallSplit, "Validade nova: vira outro lote", "${a.totalLocal} unid. em outros lotes")
                    else InfoLinha(Icons.Outlined.Layers, "Já neste lote", "${a.quantidade} unid.")
                    InfoLinha(Icons.Outlined.AddCircleOutline, "Entrada", "+$qtd unid.")
                    InfoLinha(Icons.Outlined.DoneAll, "Saldo deste lote", "${a.quantidade + qtd} unid.", forte = true)
                }
            }
            BotaoSubmit(if (salvando) "Salvando..." else "Adicionar ao Estoque", { salvar() }, salvando, Icons.Outlined.Archive)
            Botao("Cancelar", { nav.voltar() }, Modifier.fillMaxWidth().padding(top = 10.dp), Variante.SECONDARY)
        }
    }
}

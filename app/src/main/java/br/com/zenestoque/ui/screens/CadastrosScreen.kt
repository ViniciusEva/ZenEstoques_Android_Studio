package br.com.zenestoque.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Create
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.Speed
import androidx.compose.material.icons.outlined.TextFields
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import br.com.zenestoque.data.repository.Entidade
import br.com.zenestoque.data.repository.ItemCadastro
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
import kotlinx.coroutines.launch

// Listagem genérica de categorias.php, marcas.php, tipos.php,
// periodos.php e armazenamentos.php, em cartões.
@Composable
fun CadastrosScreen(entidade: Entidade) {
    val c = Zen.cores
    val app = LocalApp.current
    val nav = LocalNav.current
    val escopo = rememberCoroutineScope()
    val alerta = rememberAlerta()
    val cfg = config(entidade)
    val t = c.tom(cfg.tom)
    var busca by remember { mutableStateOf("") }
    var ordenarPor by remember { mutableStateOf(cfg.ordenacao.first().first) }
    var ordem by remember { mutableStateOf(Ordem.DESC) }
    var pagina by remember { mutableIntStateOf(1) }
    var dados by remember { mutableStateOf(Pagina<ItemCadastro>(emptyList(), 0, 1, 1)) }
    var excluir by remember { mutableStateOf<ItemCadastro?>(null) }
    var toast by remember { mutableStateOf<String?>(null) }

    suspend fun carregar() {
        try {
            dados = app.cadastros.selectDashboard(entidade, busca, ordenarPor, ordem, pagina)
        } catch (e: Exception) {
            alerta.mostrar("Ocorreu um erro na operação.", erro = true)
        }
    }
    LaunchedEffect(entidade, busca, ordenarPor, ordem, pagina) { carregar() }
    MensagemRota { texto, _ -> toast = texto }

    fun confirmarExclusao() {
        val alvo = excluir ?: return
        excluir = null
        escopo.launch {
            try {
                app.cadastros.delete(entidade, alvo.id)
                toast = cfg.mensagens.excluido
                carregar()
            } catch (e: Exception) {
                alerta.mostrar(e.message ?: "Ocorreu um erro na operação.", erro = true)
            }
        }
    }

    val ehLocal = entidade == Entidade.ARMAZENAMENTO
    AppLayout(
        titulo = cfg.lista.titulo,
        subtitulo = "${dados.total} registro(s)",
        onVoltar = { nav.voltar() },
        onRefresh = { carregar() },
        headerExtra = { CaixaBusca(busca, { busca = it; pagina = 1 }, cfg.lista.placeholderBusca) },
        fab = {
            Fab(Icons.Rounded.Add, cfg.lista.botaoNovo, Modifier.align(Alignment.BottomEnd).padding(20.dp)) { nav.abrir(Rotas.cadastroForm(entidade.chave)) }
        },
    ) {
        BarraOrdenacao(cfg.ordenacao, ordenarPor, { ordenarPor = it; pagina = 1 }, ordem, { ordem = ordem.inverter() })
        Spacer(Modifier.height(12.dp))
        AlertBanner(alerta.atual)
        if (dados.itens.isEmpty()) {
            Cartao { EstadoVazio(cfg.lista.vazio, cfg.lista.vazioTexto, cfg.icone) }
        } else {
            dados.itens.forEach { item ->
                Cartao(onClick = { nav.abrir(Rotas.cadastroForm(entidade.chave, item.id)) }, padding = 14.dp) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconeQuadrado(cfg.icone, cfg.tom, 42.dp, 14.dp, 20.dp)
                        Column(Modifier.weight(1f)) {
                            TituloLinha(item.nome, linhas = 2)
                            val detalhe = cfg.detalheCard?.invoke(item)
                            SubLinha("#${item.id}" + if (!detalhe.isNullOrEmpty()) " · $detalhe" else "")
                        }
                        IconeBotao(Icons.Outlined.Edit, Tom.INFO, "Editar ${item.nome}") { nav.abrir(Rotas.cadastroForm(entidade.chave, item.id)) }
                        Spacer(Modifier.width(8.dp))
                        IconeBotao(Icons.Outlined.Delete, Tom.DANGER, "Excluir ${item.nome}") { excluir = item }
                    }
                    if (ehLocal) {
                        Row(
                            Modifier.fillMaxWidth().padding(top = 10.dp).clip(RoundedCornerShape(12.dp)).background(c.backgroundAlt).padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text("Capacidade: ${item["capacidade"].ifEmpty { "—" }}", color = c.textSecondary, fontSize = fs(13), modifier = Modifier.weight(1f))
                            val st = item["status"]
                            if (st.isNotEmpty()) Etiqueta(capitalizar(st), if (st.lowercase() == "ativo") Tom.SUCCESS else Tom.NEUTRAL)
                        }
                    }
                }
            }
        }
        Paginacao(dados.pagina, dados.totalPaginas, dados.total) { pagina = it }
    }

    ModalExcluir(
        aberto = excluir != null,
        onFechar = { excluir = null },
        onConfirmar = { confirmarExclusao() },
        titulo = cfg.lista.excluirTitulo,
        pergunta = cfg.lista.excluirPergunta,
        rotulo = cfg.lista.excluirRotulo,
        nome = excluir?.nome ?: "",
    )
    ToastSucesso(toast) { toast = null }
}

// Formulário genérico de cadastro/edição de categoria, marca, tipo,
// período e local de armazenamento (as telas cadastro_*.php e editar_*.php).
@Composable
fun CadastroFormScreen(entidade: Entidade, id: Int?) {
    val c = Zen.cores
    val app = LocalApp.current
    val nav = LocalNav.current
    val escopo = rememberCoroutineScope()
    val alerta = rememberAlerta()
    val cfg = config(entidade)
    val t = c.tom(cfg.tom)
    val editando = id != null
    var valores by remember { mutableStateOf(cfg.campos.associate { it.chave to "" }) }
    var salvando by remember { mutableStateOf(false) }

    LaunchedEffect(entidade, id) {
        if (id == null) return@LaunchedEffect
        app.cadastros.selectById(entidade, id)?.let { atual -> valores = cfg.campos.associate { it.chave to atual[it.chave] } }
    }

    fun salvar() {
        val faltando = cfg.campos.firstOrNull { it.obrigatorio && (valores[it.chave] ?: "").isBlank() }
        if (faltando != null) {
            alerta.mostrar("Preencha o campo ${faltando.rotulo}.", erro = true)
            return
        }
        escopo.launch {
            salvando = true
            try {
                app.cadastros.salvar(entidade, id, valores)
                nav.redirecionar(Rotas.cadastros(entidade.chave), if (editando) cfg.mensagens.update else cfg.mensagens.sucesso)
            } catch (e: Exception) {
                alerta.mostrar(if (editando) cfg.form.erroEditar else cfg.form.erroNovo, erro = true)
                salvando = false
            }
        }
    }

    AppLayout(
        titulo = if (editando) cfg.form.tituloEditar else cfg.form.tituloNovo,
        subtitulo = cfg.lista.titulo,
        onVoltar = { nav.voltar() },
    ) {
        Cartao {
            Row(Modifier.padding(bottom = 16.dp), verticalAlignment = Alignment.CenterVertically) {
                IconeQuadrado(if (editando) Icons.Rounded.Create else cfg.icone, cfg.tom, 52.dp, 16.dp, 26.dp)
                Text(if (editando) cfg.form.subtituloEditar else cfg.form.subtituloNovo, color = c.textSecondary, fontSize = fs(14), modifier = Modifier.weight(1f))
            }
            AlertBanner(alerta.atual)
            cfg.campos.forEach { campo ->
                GrupoCampo(campo.rotulo + if (campo.obrigatorio) " *" else "") {
                    Campo(
                        valores[campo.chave] ?: "",
                        { v -> valores = valores + (campo.chave to if (campo.numerico) v.filter { it.isDigit() || it == '.' || it == ',' } else v) },
                        placeholder = campo.placeholder,
                        icone = campo.icone ?: when {
                            campo.numerico -> Icons.Outlined.Speed
                            campo.chave == "local" -> Icons.Outlined.LocationOn
                            else -> Icons.Outlined.TextFields
                        },
                        teclado = if (campo.numerico) KeyboardType.Number else campo.teclado,
                        onSubmit = { salvar() },
                    )
                }
            }
            BotaoSubmit(if (salvando) "Salvando..." else if (editando) cfg.form.botaoEditar else cfg.form.botaoNovo, { salvar() }, salvando)
            Botao("Cancelar", { nav.voltar() }, Modifier.fillMaxWidth().padding(top = 10.dp), Variante.SECONDARY)
        }
    }
}

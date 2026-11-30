package br.com.zenestoque.ui.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.navigation.NavBackStackEntry
import androidx.navigation.NavHostController
import br.com.zenestoque.AppContainer
import br.com.zenestoque.Preferencias
import br.com.zenestoque.ui.components.EstadoAlerta
import br.com.zenestoque.ui.components.rememberAlerta

// Rotas do app (as telas do Stack do React Native / as views do PHP)
object Rotas {
    const val LOGIN = "Login"
    const val HOME = "Home"
    const val PRODUTOS = "Produtos"
    const val PRODUTO_FORM = "ProdutoForm?id={id}"
    const val CADASTRO_ESTOQUE = "CadastroEstoque?idProduto={idProduto}"
    const val ESTOQUE = "Estoque"
    const val P_ESTOQUE = "Estoque?filtro={filtro}"
    const val MOVIMENTACOES = "Movimentacoes"
    const val VALIDADES = "Validades"
    const val P_VALIDADES = "Validades?faixa={faixa}"
    const val VENDER = "Vender"
    const val VENDAS = "Vendas"
    const val RELATORIOS = "Relatorios"
    const val REPOSICAO = "Reposicao"
    const val USUARIOS = "Usuarios"
    const val GERENCIAR = "Gerenciar"
    const val CADASTROS = "Cadastros/{entidade}"
    const val CADASTRO_FORM = "CadastroForm/{entidade}?id={id}"
    const val PERFIL = "Perfil"
    const val AJUDA = "Ajuda"

    fun produtoForm(id: Int? = null) = if (id == null) "ProdutoForm" else "ProdutoForm?id=$id"
    fun cadastroEstoque(idProduto: Int? = null) = if (idProduto == null) "CadastroEstoque" else "CadastroEstoque?idProduto=$idProduto"
    fun cadastros(entidade: String) = "Cadastros/$entidade"
    fun cadastroForm(entidade: String, id: Int? = null) = if (id == null) "CadastroForm/$entidade" else "CadastroForm/$entidade?id=$id"

    // Nome "curto" da rota (sem parâmetros), usado para a aba acesa
    fun nome(rota: String?): String = rota?.substringBefore('?')?.substringBefore('/') ?: ""
}

// Barra de abas de baixo. "Vender" fica no meio, em destaque (caixa).
private val ABA_POR_ROTA = mapOf(
    "Home" to "Home",
    "Estoque" to "Estoque", "Movimentacoes" to "Estoque", "Validades" to "Estoque",
    "Produtos" to "Produtos", "ProdutoForm" to "Produtos", "CadastroEstoque" to "Produtos",
    "Vender" to "Vender",
    "Vendas" to "Gerenciar", "Relatorios" to "Gerenciar", "Reposicao" to "Gerenciar", "Usuarios" to "Gerenciar",
    "Gerenciar" to "Gerenciar", "Cadastros" to "Gerenciar", "CadastroForm" to "Gerenciar",
)

fun abaAtiva(rota: String?): String? = ABA_POR_ROTA[Rotas.nome(rota)]

// Último navegador criado (usado pelos testes automatizados)
@Volatile
var navegadorAtual: Navegador? = null
    internal set

// Helpers de navegação (navigation/rotas.js)
class Navegador(val controller: NavHostController) {
    init {
        navegadorAtual = this
    }

    // Clique num link da barra: a pilha fica [Home, destino]
    fun irPara(rota: String) {
        if (rota == Rotas.HOME) {
            controller.navigate(Rotas.HOME) { popUpTo(0) { inclusive = true } }
            return
        }
        controller.navigate(Rotas.HOME) { popUpTo(0) { inclusive = true } }
        controller.navigate(rota)
    }

    fun abrir(rota: String) = controller.navigate(rota)

    // javascript:history.back()
    fun voltar() {
        if (!controller.popBackStack()) irPara(Rotas.HOME)
    }

    // header("Location: x.php?sucesso=1") depois de salvar: volta até a
    // tela de destino (ou a abre) levando o alerta. Erro começa com "!".
    fun redirecionar(rota: String, alerta: String? = null) {
        val alvo = controller.currentBackStack.value.lastOrNull { rotaReal(it) == rota }
        if (alvo != null) {
            controller.popBackStack(alvo.destination.id, false)
        } else {
            controller.navigate(rota) { popUpTo(Rotas.HOME) }
        }
        if (alerta != null) controller.currentBackStackEntry?.savedStateHandle?.set("alerta", alerta)
    }

    // Login / logout: pilha nova
    fun reiniciar(rota: String) {
        controller.navigate(rota) { popUpTo(0) { inclusive = true } }
    }

    // A rota com os parâmetros preenchidos, para comparar com redirecionar()
    private fun rotaReal(e: NavBackStackEntry): String {
        var r = e.destination.route ?: return ""
        val args = e.arguments
        Regex("\\{(\\w+)\\}").findAll(r).toList().forEach { m ->
            val nome = m.groupValues[1]
            val v = args?.get(nome)?.toString()
            r = r.replace(m.value, v ?: "")
        }
        // Parâmetros opcionais vazios saem da rota (ProdutoForm?id= → ProdutoForm)
        return r.replace(Regex("\\?\\w+=$"), "").replace(Regex("\\?\\w+=null$"), "")
    }
}

// Preferências visuais (tema escuro e fonte grande) observáveis pelo Compose
class ConfigUi(private val prefs: Preferencias) {
    var escuro by mutableStateOf(prefs.temaEscuro)
        private set
    var fonteGrande by mutableStateOf(prefs.fonteGrande)
        private set
    var notificacoes by mutableStateOf(prefs.notificacoes)
        private set

    fun alternarTema() { escuro = !escuro; prefs.temaEscuro = escuro }
    fun alternarFonte() { fonteGrande = !fonteGrande; prefs.fonteGrande = fonteGrande }
    fun alternarNotificacoes() { notificacoes = !notificacoes; prefs.notificacoes = notificacoes }
}

val LocalApp = staticCompositionLocalOf<AppContainer> { error("AppContainer não fornecido") }
val LocalNav = staticCompositionLocalOf<Navegador> { error("Navegador não fornecido") }
val LocalConfigUi = staticCompositionLocalOf<ConfigUi> { error("ConfigUi não fornecido") }
val LocalEntrada = staticCompositionLocalOf<NavBackStackEntry?> { null }

// Alerta que chegou junto com a navegação (redirecionar) mostrado no banner
@Composable
fun rememberAlertaRota(): EstadoAlerta {
    val a = rememberAlerta()
    MensagemRota { texto, erro -> a.mostrar(texto, erro) }
    return a
}

// Lê (uma vez) a mensagem deixada por redirecionar()
@Composable
fun MensagemRota(aoReceber: (String, Boolean) -> Unit) {
    val entry = LocalEntrada.current ?: return
    val msg by entry.savedStateHandle.getStateFlow<String?>("alerta", null).collectAsState()
    LaunchedEffect(msg) {
        val m = msg ?: return@LaunchedEffect
        aoReceber(m.removePrefix("!"), m.startsWith("!"))
        entry.savedStateHandle["alerta"] = null
    }
}

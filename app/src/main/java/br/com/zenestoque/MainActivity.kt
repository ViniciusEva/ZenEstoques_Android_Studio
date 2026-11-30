package br.com.zenestoque

import android.graphics.Color as CorAndroid
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.navigation.NavBackStackEntry
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import br.com.zenestoque.data.repository.Entidade
import br.com.zenestoque.ui.navigation.ConfigUi
import br.com.zenestoque.ui.navigation.LocalApp
import br.com.zenestoque.ui.navigation.LocalConfigUi
import br.com.zenestoque.ui.navigation.LocalEntrada
import br.com.zenestoque.ui.navigation.LocalNav
import br.com.zenestoque.ui.navigation.Navegador
import br.com.zenestoque.ui.navigation.Rotas
import br.com.zenestoque.ui.screens.*
import br.com.zenestoque.ui.theme.ZenEstoqueTheme

// App.js: abre o banco (cria as tabelas e o seed na primeira vez),
// restaura a sessão salva e mostra o Login ou o Início.
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        // Cabeçalho roxo atrás da barra de status (ícones claros)
        enableEdgeToEdge(statusBarStyle = SystemBarStyle.dark(CorAndroid.TRANSPARENT))
        super.onCreate(savedInstanceState)
        val app = (application as ZenEstoqueApp).container
        val config = ConfigUi(app.preferencias)
        setContent {
            ZenEstoqueTheme(escuro = config.escuro, fonteGrande = config.fonteGrande) {
                CompositionLocalProvider(LocalApp provides app, LocalConfigUi provides config) {
                    Raiz(app)
                }
            }
        }
    }
}

@Composable
private fun Raiz(app: AppContainer) {
    var pronto by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        app.inicializarBanco()
        app.sessao.restaurar()
        pronto = true
    }
    if (!pronto) {
        Carregando()
        return
    }
    val controller = rememberNavController()
    val nav = remember(controller) { Navegador(controller) }
    val inicio = remember { if (app.sessao.usuario.value != null) Rotas.HOME else Rotas.LOGIN }
    CompositionLocalProvider(LocalNav provides nav) {
        NavHost(
            navController = controller,
            startDestination = inicio,
            enterTransition = { fadeIn() },
            exitTransition = { fadeOut() },
        ) {
            tela(Rotas.LOGIN) { LoginScreen() }
            tela(Rotas.HOME) { HomeScreen() }
            tela(Rotas.PRODUTOS) { ProdutosScreen() }
            tela(Rotas.PRODUTO_FORM, "id") { ProdutoFormScreen(it.int("id")) }
            tela(Rotas.CADASTRO_ESTOQUE, "idProduto") { CadastroEstoqueScreen(it.int("idProduto")) }
            tela(Rotas.P_ESTOQUE, "filtro") { EstoqueScreen(it.texto("filtro")) }
            tela(Rotas.MOVIMENTACOES) { MovimentacoesScreen() }
            tela(Rotas.P_VALIDADES, "faixa") { ValidadesScreen(it.texto("faixa")) }
            tela(Rotas.VENDER) { VenderScreen() }
            tela(Rotas.VENDAS) { VendasScreen() }
            tela(Rotas.RELATORIOS) { RelatoriosScreen() }
            tela(Rotas.REPOSICAO) { ReposicaoScreen() }
            tela(Rotas.USUARIOS) { UsuariosScreen() }
            tela(Rotas.GERENCIAR) { GerenciarScreen() }
            tela(Rotas.CADASTROS, "entidade") { CadastrosScreen(Entidade.de(it.texto("entidade"))) }
            tela(Rotas.CADASTRO_FORM, "entidade", "id") { CadastroFormScreen(Entidade.de(it.texto("entidade")), it.int("id")) }
            tela(Rotas.PERFIL) { PerfilScreen() }
            tela(Rotas.AJUDA) { AjudaScreen() }
        }
    }
}

// Registra uma tela; todos os parâmetros são texto opcional
private fun NavGraphBuilder.tela(rota: String, vararg args: String, conteudo: @Composable (NavBackStackEntry) -> Unit) {
    composable(
        rota,
        arguments = args.map { navArgument(it) { type = NavType.StringType; nullable = true; defaultValue = null } },
    ) { entry ->
        CompositionLocalProvider(LocalEntrada provides entry) { conteudo(entry) }
    }
}

private fun NavBackStackEntry.texto(nome: String): String? = arguments?.getString(nome)
private fun NavBackStackEntry.int(nome: String): Int? = texto(nome)?.toIntOrNull()

@Composable
private fun Carregando() {
    Box(Modifier.fillMaxSize().background(Color(0xFF6F42C1)), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Image(painterResource(R.drawable.logo), null, Modifier.size(width = 160.dp, height = 84.dp))
            CircularProgressIndicator(color = Color.White, modifier = Modifier.padding(top = 24.dp))
        }
    }
}

package br.com.zenestoque

import android.app.Application
import android.content.Context
import br.com.zenestoque.data.local.AppDatabase
import br.com.zenestoque.data.local.Seed
import br.com.zenestoque.data.local.StatusUsuario
import br.com.zenestoque.data.local.Usuario
import br.com.zenestoque.data.repository.CadastroRepository
import br.com.zenestoque.data.repository.ConfiguracaoRepository
import br.com.zenestoque.data.repository.DashboardRepository
import br.com.zenestoque.data.repository.EstoqueRepository
import br.com.zenestoque.data.repository.MovimentacaoRepository
import br.com.zenestoque.data.repository.PedidoRepository
import br.com.zenestoque.data.repository.ProdutoRepository
import br.com.zenestoque.data.repository.RelatorioRepository
import br.com.zenestoque.data.repository.UsuarioRepository
import br.com.zenestoque.data.repository.ValidadeRepository
import br.com.zenestoque.data.repository.VendaRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

class ZenEstoqueApp : Application() {
    val container: AppContainer by lazy { AppContainer(this) }
}

// Injeção de dependências manual: um único banco e um repositório de cada.
class AppContainer(context: Context) {
    val db: AppDatabase = AppDatabase.criar(context)

    val usuarios = UsuarioRepository(db)
    val configuracao = ConfiguracaoRepository(db)
    val movimentacoes = MovimentacaoRepository(db)
    val produtos = ProdutoRepository(db)
    val vendas = VendaRepository(db)
    val pedidos = PedidoRepository(db, produtos, movimentacoes, configuracao)
    val estoque = EstoqueRepository(db, movimentacoes, pedidos)
    val validades = ValidadeRepository(db, estoque, configuracao)
    val relatorios = RelatorioRepository(db, pedidos, estoque, validades)
    val dashboard = DashboardRepository(db, estoque, vendas, pedidos)
    val cadastros = CadastroRepository(db)

    val preferencias = Preferencias(context)
    val sessao = Sessao(preferencias, usuarios)

    suspend fun inicializarBanco() = Seed.popularSeVazio(db)
}

// Preferências do menu de perfil (no PHP ficavam no localStorage) e o id da
// sessão (o $_SESSION['usuario_id'] do PHP). SharedPreferences = AsyncStorage.
class Preferencias(context: Context) {
    private val sp = context.getSharedPreferences("zenestoque", Context.MODE_PRIVATE)

    var temaEscuro: Boolean
        get() = sp.getBoolean("appTheme_dark", false)
        set(v) = sp.edit().putBoolean("appTheme_dark", v).apply()

    var fonteGrande: Boolean
        get() = sp.getBoolean("appFontSize_large", false)
        set(v) = sp.edit().putBoolean("appFontSize_large", v).apply()

    var notificacoes: Boolean
        get() = sp.getBoolean("appNotification", true)
        set(v) = sp.edit().putBoolean("appNotification", v).apply()

    var usuarioId: Int?
        get() = sp.getInt("sessao_usuario_id", -1).takeIf { it > 0 }
        set(v) {
            if (v == null) sp.edit().remove("sessao_usuario_id").apply() else sp.edit().putInt("sessao_usuario_id", v).apply()
        }
}

// Usuário logado disponível para todas as telas (sessao.php / logout.php)
class Sessao(private val prefs: Preferencias, private val usuarios: UsuarioRepository) {
    private val _usuario = MutableStateFlow<Usuario?>(null)
    val usuario: StateFlow<Usuario?> = _usuario

    // Se o administrador bloqueou o acesso, a sessão salva é encerrada
    suspend fun restaurar() {
        val salvo = prefs.usuarioId?.let { usuarios.selectById(it) }
        if (salvo != null && salvo.idStatus != StatusUsuario.ATIVO) {
            sair()
        } else {
            _usuario.value = salvo
        }
    }

    fun entrar(u: Usuario) {
        prefs.usuarioId = u.idUser
        _usuario.value = u
    }

    fun sair() {
        prefs.usuarioId = null
        _usuario.value = null
    }

    suspend fun recarregar() {
        val atual = _usuario.value ?: return
        _usuario.value = usuarios.selectById(atual.idUser)
    }
}

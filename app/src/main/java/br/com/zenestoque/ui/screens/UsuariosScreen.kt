package br.com.zenestoque.ui.screens

import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.People
import androidx.compose.material.icons.outlined.VerifiedUser
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import br.com.zenestoque.data.local.Nivel
import br.com.zenestoque.data.local.StatusUsuario
import br.com.zenestoque.data.local.Usuario
import br.com.zenestoque.data.repository.ehAdmin
import br.com.zenestoque.ui.components.*
import br.com.zenestoque.ui.navigation.LocalApp
import br.com.zenestoque.ui.navigation.LocalNav
import br.com.zenestoque.ui.theme.Zen
import br.com.zenestoque.ui.theme.fs
import br.com.zenestoque.util.Tom
import br.com.zenestoque.util.formatarData
import kotlinx.coroutines.launch

private data class Situacao(val texto: String, val tom: Tom, val icone: ImageVector)

private val SITUACAO = mapOf(
    StatusUsuario.ATIVO to Situacao("Ativo", Tom.SUCCESS, Icons.Rounded.CheckCircle),
    StatusUsuario.PENDENTE to Situacao("Aguardando liberação", Tom.WARNING, Icons.Rounded.Schedule),
    StatusUsuario.BLOQUEADO to Situacao("Bloqueado", Tom.DANGER, Icons.Rounded.Lock),
)

private val FILTROS_USUARIO = listOf(
    OpcaoChip(0, "Todos", Icons.Rounded.People),
    OpcaoChip(StatusUsuario.PENDENTE, "Pendentes", Icons.Rounded.Schedule),
    OpcaoChip(StatusUsuario.ATIVO, "Ativos", Icons.Rounded.CheckCircle),
    OpcaoChip(StatusUsuario.BLOQUEADO, "Bloqueados", Icons.Rounded.Lock),
)

// Usuários (só administrador): libera cadastros pendentes, bloqueia acesso
// e define quem é administrador. No PHP isso era feito direto no banco.
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun UsuariosScreen() {
    val c = Zen.cores
    val app = LocalApp.current
    val nav = LocalNav.current
    val escopo = rememberCoroutineScope()
    val alerta = rememberAlerta()
    val usuario by app.sessao.usuario.collectAsState()
    var lista by remember { mutableStateOf(listOf<Usuario>()) }
    var filtro by remember { mutableIntStateOf(0) }
    val admin = ehAdmin(usuario)

    suspend fun carregar() { lista = app.usuarios.listar() }
    LaunchedEffect(Unit) { carregar() }

    fun alterar(u: Usuario, idStatus: Int? = null, nivel: Int? = null, mensagem: String) = escopo.launch {
        try {
            app.usuarios.alterarAcesso(usuario, u.idUser, idStatus, nivel)
            alerta.mostrar(mensagem)
            carregar()
        } catch (e: Exception) {
            alerta.mostrar(e.message ?: "Erro", erro = true)
        }
    }

    if (!admin) {
        AppLayout(titulo = "Usuários", subtitulo = "Acesso restrito", onVoltar = { nav.voltar() }) {
            Cartao { EstadoVazio("Área do administrador", "Só o administrador libera cadastros e altera acessos.", Icons.Rounded.Lock) }
        }
        return
    }

    val visiveis = if (filtro == 0) lista else lista.filter { it.idStatus == filtro }
    AppLayout(titulo = "Usuários", subtitulo = "Liberação e níveis de acesso", onVoltar = { nav.voltar() }, onRefresh = { carregar() }) {
        AlertBanner(alerta.atual)
        Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min).padding(bottom = 12.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            StatCard(Icons.Rounded.People, "Usuários", "${lista.size}", Tom.PURPLE, Modifier.weight(1f).fillMaxHeight())
            StatCard(
                Icons.Rounded.Schedule, "Pendentes", "${lista.count { it.idStatus == StatusUsuario.PENDENTE }}", Tom.WARNING,
                Modifier.weight(1f).fillMaxHeight(),
            ) { filtro = StatusUsuario.PENDENTE }
            StatCard(Icons.Rounded.VerifiedUser, "Admins", "${lista.count { ehAdmin(it) }}", Tom.INFO, Modifier.weight(1f).fillMaxHeight())
        }
        Chips(FILTROS_USUARIO, filtro, Modifier.padding(bottom = 12.dp)) { filtro = it }
        if (visiveis.isEmpty()) {
            Cartao { EstadoVazio("Ninguém aqui", "Nenhum usuário nesta situação.", Icons.Outlined.People) }
        } else {
            Grade(visiveis, max = 2) { u ->
                val st = SITUACAO[u.idStatus] ?: SITUACAO.getValue(StatusUsuario.ATIVO)
                val eu = u.idUser == usuario?.idUser
                val pendente = u.idStatus == StatusUsuario.PENDENTE
                val bloqueado = u.idStatus == StatusUsuario.BLOQUEADO
                val ehAdm = ehAdmin(u)
                Cartao(modifier = if (pendente) Modifier.border(1.5.dp, c.warning, RoundedCornerShape(18.dp)) else Modifier) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Avatar(u.nome, tom = if (ehAdm) Tom.PURPLE else Tom.INFO)
                        Column(Modifier.weight(1f).padding(start = 12.dp)) {
                            Text(u.nome.ifEmpty { "Sem nome" } + if (eu) " (você)" else "", color = c.text, fontSize = fs(16), fontWeight = FontWeight.ExtraBold, maxLines = 1)
                            SubLinha(u.email)
                        }
                    }
                    FlowRow(Modifier.padding(vertical = 10.dp), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Etiqueta(st.texto, st.tom, st.icone)
                        Etiqueta(
                            if (ehAdm) "Administrador" else "Operador", if (ehAdm) Tom.PURPLE else Tom.NEUTRAL,
                            if (ehAdm) Icons.Rounded.VerifiedUser else Icons.Rounded.Person,
                        )
                    }
                    if (!u.createdAt.isNullOrEmpty()) SubLinha("Cadastro em ${formatarData(u.createdAt)}")
                    if (!eu) {
                        Row(Modifier.padding(top = 12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            if (pendente || bloqueado) {
                                Botao(
                                    if (pendente) "Liberar" else "Desbloquear",
                                    { alterar(u, idStatus = StatusUsuario.ATIVO, mensagem = "${u.nome} pode entrar no sistema.") },
                                    Modifier.weight(1f), Variante.SUCCESS, Icons.Rounded.Check, pequeno = true,
                                )
                            } else {
                                Botao(
                                    "Bloquear", { alterar(u, idStatus = StatusUsuario.BLOQUEADO, mensagem = "Acesso de ${u.nome} bloqueado.") },
                                    Modifier.weight(1f), Variante.OUTLINE_DANGER, Icons.Outlined.Lock, pequeno = true,
                                )
                            }
                            if (pendente) {
                                Botao(
                                    "Recusar", { alterar(u, idStatus = StatusUsuario.BLOQUEADO, mensagem = "Cadastro de ${u.nome} recusado.") },
                                    Modifier.weight(1f), Variante.OUTLINE_DANGER, Icons.Rounded.Close, pequeno = true,
                                )
                            } else {
                                Botao(
                                    if (ehAdm) "Tornar operador" else "Tornar admin",
                                    {
                                        alterar(
                                            u, nivel = if (ehAdm) Nivel.OPERADOR else Nivel.ADMIN,
                                            mensagem = "${u.nome} agora é ${if (ehAdm) "operador" else "administrador"}.",
                                        )
                                    },
                                    Modifier.weight(1f), Variante.OUTLINE, if (ehAdm) Icons.Outlined.Person else Icons.Outlined.VerifiedUser, pequeno = true,
                                )
                            }
                        }
                    }
                }
            }
        }
        Text(
            "Operador vende com até 10% de desconto. Administrador pode dar até 50%, vender abaixo do custo, cancelar vendas e liberar usuários.",
            color = c.textMuted, fontSize = fs(12.5f), modifier = Modifier.padding(top = 4.dp),
        )
    }
}

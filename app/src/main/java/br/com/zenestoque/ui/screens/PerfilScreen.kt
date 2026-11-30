package br.com.zenestoque.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Logout
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import br.com.zenestoque.ui.components.*
import br.com.zenestoque.ui.navigation.LocalApp
import br.com.zenestoque.ui.navigation.LocalNav
import br.com.zenestoque.ui.navigation.Rotas
import br.com.zenestoque.ui.theme.Zen
import br.com.zenestoque.ui.theme.fs
import br.com.zenestoque.util.Tom
import br.com.zenestoque.util.apenasDigitos
import kotlinx.coroutines.launch

private fun formatarCpf(cpf: String?): String {
    val d = apenasDigitos(cpf)
    return if (d.length == 11) "${d.substring(0, 3)}.${d.substring(3, 6)}.${d.substring(6, 9)}-${d.substring(9)}" else d
}

// Meu Perfil (perfil.php): dados do usuário logado e edição de nome,
// email e telefone.
@Composable
fun PerfilScreen() {
    val c = Zen.cores
    val app = LocalApp.current
    val nav = LocalNav.current
    val escopo = rememberCoroutineScope()
    val alerta = rememberAlerta()
    val usuario by app.sessao.usuario.collectAsState()
    var salvando by remember { mutableStateOf(false) }
    var nome by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var telefone by remember { mutableStateOf("") }

    LaunchedEffect(usuario) {
        usuario?.let {
            nome = it.nome
            email = it.email
            telefone = it.telefone
        }
    }

    fun salvar() = escopo.launch {
        val u = usuario ?: return@launch
        salvando = true
        try {
            app.usuarios.updatePerfil(u.idUser, nome, email, telefone)
            app.sessao.recarregar()
            alerta.mostrar("Usuario atualizado com sucesso!")
        } catch (e: Exception) {
            alerta.mostrar(e.message ?: "Erro ao atualizar usuário.", erro = true)
        } finally {
            salvando = false
        }
    }

    AppLayout(titulo = "Meu Perfil", subtitulo = "Seus dados de acesso", onVoltar = { nav.voltar() }) {
        Cartao {
            Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                Avatar(usuario?.nome, 84.dp)
                Text(usuario?.nome?.ifEmpty { null } ?: "Usuário", color = c.text, fontSize = fs(20), fontWeight = FontWeight.ExtraBold, modifier = Modifier.padding(top = 12.dp))
                Text(usuario?.email ?: "", color = c.textMuted, fontSize = fs(14), modifier = Modifier.padding(top = 2.dp))
                Box(Modifier.padding(top = 10.dp)) { Etiqueta(usuario?.cargo?.ifEmpty { null } ?: "Colaborador", Tom.PURPLE, Icons.Outlined.Work) }
            }
        }
        AlertBanner(alerta.atual)
        SectionTitle("Editar dados")
        Cartao {
            GrupoCampo("Nome") { Campo(nome, { nome = it }, placeholder = "Seu nome", icone = Icons.Outlined.Person) }
            GrupoCampo("Email") { Campo(email, { email = it }, placeholder = "seu@email.com", icone = Icons.Outlined.Email, teclado = KeyboardType.Email) }
            GrupoCampo("Telefone") { Campo(telefone, { telefone = it }, placeholder = "(00) 00000-0000", icone = Icons.Outlined.Phone, teclado = KeyboardType.Phone) }
            BotaoSubmit(if (salvando) "Salvando..." else "Salvar Alterações", { salvar() }, salvando)
        }
        SectionTitle("Informações da conta")
        Cartao {
            InfoLinha(Icons.Outlined.Badge, "CPF", formatarCpf(usuario?.cpf))
            InfoLinha(Icons.Outlined.Work, "Cargo", usuario?.cargo)
            InfoLinha(Icons.Outlined.LocationOn, "Endereço", usuario?.endereco)
        }
        Botao(
            "Sair da conta", {
                app.sessao.sair()
                nav.reiniciar(Rotas.LOGIN)
            }, Modifier.fillMaxWidth().padding(top = 16.dp), Variante.DANGER, Icons.AutoMirrored.Outlined.Logout,
        )
    }
}

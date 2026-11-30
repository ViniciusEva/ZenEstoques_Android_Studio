package br.com.zenestoque.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Login
import androidx.compose.material.icons.outlined.*
import androidx.compose.material.icons.rounded.Error
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import br.com.zenestoque.R
import br.com.zenestoque.data.repository.DadosCadastro
import br.com.zenestoque.ui.components.*
import br.com.zenestoque.ui.navigation.LocalApp
import br.com.zenestoque.ui.navigation.LocalNav
import br.com.zenestoque.ui.navigation.Rotas
import br.com.zenestoque.ui.theme.Zen
import br.com.zenestoque.ui.theme.fs
import br.com.zenestoque.util.apenasDigitos
import kotlinx.coroutines.launch

// Login e cadastro (login.php): faixa roxa com a logo e um cartão com as
// abas "Entrar" e "Criar conta".
@Composable
fun LoginScreen() {
    val c = Zen.cores
    val app = LocalApp.current
    val nav = LocalNav.current
    val escopo = rememberCoroutineScope()
    val alerta = rememberAlerta()
    var aba by remember { mutableStateOf("login") }
    var verSenha by remember { mutableStateOf(false) }
    var enviando by remember { mutableStateOf(false) }
    var email by remember { mutableStateOf("") }
    var senha by remember { mutableStateOf("") }
    var cad by remember { mutableStateOf(DadosCadastro()) }
    var erros by remember { mutableStateOf(listOf<String>()) }

    fun trocarAba(nova: String) {
        aba = nova
        erros = emptyList()
        verSenha = false
    }

    fun fazerLogin() = escopo.launch {
        enviando = true
        try {
            val u = app.usuarios.autenticar(email, senha)
            app.sessao.entrar(u)
            nav.reiniciar(Rotas.HOME)
        } catch (e: Exception) {
            alerta.mostrar(e.message ?: "Erro ao entrar.", erro = true)
        } finally {
            enviando = false
        }
    }

    fun cadastrar() = escopo.launch {
        enviando = true
        try {
            val lista = app.usuarios.validarCadastro(cad)
            erros = lista
            if (lista.isNotEmpty()) return@launch
            app.usuarios.insert(cad)
            email = cad.email.trim().lowercase()
            senha = ""
            cad = DadosCadastro()
            aba = "login"
            alerta.mostrar("Cadastro realizado com sucesso!\nAguarde Liberação do Administrador.")
        } catch (e: Exception) {
            alerta.mostrar(e.message ?: "Erro ao cadastrar.", erro = true)
        } finally {
            enviando = false
        }
    }

    val olho: @Composable () -> Unit = {
        Box(Modifier.size(40.dp).clickable { verSenha = !verSenha }, contentAlignment = Alignment.Center) {
            Icon(
                if (verSenha) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility,
                if (verSenha) "Esconder senha" else "Mostrar senha", tint = c.textMuted, modifier = Modifier.size(20.dp),
            )
        }
    }

    Column(Modifier.fillMaxSize().background(c.background).verticalScroll(rememberScrollState()).imePadding()) {
        // Faixa roxa com a logo
        Column(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(bottomStart = 36.dp, bottomEnd = 36.dp)).background(c.header)
                .statusBarsPadding().padding(top = 28.dp, bottom = 64.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Box(Modifier.size(84.dp).clip(RoundedCornerShape(26.dp)).background(Color.White), contentAlignment = Alignment.Center) {
                Image(painterResource(R.drawable.logo), null, Modifier.size(width = 70.dp, height = 40.dp))
            }
            Text("ZenEstoque", color = Color.White, fontSize = fs(28), fontWeight = FontWeight.ExtraBold, modifier = Modifier.padding(top = 14.dp))
            Text("Seu estoque organizado, em qualquer lugar.", color = Color.White.copy(alpha = 0.8f), fontSize = fs(14), modifier = Modifier.padding(top = 4.dp))
        }

        // Cartão com as abas
        Column(
            Modifier.offset(y = (-40).dp).padding(horizontal = 16.dp).widthIn(max = 480.dp).fillMaxWidth().align(Alignment.CenterHorizontally)
                .shadow(8.dp, RoundedCornerShape(26.dp), ambientColor = c.shadow, spotColor = c.shadow)
                .clip(RoundedCornerShape(26.dp)).background(c.card).padding(20.dp),
        ) {
            Row(Modifier.fillMaxWidth().padding(bottom = 18.dp).clip(RoundedCornerShape(14.dp)).background(c.backgroundAlt).padding(4.dp)) {
                listOf("login" to "Entrar", "cadastro" to "Criar conta").forEach { (valor, rotulo) ->
                    val ativa = aba == valor
                    Box(
                        Modifier.weight(1f).clip(RoundedCornerShape(11.dp)).background(if (ativa) c.card else Color.Transparent)
                            .clickable { trocarAba(valor) }.padding(vertical = 10.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(rotulo, color = if (ativa) c.purple else c.textMuted, fontWeight = if (ativa) FontWeight.ExtraBold else FontWeight.SemiBold, fontSize = fs(14))
                    }
                }
            }
            AlertBanner(alerta.atual)

            if (aba == "login") {
                Titulo("Bem-vindo de volta!", "Entre com seu email e senha para continuar.")
                GrupoCampo("Email") {
                    Campo(email, { email = it }, placeholder = "seu@email.com", icone = Icons.Outlined.Email, teclado = KeyboardType.Email)
                }
                GrupoCampo("Senha") {
                    Campo(
                        senha, { senha = it }, placeholder = "Sua senha", icone = Icons.Outlined.Lock, senha = !verSenha,
                        teclado = KeyboardType.Password, onSubmit = { fazerLogin() }, direita = olho,
                    )
                }
                BotaoSubmit(if (enviando) "Entrando..." else "Entrar", { fazerLogin() }, enviando, Icons.AutoMirrored.Rounded.Login)
                LinkTroca("Ainda não tem conta? ", "Cadastre-se") { trocarAba("cadastro") }
            } else {
                Titulo("Criar conta", "Depois do cadastro, o administrador libera seu acesso.")
                if (erros.isNotEmpty()) {
                    Column(Modifier.fillMaxWidth().padding(bottom = 14.dp).clip(RoundedCornerShape(14.dp)).background(c.dangerLight).padding(12.dp)) {
                        erros.forEach { e ->
                            Row(Modifier.padding(vertical = 2.dp), verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Rounded.Error, null, tint = c.danger, modifier = Modifier.size(16.dp))
                                Text(e, color = c.dangerText, fontSize = fs(13), modifier = Modifier.padding(start = 6.dp))
                            }
                        }
                    }
                }
                GrupoCampo("Nome") { Campo(cad.nome, { cad = cad.copy(nome = it) }, placeholder = "Nome completo", icone = Icons.Outlined.Person) }
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Box(Modifier.weight(1f)) {
                        GrupoCampo("CPF") {
                            Campo(cad.cpf, { cad = cad.copy(cpf = apenasDigitos(it).take(11)) }, placeholder = "Só números", teclado = KeyboardType.Number)
                        }
                    }
                    Box(Modifier.weight(1f)) {
                        GrupoCampo("Telefone") {
                            Campo(cad.telefone, { cad = cad.copy(telefone = it) }, placeholder = "(00) 00000-0000", teclado = KeyboardType.Phone)
                        }
                    }
                }
                GrupoCampo("Cargo") { Campo(cad.cargo, { cad = cad.copy(cargo = it) }, placeholder = "Ex.: Estoquista", icone = Icons.Outlined.Work) }
                GrupoCampo("Email") {
                    Campo(cad.email, { cad = cad.copy(email = it) }, placeholder = "seu@email.com", icone = Icons.Outlined.Email, teclado = KeyboardType.Email)
                }
                GrupoCampo("Endereço") {
                    Campo(cad.endereco, { cad = cad.copy(endereco = it) }, placeholder = "Rua, número, bairro", icone = Icons.Outlined.LocationOn)
                }
                GrupoCampo("Senha", dica = "Mínimo de 8 caracteres") {
                    Campo(
                        cad.senha, { cad = cad.copy(senha = it) }, placeholder = "Crie uma senha", icone = Icons.Outlined.Lock,
                        senha = !verSenha, teclado = KeyboardType.Password, direita = olho,
                    )
                }
                BotaoSubmit(if (enviando) "Enviando..." else "Cadastrar", { cadastrar() }, enviando, Icons.Outlined.PersonAdd)
                LinkTroca("Já tem conta? ", "Entrar") { trocarAba("login") }
            }
        }
    }
}

@Composable
private fun Titulo(titulo: String, subtitulo: String) {
    val c = Zen.cores
    Text(titulo, color = c.text, fontSize = fs(22), fontWeight = FontWeight.ExtraBold)
    Text(subtitulo, color = c.textMuted, fontSize = fs(14), modifier = Modifier.padding(top = 4.dp, bottom = 18.dp))
}

@Composable
private fun LinkTroca(texto: String, forte: String, onClick: () -> Unit) {
    val c = Zen.cores
    Text(
        buildAnnotatedString {
            append(texto)
            withStyle(SpanStyle(color = c.purple, fontWeight = FontWeight.ExtraBold)) { append(forte) }
        },
        color = c.textSecondary, fontSize = fs(14), textAlign = TextAlign.Center,
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick).padding(top = 16.dp, bottom = 4.dp),
    )
}

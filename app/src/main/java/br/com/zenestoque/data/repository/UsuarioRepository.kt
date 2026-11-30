package br.com.zenestoque.data.repository

import br.com.zenestoque.data.local.AppDatabase
import br.com.zenestoque.data.local.Nivel
import br.com.zenestoque.data.local.StatusUsuario
import br.com.zenestoque.data.local.Usuario
import br.com.zenestoque.util.ErroRegra
import br.com.zenestoque.util.LOCALE_BR
import br.com.zenestoque.util.agoraISO
import br.com.zenestoque.util.apenasDigitos
import java.text.Collator

fun ehAdmin(u: Usuario?): Boolean = u?.nivelAcesso == Nivel.ADMIN

data class DadosCadastro(
    val nome: String = "",
    val cpf: String = "",
    val telefone: String = "",
    val cargo: String = "",
    val email: String = "",
    val endereco: String = "",
    val senha: String = "",
)

// Espelho do UsuarioDao.php + validações do controllerUsuario.php
class UsuarioRepository(private val db: AppDatabase) {
    private val dao = db.usuarioDao()
    private val emailRegex = Regex("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$")

    private fun normalizarEmail(email: String?) = (email ?: "").trim().lowercase()

    suspend fun selectById(id: Int): Usuario? = dao.porId(id)

    suspend fun emailExiste(email: String, ignorarId: Int? = null): Boolean =
        dao.todos().any { normalizarEmail(it.email) == normalizarEmail(email) && it.idUser != ignorarId }

    // acao = "Login"
    suspend fun login(email: String, senha: String): Usuario? =
        dao.todos().firstOrNull { normalizarEmail(it.email) == normalizarEmail(email) && it.senha == senha }

    // acao = "Salvar" (cadastro da tela de login). Devolve a lista de erros,
    // exatamente como o controller PHP imprime ("Digite um CPF!" etc.).
    suspend fun validarCadastro(dados: DadosCadastro): List<String> {
        val erros = mutableListOf<String>()
        val cpf = apenasDigitos(dados.cpf)
        if (cpf.isEmpty()) erros += "Digite um CPF!"
        else if (cpf.length != 11) erros += "O CPF deve conter 11 dígitos!"

        if (dados.email.isBlank()) erros += "Digite um email!"
        else if (!emailRegex.matches(dados.email.trim())) erros += "Digite um email válido!"
        else if (emailExiste(dados.email)) erros += "Este email já está cadastrado!"

        if (dados.senha.isEmpty()) erros += "Digite uma senha!"
        else if (dados.senha.length < 8) erros += "A senha deve conter pelo menos 8 caracteres!"
        return erros
    }

    suspend fun insert(dados: DadosCadastro): Long = dao.insert(
        Usuario(
            nome = dados.nome.trim(),
            cpf = apenasDigitos(dados.cpf),
            email = normalizarEmail(dados.email),
            senha = dados.senha,
            telefone = apenasDigitos(dados.telefone),
            endereco = dados.endereco,
            cargo = dados.cargo.ifBlank { null },
            // Cadastro novo espera a liberação do administrador (regra do login.php)
            nivelAcesso = Nivel.OPERADOR,
            idStatus = StatusUsuario.PENDENTE,
            createdAt = agoraISO(),
        ),
    )

    // acao = "UpdatePerfil" (nome, email, telefone)
    suspend fun updatePerfil(id: Int, nome: String, email: String, telefone: String) {
        val e = normalizarEmail(email)
        if (nome.isBlank()) throw ErroRegra("Digite um nome!")
        if (!emailRegex.matches(e)) throw ErroRegra("Digite um email válido!")
        if (emailExiste(e, id)) throw ErroRegra("Este email já está cadastrado!")
        val atual = dao.porId(id) ?: throw ErroRegra("Registro não encontrado.")
        dao.update(atual.copy(nome = nome.trim(), email = e, telefone = telefone))
    }

    // Login com as regras de liberação: devolve o usuário ou lança o motivo
    suspend fun autenticar(email: String, senha: String): Usuario {
        val u = login(email, senha) ?: throw ErroRegra("Email ou senha incorretos!")
        if (u.idStatus == StatusUsuario.PENDENTE) {
            throw ErroRegra("Seu cadastro ainda não foi liberado.\nAguarde Liberação do Administrador.")
        }
        if (u.idStatus == StatusUsuario.BLOQUEADO) throw ErroRegra("Seu acesso está bloqueado. Fale com o administrador.")
        return u
    }

    // Pendentes primeiro, depois por nome
    suspend fun listar(): List<Usuario> {
        val c = Collator.getInstance(LOCALE_BR)
        return dao.todos().sortedWith(
            compareBy<Usuario> { if (it.idStatus == StatusUsuario.PENDENTE) 0 else 1 }.thenComparator { a, b -> c.compare(a.nome, b.nome) },
        )
    }

    // Só o administrador libera, bloqueia ou muda o nível; ninguém mexe em si
    // mesmo e o sistema nunca fica sem administrador ativo.
    suspend fun alterarAcesso(admin: Usuario?, idAlvo: Int, idStatus: Int? = null, nivelAcesso: Int? = null) {
        if (!ehAdmin(admin)) throw ErroRegra("Apenas o administrador pode alterar acessos.")
        if (admin!!.idUser == idAlvo) throw ErroRegra("Você não pode alterar o seu próprio acesso.")
        val usuarios = dao.todos()
        val alvo = usuarios.firstOrNull { it.idUser == idAlvo } ?: throw ErroRegra("Usuário não encontrado.")
        val novo = alvo.copy(idStatus = idStatus ?: alvo.idStatus, nivelAcesso = nivelAcesso ?: alvo.nivelAcesso)
        val adminsAtivos = usuarios.map { if (it.idUser == idAlvo) novo else it }
            .count { ehAdmin(it) && it.idStatus == StatusUsuario.ATIVO }
        if (adminsAtivos == 0) throw ErroRegra("O sistema precisa de pelo menos um administrador ativo.")
        dao.update(novo)
    }
}

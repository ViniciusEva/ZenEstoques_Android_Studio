package br.com.zenestoque.ui.screens

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Business
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Email
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Phone
import androidx.compose.material.icons.rounded.AccountTree
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.CreditCard
import androidx.compose.material.icons.rounded.LocalShipping
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Sell
import androidx.compose.material.icons.rounded.Store
import androidx.compose.material.icons.rounded.Style
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.input.KeyboardType
import br.com.zenestoque.data.repository.Entidade
import br.com.zenestoque.data.repository.ItemCadastro
import br.com.zenestoque.util.Tom

// Textos e campos das telas de categorias.php, marcas.php, tipos.php,
// periodos.php e armazenamentos.php (listagem) e das telas de
// cadastro/edição de cada uma — copiados das views PHP (config/entidades.js).

data class TextosLista(
    val titulo: String, val subtitulo: String, val botaoNovo: String, val tituloTabela: String,
    val placeholderBusca: String, val vazio: String, val vazioTexto: String,
    val excluirTitulo: String, val excluirPergunta: String, val excluirRotulo: String,
)

data class Mensagens(val sucesso: String, val update: String, val excluido: String)

data class TextosForm(
    val tituloNovo: String, val subtituloNovo: String, val botaoNovo: String, val erroNovo: String,
    val tituloEditar: String, val subtituloEditar: String, val botaoEditar: String, val erroEditar: String,
)

data class CampoCadastro(
    val chave: String, val rotulo: String, val placeholder: String,
    val obrigatorio: Boolean = false, val numerico: Boolean = false,
    val icone: ImageVector? = null, val teclado: KeyboardType = KeyboardType.Text,
)

data class ConfigEntidade(
    val icone: ImageVector,
    val tom: Tom,
    val descricao: String? = null,
    val lista: TextosLista,
    val mensagens: Mensagens,
    val form: TextosForm,
    val campos: List<CampoCadastro>,
    val ordenacao: List<Pair<String, String>>,
    val detalheCard: ((ItemCadastro) -> String)? = null,
)

private fun campoNome(placeholder: String) = CampoCadastro("nome", "Nome", placeholder, obrigatorio = true)
private val ORDEM_PADRAO = listOf("id" to "ID", "nome" to "Nome")

val ENTIDADES: Map<Entidade, ConfigEntidade> = mapOf(
    Entidade.CATEGORIA to ConfigEntidade(
        Icons.Rounded.Style, Tom.DANGER,
        lista = TextosLista(
            "Categorias", "Abaixo estão todas categorias .", "Nova", "Categorias no Sistema", "Buscar categoria...",
            "Nenhuma categoria encontrada", "Tente pesquisar outro nome ou limpar os filtros.",
            "Excluir Categoria", "Deseja realmente excluir esta categoria?", "Categoria",
        ),
        mensagens = Mensagens("Categoria cadastrada com sucesso!", "Categoria atualizada com sucesso!", "Categoria excluída com sucesso!"),
        form = TextosForm(
            "Cadastro de Categorias", "Preencha o formulário abaixo para cadastrar a categoria!", "Cadastrar Categoria", "Erro ao cadastrar categoria.",
            "Editar Categorias", "Preencha o formulário abaixo para editar a categoria!", "Atualizar Categoria", "Erro ao atualizar categoria.",
        ),
        campos = listOf(campoNome("Nome da Categoria")),
        ordenacao = ORDEM_PADRAO,
    ),
    Entidade.MARCA to ConfigEntidade(
        Icons.Rounded.Bookmark, Tom.INFO,
        lista = TextosLista(
            "Marcas", "Abaixo estão as marcas cadastradas no sistema.", "Novo", "Marcas no Sistema", "Buscar marca...",
            "Nenhuma marca encontrada", "Tente pesquisar outro nome ou limpar os filtros.",
            "Excluir Marca", "Deseja realmente excluir esta marca?", "Marca",
        ),
        mensagens = Mensagens("Marca cadastrada com sucesso!", "Marca atualizada com sucesso!", "Marca excluída com sucesso!"),
        form = TextosForm(
            "Cadastro de Marcas", "Preencha o formulário abaixo para cadastrar a marca!", "Cadastrar Marca", "Erro ao cadastrar marca.",
            "Editar Marca", "Preencha o formulário abaixo para editar a marca!", "Editar Marca", "Erro ao atualizar marca.",
        ),
        campos = listOf(campoNome("Nome da Marca")),
        ordenacao = ORDEM_PADRAO,
    ),
    Entidade.TIPO to ConfigEntidade(
        Icons.Rounded.AccountTree, Tom.SUCCESS,
        lista = TextosLista(
            "Tipos", "Abaixo estão os Tipos cadastrados no sistema.", "Novo", "Tipos no Sistema", "Buscar tipo...",
            "Nenhum tipo encontrado", "Tente pesquisar outro nome ou limpar os filtros.",
            "Excluir Tipo", "Deseja realmente excluir este tipo?", "Tipo",
        ),
        mensagens = Mensagens("Tipo cadastrado com sucesso!", "Tipo atualizado com sucesso!", "Tipo excluído com sucesso!"),
        form = TextosForm(
            "Cadastro de Tipos", "Preencha o formulário abaixo para cadastrar o tipo!", "Cadastrar Tipo", "Erro ao cadastrar tipo.",
            "Editar Tipo", "Preencha o formulário abaixo para editar o tipo!", "Atualizar Tipo", "Erro ao atualizar tipo.",
        ),
        campos = listOf(campoNome("Nome do Tipo")),
        ordenacao = ORDEM_PADRAO,
    ),
    Entidade.PERIODO to ConfigEntidade(
        Icons.Rounded.Schedule, Tom.NEUTRAL,
        lista = TextosLista(
            "Períodos", "Abaixo estão os períodos cadastrados no sistema.", "Novo", "Períodos no Sistema", "Buscar período...",
            "Nenhum período encontrado", "Tente pesquisar outro nome ou limpar os filtros.",
            "Excluir Período", "Deseja realmente excluir este período?", "Período",
        ),
        mensagens = Mensagens("Período cadastrado com sucesso!", "Período atualizado com sucesso!", "Período excluído com sucesso!"),
        form = TextosForm(
            "Cadastro de Períodos", "Preencha o formulário abaixo para cadastrar o período!", "Cadastrar Período", "Erro ao cadastrar período.",
            "Editar Período", "Preencha o formulário abaixo para editar o período!", "Atualizar Período", "Erro ao atualizar período.",
        ),
        campos = listOf(campoNome("Nome do Período")),
        ordenacao = ORDEM_PADRAO,
    ),
    Entidade.ARMAZENAMENTO to ConfigEntidade(
        Icons.Rounded.Store, Tom.WARNING,
        lista = TextosLista(
            "Armazenamento", "Locais de armazenamento.", "Novo", "Locais de Armazenamento", "Buscar local...",
            "Nenhum local encontrado", "Tente pesquisar outro nome ou limpar os filtros.",
            "Excluir Local", "Deseja realmente excluir este local?", "Local",
        ),
        mensagens = Mensagens("Local cadastrado com sucesso!", "Local atualizado com sucesso!", "Local excluído com sucesso!"),
        form = TextosForm(
            "Cadastro de Local", "Preencha o formulário abaixo para cadastrar o local de armazenamento!",
            "Cadastrar Local de Armazenamento", "Erro ao cadastrar local de armazenamento.",
            "Editar Local de Armazenamento", "Preencha o formulário abaixo para editar o local de armazenamento!",
            "Atualizar Local de Armazenamento", "Erro ao atualizar local de armazenamento.",
        ),
        campos = listOf(
            CampoCadastro("nome", "Nome", "Nome do Local", obrigatorio = true),
            CampoCadastro("local", "Local", "Endereço do Local"),
            CampoCadastro("capacidade", "Capacidade", "Capacidade de Armazenamento", numerico = true, teclado = KeyboardType.Number),
        ),
        ordenacao = listOf("id" to "ID", "nome" to "Nome", "local" to "Local", "capacidade" to "Capacidade"),
        detalheCard = { it["local"] },
    ),
    Entidade.FORNECEDOR to ConfigEntidade(
        Icons.Rounded.LocalShipping, Tom.PURPLE, "Quem abastece a loja",
        lista = TextosLista(
            "Fornecedores", "Empresas que fornecem os produtos.", "Novo", "Fornecedores", "Buscar fornecedor, CNPJ, contato...",
            "Nenhum fornecedor encontrado", "Tente pesquisar outro nome ou cadastre um fornecedor.",
            "Excluir Fornecedor", "Deseja realmente excluir este fornecedor?", "Fornecedor",
        ),
        mensagens = Mensagens("Fornecedor cadastrado com sucesso!", "Fornecedor atualizado com sucesso!", "Fornecedor excluído com sucesso!"),
        form = TextosForm(
            "Cadastro de Fornecedor", "Preencha o formulário abaixo para cadastrar o fornecedor!", "Cadastrar Fornecedor", "Erro ao cadastrar fornecedor.",
            "Editar Fornecedor", "Preencha o formulário abaixo para editar o fornecedor!", "Atualizar Fornecedor", "Erro ao atualizar fornecedor.",
        ),
        campos = listOf(
            CampoCadastro("nome", "Nome", "Razão social ou nome fantasia", obrigatorio = true, icone = Icons.Outlined.Business),
            CampoCadastro("cnpj", "CNPJ", "00.000.000/0000-00", icone = Icons.Outlined.Description, teclado = KeyboardType.Number),
            CampoCadastro("contato", "Pessoa de contato", "Nome do vendedor/representante", icone = Icons.Outlined.Person),
            CampoCadastro("telefone", "Telefone", "(00) 00000-0000", icone = Icons.Outlined.Phone, teclado = KeyboardType.Phone),
            CampoCadastro("email", "Email", "contato@fornecedor.com", icone = Icons.Outlined.Email, teclado = KeyboardType.Email),
        ),
        ordenacao = listOf("id" to "ID", "nome" to "Nome", "contato" to "Contato"),
        detalheCard = { listOf(it["contato"], it["telefone"]).filter { s -> s.isNotEmpty() }.joinToString(" · ") },
    ),
    Entidade.FORMA_PAGAMENTO to ConfigEntidade(
        Icons.Rounded.CreditCard, Tom.SUCCESS, "Pix, cartão, dinheiro...",
        lista = TextosLista(
            "Formas de Pagamento", "Como os clientes pagam as vendas.", "Nova", "Formas de Pagamento", "Buscar forma de pagamento...",
            "Nenhuma forma de pagamento encontrada", "Tente pesquisar outro nome ou cadastre uma nova.",
            "Excluir Forma de Pagamento", "Deseja realmente excluir esta forma de pagamento?", "Forma de pagamento",
        ),
        mensagens = Mensagens(
            "Forma de pagamento cadastrada com sucesso!", "Forma de pagamento atualizada com sucesso!", "Forma de pagamento excluída com sucesso!",
        ),
        form = TextosForm(
            "Nova Forma de Pagamento", "Preencha o formulário abaixo para cadastrar a forma de pagamento!",
            "Cadastrar Forma de Pagamento", "Erro ao cadastrar forma de pagamento.",
            "Editar Forma de Pagamento", "Preencha o formulário abaixo para editar a forma de pagamento!",
            "Atualizar Forma de Pagamento", "Erro ao atualizar forma de pagamento.",
        ),
        campos = listOf(campoNome("Ex.: Pix")),
        ordenacao = ORDEM_PADRAO,
    ),
)

fun config(e: Entidade): ConfigEntidade = ENTIDADES.getValue(e)

// Itens do botão "Novo" da tela de produtos (dropdown do produtos.php)
data class ItemNovo(val rotulo: String, val valor: String, val icone: ImageVector, val tom: Tom)

val MENU_NOVO_PRODUTOS = listOf(
    ItemNovo("Produto", "produto", Icons.Rounded.Sell, Tom.PURPLE),
    ItemNovo("Marca", "marca", Icons.Rounded.Bookmark, Tom.INFO),
    ItemNovo("Tipo", "tipo", Icons.Rounded.AccountTree, Tom.SUCCESS),
    ItemNovo("Local", "armazenamento", Icons.Rounded.Store, Tom.WARNING),
    ItemNovo("Categoria", "categoria", Icons.Rounded.Style, Tom.DANGER),
    ItemNovo("Período", "periodo", Icons.Rounded.Schedule, Tom.NEUTRAL),
    ItemNovo("Fornecedor", "fornecedor", Icons.Rounded.LocalShipping, Tom.PURPLE),
    ItemNovo("Pagamento", "forma_pagamento", Icons.Rounded.CreditCard, Tom.SUCCESS),
)

package br.com.zenestoque.data.repository

import br.com.zenestoque.data.local.AppDatabase
import br.com.zenestoque.data.local.Armazenamento
import br.com.zenestoque.data.local.Categoria
import br.com.zenestoque.data.local.FormaPagamento
import br.com.zenestoque.data.local.Fornecedor
import br.com.zenestoque.data.local.Marca
import br.com.zenestoque.data.local.Periodo
import br.com.zenestoque.data.local.Tipo
import br.com.zenestoque.util.Coluna
import br.com.zenestoque.util.ErroRegra
import br.com.zenestoque.util.LOCALE_BR
import br.com.zenestoque.util.Ordem
import br.com.zenestoque.util.Pagina
import br.com.zenestoque.util.paraNumero
import br.com.zenestoque.util.selectDashboard
import java.text.Collator

// Os cadastros auxiliares (categorias.php, marcas.php, tipos.php,
// periodos.php, armazenamentos.php + fornecedores e formas de pagamento da
// versão 2) usam as mesmas telas genéricas. Este repositório faz o papel da
// "fábrica de DAOs simples" (CrudDao.js): insert, selectAll, selectById,
// update, delete e selectDashboard.

enum class Entidade(val chave: String) {
    CATEGORIA("categoria"),
    MARCA("marca"),
    TIPO("tipo"),
    PERIODO("periodo"),
    ARMAZENAMENTO("armazenamento"),
    FORNECEDOR("fornecedor"),
    FORMA_PAGAMENTO("forma_pagamento");

    companion object {
        fun de(chave: String?) = entries.firstOrNull { it.chave == chave } ?: CATEGORIA
    }
}

// Uma linha de qualquer cadastro: id, nome e os outros campos como texto
data class ItemCadastro(val id: Int, val nome: String, val campos: Map<String, String> = emptyMap()) {
    operator fun get(chave: String): String = if (chave == "nome") nome else campos[chave] ?: ""
}

data class Opcao<T>(val valor: T, val rotulo: String)

class CadastroRepository(private val db: AppDatabase) {
    private val collator = Collator.getInstance(LOCALE_BR)

    private suspend fun status(): Map<Int, String> = db.statusDao().todos().associate { it.idStatus to it.nome }

    // SELECT ... LEFT JOIN status (sem paginação, na ordem do id)
    suspend fun listar(e: Entidade): List<ItemCadastro> = when (e) {
        Entidade.CATEGORIA -> db.categoriaDao().todos().map { ItemCadastro(it.idCategoria, it.nome) }
        Entidade.MARCA -> db.marcaDao().todos().map { ItemCadastro(it.idMarca, it.nome) }
        Entidade.TIPO -> db.tipoDao().todos().map { ItemCadastro(it.idTipo, it.nome) }
        Entidade.PERIODO -> db.periodoDao().todos().map { ItemCadastro(it.idPeriodo, it.nome) }
        Entidade.FORMA_PAGAMENTO -> db.formaPagamentoDao().todos().map { ItemCadastro(it.idFormaPagamento, it.nome) }
        Entidade.ARMAZENAMENTO -> {
            val s = status()
            db.armazenamentoDao().todos().map {
                ItemCadastro(
                    it.idArmazenamento, it.nome,
                    mapOf("local" to it.local, "capacidade" to (it.capacidade?.toString() ?: ""), "status" to (s[it.idStatus] ?: "")),
                )
            }
        }
        Entidade.FORNECEDOR -> {
            val s = status()
            db.fornecedorDao().todos().map {
                ItemCadastro(
                    it.idFornecedor, it.nome,
                    mapOf("cnpj" to it.cnpj, "telefone" to it.telefone, "email" to it.email, "contato" to it.contato, "status" to (s[it.idStatus] ?: "")),
                )
            }
        }
    }

    // Para os selects: ordem alfabética (períodos ficam na ordem do id, como no PHP)
    suspend fun opcoes(e: Entidade): List<Opcao<Int>> {
        val l = listar(e)
        val ordenada = if (e == Entidade.PERIODO) l.sortedBy { it.id } else l.sortedWith { a, b -> collator.compare(a.nome, b.nome) }
        return ordenada.map {
            val rotulo = if (e == Entidade.ARMAZENAMENTO && it["local"].isNotEmpty()) "${it.nome} · ${it["local"]}" else it.nome
            Opcao(it.id, rotulo)
        }
    }

    suspend fun selectDashboard(e: Entidade, busca: String, ordenarPor: String, ordem: Ordem, pagina: Int): Pagina<ItemCadastro> {
        val buscaEm: List<(ItemCadastro) -> Any?> = when (e) {
            Entidade.ARMAZENAMENTO -> listOf({ it.nome }, { it["local"] }, { it["capacidade"] }, { it["status"] })
            Entidade.FORNECEDOR -> listOf({ it.nome }, { it["cnpj"] }, { it["telefone"] }, { it["email"] }, { it["contato"] })
            else -> listOf({ it.nome })
        }
        val colunas = listOf<Coluna<ItemCadastro>>(
            Coluna("id") { it.id },
            Coluna("nome") { it.nome },
            Coluna("local") { it["local"] },
            Coluna("capacidade") { it["capacidade"].toIntOrNull() },
            Coluna("contato") { it["contato"] },
        )
        return selectDashboard(listar(e), busca, buscaEm, colunas, ordenarPor, ordem, pagina)
    }

    suspend fun selectById(e: Entidade, id: Int): ItemCadastro? = listar(e).firstOrNull { it.id == id }

    suspend fun contar(e: Entidade): Int = listar(e).size

    // INSERT (id = null) ou UPDATE
    suspend fun salvar(e: Entidade, id: Int?, v: Map<String, String>) {
        val nome = (v["nome"] ?: "").trim()
        fun t(k: String) = (v[k] ?: "").trim()
        when (e) {
            Entidade.CATEGORIA -> if (id == null) db.categoriaDao().insert(Categoria(nome = nome)) else db.categoriaDao().update(Categoria(id, nome))
            Entidade.MARCA -> if (id == null) db.marcaDao().insert(Marca(nome = nome)) else db.marcaDao().update(Marca(id, nome))
            Entidade.TIPO -> if (id == null) db.tipoDao().insert(Tipo(nome = nome)) else db.tipoDao().update(Tipo(id, nome))
            Entidade.PERIODO -> if (id == null) db.periodoDao().insert(Periodo(nome = nome)) else db.periodoDao().update(Periodo(id, nome))
            Entidade.FORMA_PAGAMENTO -> if (id == null) db.formaPagamentoDao().insert(FormaPagamento(nome = nome)) else db.formaPagamentoDao().update(FormaPagamento(id, nome))
            Entidade.ARMAZENAMENTO -> {
                val cap = paraNumero(v["capacidade"])?.toInt()
                // Novo local nasce com id_status = 1 (controllerArmazenamento.php)
                if (id == null) db.armazenamentoDao().insert(Armazenamento(nome = nome, local = t("local"), capacidade = cap, idStatus = 1))
                else {
                    val atual = db.armazenamentoDao().porId(id) ?: throw ErroRegra("Registro não encontrado.")
                    db.armazenamentoDao().update(atual.copy(nome = nome, local = t("local"), capacidade = cap))
                }
            }
            Entidade.FORNECEDOR -> {
                if (id == null) {
                    db.fornecedorDao().insert(Fornecedor(nome = nome, cnpj = t("cnpj"), telefone = t("telefone"), email = t("email"), contato = t("contato"), idStatus = 1))
                } else {
                    val atual = db.fornecedorDao().porId(id) ?: throw ErroRegra("Registro não encontrado.")
                    db.fornecedorDao().update(atual.copy(nome = nome, cnpj = t("cnpj"), telefone = t("telefone"), email = t("email"), contato = t("contato")))
                }
            }
        }
    }

    // DELETE: no MySQL a FOREIGN KEY impediria apagar um registro em uso
    suspend fun delete(e: Entidade, id: Int) {
        val (emUso, mensagem) = when (e) {
            Entidade.CATEGORIA -> (db.produtoDao().contarPorCategoria(id) > 0) to "Não é possível excluir: existem produtos nesta categoria."
            Entidade.MARCA -> (db.produtoDao().contarPorMarca(id) > 0) to "Não é possível excluir: existem produtos desta marca."
            Entidade.TIPO -> (db.produtoDao().contarPorTipo(id) > 0) to "Não é possível excluir: existem produtos deste tipo."
            Entidade.PERIODO -> (db.vendaDao().contarPorPeriodo(id) > 0) to "Não é possível excluir: existem vendas neste período."
            Entidade.ARMAZENAMENTO -> (db.estoqueDao().contarPorArmazenamento(id) > 0 || db.vendaDao().contarPorArmazenamento(id) > 0) to
                "Não é possível excluir: existe estoque ou venda neste local."
            Entidade.FORNECEDOR -> (db.produtoDao().contarPorFornecedor(id) > 0) to "Não é possível excluir: existem produtos deste fornecedor."
            Entidade.FORMA_PAGAMENTO -> (db.vendaDao().contarPorFormaPagamento(id) > 0) to "Não é possível excluir: existem vendas com esta forma de pagamento."
        }
        if (emUso) throw ErroRegra(mensagem)
        when (e) {
            Entidade.CATEGORIA -> db.categoriaDao().excluir(id)
            Entidade.MARCA -> db.marcaDao().excluir(id)
            Entidade.TIPO -> db.tipoDao().excluir(id)
            Entidade.PERIODO -> db.periodoDao().excluir(id)
            Entidade.ARMAZENAMENTO -> db.armazenamentoDao().excluir(id)
            Entidade.FORNECEDOR -> db.fornecedorDao().excluir(id)
            Entidade.FORMA_PAGAMENTO -> db.formaPagamentoDao().excluir(id)
        }
    }
}

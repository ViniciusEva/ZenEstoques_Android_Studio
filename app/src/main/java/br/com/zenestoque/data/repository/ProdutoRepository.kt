package br.com.zenestoque.data.repository

import br.com.zenestoque.data.local.AppDatabase
import br.com.zenestoque.data.local.Produto
import br.com.zenestoque.util.Coluna
import br.com.zenestoque.util.ErroRegra
import br.com.zenestoque.util.Ordem
import br.com.zenestoque.util.Pagina
import br.com.zenestoque.util.agoraISO
import br.com.zenestoque.util.arred
import br.com.zenestoque.util.selectDashboard

// SELECT p.*, p.preco - p.custo AS lucro, c.nome AS categoria, t.nome AS tipo,
//        m.nome AS marca, s.nome AS status FROM produto p LEFT JOIN ...
data class ProdutoLinha(
    val p: Produto,
    val lucro: Double,
    val categoria: String,
    val tipo: String,
    val marca: String,
    val status: String,
    val fornecedor: String,
    val estoqueTotal: Int,
) {
    val margem: Int get() = if (p.preco > 0) Math.round(lucro / p.preco * 100).toInt() else 0
}

// Dados digitados no formulário de produto
data class ProdutoForm(
    val nome: String,
    val preco: Double?,
    val custo: Double?,
    val descricao: String,
    val idCategoria: Int?,
    val idTipo: Int?,
    val idMarca: Int?,
    val codigoBarras: String,
    val estoqueMinimo: String,
    val idFornecedor: Int?,
    val validadeDias: String,
)

// Espelho do ProdutoDao.php + regras do controllerProduto.php
class ProdutoRepository(private val db: AppDatabase) {
    private val dao = db.produtoDao()

    val colunas = listOf<Coluna<ProdutoLinha>>(
        Coluna("id_produto") { it.p.idProduto },
        Coluna("nome") { it.p.nome },
        Coluna("preco") { it.p.preco },
        Coluna("custo") { it.p.custo },
        Coluna("lucro") { it.lucro },
        Coluna("categoria") { it.categoria },
        Coluna("tipo") { it.tipo },
        Coluna("marca") { it.marca },
        Coluna("status") { it.status },
        Coluna("estoque_total") { it.estoqueTotal },
        Coluna("fornecedor") { it.fornecedor },
    )

    suspend fun selectTodos(): List<ProdutoLinha> {
        val cat = db.categoriaDao().todos().associate { it.idCategoria to it.nome }
        val tip = db.tipoDao().todos().associate { it.idTipo to it.nome }
        val mar = db.marcaDao().todos().associate { it.idMarca to it.nome }
        val sta = db.statusDao().todos().associate { it.idStatus to it.nome }
        val forn = db.fornecedorDao().todos().associate { it.idFornecedor to it.nome }
        // Quantidade total do produto somando todos os locais
        val total = db.estoqueDao().todos().groupBy { it.idProduto }.mapValues { (_, l) -> l.sumOf { it.quantidade } }
        return dao.todos().map { p ->
            ProdutoLinha(
                p = p,
                lucro = arred(p.preco - p.custo),
                categoria = cat[p.idCategoria] ?: "",
                tipo = tip[p.idTipo] ?: "",
                marca = mar[p.idMarca] ?: "",
                status = sta[p.idStatus] ?: "",
                fornecedor = forn[p.idFornecedor] ?: "",
                estoqueTotal = total[p.idProduto] ?: 0,
            )
        }
    }

    suspend fun selectDashboard(busca: String, ordenarPor: String, ordem: Ordem, pagina: Int): Pagina<ProdutoLinha> =
        selectDashboard(
            selectTodos(), busca,
            listOf(
                { it.p.nome }, { it.p.descricao }, { it.p.preco }, { it.p.custo }, { it.lucro }, { it.categoria },
                { it.tipo }, { it.marca }, { it.status }, { it.fornecedor }, { it.p.codigoBarras },
            ),
            colunas, ordenarPor, ordem, pagina,
        )

    suspend fun selectById(id: Int): Produto? = dao.porId(id)

    private fun validar(f: ProdutoForm) {
        if (f.nome.isBlank()) throw ErroRegra("Informe o nome do produto.")
        if (f.preco == null) throw ErroRegra("Informe o preço do produto.")
    }

    // Código de barras não pode repetir entre produtos
    private suspend fun garantirCodigoUnico(codigo: String, ignorarId: Int? = null) {
        val c = codigo.trim()
        if (c.isEmpty()) return
        if (dao.todos().any { it.codigoBarras.trim() == c && it.idProduto != ignorarId }) {
            throw ErroRegra("Já existe um produto com este código de barras.")
        }
    }

    private fun aplicar(base: Produto, f: ProdutoForm) = base.copy(
        nome = f.nome.trim(),
        preco = f.preco ?: 0.0,
        custo = f.custo ?: 0.0,
        descricao = f.descricao,
        idCategoria = f.idCategoria,
        idTipo = f.idTipo,
        idMarca = f.idMarca,
        codigoBarras = f.codigoBarras.trim(),
        estoqueMinimo = maxOf(0, f.estoqueMinimo.toIntOrNull() ?: 0),
        idFornecedor = f.idFornecedor,
        // Versão 4: prazo de validade padrão (vazio = não perecível)
        validadeDias = f.validadeDias.toIntOrNull()?.takeIf { it > 0 },
        updatedAt = agoraISO(),
    )

    // acao = "Salvar" (id_status = 1, como no controller)
    suspend fun insert(f: ProdutoForm) {
        validar(f)
        garantirCodigoUnico(f.codigoBarras)
        dao.insert(aplicar(Produto(nome = "", preco = 0.0, idStatus = 1, createdAt = agoraISO()), f))
    }

    // acao = "Update"
    suspend fun update(id: Int, f: ProdutoForm) {
        validar(f)
        garantirCodigoUnico(f.codigoBarras, id)
        val atual = dao.porId(id) ?: throw ErroRegra("Registro não encontrado.")
        dao.update(aplicar(atual, f))
    }

    // acao = "Delete" (a FK estoque.id_produto impede apagar produto com estoque)
    suspend fun delete(id: Int) {
        if (db.estoqueDao().contarPorProduto(id) > 0 || db.vendaDao().contarPorProduto(id) > 0) {
            throw ErroRegra("Não é possível excluir: este produto possui estoque ou vendas registradas.")
        }
        dao.excluir(id)
    }
}

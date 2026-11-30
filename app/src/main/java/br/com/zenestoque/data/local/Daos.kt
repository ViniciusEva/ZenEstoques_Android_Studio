package br.com.zenestoque.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update

// DAOs do Room: só leitura e gravação das tabelas. As regras de negócio
// (equivalentes aos DAOs PHP / React Native) ficam em data/repository.

interface BaseDao<T> {
    @Insert
    suspend fun insert(item: T): Long

    @Insert
    suspend fun insertAll(itens: List<T>)

    @Update
    suspend fun update(item: T)
}

@Dao
interface StatusDao : BaseDao<Status> {
    @Query("SELECT * FROM status ORDER BY id_status")
    suspend fun todos(): List<Status>

    @Query("SELECT * FROM status WHERE id_status = :id")
    suspend fun porId(id: Int): Status?

    @Query("DELETE FROM status WHERE id_status = :id")
    suspend fun excluir(id: Int)
}

@Dao
interface CategoriaDao : BaseDao<Categoria> {
    @Query("SELECT * FROM categoria")
    suspend fun todos(): List<Categoria>

    @Query("SELECT * FROM categoria WHERE id_categoria = :id")
    suspend fun porId(id: Int): Categoria?

    @Query("DELETE FROM categoria WHERE id_categoria = :id")
    suspend fun excluir(id: Int)
}

@Dao
interface TipoDao : BaseDao<Tipo> {
    @Query("SELECT * FROM tipo")
    suspend fun todos(): List<Tipo>

    @Query("SELECT * FROM tipo WHERE id_tipo = :id")
    suspend fun porId(id: Int): Tipo?

    @Query("DELETE FROM tipo WHERE id_tipo = :id")
    suspend fun excluir(id: Int)
}

@Dao
interface MarcaDao : BaseDao<Marca> {
    @Query("SELECT * FROM marca")
    suspend fun todos(): List<Marca>

    @Query("SELECT * FROM marca WHERE id_marca = :id")
    suspend fun porId(id: Int): Marca?

    @Query("DELETE FROM marca WHERE id_marca = :id")
    suspend fun excluir(id: Int)
}

@Dao
interface PeriodoDao : BaseDao<Periodo> {
    @Query("SELECT * FROM periodo ORDER BY id_periodo")
    suspend fun todos(): List<Periodo>

    @Query("SELECT * FROM periodo WHERE id_periodo = :id")
    suspend fun porId(id: Int): Periodo?

    @Query("DELETE FROM periodo WHERE id_periodo = :id")
    suspend fun excluir(id: Int)
}

@Dao
interface ArmazenamentoDao : BaseDao<Armazenamento> {
    @Query("SELECT * FROM armazenamento")
    suspend fun todos(): List<Armazenamento>

    @Query("SELECT * FROM armazenamento WHERE id_armazenamento = :id")
    suspend fun porId(id: Int): Armazenamento?

    @Query("DELETE FROM armazenamento WHERE id_armazenamento = :id")
    suspend fun excluir(id: Int)
}

@Dao
interface FornecedorDao : BaseDao<Fornecedor> {
    @Query("SELECT * FROM fornecedor")
    suspend fun todos(): List<Fornecedor>

    @Query("SELECT * FROM fornecedor WHERE id_fornecedor = :id")
    suspend fun porId(id: Int): Fornecedor?

    @Query("DELETE FROM fornecedor WHERE id_fornecedor = :id")
    suspend fun excluir(id: Int)
}

@Dao
interface FormaPagamentoDao : BaseDao<FormaPagamento> {
    @Query("SELECT * FROM forma_pagamento")
    suspend fun todos(): List<FormaPagamento>

    @Query("SELECT * FROM forma_pagamento WHERE id_forma_pagamento = :id")
    suspend fun porId(id: Int): FormaPagamento?

    @Query("DELETE FROM forma_pagamento WHERE id_forma_pagamento = :id")
    suspend fun excluir(id: Int)
}

@Dao
interface ProdutoDao : BaseDao<Produto> {
    @Query("SELECT * FROM produto")
    suspend fun todos(): List<Produto>

    @Query("SELECT * FROM produto WHERE id_produto = :id")
    suspend fun porId(id: Int): Produto?

    @Query("DELETE FROM produto WHERE id_produto = :id")
    suspend fun excluir(id: Int)

    @Query("SELECT COUNT(*) FROM produto WHERE id_categoria = :id")
    suspend fun contarPorCategoria(id: Int): Int

    @Query("SELECT COUNT(*) FROM produto WHERE id_tipo = :id")
    suspend fun contarPorTipo(id: Int): Int

    @Query("SELECT COUNT(*) FROM produto WHERE id_marca = :id")
    suspend fun contarPorMarca(id: Int): Int

    @Query("SELECT COUNT(*) FROM produto WHERE id_fornecedor = :id")
    suspend fun contarPorFornecedor(id: Int): Int
}

@Dao
interface EstoqueDao : BaseDao<Estoque> {
    @Query("SELECT * FROM estoque")
    suspend fun todos(): List<Estoque>

    @Query("SELECT * FROM estoque WHERE id_estoque = :id")
    suspend fun porId(id: Int): Estoque?

    @Query("SELECT * FROM estoque WHERE id_produto = :idProduto AND id_armazenamento = :idArmazenamento ORDER BY id_estoque")
    suspend fun doLocal(idProduto: Int, idArmazenamento: Int): List<Estoque>

    @Query("DELETE FROM estoque WHERE id_estoque = :id")
    suspend fun excluir(id: Int)

    @Query("SELECT COUNT(*) FROM estoque WHERE id_produto = :id")
    suspend fun contarPorProduto(id: Int): Int

    @Query("SELECT COUNT(*) FROM estoque WHERE id_armazenamento = :id")
    suspend fun contarPorArmazenamento(id: Int): Int
}

@Dao
interface VendaDao : BaseDao<Venda> {
    @Query("SELECT * FROM venda")
    suspend fun todos(): List<Venda>

    @Query("SELECT * FROM venda WHERE id_pedido = :idPedido")
    suspend fun doPedido(idPedido: Int): List<Venda>

    @Query("SELECT COUNT(*) FROM venda WHERE id_produto = :id")
    suspend fun contarPorProduto(id: Int): Int

    @Query("SELECT COUNT(*) FROM venda WHERE id_armazenamento = :id")
    suspend fun contarPorArmazenamento(id: Int): Int

    @Query("SELECT COUNT(*) FROM venda WHERE id_periodo = :id")
    suspend fun contarPorPeriodo(id: Int): Int

    @Query("SELECT COUNT(*) FROM venda WHERE id_forma_pagamento = :id")
    suspend fun contarPorFormaPagamento(id: Int): Int

    @Query("UPDATE venda SET cancelada = 1 WHERE id_venda = :id")
    suspend fun marcarCancelada(id: Int)
}

@Dao
interface UsuarioDao : BaseDao<Usuario> {
    @Query("SELECT * FROM users")
    suspend fun todos(): List<Usuario>

    @Query("SELECT * FROM users WHERE id_user = :id")
    suspend fun porId(id: Int): Usuario?

    @Query("DELETE FROM users WHERE id_user = :id")
    suspend fun excluir(id: Int)
}

@Dao
interface MovimentacaoDao : BaseDao<Movimentacao> {
    @Query("SELECT * FROM movimentacao")
    suspend fun todos(): List<Movimentacao>
}

@Dao
interface PedidoDao : BaseDao<Pedido> {
    @Query("SELECT * FROM pedido")
    suspend fun todos(): List<Pedido>

    @Query("SELECT * FROM pedido WHERE id_pedido = :id")
    suspend fun porId(id: Int): Pedido?
}

@Dao
interface ConfiguracaoDao : BaseDao<Configuracao> {
    @Query("SELECT * FROM configuracao ORDER BY id_configuracao LIMIT 1")
    suspend fun primeira(): Configuracao?
}

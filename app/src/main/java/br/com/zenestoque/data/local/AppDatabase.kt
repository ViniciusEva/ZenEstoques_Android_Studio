package br.com.zenestoque.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

// "Conexao.php" do app: banco SQLite local com as mesmas tabelas do MySQL.
//
// A versão do Room acompanha a versão do banco do projeto (v4: validade de
// perecíveis e promoção automática). Uma mudança de estrutura futura vira a
// versão 5, com um Migration(4, 5) em addMigrations(...), sem perder dados.
@Database(
    entities = [
        Status::class, Categoria::class, Tipo::class, Marca::class, Periodo::class,
        Armazenamento::class, Produto::class, Estoque::class, Venda::class, Usuario::class,
        Fornecedor::class, FormaPagamento::class, Movimentacao::class, Pedido::class,
        Configuracao::class,
    ],
    version = 4,
    exportSchema = false,
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun statusDao(): StatusDao
    abstract fun categoriaDao(): CategoriaDao
    abstract fun tipoDao(): TipoDao
    abstract fun marcaDao(): MarcaDao
    abstract fun periodoDao(): PeriodoDao
    abstract fun armazenamentoDao(): ArmazenamentoDao
    abstract fun produtoDao(): ProdutoDao
    abstract fun estoqueDao(): EstoqueDao
    abstract fun vendaDao(): VendaDao
    abstract fun usuarioDao(): UsuarioDao
    abstract fun fornecedorDao(): FornecedorDao
    abstract fun formaPagamentoDao(): FormaPagamentoDao
    abstract fun movimentacaoDao(): MovimentacaoDao
    abstract fun pedidoDao(): PedidoDao
    abstract fun configuracaoDao(): ConfiguracaoDao

    companion object {
        const val NOME = "zenestoque.db"

        fun criar(context: Context): AppDatabase =
            Room.databaseBuilder(context.applicationContext, AppDatabase::class.java, NOME).build()
    }
}

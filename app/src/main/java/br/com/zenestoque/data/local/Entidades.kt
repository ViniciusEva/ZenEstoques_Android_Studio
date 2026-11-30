package br.com.zenestoque.data.local

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey

// Tabelas do banco local (Room / SQLite). Os nomes das tabelas e das colunas
// são os mesmos do MySQL do sistema PHP (zenestoque.sql) e do app React
// Native, já na versão 4 do banco (ver BANCO_DE_DADOS.md).

@Entity(tableName = "status")
data class Status(
    @PrimaryKey(autoGenerate = true) @ColumnInfo(name = "id_status") val idStatus: Int = 0,
    val nome: String,
)

@Entity(tableName = "categoria")
data class Categoria(
    @PrimaryKey(autoGenerate = true) @ColumnInfo(name = "id_categoria") val idCategoria: Int = 0,
    val nome: String,
)

@Entity(tableName = "tipo")
data class Tipo(
    @PrimaryKey(autoGenerate = true) @ColumnInfo(name = "id_tipo") val idTipo: Int = 0,
    val nome: String,
)

@Entity(tableName = "marca")
data class Marca(
    @PrimaryKey(autoGenerate = true) @ColumnInfo(name = "id_marca") val idMarca: Int = 0,
    val nome: String,
)

@Entity(tableName = "periodo")
data class Periodo(
    @PrimaryKey(autoGenerate = true) @ColumnInfo(name = "id_periodo") val idPeriodo: Int = 0,
    val nome: String,
)

@Entity(tableName = "armazenamento")
data class Armazenamento(
    @PrimaryKey(autoGenerate = true) @ColumnInfo(name = "id_armazenamento") val idArmazenamento: Int = 0,
    val nome: String,
    val local: String = "",
    val capacidade: Int? = null,
    @ColumnInfo(name = "id_status") val idStatus: Int? = 1,
)

// Versão 2
@Entity(tableName = "fornecedor")
data class Fornecedor(
    @PrimaryKey(autoGenerate = true) @ColumnInfo(name = "id_fornecedor") val idFornecedor: Int = 0,
    val nome: String,
    val cnpj: String = "",
    val telefone: String = "",
    val email: String = "",
    val contato: String = "",
    @ColumnInfo(name = "id_status") val idStatus: Int? = 1,
)

// Versão 2
@Entity(tableName = "forma_pagamento")
data class FormaPagamento(
    @PrimaryKey(autoGenerate = true) @ColumnInfo(name = "id_forma_pagamento") val idFormaPagamento: Int = 0,
    val nome: String,
)

// "lucro" não é gravado: no MySQL é uma coluna gerada (preco - custo).
@Entity(tableName = "produto")
data class Produto(
    @PrimaryKey(autoGenerate = true) @ColumnInfo(name = "id_produto") val idProduto: Int = 0,
    val nome: String,
    val preco: Double,
    val custo: Double = 0.0,
    val descricao: String = "",
    @ColumnInfo(name = "id_categoria") val idCategoria: Int? = null,
    @ColumnInfo(name = "id_tipo") val idTipo: Int? = null,
    @ColumnInfo(name = "id_marca") val idMarca: Int? = null,
    @ColumnInfo(name = "id_status") val idStatus: Int? = null,
    @ColumnInfo(name = "codigo_barras") val codigoBarras: String = "",
    @ColumnInfo(name = "estoque_minimo") val estoqueMinimo: Int = 30,
    @ColumnInfo(name = "id_fornecedor") val idFornecedor: Int? = null,
    // Versão 4: prazo de validade padrão em dias (null = não perecível)
    @ColumnInfo(name = "validade_dias") val validadeDias: Int? = null,
    @ColumnInfo(name = "created_at") val createdAt: String? = null,
    @ColumnInfo(name = "updated_at") val updatedAt: String? = null,
)

@Entity(tableName = "estoque")
data class Estoque(
    @PrimaryKey(autoGenerate = true) @ColumnInfo(name = "id_estoque") val idEstoque: Int = 0,
    @ColumnInfo(name = "id_produto") val idProduto: Int,
    @ColumnInfo(name = "id_armazenamento") val idArmazenamento: Int,
    val quantidade: Int,
    @ColumnInfo(name = "id_status") val idStatus: Int? = 1,
    val lote: String = "",
    // Data ISO aaaa-mm-dd
    @ColumnInfo(name = "data_validade") val dataValidade: String? = null,
    @ColumnInfo(name = "updated_at") val updatedAt: String? = null,
)

@Entity(tableName = "venda")
data class Venda(
    @PrimaryKey(autoGenerate = true) @ColumnInfo(name = "id_venda") val idVenda: Int = 0,
    @ColumnInfo(name = "id_pedido") val idPedido: Int? = null,
    val cancelada: Boolean = false,
    @ColumnInfo(name = "id_estoque") val idEstoque: Int? = null,
    @ColumnInfo(name = "id_produto") val idProduto: Int,
    @ColumnInfo(name = "id_armazenamento") val idArmazenamento: Int? = null,
    @ColumnInfo(name = "id_periodo") val idPeriodo: Int? = null,
    val quantidade: Int,
    @ColumnInfo(name = "data_venda") val dataVenda: String,
    @ColumnInfo(name = "valor_unitario") val valorUnitario: Double = 0.0,
    @ColumnInfo(name = "promocao_pct") val promocaoPct: Int = 0,
    @ColumnInfo(name = "custo_unitario") val custoUnitario: Double = 0.0,
    @ColumnInfo(name = "valor_total") val valorTotal: Double = 0.0,
    @ColumnInfo(name = "id_forma_pagamento") val idFormaPagamento: Int? = null,
    @ColumnInfo(name = "id_user") val idUser: Int? = null,
    val observacao: String = "",
    @ColumnInfo(name = "created_at") val createdAt: String? = null,
)

@Entity(tableName = "users")
data class Usuario(
    @PrimaryKey(autoGenerate = true) @ColumnInfo(name = "id_user") val idUser: Int = 0,
    val nome: String,
    val cpf: String = "",
    val email: String,
    val senha: String,
    val telefone: String = "",
    val endereco: String = "",
    val cargo: String? = null,
    @ColumnInfo(name = "nivel_acesso") val nivelAcesso: Int = Nivel.OPERADOR,
    val foto: String? = null,
    @ColumnInfo(name = "id_status") val idStatus: Int = StatusUsuario.PENDENTE,
    @ColumnInfo(name = "created_at") val createdAt: String? = null,
)

// Versão 2: histórico de entradas e saídas
@Entity(tableName = "movimentacao")
data class Movimentacao(
    @PrimaryKey(autoGenerate = true) @ColumnInfo(name = "id_movimentacao") val idMovimentacao: Int = 0,
    @ColumnInfo(name = "id_estoque") val idEstoque: Int,
    @ColumnInfo(name = "id_produto") val idProduto: Int,
    @ColumnInfo(name = "id_armazenamento") val idArmazenamento: Int,
    val tipo: String,
    val quantidade: Int,
    @ColumnInfo(name = "saldo_anterior") val saldoAnterior: Int,
    @ColumnInfo(name = "saldo_atual") val saldoAtual: Int,
    @ColumnInfo(name = "id_user") val idUser: Int? = null,
    @ColumnInfo(name = "id_venda") val idVenda: Int? = null,
    val observacao: String = "",
    @ColumnInfo(name = "created_at") val createdAt: String,
)

// Versão 3: pedido = uma venda do caixa (PDV), com um ou mais itens em "venda"
@Entity(tableName = "pedido")
data class Pedido(
    @PrimaryKey(autoGenerate = true) @ColumnInfo(name = "id_pedido") val idPedido: Int = 0,
    @ColumnInfo(name = "data_pedido") val dataPedido: String,
    @ColumnInfo(name = "created_at") val createdAt: String? = null,
    @ColumnInfo(name = "id_user") val idUser: Int? = null,
    @ColumnInfo(name = "id_forma_pagamento") val idFormaPagamento: Int? = null,
    @ColumnInfo(name = "id_periodo") val idPeriodo: Int? = null,
    val subtotal: Double,
    val desconto: Double = 0.0,
    val total: Double,
    @ColumnInfo(name = "valor_recebido") val valorRecebido: Double? = null,
    val troco: Double = 0.0,
    @ColumnInfo(name = "quantidade_itens") val quantidadeItens: Int,
    val status: String = "concluido",
    val observacao: String = "",
    @ColumnInfo(name = "cancelado_em") val canceladoEm: String? = null,
    @ColumnInfo(name = "cancelado_por") val canceladoPor: Int? = null,
    @ColumnInfo(name = "motivo_cancelamento") val motivoCancelamento: String? = null,
)

// Versão 4: configurações da loja (uma linha): promoção automática por validade
@Entity(tableName = "configuracao")
data class Configuracao(
    @PrimaryKey(autoGenerate = true) @ColumnInfo(name = "id_configuracao") val idConfiguracao: Int = 1,
    @ColumnInfo(name = "promo_ativa") val promoAtiva: Boolean = true,
    @ColumnInfo(name = "promo_amarelo") val promoAmarelo: Int = 15,
    @ColumnInfo(name = "promo_vermelho") val promoVermelho: Int = 30,
)

// Situação dos usuários e níveis de acesso (versão 3)
object StatusUsuario {
    const val ATIVO = 1
    const val PENDENTE = 2
    const val BLOQUEADO = 5
}

object Nivel {
    const val ADMIN = 1
    const val OPERADOR = 2
}

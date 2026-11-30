package br.com.zenestoque.data.repository

import br.com.zenestoque.data.local.AppDatabase
import br.com.zenestoque.data.local.Configuracao
import br.com.zenestoque.data.local.Estoque
import br.com.zenestoque.data.local.Movimentacao
import br.com.zenestoque.data.local.Usuario
import br.com.zenestoque.util.Coluna
import br.com.zenestoque.util.ErroRegra
import br.com.zenestoque.util.Ordem
import br.com.zenestoque.util.Pagina
import br.com.zenestoque.util.Tom
import br.com.zenestoque.util.agoraISO
import br.com.zenestoque.util.selectDashboard

// Histórico de movimentações do estoque (tabela nova na versão 2).
// Toda entrada, saída ou novo cadastro de estoque grava uma linha aqui,
// com o saldo antes e depois e quem fez a operação.

enum class TipoMovimentacao(val chave: String, val rotulo: String, val tom: Tom, val sinal: String) {
    ENTRADA("entrada", "Entrada", Tom.SUCCESS, "+"),
    SAIDA("saida", "Saída", Tom.DANGER, "−"),
    AJUSTE("ajuste", "Ajuste", Tom.WARNING, "±"),
    PERDA("perda", "Perda", Tom.DANGER, "−"),
    TRANSFERENCIA("transferencia", "Transferência", Tom.INFO, "⇄"),
    ESTORNO("estorno", "Estorno", Tom.PURPLE, "+");

    companion object {
        fun de(chave: String) = entries.firstOrNull { it.chave == chave } ?: AJUSTE
    }
}

data class MovimentacaoLinha(
    val m: Movimentacao,
    val produto: String,
    val armazenamento: String,
    val usuario: String,
)

data class ResumoMovimentacao(val total: Int = 0, val entradas: Int = 0, val saidas: Int = 0)

class MovimentacaoRepository(private val db: AppDatabase) {

    suspend fun registrar(
        estoque: Estoque, tipo: String, quantidade: Int, saldoAnterior: Int, saldoAtual: Int,
        idUser: Int? = null, idVenda: Int? = null, observacao: String = "",
    ) {
        db.movimentacaoDao().insert(
            Movimentacao(
                idEstoque = estoque.idEstoque, idProduto = estoque.idProduto, idArmazenamento = estoque.idArmazenamento,
                tipo = tipo, quantidade = quantidade, saldoAnterior = saldoAnterior, saldoAtual = saldoAtual,
                idUser = idUser, idVenda = idVenda, observacao = observacao, createdAt = agoraISO(),
            ),
        )
    }

    suspend fun selectDashboard(busca: String, tipo: String?, ordem: Ordem, pagina: Int): Pagina<MovimentacaoLinha> {
        val prod = db.produtoDao().todos().associate { it.idProduto to it.nome }
        val loc = db.armazenamentoDao().todos().associate { it.idArmazenamento to it.nome }
        val usu = db.usuarioDao().todos().associate { it.idUser to it.nome }
        val linhas = db.movimentacaoDao().todos()
            .filter { tipo == null || it.tipo == tipo }
            .map { MovimentacaoLinha(it, prod[it.idProduto] ?: "Produto excluído", loc[it.idArmazenamento] ?: "—", usu[it.idUser] ?: "") }
        return selectDashboard(
            linhas, busca,
            listOf({ it.produto }, { it.armazenamento }, { it.usuario }, { it.m.observacao }, { it.m.tipo }),
            listOf(Coluna("id_movimentacao") { it.m.idMovimentacao }),
            "id_movimentacao", ordem, pagina,
        )
    }

    suspend fun resumo(): ResumoMovimentacao {
        val movs = db.movimentacaoDao().todos()
        fun soma(vararg tipos: String) = movs.filter { it.tipo in tipos }.sumOf { it.quantidade }
        return ResumoMovimentacao(movs.size, soma("entrada", "estorno"), soma("saida", "perda"))
    }
}

// Configurações da loja (tabela configuracao, uma linha só).
// Versão 4: promoção automática dos lotes perto de vencer.
class ConfiguracaoRepository(private val db: AppDatabase) {
    suspend fun get(): Configuracao = db.configuracaoDao().primeira() ?: Configuracao()

    suspend fun salvarPromocao(usuario: Usuario?, promoAtiva: Boolean, promoAmarelo: Int, promoVermelho: Int): Configuracao {
        if (!ehAdmin(usuario)) throw ErroRegra("Só o administrador muda a promoção automática.")
        if (promoAmarelo !in 0..80 || promoVermelho !in 0..80) throw ErroRegra("Use descontos entre 0% e 80%.")
        if (promoVermelho < promoAmarelo) throw ErroRegra("O desconto de até 2 dias deve ser maior ou igual ao de 3 a 7 dias.")
        val linha = db.configuracaoDao().primeira()
        val nova = (linha ?: Configuracao()).copy(promoAtiva = promoAtiva, promoAmarelo = promoAmarelo, promoVermelho = promoVermelho)
        if (linha != null) db.configuracaoDao().update(nova) else db.configuracaoDao().insert(nova)
        return nova
    }
}

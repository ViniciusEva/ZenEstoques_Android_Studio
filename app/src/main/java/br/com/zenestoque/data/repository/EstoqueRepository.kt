package br.com.zenestoque.data.repository

import androidx.room.withTransaction
import br.com.zenestoque.data.local.AppDatabase
import br.com.zenestoque.data.local.Estoque
import br.com.zenestoque.data.local.Usuario
import br.com.zenestoque.util.Coluna
import br.com.zenestoque.util.ErroRegra
import br.com.zenestoque.util.LIMITE_AMARELO
import br.com.zenestoque.util.Ordem
import br.com.zenestoque.util.Pagina
import br.com.zenestoque.util.agoraISO
import br.com.zenestoque.util.diasAte
import br.com.zenestoque.util.selectDashboard
import br.com.zenestoque.util.validadePadrao
import java.time.LocalDate
import java.time.format.DateTimeFormatter

// Espelho do EstoqueDao.php + regras do controllerEstoque.php.
// Versão 2: estoque mínimo por produto, lote/validade e histórico de
// movimentações em toda entrada e saída.

// Dias para considerar um item "vencendo" (faixas amarela e vermelha)
const val DIAS_ALERTA_VALIDADE = LIMITE_AMARELO

// Lote automático: L + data da entrada (aammdd)
fun loteAutomatico(d: LocalDate = LocalDate.now()): String = "L" + d.format(DateTimeFormatter.ofPattern("yyMMdd"))

data class MotivoAjuste(val valor: String, val rotulo: String, val perda: Boolean)

val MOTIVOS_AJUSTE = listOf(
    MotivoAjuste("contagem", "Contagem de inventário", false),
    MotivoAjuste("avaria", "Avaria / quebra", true),
    MotivoAjuste("vencido", "Produto vencido", true),
    MotivoAjuste("furto", "Furto / extravio", true),
    MotivoAjuste("consumo", "Uso interno", true),
)

data class EstoqueLinha(
    val e: Estoque,
    val produtoNome: String,
    val armazenamentoNome: String,
    val armazenamentoLocal: String,
    val capacidade: Int,
    val preco: Double,
    val custo: Double,
    val estoqueMinimo: Int,
    val validadeDias: Int?,
    val totalProduto: Int,
    val baixo: Boolean,
    val diasParaVencer: Int?,
    val vencendo: Boolean,
    val statusNome: String,
)

data class Contagens(val todos: Int = 0, val baixo: Int = 0, val vencendo: Int = 0)

data class LoteNoLocal(val lote: Estoque?, val totalLocal: Int)

enum class ResultadoEntrada { SUCESSO, ENTRADA }

class EstoqueRepository(
    private val db: AppDatabase,
    private val movimentacoes: MovimentacaoRepository,
    private val pedidos: PedidoRepository,
) {
    private val dao = db.estoqueDao()

    val colunas = listOf<Coluna<EstoqueLinha>>(
        Coluna("id_estoque") { it.e.idEstoque },
        Coluna("produto_nome") { it.produtoNome },
        Coluna("armazenamento_nome") { it.armazenamentoNome },
        Coluna("quantidade") { it.e.quantidade },
        Coluna("data_validade") { it.e.dataValidade },
        Coluna("id_status") { it.e.idStatus },
    )

    // Todas as linhas com produto, local, mínimo e validade (sem paginação)
    suspend fun selectTodos(): List<EstoqueLinha> {
        val estoques = dao.todos()
        val produtos = db.produtoDao().todos().associateBy { it.idProduto }
        val locais = db.armazenamentoDao().todos().associateBy { it.idArmazenamento }
        val status = db.statusDao().todos().associate { it.idStatus to it.nome }
        // O mínimo vale para o produto somando todos os locais (versão 3):
        // transferir uma parte para outra prateleira não gera alerta falso.
        val totalPorProduto = estoques.groupBy { it.idProduto }.mapValues { (_, l) -> l.sumOf { it.quantidade } }
        return estoques.map { e ->
            val p = produtos[e.idProduto]
            val l = locais[e.idArmazenamento]
            val minimo = p?.estoqueMinimo ?: 30
            val dias = diasAte(e.dataValidade)
            val total = totalPorProduto[e.idProduto] ?: 0
            EstoqueLinha(
                e = e,
                produtoNome = p?.nome ?: "",
                armazenamentoNome = l?.nome ?: "",
                armazenamentoLocal = l?.local ?: "",
                capacidade = l?.capacidade ?: 0,
                preco = p?.preco ?: 0.0,
                custo = p?.custo ?: 0.0,
                estoqueMinimo = minimo,
                validadeDias = p?.validadeDias,
                totalProduto = total,
                baixo = total < minimo,
                diasParaVencer = dias,
                vencendo = dias != null && dias <= DIAS_ALERTA_VALIDADE,
                statusNome = status[e.idStatus] ?: "",
            )
        }
    }

    suspend fun selectById(id: Int): Estoque? = dao.porId(id)

    // filtro: null (todos), "baixo" (abaixo do mínimo do produto) ou "vencendo"
    suspend fun selectDashboard(busca: String, ordenarPor: String, ordem: Ordem, pagina: Int, filtro: String?): Pagina<EstoqueLinha> =
        selectDashboard(
            selectTodos().filter { filtro == null || (filtro == "baixo" && it.baixo) || (filtro == "vencendo" && it.vencendo) },
            busca,
            listOf({ it.produtoNome }, { it.armazenamentoNome }, { it.e.quantidade }, { it.e.idStatus }, { it.statusNome }, { it.e.lote }),
            colunas, ordenarPor, ordem, pagina,
        )

    suspend fun contagens(): Contagens {
        val l = selectTodos()
        return Contagens(l.size, l.count { it.baixo }, l.count { it.vencendo })
    }

    // Lote do produto no local com a mesma validade (é onde a entrada soma)
    suspend fun buscarLote(idProduto: Int, idArmazenamento: Int, dataValidade: String?): LoteNoLocal {
        val doLocal = dao.doLocal(idProduto, idArmazenamento)
        return LoteNoLocal(doLocal.firstOrNull { it.dataValidade == dataValidade }, doLocal.sumOf { it.quantidade })
    }

    private suspend fun alterarQuantidade(e: Estoque, quantidade: Int, lote: String? = null, dataValidade: String? = e.dataValidade): Estoque {
        val novo = e.copy(quantidade = quantidade, lote = lote ?: e.lote, dataValidade = dataValidade, updatedAt = agoraISO())
        dao.update(novo)
        return novo
    }

    private fun quantidadeValida(quantidade: String): Int {
        val n = quantidade.trim().toIntOrNull()
        if (n == null || n < 1) throw ErroRegra("Informe uma quantidade maior que zero.")
        return n
    }

    // acao = "Salvar": se o mesmo lote (produto + local + validade) já está
    // no local, soma a quantidade (ENTRADA); senão cria um lote novo
    // (SUCESSO). Versão 4: sem validade informada, usa o prazo padrão do
    // produto; perecível sem lote ganha um lote automático pela data.
    suspend fun salvar(
        idProduto: Int?, idArmazenamento: Int?, quantidade: String, lote: String = "",
        dataValidade: String? = null, idUser: Int? = null, observacao: String = "",
    ): ResultadoEntrada = db.withTransaction {
        if (idArmazenamento == null) throw ErroRegra("Selecione o armazenamento.")
        val qtd = quantidadeValida(quantidade)
        val produto = idProduto?.let { db.produtoDao().porId(it) } ?: throw ErroRegra("Produto não encontrado.")
        val validade = dataValidade ?: validadePadrao(produto.validadeDias)
        if (validade != null && (diasAte(validade) ?: 0) < 0) throw ErroRegra("A validade informada já passou. Confira a data.")
        val loteFinal = lote.trim().ifEmpty { if (validade != null && produto.validadeDias != null) loteAutomatico() else "" }

        val doLocal = dao.doLocal(produto.idProduto, idArmazenamento)
        // Mesmo lote = mesma validade; um registro zerado pode ser reaproveitado
        val existente = doLocal.firstOrNull { it.dataValidade == validade } ?: doLocal.firstOrNull { it.quantidade == 0 }
        if (existente != null) {
            val anterior = existente.quantidade
            val atualizado = alterarQuantidade(existente, anterior + qtd, loteFinal.ifEmpty { null }, validade)
            movimentacoes.registrar(atualizado, "entrada", qtd, anterior, anterior + qtd, idUser, observacao = observacao)
            return@withTransaction ResultadoEntrada.ENTRADA
        }

        val novo = Estoque(
            idProduto = produto.idProduto, idArmazenamento = idArmazenamento, quantidade = qtd, idStatus = 1,
            lote = loteFinal, dataValidade = validade, updatedAt = agoraISO(),
        )
        val id = dao.insert(novo).toInt()
        movimentacoes.registrar(
            novo.copy(idEstoque = id), "entrada", qtd, 0, qtd, idUser,
            observacao = observacao.ifEmpty { if (doLocal.isNotEmpty()) "Lote novo (validade diferente)" else "Cadastro no estoque" },
        )
        ResultadoEntrada.SUCESSO
    }

    // Baixa de lote vencido: zera o lote e registra como perda
    suspend fun baixarVencido(id: Int, idUser: Int?) {
        val atual = dao.porId(id) ?: throw ErroRegra("Estoque não encontrado.")
        if ((diasAte(atual.dataValidade) ?: 0) >= 0) throw ErroRegra("Este lote ainda está dentro da validade.")
        if (atual.quantidade <= 0) throw ErroRegra("Este lote já está zerado.")
        ajustar(id, "0", "vencido", idUser)
    }

    // acao = "AdicionarQuantidade"
    suspend fun adicionarQuantidade(id: Int, quantidade: String, idUser: Int?, observacao: String = "") = db.withTransaction {
        val qtd = quantidadeValida(quantidade)
        val atual = dao.porId(id) ?: throw ErroRegra("Estoque não encontrado.")
        val anterior = atual.quantidade
        alterarQuantidade(atual, anterior + qtd)
        movimentacoes.registrar(atual, "entrada", qtd, anterior, anterior + qtd, idUser, observacao = observacao)
    }

    // acao = "RemoverQuantidade": baixa o estoque e registra a venda.
    // Na versão 3 a saída vira um pedido de um item (mesmas regras do caixa).
    suspend fun removerQuantidade(id: Int, quantidade: String, idPeriodo: Int?, idFormaPagamento: Int?, usuario: Usuario?, observacao: String = "") {
        val qtd = quantidadeValida(quantidade)
        if (idPeriodo == null) throw ErroRegra("Selecione o período da venda.")
        val atual = dao.porId(id) ?: throw ErroRegra("Estoque não encontrado.")
        if (qtd > atual.quantidade) throw ErroRegra("Quantidade maior que o estoque atual.")
        pedidos.finalizar(
            itens = listOf(ItemPedido(atual.idProduto, qtd, atual.idEstoque)),
            idFormaPagamento = idFormaPagamento,
            usuario = usuario,
            observacao = observacao,
            idPeriodo = idPeriodo,
            exigirPagamento = false,
        )
    }

    // Transferência entre locais: sai de um, entra no outro (soma se o produto
    // já estiver lá). Lote e validade vão junto.
    suspend fun transferir(id: Int, idDestino: Int?, quantidade: String, idUser: Int?) = db.withTransaction {
        val qtd = quantidadeValida(quantidade)
        if (idDestino == null) throw ErroRegra("Escolha o local de destino.")
        val origem = dao.porId(id) ?: throw ErroRegra("Estoque não encontrado.")
        if (origem.idArmazenamento == idDestino) throw ErroRegra("O destino precisa ser diferente do local atual.")
        val saldoOrigem = origem.quantidade
        if (qtd > saldoOrigem) throw ErroRegra("Quantidade maior que o estoque deste local.")

        val destinoLocal = db.armazenamentoDao().porId(idDestino)
        val origemLocal = db.armazenamentoDao().porId(origem.idArmazenamento)
        var destino = dao.doLocal(origem.idProduto, idDestino).firstOrNull()
        val saldoDestino = destino?.quantidade ?: 0

        alterarQuantidade(origem, saldoOrigem - qtd)
        destino = if (destino != null) {
            alterarQuantidade(destino, saldoDestino + qtd)
        } else {
            val novo = Estoque(
                idProduto = origem.idProduto, idArmazenamento = idDestino, quantidade = qtd, idStatus = 1,
                lote = origem.lote, dataValidade = origem.dataValidade, updatedAt = agoraISO(),
            )
            novo.copy(idEstoque = dao.insert(novo).toInt())
        }
        movimentacoes.registrar(origem, "transferencia", qtd, saldoOrigem, saldoOrigem - qtd, idUser, observacao = "Para ${destinoLocal?.nome ?: "outro local"}")
        movimentacoes.registrar(destino, "transferencia", qtd, saldoDestino, saldoDestino + qtd, idUser, observacao = "Vindo de ${origemLocal?.nome ?: "outro local"}")
    }

    // Ajuste de inventário (contagem) ou baixa por perda/avaria/vencimento.
    // Motivo obrigatório; perdas não viram venda.
    suspend fun ajustar(id: Int, novaQuantidade: String, motivo: String?, idUser: Int?) = db.withTransaction {
        val n = novaQuantidade.trim().toIntOrNull()
        if (n == null || n < 0) throw ErroRegra("Informe a quantidade contada (0 ou mais).")
        if (motivo.isNullOrBlank()) throw ErroRegra("Escolha o motivo do ajuste.")
        val atual = dao.porId(id) ?: throw ErroRegra("Estoque não encontrado.")
        val anterior = atual.quantidade
        if (n == anterior) throw ErroRegra("A quantidade é a mesma de hoje. Nada a ajustar.")
        alterarQuantidade(atual, n)
        val m = MOTIVOS_AJUSTE.firstOrNull { it.valor == motivo }
        val perda = (m?.perda ?: false) && n < anterior
        movimentacoes.registrar(
            atual, if (perda) "perda" else "ajuste", kotlin.math.abs(n - anterior), anterior, n, idUser,
            observacao = m?.rotulo ?: motivo,
        )
    }
}

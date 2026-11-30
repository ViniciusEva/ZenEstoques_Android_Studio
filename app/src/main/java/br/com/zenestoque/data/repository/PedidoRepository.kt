package br.com.zenestoque.data.repository

import androidx.room.withTransaction
import br.com.zenestoque.data.local.AppDatabase
import br.com.zenestoque.data.local.Configuracao
import br.com.zenestoque.data.local.Estoque
import br.com.zenestoque.data.local.Pedido
import br.com.zenestoque.data.local.Produto
import br.com.zenestoque.data.local.Usuario
import br.com.zenestoque.data.local.Venda
import br.com.zenestoque.util.Coluna
import br.com.zenestoque.util.Divisao
import br.com.zenestoque.util.ErroRegra
import br.com.zenestoque.util.LoteVendavel
import br.com.zenestoque.util.Ordem
import br.com.zenestoque.util.Pagina
import br.com.zenestoque.util.agoraISO
import br.com.zenestoque.util.arred
import br.com.zenestoque.util.diasAte
import br.com.zenestoque.util.dividirPorLotes
import br.com.zenestoque.util.formatarMoeda
import br.com.zenestoque.util.hojeISO
import br.com.zenestoque.util.percentualPromocao
import br.com.zenestoque.util.periodoDoHorario
import br.com.zenestoque.util.precoPromocional
import br.com.zenestoque.util.selectDashboard

// Pedidos do caixa (versão 3 do banco). Um pedido junta os itens de uma
// venda: cada item vira uma linha em "venda" e uma saída em "movimentacao".
//
// Regras de negócio:
// - forma de pagamento obrigatória no caixa; em dinheiro, o valor recebido
//   precisa cobrir o total e o troco é calculado;
// - a baixa sai primeiro do lote que vence antes (FEFO), depois do mais antigo;
// - não vende mais do que existe em estoque;
// - desconto de até 10% para operador e até 50% para administrador;
// - vender abaixo do custo só com administrador;
// - cancelar venda só com administrador: o estoque volta (estorno).

object LimiteDesconto {
    const val OPERADOR = 0.10
    const val ADMIN = 0.50
}

data class ItemPedido(val idProduto: Int, val quantidade: Int, val idEstoque: Int? = null)

// Produto da tela Vender, com os lotes vendáveis e a promoção do momento
data class ProdutoVitrine(
    val linha: ProdutoLinha,
    val lotes: List<LoteVendavel>,
    val estoqueTotal: Int,
    val vencidos: Int,
    val promocaoPct: Int,
    val precoPromocional: Double?,
    val qtdPromocao: Int,
) {
    val p: Produto get() = linha.p
}

data class LinhaCalculo(val produto: Produto, val quantidade: Int, val divisao: Divisao)

data class Calculo(
    val linhas: List<LinhaCalculo>,
    val subtotal: Double,
    val desconto: Double,
    val total: Double,
    val custo: Double,
    val lucro: Double,
)

data class ItemRecibo(
    val idProduto: Int,
    val produto: String,
    val quantidade: Int,
    val valorUnitario: Double,
    val valorTotal: Double,
    val custo: Double,
    val promocaoPct: Int,
    val economia: Double,
)

// Pedido com itens, forma de pagamento, vendedor e lucro
data class PedidoLinha(
    val p: Pedido,
    val itens: List<ItemRecibo>,
    val resumoItens: String,
    val formaPagamento: String,
    val usuario: String,
    val periodo: String,
    val lucro: Double,
    val economiaPromocao: Double,
) {
    val cancelado: Boolean get() = p.status == "cancelado"
}

class PedidoRepository(
    private val db: AppDatabase,
    private val produtos: ProdutoRepository,
    private val movimentacoes: MovimentacaoRepository,
    private val configuracao: ConfiguracaoRepository,
) {
    // Ordem de baixa: validade mais próxima primeiro, sem validade por último
    private val ordemFEFO = compareBy<LoteVendavel>({ it.dataValidade ?: "9999-12-31" }, { it.idEstoque })

    // Lotes que podem ser vendidos, em ordem FEFO, com o preço de cada lote.
    // Versão 4: lote vencido não entra; lote perto de vencer recebe a
    // promoção automática (nunca abaixo do custo).
    private fun lotesVendaveis(estoques: List<Estoque>, produto: Produto, cfg: Configuracao): List<LoteVendavel> =
        estoques.filter { it.idProduto == produto.idProduto && it.quantidade > 0 }
            .mapNotNull { e ->
                val dias = diasAte(e.dataValidade)
                if (dias != null && dias < 0) return@mapNotNull null
                val pct = percentualPromocao(dias, cfg)
                LoteVendavel(e.idEstoque, e.idProduto, e.idArmazenamento, e.quantidade, e.dataValidade, dias, pct, precoPromocional(produto.preco, produto.custo, pct))
            }
            .sortedWith(ordemFEFO)

    // Produtos com quantidade vendável e lotes (para a tela Vender)
    suspend fun vitrine(): List<ProdutoVitrine> {
        val linhas = produtos.selectTodos()
        val estoques = db.estoqueDao().todos()
        val cfg = configuracao.get()
        return linhas.map { l ->
            val lotes = lotesVendaveis(estoques, l.p, cfg)
            val promo = lotes.firstOrNull()?.takeIf { it.promocaoPct > 0 }
            ProdutoVitrine(
                linha = l,
                lotes = lotes,
                estoqueTotal = lotes.sumOf { it.quantidade },
                vencidos = estoques.filter { it.idProduto == l.p.idProduto && it.quantidade > 0 && (diasAte(it.dataValidade) ?: 0) < 0 }
                    .sumOf { it.quantidade },
                promocaoPct = promo?.promocaoPct ?: 0,
                precoPromocional = promo?.precoUnitario,
                qtdPromocao = lotes.filter { it.promocaoPct > 0 }.sumOf { it.quantidade },
            )
        }
    }

    // Confere tudo e devolve os números do pedido, sem gravar nada
    suspend fun calcular(itens: List<ItemPedido>, desconto: Double, usuario: Usuario?): Calculo {
        val todos = db.produtoDao().todos()
        val estoques = db.estoqueDao().todos()
        val cfg = configuracao.get()
        var subtotal = 0.0
        var custo = 0.0
        val linhas = itens.map { it ->
            val p = todos.firstOrNull { x -> x.idProduto == it.idProduto } ?: throw ErroRegra("Produto não encontrado.")
            val qtd = it.quantidade
            if (qtd < 1) throw ErroRegra("Quantidade inválida para ${p.nome}.")
            var lotes = lotesVendaveis(estoques, p, cfg)
            if (it.idEstoque != null) {
                val escolhido = estoques.firstOrNull { e -> e.idEstoque == it.idEstoque }
                if (escolhido != null && (diasAte(escolhido.dataValidade) ?: 0) < 0) {
                    throw ErroRegra("Este lote de ${p.nome} está vencido e não pode ser vendido. Registre como perda.")
                }
                lotes = lotes.filter { l -> l.idEstoque == it.idEstoque }
            }
            val divisao = dividirPorLotes(lotes, qtd)
            if (divisao.falta > 0) {
                val disp = lotes.sumOf { l -> l.quantidade }
                throw ErroRegra("Estoque insuficiente para ${p.nome}: disponível $disp${if (it.idEstoque != null) " neste lote" else ""} (lotes vencidos não entram).")
            }
            subtotal += divisao.valor
            custo += qtd * p.custo
            LinhaCalculo(p, qtd, divisao)
        }
        subtotal = arred(subtotal)
        val desc = arred(desconto)
        if (desc < 0) throw ErroRegra("O desconto não pode ser negativo.")
        if (desc > subtotal) throw ErroRegra("O desconto não pode ser maior que o subtotal.")
        val admin = ehAdmin(usuario)
        val limite = if (admin) LimiteDesconto.ADMIN else LimiteDesconto.OPERADOR
        if (subtotal > 0 && desc / subtotal > limite + 1e-9) {
            throw ErroRegra(if (admin) "O desconto máximo é de 50%." else "Desconto acima de 10% precisa de um administrador.")
        }
        val total = arred(subtotal - desc)
        if (total < arred(custo) && !admin) {
            throw ErroRegra("O total (${formatarMoeda(total)}) ficou abaixo do custo (${formatarMoeda(custo)}). Só o administrador pode vender com prejuízo.")
        }
        return Calculo(linhas, subtotal, desc, total, arred(custo), arred(total - custo))
    }

    suspend fun finalizar(
        itens: List<ItemPedido>,
        desconto: Double = 0.0,
        idFormaPagamento: Int?,
        valorRecebido: Double? = null,
        usuario: Usuario?,
        observacao: String = "",
        idPeriodo: Int? = null,
        exigirPagamento: Boolean = true,
    ): Pedido = db.withTransaction {
        if (itens.isEmpty()) throw ErroRegra("Adicione pelo menos um produto.")
        if (exigirPagamento && idFormaPagamento == null) throw ErroRegra("Escolha a forma de pagamento.")
        val calc = calcular(itens, desconto, usuario)

        val forma = idFormaPagamento?.let { db.formaPagamentoDao().porId(it) }
        var recebido: Double? = null
        var troco = 0.0
        if (forma != null && forma.nome.contains("dinheiro", ignoreCase = true)) {
            recebido = arred(valorRecebido ?: calc.total)
            if (recebido < calc.total) throw ErroRegra("Valor recebido menor que o total (${formatarMoeda(calc.total)}).")
            troco = arred(recebido - calc.total)
        }
        val periodo = idPeriodo ?: periodoDoHorario(db.periodoDao().todos(), { it.nome })?.idPeriodo
        val agora = agoraISO()
        val idUser = usuario?.idUser

        val base = Pedido(
            dataPedido = hojeISO(), createdAt = agora, idUser = idUser, idFormaPagamento = idFormaPagamento,
            idPeriodo = periodo, subtotal = calc.subtotal, desconto = calc.desconto, total = calc.total,
            valorRecebido = recebido, troco = troco, quantidadeItens = calc.linhas.sumOf { it.quantidade },
            status = "concluido", observacao = observacao,
        )
        val pedido = base.copy(idPedido = db.pedidoDao().insert(base).toInt())

        // Distribui o desconto proporcionalmente entre as linhas
        val fator = if (calc.subtotal > 0) calc.total / calc.subtotal else 1.0
        var restante = calc.total
        val partes = calc.linhas.flatMap { l -> l.divisao.partes.map { l.produto to it } }
        partes.forEachIndexed { i, (produto, parte) ->
            val valor = if (i == partes.lastIndex) arred(restante) else arred(parte.valor * fator)
            restante = arred(restante - valor)
            val estoque = db.estoqueDao().porId(parte.lote.idEstoque) ?: throw ErroRegra("Estoque não encontrado.")
            val anterior = estoque.quantidade
            db.estoqueDao().update(estoque.copy(quantidade = anterior - parte.quantidade, updatedAt = agora))
            val venda = Venda(
                idPedido = pedido.idPedido, idEstoque = estoque.idEstoque, idProduto = produto.idProduto,
                idArmazenamento = estoque.idArmazenamento, idPeriodo = pedido.idPeriodo, quantidade = parte.quantidade,
                dataVenda = pedido.dataPedido, valorUnitario = parte.unitario, promocaoPct = parte.lote.promocaoPct,
                custoUnitario = produto.custo, valorTotal = valor, idFormaPagamento = pedido.idFormaPagamento,
                idUser = idUser, observacao = observacao, createdAt = agora,
            )
            val idVenda = db.vendaDao().insert(venda).toInt()
            movimentacoes.registrar(
                estoque, "saida", parte.quantidade, anterior, anterior - parte.quantidade, idUser, idVenda,
                "Pedido #${pedido.idPedido}",
            )
        }
        pedido
    }

    suspend fun cancelar(idPedido: Int, usuario: Usuario?, motivo: String = "") = db.withTransaction {
        if (!ehAdmin(usuario)) throw ErroRegra("Só o administrador pode cancelar uma venda.")
        val pedido = db.pedidoDao().porId(idPedido) ?: throw ErroRegra("Pedido não encontrado.")
        if (pedido.status == "cancelado") throw ErroRegra("Este pedido já foi cancelado.")
        val agora = agoraISO()
        db.vendaDao().doPedido(idPedido).filter { !it.cancelada }.forEach { v ->
            val e = v.idEstoque?.let { db.estoqueDao().porId(it) }
            if (e != null) {
                val anterior = e.quantidade
                db.estoqueDao().update(e.copy(quantidade = anterior + v.quantidade, updatedAt = agora))
                movimentacoes.registrar(
                    e, "estorno", v.quantidade, anterior, anterior + v.quantidade, usuario!!.idUser, v.idVenda,
                    "Cancelamento do pedido #$idPedido${if (motivo.isNotBlank()) " · $motivo" else ""}",
                )
            }
            db.vendaDao().marcarCancelada(v.idVenda)
        }
        db.pedidoDao().update(
            pedido.copy(status = "cancelado", canceladoEm = agora, canceladoPor = usuario!!.idUser, motivoCancelamento = motivo),
        )
    }

    suspend fun selectComJoins(): List<PedidoLinha> {
        val vendas = db.vendaDao().todos().groupBy { it.idPedido }
        val prods = db.produtoDao().todos().associateBy { it.idProduto }
        val formas = db.formaPagamentoDao().todos().associate { it.idFormaPagamento to it.nome }
        val usuarios = db.usuarioDao().todos().associate { it.idUser to it.nome }
        val periodos = db.periodoDao().todos().associate { it.idPeriodo to it.nome }
        return db.pedidoDao().todos().map { p ->
            // Junta as linhas do mesmo produto (vieram de lotes diferentes)
            val itens = (vendas[p.idPedido] ?: emptyList()).groupBy { it.idProduto }.map { (id, linhas) ->
                val cheio = prods[id]?.preco ?: 0.0
                val promo = linhas.firstOrNull { it.promocaoPct > 0 }
                ItemRecibo(
                    idProduto = id,
                    produto = prods[id]?.nome ?: "Produto excluído",
                    quantidade = linhas.sumOf { it.quantidade },
                    valorUnitario = linhas.first().valorUnitario,
                    valorTotal = arred(linhas.sumOf { it.valorTotal }),
                    custo = linhas.sumOf { it.custoUnitario * it.quantidade },
                    promocaoPct = promo?.promocaoPct ?: 0,
                    economia = arred(linhas.filter { it.promocaoPct > 0 }.sumOf { maxOf(0.0, cheio - it.valorUnitario) * it.quantidade }),
                )
            }
            val custo = itens.sumOf { it.custo }
            PedidoLinha(
                p = p,
                itens = itens,
                resumoItens = itens.joinToString(", ") { "${it.produto} ×${it.quantidade}" },
                formaPagamento = formas[p.idFormaPagamento] ?: "",
                usuario = usuarios[p.idUser] ?: "",
                periodo = periodos[p.idPeriodo] ?: "",
                lucro = if (p.status == "cancelado") 0.0 else arred(p.total - custo),
                economiaPromocao = arred(itens.sumOf { it.economia }),
            )
        }
    }

    val colunas = listOf<Coluna<PedidoLinha>>(
        Coluna("id_pedido") { it.p.idPedido },
        Coluna("total") { it.p.total },
        Coluna("quantidade_itens") { it.p.quantidadeItens },
        Coluna("forma_pagamento") { it.formaPagamento },
        Coluna("usuario") { it.usuario },
        Coluna("periodo") { it.periodo },
    )

    suspend fun selectDashboard(busca: String, ordenarPor: String, ordem: Ordem, pagina: Int, status: String?): Pagina<PedidoLinha> =
        selectDashboard(
            selectComJoins().filter { status == null || it.p.status == status }, busca,
            listOf({ it.p.idPedido }, { it.resumoItens }, { it.formaPagamento }, { it.usuario }, { it.periodo }, { it.p.dataPedido }),
            colunas, ordenarPor, ordem, pagina,
        )

    suspend fun selectById(id: Int): PedidoLinha? = selectComJoins().firstOrNull { it.p.idPedido == id }
}

// Espelho do VendaDao.php. A venda guarda o preço e o custo do momento.
data class Financeiro(
    val faturamento: Double = 0.0,
    val lucro: Double = 0.0,
    val faturamentoHoje: Double = 0.0,
    val lucroHoje: Double = 0.0,
)

class VendaRepository(private val db: AppDatabase) {
    private suspend fun ativas() = db.vendaDao().todos().filter { !it.cancelada }

    // SELECT SUM(quantidade) FROM venda WHERE data_venda = CURDATE()
    suspend fun totalVendidoHoje(): Int {
        val hoje = hojeISO()
        return ativas().filter { it.dataVenda == hoje }.sumOf { it.quantidade }
    }

    // SELECT SUM(quantidade) FROM venda
    suspend fun totalQuantidadeVendida(): Int = ativas().sumOf { it.quantidade }

    // Faturamento e lucro (total e de hoje)
    suspend fun financeiro(): Financeiro {
        val linhas = ativas()
        val hoje = hojeISO()
        fun lucro(v: Venda) = v.valorTotal - v.custoUnitario * v.quantidade
        val deHoje = linhas.filter { it.dataVenda == hoje }
        return Financeiro(
            faturamento = arred(linhas.sumOf { it.valorTotal }),
            lucro = arred(linhas.sumOf { lucro(it) }),
            faturamentoHoje = arred(deHoje.sumOf { it.valorTotal }),
            lucroHoje = arred(deHoje.sumOf { lucro(it) }),
        )
    }
}

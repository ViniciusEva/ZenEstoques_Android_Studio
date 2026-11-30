package br.com.zenestoque.data.repository

import br.com.zenestoque.data.local.AppDatabase
import br.com.zenestoque.util.Faixa
import br.com.zenestoque.util.LIMITE_AMARELO
import br.com.zenestoque.util.LOCALE_BR
import br.com.zenestoque.util.arred
import br.com.zenestoque.util.diasAte
import br.com.zenestoque.util.faixaPorDias
import br.com.zenestoque.util.formatarData
import br.com.zenestoque.util.formatarHora
import br.com.zenestoque.util.hojeISO
import br.com.zenestoque.util.percentualPromocao
import br.com.zenestoque.util.precoPromocional
import java.text.Collator
import java.time.LocalDate
import java.time.format.TextStyle

// ---------------------------------------------------------------------------
// Validades (versão 4): lotes com data de validade, separados por faixa de
// cor, com a promoção automática de cada lote e os avisos do app.
// ---------------------------------------------------------------------------
data class LoteValidade(
    val linha: EstoqueLinha,
    val faixa: Faixa,
    val promocaoPct: Int,
    val precoPromocional: Double?,
    val valorCusto: Double,
)

data class ResumoValidade(
    val lotes: Map<Faixa, Int>,
    val unidades: Map<Faixa, Int>,
    val custo: Map<Faixa, Double>,
    val emPromocao: Int,
)

class ValidadeRepository(
    private val db: AppDatabase,
    private val estoque: EstoqueRepository,
    private val configuracao: ConfiguracaoRepository,
) {
    // Lotes com quantidade e validade, do que vence primeiro ao último
    suspend fun lotes(): List<LoteValidade> {
        val cfg = configuracao.get()
        val c = Collator.getInstance(LOCALE_BR)
        return estoque.selectTodos()
            .filter { it.e.quantidade > 0 && it.e.dataValidade != null && it.diasParaVencer != null }
            .map {
                val pct = percentualPromocao(it.diasParaVencer, cfg)
                LoteValidade(
                    it, faixaPorDias(it.diasParaVencer)!!, pct,
                    if (pct > 0) precoPromocional(it.preco, it.custo, pct) else null,
                    arred(it.e.quantidade * it.custo),
                )
            }
            .sortedWith(compareBy<LoteValidade> { it.linha.diasParaVencer }.thenComparator { a, b -> c.compare(a.linha.produtoNome, b.linha.produtoNome) })
    }

    fun resumo(lotes: List<LoteValidade>): ResumoValidade {
        val g = lotes.groupBy { it.faixa }
        return ResumoValidade(
            lotes = Faixa.entries.associateWith { g[it]?.size ?: 0 },
            unidades = Faixa.entries.associateWith { f -> g[f]?.sumOf { it.linha.e.quantidade } ?: 0 },
            custo = Faixa.entries.associateWith { f -> arred(g[f]?.sumOf { it.valorCusto } ?: 0.0) },
            emPromocao = lotes.count { it.promocaoPct > 0 },
        )
    }

    // Avisos do sino: lotes vencidos ou que vencem em até 7 dias
    suspend fun contarAvisos(): Int = db.estoqueDao().todos().count {
        val d = diasAte(it.dataValidade)
        it.quantidade > 0 && d != null && d <= LIMITE_AMARELO
    }
}

// ---------------------------------------------------------------------------
// Relatórios (versão 3): vendas por dia, mais vendidos, formas de pagamento,
// categorias, valor parado por local e sugestão de reposição.
// ---------------------------------------------------------------------------
data class Dia(val iso: String, val rotulo: String, val total: Double, val pedidos: Int)
data class Vendido(val nome: String, val quantidade: Int, val total: Double, val idCategoria: Int?)
data class Fatia(val nome: String, val total: Double, val pct: Double)

data class RelatorioGeral(
    val dias: Int,
    val porDia: List<Dia>,
    val faturamento: Double,
    val lucro: Double,
    val descontos: Double,
    val margem: Double,
    val pedidos: Int,
    val cancelados: Int,
    val ticketMedio: Double,
    val itensVendidos: Int,
    val maisVendidos: List<Vendido>,
    val formasPagamento: List<Fatia>,
    val categoriasVendidas: List<Fatia>,
)

data class ValorLocal(val nome: String, val valor: Double, val itens: Int, val capacidade: Int)

data class ItemReposicao(val idProduto: Int, val nome: String, val atual: Int, val minimo: Int, val sugestao: Int, val custo: Double)

data class GrupoReposicao(
    val idFornecedor: Int,
    val fornecedor: String,
    val telefone: String,
    val itens: List<ItemReposicao>,
    val custoTotal: Double,
)

// Tabelas que vão para o Excel/PDF
data class Secao(val titulo: String, val colunas: List<String>, val linhas: List<List<Any?>>)
data class Exportacao(val titulo: String, val subtitulo: String, val secoes: List<Secao>)

class RelatorioRepository(
    private val db: AppDatabase,
    private val pedidos: PedidoRepository,
    private val estoque: EstoqueRepository,
    private val validades: ValidadeRepository,
) {
    private fun inicio(dias: Int) = LocalDate.now().minusDays((dias - 1).toLong()).toString()

    // dias: 7 ou 30
    suspend fun geral(dias: Int = 7): RelatorioGeral {
        val todos = pedidos.selectComJoins()
        val vendas = db.vendaDao().todos()
        val produtos = db.produtoDao().todos().associateBy { it.idProduto }
        val categorias = db.categoriaDao().todos().associate { it.idCategoria to it.nome }
        val inicioIso = inicio(dias)
        val ativos = todos.filter { !it.cancelado && it.p.dataPedido >= inicioIso }
        val vendasPeriodo = vendas.filter { !it.cancelada && it.dataVenda >= inicioIso }

        // Faturamento por dia
        val porDia = (dias - 1 downTo 0).map { i ->
            val d = LocalDate.now().minusDays(i.toLong())
            val iso = d.toString()
            val doDia = ativos.filter { it.p.dataPedido == iso }
            Dia(
                iso,
                if (dias <= 7) d.dayOfWeek.getDisplayName(TextStyle.SHORT, LOCALE_BR).replace(".", "").replaceFirstChar { it.uppercase() } else d.dayOfMonth.toString(),
                arred(doDia.sumOf { it.p.total }),
                doDia.size,
            )
        }

        val faturamento = arred(ativos.sumOf { it.p.total })
        val lucro = arred(ativos.sumOf { it.lucro })
        val descontos = arred(ativos.sumOf { it.p.desconto })

        // Mais vendidos (por quantidade)
        val porProduto = vendasPeriodo.groupBy { it.idProduto }.map { (id, l) ->
            Vendido(produtos[id]?.nome ?: "Produto excluído", l.sumOf { it.quantidade }, arred(l.sumOf { it.valorTotal }), produtos[id]?.idCategoria)
        }
        val maisVendidos = porProduto.sortedByDescending { it.quantidade }.take(5)

        // Por forma de pagamento
        val formasPagamento = ativos.groupBy { it.formaPagamento.ifEmpty { "Não informado" } }
            .map { (nome, l) -> arred(l.sumOf { it.p.total }).let { Fatia(nome, it, if (faturamento > 0) it / faturamento else 0.0) } }
            .sortedByDescending { it.total }

        // Por categoria
        val categoriasVendidas = porProduto.groupBy { categorias[it.idCategoria] ?: "Sem categoria" }
            .map { (nome, l) -> arred(l.sumOf { it.total }).let { Fatia(nome, it, if (faturamento > 0) it / faturamento else 0.0) } }
            .sortedByDescending { it.total }
            .take(6)

        return RelatorioGeral(
            dias = dias,
            porDia = porDia,
            faturamento = faturamento,
            lucro = lucro,
            descontos = descontos,
            margem = if (faturamento > 0) lucro / faturamento else 0.0,
            pedidos = ativos.size,
            cancelados = todos.count { it.cancelado && it.p.dataPedido >= inicioIso },
            ticketMedio = if (ativos.isNotEmpty()) arred(faturamento / ativos.size) else 0.0,
            itensVendidos = vendasPeriodo.sumOf { it.quantidade },
            maisVendidos = maisVendidos,
            formasPagamento = formasPagamento,
            categoriasVendidas = categoriasVendidas,
        )
    }

    // Valor de custo parado em cada local
    suspend fun valorPorLocal(): List<ValorLocal> =
        estoque.selectTodos().groupBy { it.armazenamentoNome.ifEmpty { "—" } }.map { (nome, l) ->
            ValorLocal(nome, arred(l.sumOf { it.e.quantidade * it.custo }), l.sumOf { it.e.quantidade }, l.first().capacidade)
        }.sortedByDescending { it.valor }

    // Lista de compras: produtos abaixo do mínimo, agrupados por fornecedor.
    // Sugestão = completar até o dobro do mínimo.
    suspend fun reposicao(): List<GrupoReposicao> {
        val total = db.estoqueDao().todos().groupBy { it.idProduto }.mapValues { (_, l) -> l.sumOf { it.quantidade } }
        val fornecedores = db.fornecedorDao().todos().associateBy { it.idFornecedor }
        val grupos = linkedMapOf<Int, MutableList<ItemReposicao>>()
        db.produtoDao().todos().forEach { p ->
            val minimo = p.estoqueMinimo
            val atual = total[p.idProduto] ?: 0
            if (minimo <= 0 || atual >= minimo) return@forEach
            val chave = fornecedores[p.idFornecedor]?.idFornecedor ?: 0
            grupos.getOrPut(chave) { mutableListOf() } += ItemReposicao(p.idProduto, p.nome, atual, minimo, minimo * 2 - atual, p.custo)
        }
        return grupos.map { (id, itens) ->
            val f = fornecedores[id]
            GrupoReposicao(
                id, f?.nome ?: "Sem fornecedor", f?.telefone ?: "",
                itens.sortedBy { it.atual.toDouble() / it.minimo },
                arred(itens.sumOf { it.sugestao * it.custo }),
            )
        }.sortedWith(compareBy<GrupoReposicao> { it.idFornecedor == 0 }.thenByDescending { it.itens.size })
    }

    // Exportação (versão 4). tipo: "vendas" (para o contador), "resumo" ou "validades"
    suspend fun montarExportacao(tipo: String, dias: Int = 30): Exportacao {
        val inicioIso = inicio(dias)
        val periodo = "Período: ${formatarData(inicioIso)} a ${formatarData(hojeISO())}"

        if (tipo == "validades") {
            val rotulo = mapOf(Faixa.VENCIDO to "Vencido", Faixa.VERMELHO to "Até 2 dias", Faixa.AMARELO to "3 a 7 dias", Faixa.VERDE to "Mais de 7 dias")
            return Exportacao(
                "Relatório de validades", "Posição em ${formatarData(hojeISO())}",
                listOf(
                    Secao(
                        "Lotes por vencimento",
                        listOf("Produto", "Local", "Lote", "Validade", "Dias", "Situação", "Qtd", "Custo total (R$)", "Promoção (%)"),
                        validades.lotes().map {
                            listOf(
                                it.linha.produtoNome, it.linha.armazenamentoNome, it.linha.e.lote, formatarData(it.linha.e.dataValidade),
                                it.linha.diasParaVencer, rotulo[it.faixa], it.linha.e.quantidade, it.valorCusto, it.promocaoPct,
                            )
                        },
                    ),
                ),
            )
        }

        val lista = pedidos.selectComJoins().filter { it.p.dataPedido >= inicioIso }.sortedBy { it.p.idPedido }

        if (tipo == "vendas") {
            val ativos = lista.filter { !it.cancelado }
            val porForma = ativos.groupBy { it.formaPagamento.ifEmpty { "Não informado" } }
            val porDia = ativos.groupBy { it.p.dataPedido }.toSortedMap()
            return Exportacao(
                "Relatório de vendas", periodo,
                listOf(
                    Secao(
                        "Vendas (pedidos)",
                        listOf("Nº", "Data", "Hora", "Itens", "Forma de pagamento", "Vendedor", "Subtotal (R$)", "Desconto (R$)", "Total (R$)", "Situação"),
                        lista.map {
                            listOf(
                                it.p.idPedido, formatarData(it.p.dataPedido), formatarHora(it.p.createdAt), it.resumoItens, it.formaPagamento,
                                it.usuario, arred(it.p.subtotal), arred(it.p.desconto), arred(it.p.total), if (it.cancelado) "Cancelada" else "Concluída",
                            )
                        },
                    ),
                    Secao(
                        "Total por dia", listOf("Data", "Vendas", "Descontos e promoções (R$)", "Total (R$)"),
                        porDia.map { (d, l) -> listOf(formatarData(d), l.size, arred(l.sumOf { it.p.desconto + it.economiaPromocao }), arred(l.sumOf { it.p.total })) },
                    ),
                    Secao(
                        "Total por forma de pagamento", listOf("Forma de pagamento", "Vendas", "Total (R$)"),
                        porForma.map { (k, l) -> listOf(k, l.size, arred(l.sumOf { it.p.total })) },
                    ),
                    Secao(
                        "Totais do período", listOf("Vendas concluídas", "Canceladas", "Faturamento (R$)"),
                        listOf(listOf(ativos.size, lista.size - ativos.size, arred(ativos.sumOf { it.p.total }))),
                    ),
                ),
            )
        }

        // resumo
        val g = geral(dias)
        val locais = valorPorLocal()
        return Exportacao(
            "Resumo gerencial", periodo,
            listOf(
                Secao(
                    "Indicadores", listOf("Indicador", "Valor"),
                    listOf(
                        listOf("Faturamento (R$)", g.faturamento), listOf("Lucro (R$)", g.lucro),
                        listOf("Margem (%)", Math.round(g.margem * 100).toInt()), listOf("Vendas", g.pedidos),
                        listOf("Itens vendidos", g.itensVendidos), listOf("Ticket médio (R$)", g.ticketMedio),
                        listOf("Descontos (R$)", g.descontos), listOf("Vendas canceladas", g.cancelados),
                    ),
                ),
                Secao("Mais vendidos", listOf("Produto", "Quantidade", "Total (R$)"), g.maisVendidos.map { listOf(it.nome, it.quantidade, it.total) }),
                Secao("Formas de pagamento", listOf("Forma", "Total (R$)", "%"), g.formasPagamento.map { listOf(it.nome, it.total, Math.round(it.pct * 100).toInt()) }),
                Secao("Valor em estoque por local (custo)", listOf("Local", "Valor (R$)"), locais.map { listOf(it.nome, it.valor) }),
            ),
        )
    }
}

// ---------------------------------------------------------------------------
// Números do painel inicial (Home), calculados a partir das tabelas.
// ---------------------------------------------------------------------------
data class ItemBaixo(val idProduto: Int, val produtoNome: String, val local: String, val quantidade: Int, val estoqueMinimo: Int)
data class UltimaVenda(val id: Int, val produto: String, val data: String, val quantidade: Int, val forma: String, val valor: Double)

data class ResumoInicio(
    val totalProdutos: Int,
    val itensEstoque: Int,
    val valorEstoque: Double,
    val totalLocais: Int,
    val vendasHoje: Int,
    val faturamentoHoje: Double,
    val totalBaixo: Int,
    val totalVencendo: Int,
    val estoqueBaixo: List<ItemBaixo>,
    val vencendo: List<EstoqueLinha>,
    val ultimasVendas: List<UltimaVenda>,
)

class DashboardRepository(
    private val db: AppDatabase,
    private val estoque: EstoqueRepository,
    private val vendas: VendaRepository,
    private val pedidos: PedidoRepository,
) {
    suspend fun resumo(): ResumoInicio {
        val estoques = estoque.selectTodos()
        val financeiro = vendas.financeiro()

        // Um item por produto, com o total de todos os locais
        val listaBaixo = estoques.filter { it.baixo }.groupBy { it.e.idProduto }.map { (id, l) ->
            ItemBaixo(id, l.first().produtoNome, if (l.size > 1) "${l.size} locais" else l.first().armazenamentoNome, l.first().totalProduto, l.first().estoqueMinimo)
        }
        val vencendo = estoques.filter { it.vencendo && it.e.quantidade > 0 }

        // Versão 3: últimas vendas são pedidos (podem ter vários itens)
        val ultimas = pedidos.selectComJoins().filter { !it.cancelado }.sortedByDescending { it.p.idPedido }.take(5).map {
            UltimaVenda(it.p.idPedido, it.resumoItens.ifEmpty { "Pedido #${it.p.idPedido}" }, it.p.dataPedido, it.p.quantidadeItens, it.formaPagamento, it.p.total)
        }

        return ResumoInicio(
            totalProdutos = db.produtoDao().todos().size,
            itensEstoque = estoques.sumOf { it.e.quantidade },
            valorEstoque = arred(estoques.sumOf { it.e.quantidade * it.custo }),
            totalLocais = db.armazenamentoDao().todos().size,
            vendasHoje = vendas.totalVendidoHoje(),
            faturamentoHoje = financeiro.faturamentoHoje,
            totalBaixo = listaBaixo.size,
            totalVencendo = vencendo.size,
            estoqueBaixo = listaBaixo.sortedBy { it.quantidade.toDouble() / maxOf(1, it.estoqueMinimo) }.take(5),
            vencendo = vencendo.sortedBy { it.diasParaVencer }.take(5),
            ultimasVendas = ultimas,
        )
    }
}

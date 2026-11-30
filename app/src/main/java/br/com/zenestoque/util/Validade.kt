package br.com.zenestoque.util

import br.com.zenestoque.data.local.Configuracao
import java.time.LocalDate
import kotlin.math.max

// Regras de validade e de promoção automática (versão 4).
//
// Faixas (dias que faltam para vencer):
//   vencido  -> já passou da data (não pode ser vendido)
//   vermelho -> até 2 dias
//   amarelo  -> de 3 a 7 dias
//   verde    -> mais de 7 dias

const val LIMITE_VERMELHO = 2
const val LIMITE_AMARELO = 7

enum class Tom { PURPLE, SUCCESS, DANGER, WARNING, INFO, NEUTRAL }

enum class Faixa(val titulo: String, val rotulo: String, val tom: Tom) {
    VENCIDO("Vencidos", "Vencido", Tom.DANGER),
    VERMELHO("Até 2 dias", "Urgente", Tom.DANGER),
    AMARELO("3 a 7 dias", "Atenção", Tom.WARNING),
    VERDE("Mais de 7 dias", "No prazo", Tom.SUCCESS),
}

fun faixaPorDias(dias: Int?): Faixa? = when {
    dias == null -> null
    dias < 0 -> Faixa.VENCIDO
    dias <= LIMITE_VERMELHO -> Faixa.VERMELHO
    dias <= LIMITE_AMARELO -> Faixa.AMARELO
    else -> Faixa.VERDE
}

fun textoDias(dias: Int?): String = when {
    dias == null -> "Sem validade"
    dias < -1 -> "Venceu há ${-dias} dias"
    dias == -1 -> "Venceu ontem"
    dias == 0 -> "Vence hoje"
    dias == 1 -> "Vence amanhã"
    else -> "Vence em $dias dias"
}

// Percentual de promoção de um lote pela validade (0 = sem promoção)
fun percentualPromocao(dias: Int?, cfg: Configuracao): Int {
    if (!cfg.promoAtiva || dias == null || dias < 0) return 0
    if (dias <= LIMITE_VERMELHO) return cfg.promoVermelho
    if (dias <= LIMITE_AMARELO) return cfg.promoAmarelo
    return 0
}

// Preço com promoção. Regra: a promoção nunca vende abaixo do custo.
fun precoPromocional(preco: Double, custo: Double, pct: Int): Double {
    if (pct == 0) return preco
    return max(arred(custo), arred(preco * (1 - pct / 100.0)))
}

// Data (ISO) da validade a partir de hoje + prazo do produto
fun validadePadrao(dias: Int?, base: LocalDate = LocalDate.now()): String? =
    if (dias == null || dias <= 0) null else base.plusDays(dias.toLong()).toString()

// Um lote que pode ser vendido, com o preço unitário já com a promoção
data class LoteVendavel(
    val idEstoque: Int,
    val idProduto: Int,
    val idArmazenamento: Int,
    val quantidade: Int,
    val dataValidade: String?,
    val dias: Int?,
    val promocaoPct: Int,
    val precoUnitario: Double,
)

data class Parte(val lote: LoteVendavel, val quantidade: Int, val unitario: Double, val valor: Double)

data class Divisao(val partes: List<Parte>, val falta: Int, val valor: Double)

// Distribui uma quantidade pelos lotes (já em ordem FEFO) e devolve as
// partes com o preço unitário de cada lote e o valor total.
fun dividirPorLotes(lotes: List<LoteVendavel>, quantidade: Int): Divisao {
    var falta = quantidade
    val partes = mutableListOf<Parte>()
    for (l in lotes) {
        if (falta <= 0) break
        val tira = minOf(falta, l.quantidade)
        if (tira > 0) {
            partes += Parte(l, tira, l.precoUnitario, arred(tira * l.precoUnitario))
            falta -= tira
        }
    }
    return Divisao(partes, falta, arred(partes.sumOf { it.valor }))
}

package br.com.zenestoque.util

import java.text.Collator
import kotlin.math.ceil
import kotlin.math.max
import kotlin.math.min

// Busca, ordenação e paginação usadas pelas telas de listagem, no mesmo
// formato dos métodos selectDashboard/totalDashboard dos DAOs PHP.

const val LIMITE_POR_PAGINA = 10

enum class Ordem { ASC, DESC;
    fun inverter() = if (this == ASC) DESC else ASC
}

data class Pagina<T>(
    val itens: List<T> = emptyList(),
    val total: Int = 0,
    val totalPaginas: Int = 1,
    val pagina: Int = 1,
)

// Uma coluna ordenável: chave (usada pela tela) e como ler o valor
class Coluna<T>(val chave: String, val valor: (T) -> Any?)

private val collator: Collator = Collator.getInstance(LOCALE_BR).apply { strength = Collator.PRIMARY }

fun <T> filtrar(linhas: List<T>, busca: String, colunas: List<(T) -> Any?>): List<T> {
    val termo = normalizar(busca).trim()
    if (termo.isEmpty()) return linhas
    return linhas.filter { linha -> colunas.any { normalizar(it(linha)).contains(termo) } }
}

private fun vazio(v: Any?) = v == null || (v is String && v.isEmpty())

fun compararValores(va: Any?, vb: Any?): Int = when {
    va == vb -> 0
    vazio(va) -> -1
    vazio(vb) -> 1
    va is Number && vb is Number -> va.toDouble().compareTo(vb.toDouble())
    va is Boolean && vb is Boolean -> va.compareTo(vb)
    else -> collator.compare(va.toString(), vb.toString())
}

fun <T> ordenar(linhas: List<T>, valor: (T) -> Any?, ordem: Ordem): List<T> {
    val fator = if (ordem == Ordem.ASC) 1 else -1
    return linhas.sortedWith { a, b -> compararValores(valor(a), valor(b)) * fator }
}

// ($inicio = ($pagina - 1) * $limite; LIMIT $inicio, $limite)
fun <T> paginar(linhas: List<T>, pagina: Int, limite: Int = LIMITE_POR_PAGINA): Pagina<T> {
    val total = linhas.size
    val totalPaginas = max(1, ceil(total / limite.toDouble()).toInt())
    val valida = min(max(1, pagina), totalPaginas)
    val inicio = (valida - 1) * limite
    return Pagina(linhas.subList(inicio, min(total, inicio + limite)), total, totalPaginas, valida)
}

fun <T> selectDashboard(
    linhas: List<T>,
    busca: String,
    colunasBusca: List<(T) -> Any?>,
    colunas: List<Coluna<T>>,
    ordenarPor: String,
    ordem: Ordem,
    pagina: Int,
): Pagina<T> {
    val coluna = colunas.firstOrNull { it.chave == ordenarPor } ?: colunas.first()
    return paginar(ordenar(filtrar(linhas, busca, colunasBusca), coluna.valor, ordem), pagina)
}

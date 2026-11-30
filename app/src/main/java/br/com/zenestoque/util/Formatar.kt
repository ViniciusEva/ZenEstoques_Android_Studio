package br.com.zenestoque.util

import java.text.Normalizer
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.time.temporal.ChronoUnit
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToLong

val LOCALE_BR: Locale = Locale.forLanguageTag("pt-BR")

// Arredonda em centavos (Math.round(n * 100) / 100 do JS)
fun arred(n: Double): Double = (n * 100).roundToLong() / 100.0

// number_format($valor, 2, ',', '.') do PHP: "R$ 1.234,50"
fun formatarMoeda(valor: Double?): String {
    val numero = valor ?: 0.0
    val partes = String.format(Locale.US, "%.2f", abs(numero)).split(".")
    val comPontos = partes[0].reversed().chunked(3).joinToString(".").reversed()
    return "${if (numero < -0.004) "-" else ""}R$ $comPontos,${partes[1]}"
}

// date('Y-m-d') do PHP, no fuso do aparelho
fun hojeISO(): String = LocalDate.now().toString()

fun agoraISO(): String = Instant.now().toString()

// Data ISO daqui a N dias
fun daquiA(dias: Int, base: LocalDate = LocalDate.now()): String = base.plusDays(dias.toLong()).toString()

// date('d/m/Y', strtotime($data)) do PHP
fun formatarData(iso: String?): String {
    if (iso.isNullOrBlank() || iso.length < 10) return ""
    val (ano, mes, dia) = iso.substring(0, 10).split("-")
    return "$dia/$mes/$ano"
}

// Data e hora de um ISO completo: "28/11/2026 14:05"
fun formatarDataHora(iso: String?): String {
    val d = paraDataHora(iso) ?: return "—"
    return d.format(DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm"))
}

fun formatarHora(iso: String?): String = paraDataHora(iso)?.format(DateTimeFormatter.ofPattern("HH:mm")) ?: ""

private fun paraDataHora(iso: String?): LocalDateTime? = try {
    if (iso.isNullOrBlank()) null else LocalDateTime.ofInstant(Instant.parse(iso), ZoneId.systemDefault())
} catch (e: Exception) {
    null
}

// Aceita "12,50" ou "12.50" vindo do teclado
fun paraNumero(texto: String?): Double? {
    if (texto.isNullOrBlank()) return null
    return texto.replace(",", ".").toDoubleOrNull()
}

fun apenasDigitos(texto: String?): String = (texto ?: "").filter { it.isDigit() }

// Dias de hoje até a data ISO (negativo = já passou). null se não houver data.
fun diasAte(iso: String?): Int? {
    if (iso.isNullOrBlank()) return null
    return try {
        ChronoUnit.DAYS.between(LocalDate.now(), LocalDate.parse(iso.take(10))).toInt()
    } catch (e: Exception) {
        null
    }
}

class ErroRegra(mensagem: String) : Exception(mensagem)

// "dd/mm/aaaa" -> "aaaa-mm-dd" (null se vazio; erro se inválida)
fun dataBRparaISO(texto: String?): String? {
    val t = (texto ?: "").trim()
    if (t.isEmpty()) return null
    val m = Regex("^(\\d{2})/(\\d{2})/(\\d{4})$").find(t)
        ?: throw ErroRegra("Data de validade inválida. Use o formato dd/mm/aaaa.")
    val (d, mes, a) = m.destructured
    return try {
        LocalDate.of(a.toInt(), mes.toInt(), d.toInt()).toString()
    } catch (e: Exception) {
        throw ErroRegra("Data de validade inválida. Use o formato dd/mm/aaaa.")
    }
}

// Versão que não lança erro (para prévias enquanto o usuário digita)
fun dataBRparaISOouNull(texto: String?): String? = try {
    dataBRparaISO(texto)
} catch (e: Exception) {
    null
}

// Máscara de digitação dd/mm/aaaa
fun mascaraData(texto: String): String {
    val d = apenasDigitos(texto).take(8)
    return when {
        d.length <= 2 -> d
        d.length <= 4 -> "${d.substring(0, 2)}/${d.substring(2)}"
        else -> "${d.substring(0, 2)}/${d.substring(2, 4)}/${d.substring(4)}"
    }
}

// "sábado, 28 de novembro"
fun dataPorExtenso(): String {
    val hoje = LocalDate.now()
    val semana = hoje.dayOfWeek.getDisplayName(TextStyle.FULL, LOCALE_BR)
    val mes = hoje.month.getDisplayName(TextStyle.FULL, LOCALE_BR)
    return "$semana, ${hoje.dayOfMonth} de $mes"
}

// Equivalente ao LIKE '%busca%' do MySQL (ignora maiúsculas e acentos)
fun normalizar(valor: Any?): String =
    Normalizer.normalize((valor ?: "").toString(), Normalizer.Form.NFD)
        .replace(Regex("\\p{Mn}+"), "")
        .lowercase()

// Duas casas com vírgula: 12,50
fun decimalBR(v: Double): String = String.format(Locale.US, "%.2f", v).replace('.', ',')

// Período da venda pelo horário atual, usando os nomes da tabela periodo
// ("08h às 10h"...). Se nenhuma faixa servir, usa Manhã/Tarde/Noite/Madrugada.
fun <T> periodoDoHorario(periodos: List<T>, nome: (T) -> String, hora: Int = LocalDateTime.now().hour): T? {
    val faixa = periodos.firstOrNull {
        val m = Regex("(\\d{1,2})h às (\\d{1,2})h").find(nome(it)) ?: return@firstOrNull false
        val ini = m.groupValues[1].toInt()
        val fim = m.groupValues[2].toInt().let { f -> if (f == 0) 24 else f }
        hora in ini until fim
    }
    if (faixa != null) return faixa
    val alvo = when {
        hora < 6 -> "Madrugada"
        hora < 12 -> "Manhã"
        hora < 18 -> "Tarde"
        else -> "Noite"
    }
    return periodos.firstOrNull { nome(it) == alvo }
}

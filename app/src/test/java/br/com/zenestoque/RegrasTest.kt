package br.com.zenestoque

import br.com.zenestoque.data.repository.Secao
import br.com.zenestoque.util.Faixa
import br.com.zenestoque.util.LoteVendavel
import br.com.zenestoque.util.dividirPorLotes
import br.com.zenestoque.util.faixaPorDias
import br.com.zenestoque.util.formatarMoeda
import br.com.zenestoque.util.mascaraData
import br.com.zenestoque.util.montarCSV
import br.com.zenestoque.util.paraNumero
import org.junit.Assert.assertEquals
import org.junit.Test

// Testes das regras puras (sem Android): formatação, validade, FEFO e CSV
class RegrasTest {
    @Test
    fun moedaNoFormatoBrasileiro() {
        assertEquals("R$ 1.234,50", formatarMoeda(1234.5).replace(' ', ' '))
    }

    @Test
    fun numeroDigitadoComVirgula() {
        assertEquals(12.5, paraNumero("12,50")!!, 0.001)
    }

    @Test
    fun faixasDeValidade() {
        assertEquals(Faixa.VENCIDO, faixaPorDias(-1))
        assertEquals(Faixa.VERMELHO, faixaPorDias(2))
        assertEquals(Faixa.AMARELO, faixaPorDias(7))
        assertEquals(Faixa.VERDE, faixaPorDias(8))
    }

    @Test
    fun mascaraDeData() {
        assertEquals("01/02/2027", mascaraData("01022027"))
    }

    @Test
    fun vendaBaixaPrimeiroOLoteQueVenceAntes() {
        val lotes = listOf(
            LoteVendavel(1, 1, 1, 2, "2026-12-01", 1, 30, 7.0),
            LoteVendavel(2, 1, 1, 10, "2027-01-01", 32, 0, 10.0),
        )
        val d = dividirPorLotes(lotes, 5)
        assertEquals(0, d.falta)
        assertEquals(2 * 7.0 + 3 * 10.0, d.valor, 0.001)
    }

    @Test
    fun csvSeparadoPorPontoEVirgula() {
        val csv = montarCSV("Teste", listOf(Secao("Itens", listOf("Nome", "Valor"), listOf(listOf("Arroz; 5kg", 10.5)))))
        assertEquals("Teste\r\n\r\nItens\r\nNome;Valor\r\n\"Arroz; 5kg\";10,5\r\n", csv)
    }
}

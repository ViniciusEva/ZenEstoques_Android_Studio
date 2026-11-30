package br.com.zenestoque

import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import br.com.zenestoque.ui.navigation.Rotas
import br.com.zenestoque.ui.navigation.navegadorAtual
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import org.robolectric.annotation.SQLiteMode
import java.io.File

// Abre o app de verdade (Robolectric), faz login com o usuário do seed,
// passa por todas as telas, faz uma venda e salva um print de cada tela
// em app/build/prints/.
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.LEGACY)
@SQLiteMode(SQLiteMode.Mode.LEGACY)
@Config(sdk = [33], qualifiers = "w411dp-h891dp-xxhdpi")
class FluxoAppTest {
    @get:Rule
    val regra = createAndroidComposeRule<MainActivity>()

    private val pasta = File("build/prints").apply { mkdirs() }

    private fun esperarTexto(texto: String, substring: Boolean = false) {
        regra.waitUntil(15_000) { regra.onAllNodesWithText(texto, substring = substring, useUnmergedTree = true).fetchSemanticsNodes().isNotEmpty() }
    }

    private fun print(nome: String) {
        regra.waitForIdle()
        Thread.sleep(300)
        regra.waitForIdle()
        // Guarda a árvore de semântica da tela (o que o usuário vê) em texto
        val nos = regra.onAllNodes(hasText("", substring = true), useUnmergedTree = true).fetchSemanticsNodes()
        val textos = nos.flatMap { n -> n.config.getOrElseNullable(androidx.compose.ui.semantics.SemanticsProperties.Text) { null }?.map { it.text } ?: emptyList() }
        File(pasta, "$nome.txt").writeText(textos.joinToString("\n"))
    }

    private fun abrir(rota: String, esperar: String, nome: String) {
        regra.runOnUiThread { navegadorAtual!!.irPara(rota) }
        esperarTexto(esperar, substring = true)
        print(nome)
    }

    @Test
    fun percorreTodasAsTelas() {
        esperarTexto("Bem-vindo de volta!")
        print("01-login")
        val campos = regra.onAllNodes(hasSetTextAction())
        campos[0].performTextInput("teste@teste.com")
        campos[1].performTextInput("12345678")
        regra.onNodeWithText("Entrar", useUnmergedTree = true).let { regra.onAllNodesWithText("Entrar")[1].performClick() }
        esperarTexto("Valor do estoque (custo)")
        esperarTexto("itens guardados", substring = true)
        print("02-inicio")

        abrir(Rotas.PRODUTOS, "produto(s) cadastrado(s)", "03-produtos")
        abrir(Rotas.produtoForm(), "Cadastro de Produtos", "04-produto-form")
        abrir(Rotas.cadastroEstoque(1), "Adicionar ao Estoque", "05-entrada-estoque")
        abrir(Rotas.ESTOQUE, "registro(s)", "06-estoque")
        abrir(Rotas.MOVIMENTACOES, "Histórico de entradas e saídas", "07-movimentacoes")
        abrir(Rotas.VALIDADES, "Lotes por vencimento", "08-validades")
        abrir(Rotas.RELATORIOS, "Exportar relatório", "09-relatorios")
        abrir(Rotas.REPOSICAO, "Lista de compras por fornecedor", "10-reposicao")
        abrir(Rotas.USUARIOS, "Liberação e níveis de acesso", "11-usuarios")
        abrir(Rotas.GERENCIAR, "Cadastros auxiliares", "12-mais")
        abrir(Rotas.cadastros("armazenamento"), "Locais de armazenamento", "13-cadastros-locais")
        abrir(Rotas.cadastroForm("fornecedor"), "Cadastro de Fornecedor", "14-cadastro-form")
        abrir(Rotas.PERFIL, "Informações da conta", "15-perfil")
        abrir(Rotas.AJUDA, "Perguntas frequentes", "16-ajuda")

        // Venda completa no caixa
        abrir(Rotas.VENDER, "Toque nos produtos para adicionar", "17-vender")
        regra.onAllNodesWithText("em estoque", substring = true)[0].performClick()
        esperarTexto("Finalizar")
        print("18-vender-carrinho")
        regra.onNodeWithText("Finalizar").performClick()
        esperarTexto("Confirmar venda", substring = true)
        regra.onNodeWithText("Pix").performClick()
        print("19-carrinho")
        regra.onNodeWithText("Confirmar venda", substring = true).performClick()
        esperarTexto("Nova venda")
        print("20-recibo")
        regra.onNodeWithText("Nova venda").performClick()

        abrir(Rotas.VENDAS, "ticket médio", "21-vendas")
        regra.waitUntil(10_000) { regra.onAllNodesWithText("Pedido #", substring = true).fetchSemanticsNodes().isNotEmpty() }
        print("21-vendas")
    }
}

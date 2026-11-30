package br.com.zenestoque.ui.screens

import androidx.compose.foundation.border
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.TrendingDown
import androidx.compose.material.icons.automirrored.rounded.TrendingUp
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import br.com.zenestoque.data.repository.Entidade
import br.com.zenestoque.data.repository.ProdutoForm
import br.com.zenestoque.ui.components.*
import br.com.zenestoque.ui.navigation.LocalApp
import br.com.zenestoque.ui.navigation.LocalNav
import br.com.zenestoque.ui.navigation.Rotas
import br.com.zenestoque.ui.theme.Zen
import br.com.zenestoque.ui.theme.fs
import br.com.zenestoque.util.decimalBR
import br.com.zenestoque.util.formatarMoeda
import br.com.zenestoque.util.paraNumero
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

private data class FormProduto(
    val nome: String = "",
    val preco: String = "",
    val custo: String = "",
    val descricao: String = "",
    val idCategoria: Int? = null,
    val idTipo: Int? = null,
    val idMarca: Int? = null,
    val codigoBarras: String = "",
    val estoqueMinimo: String = "30",
    val idFornecedor: Int? = null,
    val validadeDias: String = "",
)

private val PRAZOS = listOf("" to "Não vence", "1" to "1 dia", "3" to "3", "7" to "7", "15" to "15", "30" to "30", "90" to "90", "180" to "180")

// Cadastro e edição de produto (cadastro_produto.php / editar_produto.php),
// com prévia do lucro e da margem enquanto o usuário digita.
@Composable
fun ProdutoFormScreen(id: Int?) {
    val c = Zen.cores
    val app = LocalApp.current
    val nav = LocalNav.current
    val escopo = rememberCoroutineScope()
    val alerta = rememberAlerta()
    val editando = id != null
    var salvando by remember { mutableStateOf(false) }
    var f by remember { mutableStateOf(FormProduto()) }
    var categorias by remember { mutableStateOf(listOf<Pair<Int, String>>()) }
    var tipos by remember { mutableStateOf(listOf<Pair<Int, String>>()) }
    var marcas by remember { mutableStateOf(listOf<Pair<Int, String>>()) }
    var fornecedores by remember { mutableStateOf(listOf<Pair<Int, String>>()) }

    LaunchedEffect(id) {
        suspend fun op(e: Entidade) = app.cadastros.opcoes(e).map { it.valor to it.rotulo }
        categorias = op(Entidade.CATEGORIA)
        tipos = op(Entidade.TIPO)
        marcas = op(Entidade.MARCA)
        fornecedores = op(Entidade.FORNECEDOR)
        if (id != null) {
            app.produtos.selectById(id)?.let { p ->
                f = FormProduto(
                    nome = p.nome, preco = decimalBR(p.preco), custo = decimalBR(p.custo), descricao = p.descricao,
                    idCategoria = p.idCategoria, idTipo = p.idTipo, idMarca = p.idMarca, codigoBarras = p.codigoBarras,
                    estoqueMinimo = p.estoqueMinimo.toString(), idFornecedor = p.idFornecedor,
                    validadeDias = p.validadeDias?.takeIf { it > 0 }?.toString() ?: "",
                )
            }
        }
    }

    val preco = paraNumero(f.preco) ?: 0.0
    val custo = paraNumero(f.custo) ?: 0.0
    val lucro = preco - custo
    val margem = if (preco > 0) (lucro / preco * 100).roundToInt() else 0
    val corLucro = if (lucro < 0) c.danger else c.success

    fun salvar() = escopo.launch {
        val produto = ProdutoForm(
            nome = f.nome, preco = paraNumero(f.preco), custo = paraNumero(f.custo), descricao = f.descricao,
            idCategoria = f.idCategoria, idTipo = f.idTipo, idMarca = f.idMarca, codigoBarras = f.codigoBarras,
            estoqueMinimo = f.estoqueMinimo, idFornecedor = f.idFornecedor, validadeDias = f.validadeDias,
        )
        salvando = true
        try {
            if (id != null) {
                app.produtos.update(id, produto)
                nav.redirecionar(Rotas.PRODUTOS, "Produto atualizado com sucesso!")
            } else {
                app.produtos.insert(produto)
                nav.redirecionar(Rotas.PRODUTOS, "Produto cadastrado com sucesso!")
            }
        } catch (e: Exception) {
            alerta.mostrar(e.message ?: "Ocorreu um erro na operação.", erro = true)
            salvando = false
        }
    }

    val soDinheiro = { v: String -> v.filter { it.isDigit() || it == '.' || it == ',' } }

    AppLayout(
        titulo = if (editando) "Editar Produto" else "Cadastro de Produtos",
        subtitulo = if (editando) "Altere os dados e salve" else "Preencha os dados do novo produto",
        onVoltar = { nav.voltar() },
    ) {
        AlertBanner(alerta.atual)
        SectionTitle("Informações")
        Cartao {
            GrupoCampo("Nome *") { Campo(f.nome, { f = f.copy(nome = it) }, placeholder = "Nome do produto", icone = Icons.Outlined.Sell) }
            GrupoCampo("Código de barras") {
                Campo(
                    f.codigoBarras, { v -> f = f.copy(codigoBarras = v.filter { it.isLetterOrDigit() || it == '-' }) },
                    placeholder = "EAN / código interno (opcional)", icone = Icons.Outlined.QrCode,
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Box(Modifier.weight(1f)) {
                    GrupoCampo("Preço de venda *") {
                        Campo(f.preco, { f = f.copy(preco = soDinheiro(it)) }, placeholder = "0,00", prefixo = "R$", teclado = KeyboardType.Decimal)
                    }
                }
                Box(Modifier.weight(1f)) {
                    GrupoCampo("Custo") {
                        Campo(f.custo, { f = f.copy(custo = soDinheiro(it)) }, placeholder = "0,00", prefixo = "R$", teclado = KeyboardType.Decimal)
                    }
                }
            }
            // Prévia do lucro
            Row(
                Modifier.fillMaxWidth().padding(bottom = 14.dp).border(1.5.dp, corLucro, RoundedCornerShape(16.dp)).padding(14.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(Modifier.weight(1f)) {
                    Text("Lucro por unidade", color = c.textMuted, fontSize = fs(12), fontWeight = FontWeight.SemiBold)
                    Text(formatarMoeda(lucro), color = corLucro, fontSize = fs(18), fontWeight = FontWeight.ExtraBold)
                }
                Box(Modifier.padding(horizontal = 12.dp).width(1.dp).height(36.dp).background(c.border))
                Column(Modifier.weight(1f)) {
                    Text("Margem", color = c.textMuted, fontSize = fs(12), fontWeight = FontWeight.SemiBold)
                    Text("$margem%", color = corLucro, fontSize = fs(18), fontWeight = FontWeight.ExtraBold)
                }
                Icon(if (lucro < 0) Icons.AutoMirrored.Rounded.TrendingDown else Icons.AutoMirrored.Rounded.TrendingUp, null, tint = corLucro, modifier = Modifier.size(26.dp))
            }
            GrupoCampo("Descrição") {
                Campo(f.descricao, { f = f.copy(descricao = it) }, placeholder = "Detalhes do produto (opcional)", multilinha = true)
            }
        }

        SectionTitle("Classificação")
        Cartao {
            GrupoCampo("Categoria") { Select(f.idCategoria, categorias, "Selecione a categoria", Icons.Outlined.Style) { f = f.copy(idCategoria = it) } }
            GrupoCampo("Tipo") { Select(f.idTipo, tipos, "Selecione o tipo", Icons.Outlined.AccountTree) { f = f.copy(idTipo = it) } }
            GrupoCampo("Marca") { Select(f.idMarca, marcas, "Selecione a marca", Icons.Outlined.BookmarkBorder) { f = f.copy(idMarca = it) } }
            GrupoCampo("Fornecedor") { Select(f.idFornecedor, fornecedores, "Selecione o fornecedor", Icons.Outlined.LocalShipping) { f = f.copy(idFornecedor = it) } }
        }

        SectionTitle("Controle de estoque")
        Cartao {
            GrupoCampo("Estoque mínimo", dica = "Abaixo dessa quantidade o item aparece como estoque baixo.") {
                Stepper(f.estoqueMinimo, { f = f.copy(estoqueMinimo = it) }, 0)
            }
            GrupoCampo(
                "Validade padrão (dias)",
                dica = "Ao dar entrada no estoque, a validade já vem preenchida com hoje + este prazo. Deixe em branco se o produto não vence.",
            ) {
                Column {
                    Campo(
                        f.validadeDias, { v -> f = f.copy(validadeDias = v.filter { it.isDigit() }.take(4)) },
                        placeholder = "Não perecível", icone = Icons.Outlined.HourglassEmpty, teclado = KeyboardType.Number,
                    )
                    Chips(PRAZOS.map { OpcaoChip(it.first, it.second) }, f.validadeDias, Modifier.padding(top = 8.dp)) { f = f.copy(validadeDias = it) }
                }
            }
        }
        BotaoSubmit(if (salvando) "Salvando..." else if (editando) "Atualizar Produto" else "Cadastrar Produto", { salvar() }, salvando)
        Botao("Cancelar", { nav.voltar() }, Modifier.fillMaxWidth().padding(top = 10.dp), Variante.SECONDARY)
    }
}

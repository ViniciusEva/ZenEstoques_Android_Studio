package br.com.zenestoque.data.local

import br.com.zenestoque.util.daquiA
import java.time.LocalDate

// Catálogo de perecíveis de mercado e feira (versão 4 do banco).
// "validadeDias" é o prazo padrão a partir do dia da entrada no estoque:
// ao dar entrada, o app já preenche a data de validade com esse prazo.
// Os prazos são estimativas comuns para o produto bem armazenado (geladeira
// para carnes, laticínios e folhas; temperatura ambiente para frutas
// inteiras, pães e grãos). Cada loja pode ajustar no cadastro do produto.

object Catalogo {
    val CATEGORIAS_NOVAS = listOf("Legumes", "Peixes", "Ovos")

    data class FornecedorNovo(val nome: String, val contato: String)

    val FORNECEDORES_NOVOS = listOf(
        FornecedorNovo("Ceasa Hortifruti", "Feira do produtor"),
        FornecedorNovo("Padaria Pão Nosso", "Entrega diária"),
        FornecedorNovo("Açougue e Peixaria Boi Bom", "Entrega 3x por semana"),
    )

    data class LocalNovo(val nome: String, val local: String, val capacidade: Int)

    val LOCAIS_NOVOS = listOf(
        LocalNovo("Bancada Hortifruti", "Loja", 400),
        LocalNovo("Câmara Fria", "Fundos", 600),
    )

    // nome, categoria, tipo (unidade de venda), preço, custo, prazo em dias,
    // estoque mínimo, local sugerido, fornecedor e descrição
    data class Item(
        val nome: String, val categoria: String, val tipo: String, val preco: Double, val custo: Double,
        val validadeDias: Int, val minimo: Int, val local: String, val fornecedor: String, val descricao: String,
    )

    private const val HORTI = "Ceasa Hortifruti"
    private const val PADARIA = "Padaria Pão Nosso"
    private const val ACOUGUE = "Açougue e Peixaria Boi Bom"
    private const val FRIOS = "Frigorífico e Laticínios Bom Gosto"
    private const val BANCADA = "Bancada Hortifruti"
    private const val CAMARA = "Câmara Fria"

    val PERECIVEIS = listOf(
        // Frutas
        Item("Banana Prata", "Frutas", "Quilograma", 6.99, 3.9, 7, 20, BANCADA, HORTI, "Banana prata a granel (kg)"),
        Item("Maçã Gala", "Frutas", "Quilograma", 9.99, 5.8, 21, 15, BANCADA, HORTI, "Maçã gala nacional (kg)"),
        Item("Laranja Pera", "Frutas", "Quilograma", 4.99, 2.6, 14, 20, BANCADA, HORTI, "Laranja pera para suco (kg)"),
        Item("Mamão Formosa", "Frutas", "Quilograma", 7.49, 4.2, 5, 10, BANCADA, HORTI, "Mamão formosa (kg)"),
        Item("Morango", "Frutas", "Bandeja", 8.99, 5.5, 3, 10, "Geladeira 1", HORTI, "Bandeja 250 g"),
        Item("Uva Thompson", "Frutas", "Bandeja", 12.99, 8.0, 5, 8, "Geladeira 1", HORTI, "Uva sem semente, bandeja 500 g"),
        Item("Abacaxi Pérola", "Frutas", "Unidade", 7.99, 4.5, 5, 10, BANCADA, HORTI, "Abacaxi pérola unidade"),
        Item("Manga Palmer", "Frutas", "Quilograma", 8.49, 4.9, 7, 10, BANCADA, HORTI, "Manga palmer (kg)"),
        Item("Limão Tahiti", "Frutas", "Quilograma", 5.99, 3.2, 14, 10, BANCADA, HORTI, "Limão tahiti (kg)"),
        Item("Abacate", "Frutas", "Quilograma", 9.49, 5.6, 5, 8, BANCADA, HORTI, "Abacate manteiga (kg)"),
        Item("Melancia", "Frutas", "Quilograma", 3.49, 1.8, 10, 10, BANCADA, HORTI, "Melancia inteira (kg)"),
        // Verduras
        Item("Alface Crespa", "Verduras", "Unidade", 3.49, 1.6, 4, 15, "Geladeira 2", HORTI, "Pé de alface crespa"),
        Item("Couve Manteiga", "Verduras", "Unidade", 3.99, 1.8, 4, 10, "Geladeira 2", HORTI, "Maço de couve"),
        Item("Rúcula", "Verduras", "Unidade", 3.99, 1.9, 3, 10, "Geladeira 2", HORTI, "Maço de rúcula"),
        Item("Cheiro-Verde", "Temperos", "Unidade", 2.99, 1.2, 4, 15, "Geladeira 2", HORTI, "Maço de salsinha e cebolinha"),
        Item("Brócolis Ninja", "Verduras", "Unidade", 7.99, 4.3, 5, 8, "Geladeira 2", HORTI, "Cabeça de brócolis"),
        Item("Repolho Verde", "Verduras", "Quilograma", 4.49, 2.2, 14, 8, BANCADA, HORTI, "Repolho verde (kg)"),
        // Legumes
        Item("Tomate Italiano", "Legumes", "Quilograma", 8.99, 5.1, 7, 20, BANCADA, HORTI, "Tomate italiano (kg)"),
        Item("Cebola", "Legumes", "Quilograma", 5.49, 2.9, 30, 20, BANCADA, HORTI, "Cebola amarela (kg)"),
        Item("Batata Inglesa", "Legumes", "Quilograma", 5.99, 3.1, 30, 25, BANCADA, HORTI, "Batata lavada (kg)"),
        Item("Cenoura", "Legumes", "Quilograma", 4.99, 2.5, 21, 15, BANCADA, HORTI, "Cenoura (kg)"),
        Item("Alho", "Temperos", "Quilograma", 29.9, 18.0, 60, 5, BANCADA, HORTI, "Alho nacional (kg)"),
        Item("Pimentão Verde", "Legumes", "Quilograma", 9.99, 5.6, 7, 8, BANCADA, HORTI, "Pimentão verde (kg)"),
        Item("Abobrinha", "Legumes", "Quilograma", 6.49, 3.4, 7, 8, BANCADA, HORTI, "Abobrinha italiana (kg)"),
        Item("Pepino", "Legumes", "Quilograma", 5.99, 3.0, 7, 8, BANCADA, HORTI, "Pepino japonês (kg)"),
        Item("Mandioca Descascada", "Legumes", "Pacote", 7.99, 4.4, 4, 8, "Geladeira 2", HORTI, "Pacote 1 kg, refrigerada"),
        Item("Beterraba", "Legumes", "Quilograma", 5.49, 2.8, 21, 8, BANCADA, HORTI, "Beterraba (kg)"),
        // Padaria
        Item("Pão Francês", "Padaria", "Quilograma", 16.9, 8.5, 1, 10, "Vitrine 1", PADARIA, "Pão de sal fresco (kg)"),
        Item("Pão de Forma Caseiro", "Padaria", "Pacote", 9.99, 5.2, 7, 10, "Vitrine 1", PADARIA, "Pão de forma 500 g"),
        Item("Bolo de Fubá", "Padaria", "Unidade", 14.9, 7.0, 4, 4, "Vitrine 2", PADARIA, "Bolo caseiro inteiro"),
        Item("Pão Doce", "Padaria", "Unidade", 2.49, 1.1, 3, 15, "Vitrine 1", PADARIA, "Pão doce com coco"),
        // Carnes e peixes
        Item("Carne Moída (Patinho)", "Carnes", "Quilograma", 42.9, 30.0, 2, 8, CAMARA, ACOUGUE, "Moída na hora, refrigerada"),
        Item("Alcatra", "Carnes", "Quilograma", 54.9, 39.0, 3, 6, CAMARA, ACOUGUE, "Peça resfriada (kg)"),
        Item("Frango Inteiro Resfriado", "Carnes", "Quilograma", 13.9, 9.2, 3, 10, CAMARA, ACOUGUE, "Frango resfriado (kg)"),
        Item("Peito de Frango", "Carnes", "Quilograma", 21.9, 15.0, 3, 10, CAMARA, ACOUGUE, "Peito com osso resfriado (kg)"),
        Item("Linguiça Toscana", "Carnes", "Quilograma", 24.9, 16.0, 5, 8, CAMARA, ACOUGUE, "Linguiça fresca (kg)"),
        Item("Filé de Tilápia", "Peixes", "Quilograma", 49.9, 34.0, 2, 5, CAMARA, ACOUGUE, "Filé fresco resfriado (kg)"),
        // Laticínios, frios e ovos
        Item("Leite Pasteurizado 1L", "Laticínios", "Litro", 5.49, 3.6, 5, 20, "Geladeira 1", FRIOS, "Leite de saquinho/garrafa, refrigerado"),
        Item("Iogurte Natural", "Laticínios", "Pote", 4.99, 2.9, 20, 15, "Geladeira 1", FRIOS, "Pote 170 g"),
        Item("Queijo Minas Frescal", "Laticínios", "Quilograma", 39.9, 26.0, 10, 5, "Geladeira 1", FRIOS, "Queijo fresco (kg)"),
        Item("Queijo Muçarela Fatiado", "Frios", "Quilograma", 49.9, 33.0, 7, 5, "Geladeira 1", FRIOS, "Fatiado na hora (kg)"),
        Item("Presunto Fatiado", "Frios", "Quilograma", 34.9, 22.0, 5, 5, "Geladeira 1", FRIOS, "Fatiado na hora (kg)"),
        Item("Ovos Brancos (dúzia)", "Ovos", "Bandeja", 11.99, 7.5, 21, 15, "Prateleira B1", HORTI, "Bandeja com 12 ovos"),
    )

    // Prazos padrão dos produtos que já vinham no banco (por nome).
    val VALIDADE_PRODUTOS_EXISTENTES = mapOf(
        "Coca-Cola 2L" to 180, "Fanta Laranja 2L" to 180, "Sprite 2L" to 180,
        "Chocolate KitKat" to 240, "Biscoito Bauducco" to 180, "Pizza Sadia" to 120,
        "Mortadela Perdigão" to 10, "Leite Condensado Piracanjuba" to 365, "Manteiga Itambé" to 90,
        "Salsicha Aurora" to 30, "Requeijão Qualy" to 45, "Macarrão Parafuso Adria" to 540,
        "Feijão Carioca Tio João" to 180,
    )

    // Lotes de exemplo (só na instalação nova): nome, quantidade e dias até
    // vencer, para a tela de validades já mostrar todas as cores.
    val LOTES_EXEMPLO = listOf(
        Triple("Banana Prata", 40, 2), Triple("Banana Prata", 30, 6), Triple("Morango", 12, -1),
        Triple("Alface Crespa", 18, 1), Triple("Tomate Italiano", 35, 3), Triple("Mamão Formosa", 14, 4),
        Triple("Pão Francês", 8, 0), Triple("Leite Pasteurizado 1L", 36, 5), Triple("Carne Moída (Patinho)", 10, 2),
        Triple("Frango Inteiro Resfriado", 25, 3), Triple("Maçã Gala", 30, 18), Triple("Cebola", 45, 26),
        Triple("Batata Inglesa", 50, 28), Triple("Ovos Brancos (dúzia)", 30, 19), Triple("Iogurte Natural", 24, 15),
        Triple("Queijo Minas Frescal", 6, 9),
    )

    private fun norm(s: String?) = (s ?: "").trim().lowercase()

    // Junta o catálogo às tabelas do seed. Nada é duplicado: categoria,
    // fornecedor, local e produto são procurados pelo nome antes de criar.
    fun aplicar(t: Seed.Tabelas, comLotes: Boolean) {
        fun idCategoria(nome: String): Int =
            t.categorias.firstOrNull { norm(it.nome) == norm(nome) }?.idCategoria
                ?: Categoria(t.categorias.maxOf { it.idCategoria } + 1, nome).also { t.categorias += it }.idCategoria

        fun idTipo(nome: String): Int =
            t.tipos.firstOrNull { norm(it.nome) == norm(nome) }?.idTipo
                ?: Tipo(t.tipos.maxOf { it.idTipo } + 1, nome).also { t.tipos += it }.idTipo

        fun idFornecedor(nome: String, contato: String = ""): Int =
            t.fornecedores.firstOrNull { norm(it.nome) == norm(nome) }?.idFornecedor
                ?: Fornecedor(t.fornecedores.maxOf { it.idFornecedor } + 1, nome, contato = contato).also { t.fornecedores += it }.idFornecedor

        fun idLocal(nome: String, local: String = "", capacidade: Int = 100): Int =
            t.locais.firstOrNull { norm(it.nome) == norm(nome) }?.idArmazenamento
                ?: Armazenamento(t.locais.maxOf { it.idArmazenamento } + 1, nome, local, capacidade, 1).also { t.locais += it }.idArmazenamento

        CATEGORIAS_NOVAS.forEach { idCategoria(it) }
        FORNECEDORES_NOVOS.forEach { idFornecedor(it.nome, it.contato) }
        LOCAIS_NOVOS.forEach { idLocal(it.nome, it.local, it.capacidade) }

        // Prazo padrão dos produtos que já existiam
        t.produtos.replaceAll { p ->
            p.copy(
                validadeDias = p.validadeDias
                    ?: VALIDADE_PRODUTOS_EXISTENTES[p.nome]
                    ?: PERECIVEIS.firstOrNull { norm(it.nome) == norm(p.nome) }?.validadeDias,
            )
        }

        PERECIVEIS.forEach { c ->
            if (t.produtos.any { norm(it.nome) == norm(c.nome) }) return@forEach
            t.produtos += Produto(
                idProduto = t.produtos.maxOf { it.idProduto } + 1,
                nome = c.nome,
                preco = c.preco,
                custo = c.custo,
                descricao = c.descricao,
                idCategoria = idCategoria(c.categoria),
                idTipo = idTipo(c.tipo),
                idMarca = null,
                idStatus = 1,
                estoqueMinimo = c.minimo,
                idFornecedor = idFornecedor(c.fornecedor),
                validadeDias = c.validadeDias,
            )
        }

        if (comLotes) {
            val hoje = LocalDate.now()
            LOTES_EXEMPLO.forEachIndexed { i, (nome, quantidade, dias) ->
                val produto = t.produtos.firstOrNull { norm(it.nome) == norm(nome) } ?: return@forEachIndexed
                val c = PERECIVEIS.firstOrNull { it.nome == nome } ?: return@forEachIndexed
                // Data da entrada = validade menos o prazo padrão (aammdd)
                val entrada = daquiA(dias - c.validadeDias, hoje).replace("-", "").substring(2)
                t.estoques += Estoque(
                    idEstoque = t.estoques.maxOf { it.idEstoque } + 1,
                    idProduto = produto.idProduto,
                    idArmazenamento = idLocal(c.local),
                    quantidade = quantidade,
                    idStatus = 1,
                    lote = "L$entrada-${(i + 1).toString().padStart(2, '0')}",
                    dataValidade = daquiA(dias, hoje),
                )
            }
        }
    }
}

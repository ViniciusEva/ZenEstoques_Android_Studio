package br.com.zenestoque.data.local

import androidx.room.withTransaction
import br.com.zenestoque.util.daquiA

// Dados iniciais copiados do dump zenestoque.sql do sistema PHP, mais o
// catálogo de perecíveis (versão 4). Gravados na primeira abertura do app.
object Seed {

    class Tabelas(
        val categorias: MutableList<Categoria>,
        val tipos: MutableList<Tipo>,
        val fornecedores: MutableList<Fornecedor>,
        val locais: MutableList<Armazenamento>,
        val produtos: MutableList<Produto>,
        val estoques: MutableList<Estoque>,
    )

    // Fornecedor padrão de cada categoria nos produtos de exemplo
    private val FORNECEDOR_POR_CATEGORIA = mapOf(1 to 1, 2 to 2, 4 to 3, 5 to 3, 10 to 3, 11 to 3, 7 to 4, 8 to 4, 9 to 5)

    private fun nomes(vararg n: String) = n.toList()

    private val STATUS = listOf(Status(1, "ativo"), Status(2, "Pendente"), Status(5, "Bloqueado"))

    private val CATEGORIAS = nomes(
        "Bebidas", "Doces", "Salgados", "Laticínios", "Congelados", "Padaria", "Limpeza", "Higiene",
        "Mercearia", "Frios", "Carnes", "Frutas", "Verduras", "Temperos", "Pet Shop",
    )
    private val TIPOS = nomes(
        "Unidade", "Pacote", "Caixa", "Fardo", "Garrafa", "Lata", "Sachê", "Pote", "Bandeja",
        "Quilograma", "Litro", "Metro", "Cartela", "Galão", "Rolo",
    )
    private val MARCAS = nomes(
        "Coca-Cola", "Pepsi", "Nestlé", "Bauducco", "Sadia", "Perdigão", "Ypê", "OMO", "Piracanjuba",
        "Itambé", "Aurora", "Qualy", "Adria", "Tio João", "Bombril",
    )
    private val PERIODOS = nomes(
        "05h às 06h", "06h às 08h", "08h às 10h", "10h às 12h", "12h às 14h", "14h às 16h", "16h às 18h",
        "18h às 20h", "20h às 22h", "22h às 00h", "Madrugada", "Manhã", "Tarde", "Noite", "Integral",
    )

    private val LOCAIS = listOf(
        Armazenamento(1, "Prateleira A1", "Corredor A", 100, 1),
        Armazenamento(2, "Prateleira A2", "Corredor A", 100, 1),
        Armazenamento(3, "Prateleira B1", "Corredor B", 120, 1),
        Armazenamento(4, "Prateleira B2", "Corredor B", 120, 1),
        Armazenamento(5, "Geladeira 1", "Setor Frios", 200, 1),
        Armazenamento(6, "Geladeira 2", "Setor Frios", 200, 1),
        Armazenamento(7, "Freezer 1", "Congelados", 150, 1),
        Armazenamento(8, "Freezer 2", "Congelados", 150, 1),
        Armazenamento(9, "Depósito Principal", "Fundos", 1000, 1),
        Armazenamento(10, "Depósito Secundário", "Fundos", 500, 1),
        Armazenamento(11, "Estoque Limpeza", "Sala 1", 300, 1),
        Armazenamento(12, "Estoque Higiene", "Sala 2", 300, 1),
        Armazenamento(13, "Vitrine 1", "Loja", 50, 1),
        Armazenamento(14, "Vitrine 2", "Loja", 50, 1),
        Armazenamento(15, "Reserva", "Mezanino", 400, 1),
    )

    private fun p(id: Int, nome: String, preco: Double, custo: Double, descricao: String, cat: Int, tipo: Int, marca: Int) =
        Produto(id, nome, preco, custo, descricao, cat, tipo, marca, null, idFornecedor = FORNECEDOR_POR_CATEGORIA[cat])

    private val PRODUTOS = listOf(
        p(2, "Coca-Cola 2L", 12.99, 8.5, "Refrigerante Coca-Cola 2L", 1, 1, 1),
        p(3, "Fanta Laranja 2L", 9.99, 6.5, "Refrigerante sabor laranja", 1, 5, 1),
        p(4, "Sprite 2L", 9.99, 6.5, "Refrigerante sabor limão", 1, 5, 1),
        p(6, "Fanta Laranja 2L", 9.99, 6.5, "Refrigerante sabor laranja", 1, 5, 1),
        p(7, "Sprite 2L", 9.99, 6.5, "Refrigerante sabor limão", 1, 5, 1),
        p(9, "Fanta Laranja 2L", 9.99, 6.5, "Refrigerante sabor laranja", 1, 5, 1),
        p(10, "Sprite 2L", 9.99, 6.5, "Refrigerante sabor limão", 1, 5, 1),
        p(11, "Chocolate KitKat", 4.99, 2.5, "Chocolate wafer", 2, 1, 3),
        p(12, "Biscoito Bauducco", 5.99, 3.2, "Biscoito recheado", 2, 2, 4),
        p(13, "Pizza Sadia", 19.9, 13.5, "Pizza congelada", 5, 1, 5),
        p(14, "Mortadela Perdigão", 8.99, 5.5, "Mortadela fatiada", 10, 10, 6),
        p(15, "Amaciante Ypê", 12.99, 8.0, "Amaciante concentrado", 7, 11, 7),
        p(16, "Sabão Líquido OMO", 21.9, 15.0, "Sabão líquido para roupas", 7, 11, 8),
        p(17, "Leite Condensado Piracanjuba", 7.99, 5.2, "Leite condensado tradicional", 4, 1, 9),
        p(18, "Manteiga Itambé", 11.99, 7.5, "Manteiga com sal", 4, 8, 10),
        p(19, "Salsicha Aurora", 12.99, 8.5, "Salsicha tradicional", 11, 2, 11),
        p(20, "Requeijão Qualy", 9.9, 6.2, "Requeijão cremoso", 4, 8, 12),
        p(21, "Macarrão Parafuso Adria", 4.5, 2.3, "Macarrão parafuso", 9, 1, 13),
        p(22, "Feijão Carioca Tio João", 8.99, 5.9, "Feijão carioca 1kg", 9, 10, 14),
    )

    private fun e(id: Int, prod: Int, local: Int, qtd: Int, lote: String = "", dias: Int? = null) =
        Estoque(id, prod, local, qtd, 1, lote, dias?.let { daquiA(it) })

    private fun estoques() = listOf(
        e(2, 16, 1, 50), e(3, 2, 1, 40), e(4, 3, 2, 60), e(5, 4, 3, 20), e(7, 16, 1, 50), e(8, 2, 1, 40),
        e(9, 3, 2, 60), e(10, 4, 3, 20), e(11, 17, 7, 35, "L2611-07", 20), e(12, 6, 5, 80, "L2611-12", 45),
        e(13, 7, 11, 100), e(15, 16, 1, 50), e(16, 2, 1, 40), e(17, 3, 2, 60), e(18, 4, 3, 20),
        e(19, 17, 7, 35, "L2611-07", 20), e(20, 6, 5, 80, "L2611-12", 45), e(21, 7, 11, 100),
        e(22, 18, 11, 75, "L2610-30", 12), e(23, 9, 5, 90, "L2611-02", 60), e(24, 10, 6, 60, "L2611-02", 60),
        e(25, 11, 7, 40, "L2610-15", 5), e(26, 12, 2, 55), e(27, 13, 3, 70, "L2611-20", 90),
        e(28, 14, 9, 120, "L2611-25", 8), e(29, 15, 12, 200),
    )

    private val FORNECEDORES = listOf(
        Fornecedor(1, "Distribuidora de Bebidas Central"),
        Fornecedor(2, "Doces & Cia Atacado"),
        Fornecedor(3, "Frigorífico e Laticínios Bom Gosto"),
        Fornecedor(4, "Limpeza Total Distribuidora"),
        Fornecedor(5, "Atacado Mercearia Popular"),
    )

    private val FORMAS = nomes("Dinheiro", "Pix", "Cartão de débito", "Cartão de crédito", "Vale-alimentação")

    private val ADMIN = Usuario(
        idUser = 1, nome = "eduardo", cpf = "08899578721", email = "teste@teste.com", senha = "12345678",
        telefone = "4002-8922", endereco = "Rua: Fatec de ferraz", cargo = "Analista",
        nivelAcesso = Nivel.ADMIN, idStatus = StatusUsuario.ATIVO,
    )

    // Cria tudo com os dados iniciais, se o banco ainda estiver vazio.
    suspend fun popularSeVazio(db: AppDatabase) {
        if (db.statusDao().todos().isNotEmpty()) return
        db.withTransaction {
            if (db.statusDao().todos().isNotEmpty()) return@withTransaction
            val t = Tabelas(
                categorias = CATEGORIAS.mapIndexed { i, n -> Categoria(i + 1, n) }.toMutableList(),
                tipos = TIPOS.mapIndexed { i, n -> Tipo(i + 1, n) }.toMutableList(),
                fornecedores = FORNECEDORES.toMutableList(),
                locais = LOCAIS.toMutableList(),
                produtos = PRODUTOS.toMutableList(),
                estoques = estoques().toMutableList(),
            )
            Catalogo.aplicar(t, comLotes = true)

            db.statusDao().insertAll(STATUS)
            db.categoriaDao().insertAll(t.categorias)
            db.tipoDao().insertAll(t.tipos)
            db.marcaDao().insertAll(MARCAS.mapIndexed { i, n -> Marca(i + 1, n) })
            db.periodoDao().insertAll(PERIODOS.mapIndexed { i, n -> Periodo(i + 1, n) })
            db.armazenamentoDao().insertAll(t.locais)
            db.fornecedorDao().insertAll(t.fornecedores)
            db.formaPagamentoDao().insertAll(FORMAS.mapIndexed { i, n -> FormaPagamento(i + 1, n) })
            db.produtoDao().insertAll(t.produtos)
            db.estoqueDao().insertAll(t.estoques)
            db.usuarioDao().insert(ADMIN)
            db.configuracaoDao().insert(Configuracao())
        }
    }
}

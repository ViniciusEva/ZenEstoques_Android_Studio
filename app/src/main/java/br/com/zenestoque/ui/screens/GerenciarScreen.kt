package br.com.zenestoque.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import br.com.zenestoque.data.local.StatusUsuario
import br.com.zenestoque.data.repository.Entidade
import br.com.zenestoque.data.repository.ehAdmin
import br.com.zenestoque.ui.components.*
import br.com.zenestoque.ui.navigation.LocalApp
import br.com.zenestoque.ui.navigation.LocalNav
import br.com.zenestoque.ui.navigation.Rotas
import br.com.zenestoque.ui.theme.Zen
import br.com.zenestoque.ui.theme.fs
import br.com.zenestoque.ui.theme.tom
import br.com.zenestoque.util.Tom
import br.com.zenestoque.util.hojeISO

private val DESCRICOES = mapOf(
    Entidade.CATEGORIA to "Agrupe os produtos",
    Entidade.MARCA to "Fabricantes e marcas",
    Entidade.TIPO to "Tipos de produto",
    Entidade.PERIODO to "Turnos das vendas",
    Entidade.ARMAZENAMENTO to "Locais e capacidade",
)

private data class Tile(val chave: String, val titulo: String, val sub: String, val icone: ImageVector, val tom: Tom, val alerta: Boolean = false)

private data class Contadores(
    val produtos: Int? = null, val movimentacoes: Int? = null, val usuarios: Int? = null, val pendentes: Int = 0,
    val pedidosHoje: Int? = null, val avisos: Int = 0, val baixo: Int = 0, val entidades: Map<Entidade, Int> = emptyMap(),
)

// "Mais" (antiga gerenciar.php): central com as operações do dia a dia,
// os cadastros auxiliares com a quantidade de registros e a área do
// administrador.
@Composable
fun GerenciarScreen() {
    val c = Zen.cores
    val app = LocalApp.current
    val nav = LocalNav.current
    val usuario by app.sessao.usuario.collectAsState()
    val admin = ehAdmin(usuario)
    val layout = rememberLayout()
    var n by remember { mutableStateOf(Contadores()) }

    suspend fun carregar() {
        val db = app.db
        val usuarios = db.usuarioDao().todos()
        val hoje = hojeISO()
        n = Contadores(
            produtos = db.produtoDao().todos().size,
            movimentacoes = db.movimentacaoDao().todos().size,
            usuarios = usuarios.size,
            pendentes = usuarios.count { it.idStatus == StatusUsuario.PENDENTE },
            pedidosHoje = db.pedidoDao().todos().count { it.status != "cancelado" && it.dataPedido.take(10) == hoje },
            avisos = app.validades.contarAvisos(),
            baixo = app.estoque.selectTodos().filter { it.baixo }.map { it.e.idProduto }.toSet().size,
            entidades = Entidade.entries.associateWith { app.cadastros.contar(it) },
        )
    }
    LaunchedEffect(Unit) { carregar() }

    val operacoes = listOf(
        Tile(Rotas.VENDAS, "Vendas", "${n.pedidosHoje ?: "—"} pedido(s) hoje", Icons.AutoMirrored.Rounded.ReceiptLong, Tom.SUCCESS),
        Tile(Rotas.RELATORIOS, "Relatórios", "Faturamento e lucro", Icons.Rounded.BarChart, Tom.PURPLE),
        Tile(Rotas.REPOSICAO, "Reposição", if (n.baixo > 0) "${n.baixo} produto(s) para comprar" else "Lista de compras", Icons.Rounded.ShoppingCart, Tom.WARNING, n.baixo > 0),
        Tile(Rotas.VALIDADES, "Validades", if (n.avisos > 0) "${n.avisos} aviso(s) de vencimento" else "Vencimentos e promoções", Icons.Rounded.HourglassBottom, Tom.DANGER, n.avisos > 0),
        Tile(Rotas.MOVIMENTACOES, "Movimentações", "${n.movimentacoes ?: "—"} registro(s)", Icons.Rounded.SwapVert, Tom.INFO),
    )
    // Celular: 2 por linha; tablet: 3; tela larga: 4
    val porLinha = if (layout.colunas >= 3) 4 else if (layout.tablet) 3 else 2

    AppLayout(titulo = "Mais", subtitulo = "Operações, cadastros e administração", onRefresh = { carregar() }) {
        // Destaque: Produtos
        Row(
            Modifier.padding(bottom = 14.dp).fillMaxWidth()
                .shadow(6.dp, RoundedCornerShape(22.dp), ambientColor = c.purple, spotColor = c.purple)
                .clip(RoundedCornerShape(22.dp)).background(c.purpleDark).clickable { nav.irPara(Rotas.PRODUTOS) }.padding(18.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(Modifier.size(54.dp).clip(RoundedCornerShape(18.dp)).background(Color.White.copy(alpha = 0.16f)), contentAlignment = Alignment.Center) {
                Icon(Icons.Rounded.Sell, null, tint = Color.White, modifier = Modifier.size(28.dp))
            }
            Column(Modifier.weight(1f).padding(horizontal = 14.dp)) {
                Text("Produtos", color = Color.White, fontSize = fs(20), fontWeight = FontWeight.ExtraBold)
                Text("${n.produtos ?: "—"} produto(s) no catálogo", color = Color.White.copy(alpha = 0.8f), fontSize = fs(13))
            }
            Box(
                Modifier.size(42.dp).clip(RoundedCornerShape(14.dp)).background(Color.White).clickable { nav.abrir(Rotas.produtoForm()) },
                contentAlignment = Alignment.Center,
            ) { Icon(Icons.Rounded.Add, "Novo produto", tint = c.purple, modifier = Modifier.size(22.dp)) }
        }

        SectionTitle("Operações")
        GradeN(operacoes, porLinha, porLinha) { it2 -> Bloco(it2, onClick = { nav.abrir(it2.chave) }) }

        SectionTitle("Cadastros auxiliares")
        val cadastros = Entidade.entries.map { e ->
            val cfg = config(e)
            Tile(e.chave, cfg.lista.titulo, cfg.descricao ?: DESCRICOES[e] ?: "", cfg.icone, cfg.tom)
        }
        GradeN(cadastros, porLinha, porLinha) { t ->
            val e = Entidade.de(t.chave)
            Bloco(t, num = n.entidades[e]?.toString() ?: "—", onNovo = { nav.abrir(Rotas.cadastroForm(t.chave)) }) { nav.abrir(Rotas.cadastros(t.chave)) }
        }

        SectionTitle("Conta")
        if (admin) {
            LinhaAtalho(Icons.Rounded.People, Tom.PURPLE, "Usuários e acessos", "${n.usuarios ?: "—"} usuário(s) cadastrados", {
                if (n.pendentes > 0) Etiqueta("${n.pendentes} pendente(s)", Tom.WARNING)
            }) { nav.abrir(Rotas.USUARIOS) }
        }
        LinhaAtalho(Icons.Rounded.AccountCircle, Tom.INFO, "Meu perfil", if (admin) "Administrador" else "Operador") { nav.abrir(Rotas.PERFIL) }
        LinhaAtalho(Icons.Rounded.SupportAgent, Tom.NEUTRAL, "Ajuda e suporte", "Perguntas frequentes e contato") { nav.abrir(Rotas.AJUDA) }
    }
}

@Composable
private fun Bloco(it: Tile, num: String? = null, onNovo: (() -> Unit)? = null, onClick: () -> Unit) {
    val c = Zen.cores
    val t = c.tom(it.tom)
    Column(
        Modifier.fillMaxSize().clip(RoundedCornerShape(18.dp)).background(c.card).border(1.dp, c.borderLight, RoundedCornerShape(18.dp))
            .clickable(onClick = onClick).padding(14.dp),
    ) {
        Row(verticalAlignment = Alignment.Top) {
            Box(Modifier.size(44.dp).clip(RoundedCornerShape(14.dp)).background(t.fundo), contentAlignment = Alignment.Center) {
                Icon(it.icone, null, tint = t.cor, modifier = Modifier.size(22.dp))
            }
            Spacer(Modifier.weight(1f))
            if (onNovo != null) {
                Box(
                    Modifier.size(30.dp).clip(RoundedCornerShape(10.dp)).background(c.backgroundAlt).clickable(onClick = onNovo),
                    contentAlignment = Alignment.Center,
                ) { Icon(Icons.Rounded.Add, "Novo cadastro em ${it.titulo}", tint = c.textSecondary, modifier = Modifier.size(18.dp)) }
            } else if (it.alerta) {
                Box(Modifier.size(10.dp).clip(CircleShape).background(c.danger))
            }
        }
        if (num != null) Text(num, color = c.text, fontSize = fs(22), fontWeight = FontWeight.ExtraBold, modifier = Modifier.padding(top = 10.dp))
        Text(it.titulo, color = c.text, fontSize = fs(15), fontWeight = FontWeight.ExtraBold, modifier = Modifier.padding(top = if (num == null) 12.dp else 0.dp))
        Text(it.sub, color = c.textMuted, fontSize = fs(12), maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(top = 2.dp))
    }
}

@Composable
private fun LinhaAtalho(
    icone: ImageVector, tom: Tom, titulo: String, sub: String, extra: (@Composable () -> Unit)? = null, onClick: () -> Unit,
) {
    val c = Zen.cores
    Row(
        Modifier.padding(bottom = 10.dp).fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(c.card).border(1.dp, c.borderLight, RoundedCornerShape(18.dp))
            .clickable(onClick = onClick).padding(14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconeQuadrado(icone, tom, 44.dp, 14.dp, 22.dp, 0.dp)
        Column(Modifier.weight(1f).padding(start = 12.dp)) {
            Text(titulo, color = c.text, fontSize = fs(15), fontWeight = FontWeight.ExtraBold)
            Text(sub, color = c.textMuted, fontSize = fs(12))
        }
        extra?.invoke()
        Icon(Icons.Rounded.ChevronRight, null, tint = c.textMuted, modifier = Modifier.padding(start = 8.dp).size(20.dp))
    }
}

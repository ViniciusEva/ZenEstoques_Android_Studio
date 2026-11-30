package br.com.zenestoque.ui.screens

import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Info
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
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import br.com.zenestoque.ui.components.*
import br.com.zenestoque.ui.navigation.LocalNav
import br.com.zenestoque.ui.navigation.Rotas
import br.com.zenestoque.ui.theme.Zen
import br.com.zenestoque.ui.theme.fs
import br.com.zenestoque.ui.theme.tom
import br.com.zenestoque.util.Tom

private data class Passo(val icone: ImageVector, val tom: Tom, val titulo: String, val texto: String, val sub: String? = null)

private val PASSOS = listOf(
    Passo(Icons.Rounded.Call, Tom.PURPLE, "Contate-nos", "Aqui você pode descrever um problema e receber ajuda para resolvê-lo com facilidade."),
    Passo(Icons.Rounded.Create, Tom.INFO, "Descreva o problema", "Descreva claramente o problema encontrado, incluindo etapas, erros e detalhes para agilizar a solução."),
    Passo(Icons.Rounded.Build, Tom.WARNING, "Obtenha ajuda", "Nossa equipe recebe sua solicitação e fornece orientações passo a passo para resolver o que for necessário."),
    Passo(
        Icons.Rounded.DoneAll, Tom.SUCCESS, "Feito!",
        "Seu problema foi registrado e encaminhado. Estamos trabalhando para garantir que tudo funcione corretamente.", "Problemas Resolvidos",
    ),
)

private val PERGUNTAS = listOf(
    "Como cadastro um produto?" to "Vá em Produtos e toque no botão \"Novo\", depois em \"Produto\". Preencha nome, preço e custo — o lucro e a margem aparecem na hora.",
    "Como coloco um produto no estoque?" to "Na tela de Produtos, toque em \"Estoque\" no cartão do produto, escolha o local de armazenamento e a quantidade.",
    "Como registro uma venda?" to "Na tela de Estoque, toque em \"Saída\" no item vendido, informe a quantidade e o período. A venda aparece na tela de Vendas.",
    "Por que não consigo excluir um cadastro?" to "Itens que estão em uso (por exemplo, uma categoria ligada a produtos) não podem ser excluídos, igual ao sistema web.",
    "Como ativo o tema escuro?" to "Toque na sua foto no canto superior direito e ligue \"Tema escuro\" em Configurações. Ali também dá para aumentar a fonte.",
)

// Central de Ajuda (ajuda.php): os quatro passos do atendimento, perguntas
// frequentes que abrem e fecham, e o botão "Saiba mais".
@Composable
fun AjudaScreen() {
    val c = Zen.cores
    val nav = LocalNav.current
    var aberta by remember { mutableStateOf<Int?>(null) }
    var saibaMais by remember { mutableStateOf(false) }

    AppLayout(titulo = "Central de Ajuda", subtitulo = "Estamos aqui para ajudar", onVoltar = { nav.voltar() }) {
        Row(
            Modifier.padding(bottom = 14.dp).fillMaxWidth()
                .shadow(6.dp, RoundedCornerShape(22.dp), ambientColor = c.purple, spotColor = c.purple)
                .clip(RoundedCornerShape(22.dp)).background(c.purpleDark).padding(20.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(Icons.Rounded.SupportAgent, null, tint = Color.White, modifier = Modifier.size(40.dp))
            Column(Modifier.weight(1f).padding(start = 14.dp)) {
                Text("Como podemos ajudar?", color = Color.White, fontSize = fs(19), fontWeight = FontWeight.ExtraBold)
                Text("Veja como funciona o atendimento e as dúvidas mais comuns.", color = Color.White.copy(alpha = 0.8f), fontSize = fs(13), modifier = Modifier.padding(top = 2.dp))
            }
        }

        SectionTitle("Como funciona")
        Cartao {
            PASSOS.forEachIndexed { i, passo ->
                val t = c.tom(passo.tom)
                val ultimo = i == PASSOS.lastIndex
                Row(Modifier.height(IntrinsicSize.Min)) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Box(Modifier.size(44.dp).clip(RoundedCornerShape(14.dp)).background(t.fundo), contentAlignment = Alignment.Center) {
                            Icon(passo.icone, null, tint = t.cor, modifier = Modifier.size(22.dp))
                        }
                        if (!ultimo) Box(Modifier.padding(vertical = 4.dp).width(2.dp).weight(1f).background(c.border))
                    }
                    Column(Modifier.weight(1f).padding(start = 14.dp, bottom = if (ultimo) 0.dp else 18.dp)) {
                        Text("PASSO ${i + 1}", color = c.textMuted, fontSize = fs(11), fontWeight = FontWeight.ExtraBold)
                        Text(
                            buildAnnotatedString {
                                append(passo.titulo)
                                if (passo.sub != null) withStyle(SpanStyle(color = c.success, fontWeight = FontWeight.SemiBold)) { append("  ${passo.sub}") }
                            },
                            color = c.text, fontSize = fs(16), fontWeight = FontWeight.ExtraBold,
                        )
                        Text(passo.texto, color = c.textSecondary, fontSize = fs(13.5f), modifier = Modifier.padding(top = 2.dp))
                    }
                }
            }
            Botao("Saiba mais", { saibaMais = true }, Modifier.fillMaxWidth().padding(top = 16.dp), Variante.SOFT, Icons.Outlined.Info)
        }

        SectionTitle("Perguntas frequentes")
        Cartao(padding = 14.dp) {
            PERGUNTAS.forEachIndexed { i, (p, r) ->
                if (i > 0) Box(Modifier.fillMaxWidth().height(1.dp).background(c.borderLight))
                Column(Modifier.animateContentSize()) {
                    Row(
                        Modifier.fillMaxWidth().clickable { aberta = if (aberta == i) null else i }.padding(vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(p, color = c.text, fontSize = fs(15), fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                        Icon(if (aberta == i) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore, null, tint = c.purple, modifier = Modifier.size(18.dp))
                    }
                    if (aberta == i) Text(r, color = c.textSecondary, fontSize = fs(14), modifier = Modifier.padding(bottom = 12.dp))
                }
            }
        }
    }

    ModalDialogo(
        aberto = saibaMais,
        onFechar = { saibaMais = false },
        titulo = "Sobre o ZenEstoque",
        subtitulo = "Controle de estoque simples, no celular",
        icone = Icons.Rounded.Info,
        rodape = { Botao("Entendi", { saibaMais = false }, Modifier.weight(1f)) },
    ) {
        Text(
            "O app usa as mesmas regras do sistema web: produtos, estoque por local de armazenamento, vendas por " +
                "período e cadastros auxiliares. Os dados ficam salvos no próprio aparelho.",
            color = c.textSecondary, fontSize = fs(14.5f),
        )
        Botao(
            "Ir para o início", { saibaMais = false; nav.irPara(Rotas.HOME) },
            Modifier.fillMaxWidth().padding(top = 14.dp), Variante.SECONDARY, Icons.Outlined.Home,
        )
    }
}

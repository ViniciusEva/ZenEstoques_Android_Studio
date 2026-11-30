package br.com.zenestoque.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ReceiptLong
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.CreditCard
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.rounded.Cancel
import androidx.compose.material.icons.rounded.Error
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import br.com.zenestoque.data.repository.PedidoLinha
import br.com.zenestoque.ui.theme.Zen
import br.com.zenestoque.ui.theme.fs
import br.com.zenestoque.util.Tom
import br.com.zenestoque.util.formatarData
import br.com.zenestoque.util.formatarDataHora
import br.com.zenestoque.util.formatarMoeda
import kotlinx.coroutines.launch

// Recibo de um pedido do caixa: itens, totais, pagamento e troco.
// O administrador pode cancelar a venda daqui (o estoque volta).
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun Recibo(
    pedido: PedidoLinha?,
    aberto: Boolean,
    onFechar: () -> Unit,
    podeCancelar: Boolean = false,
    onCancelar: (suspend (String) -> Unit)? = null,
    rodape: (@Composable RowScope.() -> Unit)? = null,
) {
    if (pedido == null) return
    val c = Zen.cores
    val escopo = rememberCoroutineScope()
    var cancelando by remember { mutableStateOf(false) }
    var motivo by remember { mutableStateOf("") }
    val p = pedido.p
    val cancelado = pedido.cancelado
    val fechar = {
        cancelando = false
        motivo = ""
        onFechar()
    }
    ModalDialogo(
        aberto = aberto,
        onFechar = fechar,
        titulo = "Pedido #${p.idPedido}",
        subtitulo = if (!p.createdAt.isNullOrEmpty()) formatarDataHora(p.createdAt) else formatarData(p.dataPedido),
        icone = if (cancelado) Icons.Rounded.Cancel else Icons.AutoMirrored.Rounded.ReceiptLong,
        tom = if (cancelado) Tom.DANGER else Tom.SUCCESS,
        rodape = {
            if (cancelando) {
                Botao("Voltar", { cancelando = false }, Modifier.weight(1f), Variante.SECONDARY)
                Botao("Confirmar cancelamento", {
                    escopo.launch {
                        onCancelar?.invoke(motivo)
                        cancelando = false
                        motivo = ""
                    }
                }, Modifier.weight(1.6f), Variante.DANGER, Icons.Rounded.Cancel)
            } else if (rodape != null) {
                rodape()
            } else {
                if (podeCancelar && !cancelado) {
                    Botao("Cancelar venda", { cancelando = true }, Modifier.weight(1f), Variante.SECONDARY, Icons.AutoMirrored.Rounded.Undo, corTexto = c.danger)
                }
                Botao("Fechar", fechar, Modifier.weight(1f))
            }
        },
    ) {
        if (cancelado) {
            Row(
                Modifier.fillMaxWidth().padding(bottom = 12.dp).clip(RoundedCornerShape(12.dp)).background(c.dangerLight).padding(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(Icons.Rounded.Error, null, tint = c.danger, modifier = Modifier.size(18.dp))
                Text(
                    "Venda cancelada${if (!p.motivoCancelamento.isNullOrEmpty()) ": ${p.motivoCancelamento}" else ""}. O estoque foi devolvido.",
                    color = c.dangerText, fontSize = fs(13), modifier = Modifier.padding(start = 8.dp),
                )
            }
        }
        FlowRow(Modifier.padding(bottom = 12.dp), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            if (pedido.formaPagamento.isNotEmpty()) Etiqueta(pedido.formaPagamento, Tom.SUCCESS, Icons.Outlined.CreditCard)
            if (pedido.periodo.isNotEmpty()) Etiqueta(pedido.periodo, Tom.INFO, Icons.Outlined.Schedule)
            if (pedido.usuario.isNotEmpty()) Etiqueta(pedido.usuario, Tom.NEUTRAL, Icons.Outlined.Person)
        }
        Column(Modifier.fillMaxWidth().border(1.dp, c.borderLight, RoundedCornerShape(2.dp)).padding(vertical = 6.dp, horizontal = 2.dp)) {
            pedido.itens.forEach { i ->
                Row(Modifier.fillMaxWidth().padding(vertical = 7.dp, horizontal = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(i.produto, color = c.text, fontSize = fs(14.5f), fontWeight = FontWeight.Bold, maxLines = 2)
                        Text("${i.quantidade} × ${formatarMoeda(i.valorUnitario)}", color = c.textMuted, fontSize = fs(12.5f), modifier = Modifier.padding(top = 1.dp))
                        if (i.promocaoPct > 0) {
                            Text("Promoção de validade −${i.promocaoPct}%", color = c.success, fontSize = fs(12.5f), fontWeight = FontWeight.Bold)
                        }
                    }
                    Text(
                        formatarMoeda(i.valorTotal), color = if (cancelado) c.textMuted else c.text, fontSize = fs(14.5f), fontWeight = FontWeight.ExtraBold,
                        textDecoration = if (cancelado) TextDecoration.LineThrough else null, modifier = Modifier.padding(start = 10.dp),
                    )
                }
            }
        }
        Column(Modifier.padding(top = 10.dp, bottom = 6.dp)) {
            LinhaValor("Subtotal", formatarMoeda(p.subtotal + pedido.economiaPromocao))
            if (pedido.economiaPromocao > 0) LinhaValor("Promoção de validade", "− ${formatarMoeda(pedido.economiaPromocao)}", cor = c.success)
            if (p.desconto > 0) LinhaValor("Desconto", "− ${formatarMoeda(p.desconto)}", cor = c.danger)
            LinhaValor("Total", formatarMoeda(p.total), forte = true)
            if (p.valorRecebido != null) {
                LinhaValor("Recebido", formatarMoeda(p.valorRecebido))
                LinhaValor("Troco", formatarMoeda(p.troco), cor = c.success)
            }
        }
        if (cancelando) {
            GrupoCampo("Motivo do cancelamento") {
                Campo(motivo, { motivo = it }, placeholder = "Ex.: cliente desistiu", icone = Icons.Outlined.ChatBubbleOutline)
            }
        }
    }
}

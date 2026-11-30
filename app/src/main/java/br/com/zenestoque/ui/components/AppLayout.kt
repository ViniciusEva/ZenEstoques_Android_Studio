package br.com.zenestoque.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.HelpOutline
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import br.com.zenestoque.R
import br.com.zenestoque.ui.navigation.LocalApp
import br.com.zenestoque.ui.navigation.LocalConfigUi
import br.com.zenestoque.ui.navigation.LocalEntrada
import br.com.zenestoque.ui.navigation.LocalNav
import br.com.zenestoque.ui.navigation.Rotas
import br.com.zenestoque.ui.navigation.abaAtiva
import br.com.zenestoque.ui.theme.Zen
import br.com.zenestoque.ui.theme.fs
import br.com.zenestoque.util.Tom
import kotlinx.coroutines.launch

private data class ItemMenu(val rota: String, val titulo: String, val icone: ImageVector, val iconeVazio: ImageVector, val destaque: Boolean = false)

private val MENU = listOf(
    ItemMenu(Rotas.HOME, "Início", Icons.Rounded.Home, Icons.Outlined.Home),
    ItemMenu(Rotas.PRODUTOS, "Produtos", Icons.Rounded.Sell, Icons.Outlined.Sell),
    ItemMenu(Rotas.VENDER, "Vender", Icons.Rounded.ShoppingCart, Icons.Rounded.ShoppingCart, destaque = true),
    ItemMenu(Rotas.ESTOQUE, "Estoque", Icons.Rounded.Inventory2, Icons.Outlined.Inventory2),
    ItemMenu(Rotas.GERENCIAR, "Mais", Icons.Rounded.GridView, Icons.Outlined.GridView),
)

// Estrutura de todas as telas logadas: cabeçalho roxo (logo ou voltar,
// título, sino de validades e avatar), conteúdo e barra de abas embaixo.
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppLayout(
    titulo: String,
    subtitulo: String? = null,
    onVoltar: (() -> Unit)? = null,
    direita: (@Composable () -> Unit)? = null,
    headerExtra: (@Composable () -> Unit)? = null,
    fab: (@Composable BoxScope.() -> Unit)? = null,
    rolar: Boolean = true,
    onRefresh: (suspend () -> Unit)? = null,
    conteudo: @Composable ColumnScope.() -> Unit,
) {
    val c = Zen.cores
    val app = LocalApp.current
    val nav = LocalNav.current
    val rota = LocalEntrada.current?.destination?.route
    val nomeRota = Rotas.nome(rota)
    val ativa = abaAtiva(rota)
    val usuario by app.sessao.usuario.collectAsState()
    var perfilAberto by remember { mutableStateOf(false) }
    var avisos by remember { mutableIntStateOf(0) }
    var atualizando by remember { mutableStateOf(false) }
    val escopo = rememberCoroutineScope()

    // Avisos de validade (versão 4): lotes vencidos ou que vencem em até 7 dias
    LaunchedEffect(Unit) { avisos = runCatching { app.validades.contarAvisos() }.getOrDefault(0) }

    Column(Modifier.fillMaxSize().background(c.background)) {
        // Cabeçalho roxo
        Column(
            Modifier
                .shadow(6.dp, RoundedCornerShape(bottomStart = 26.dp, bottomEnd = 26.dp), ambientColor = c.purple, spotColor = c.purple)
                .clip(RoundedCornerShape(bottomStart = 26.dp, bottomEnd = 26.dp))
                .background(c.header)
                .statusBarsPadding()
                .padding(start = 16.dp, end = 16.dp, top = 10.dp, bottom = 18.dp),
        ) {
            Row(Modifier.widthIn(max = LARGURA_MAXIMA - 32.dp).fillMaxWidth().align(Alignment.CenterHorizontally), verticalAlignment = Alignment.CenterVertically) {
                if (onVoltar != null) {
                    Box(
                        Modifier.size(42.dp).clip(RoundedCornerShape(14.dp)).background(Color.White.copy(alpha = 0.18f)).clickable(onClick = onVoltar),
                        contentAlignment = Alignment.Center,
                    ) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, "Voltar", tint = Color.White, modifier = Modifier.size(22.dp)) }
                } else {
                    Box(Modifier.size(42.dp).clip(RoundedCornerShape(14.dp)).background(Color.White), contentAlignment = Alignment.Center) {
                        Image(painterResource(R.drawable.logo), null, modifier = Modifier.size(width = 38.dp, height = 22.dp))
                    }
                }
                Column(Modifier.weight(1f).padding(horizontal = 12.dp)) {
                    Text(titulo, color = Color.White, fontSize = fs(20), fontWeight = FontWeight.ExtraBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    if (!subtitulo.isNullOrEmpty()) {
                        Text(subtitulo, color = Color.White.copy(alpha = 0.78f), fontSize = fs(13), maxLines = 2, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(top = 2.dp))
                    }
                }
                direita?.invoke()
                if (nomeRota != "Validades") {
                    Box(Modifier.padding(start = 8.dp)) {
                        Box(
                            Modifier.size(42.dp).clip(RoundedCornerShape(14.dp)).background(Color.White.copy(alpha = 0.16f)).clickable { nav.abrir(Rotas.VALIDADES) },
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                if (avisos > 0) Icons.Rounded.Notifications else Icons.Outlined.Notifications,
                                if (avisos > 0) "$avisos avisos de validade" else "Avisos de validade",
                                tint = Color.White, modifier = Modifier.size(21.dp),
                            )
                        }
                        if (avisos > 0) {
                            Box(
                                Modifier.align(Alignment.TopEnd).offset(x = 4.dp, y = (-4).dp).heightIn(min = 20.dp).widthIn(min = 20.dp)
                                    .clip(CircleShape).background(c.danger).border(2.dp, c.purple, CircleShape).padding(horizontal = 5.dp),
                                contentAlignment = Alignment.Center,
                            ) { Text(if (avisos > 99) "99+" else "$avisos", color = Color.White, fontSize = 10.5.sp, fontWeight = FontWeight.ExtraBold) }
                        }
                    }
                }
                Box(
                    Modifier.padding(start = 8.dp).clip(CircleShape).border(2.dp, Color.White.copy(alpha = 0.5f), CircleShape).clickable { perfilAberto = true },
                ) { Avatar(usuario?.nome, 40.dp, Tom.NEUTRAL) }
            }
            if (headerExtra != null) {
                Box(Modifier.padding(top = 14.dp).widthIn(max = LARGURA_MAXIMA - 32.dp).fillMaxWidth().align(Alignment.CenterHorizontally)) { headerExtra() }
            }
        }

        // Conteúdo
        Box(Modifier.weight(1f).fillMaxWidth().imePadding()) {
            val corpo: @Composable () -> Unit = {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
                    Column(
                        Modifier.widthIn(max = LARGURA_MAXIMA).fillMaxWidth()
                            .then(if (rolar) Modifier.verticalScroll(rememberScrollState()) else Modifier.fillMaxHeight())
                            .padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = if (fab != null) 110.dp else 30.dp),
                        content = conteudo,
                    )
                }
            }
            if (onRefresh != null) {
                PullToRefreshBox(
                    isRefreshing = atualizando,
                    onRefresh = {
                        escopo.launch {
                            atualizando = true
                            try { onRefresh() } finally { atualizando = false }
                        }
                    },
                ) { corpo() }
            } else {
                corpo()
            }
            fab?.invoke(this)
        }

        // Barra de abas
        Box(
            Modifier.fillMaxWidth().shadow(12.dp, ambientColor = c.shadow, spotColor = c.shadow).background(c.tabBar)
                .navigationBarsPadding().padding(top = 8.dp, bottom = 8.dp),
            contentAlignment = Alignment.Center,
        ) {
            Row(Modifier.widthIn(max = 640.dp).fillMaxWidth()) {
                MENU.forEach { item ->
                    val ativo = ativa == item.rota
                    val ir = { if (nomeRota != item.rota) nav.irPara(item.rota) }
                    Column(
                        Modifier.weight(1f).clickable(indication = null, interactionSource = null, onClick = ir),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        if (item.destaque) {
                            Box(
                                Modifier.offset(y = (-26).dp).padding(bottom = 0.dp)
                                    .shadow(8.dp, RoundedCornerShape(20.dp), ambientColor = c.purple, spotColor = c.purple)
                                    .size(56.dp).clip(RoundedCornerShape(20.dp)).background(if (ativo) c.purpleDark else c.purple)
                                    .border(4.dp, c.tabBar, RoundedCornerShape(20.dp)),
                                contentAlignment = Alignment.Center,
                            ) { Icon(item.icone, item.titulo, tint = Color.White, modifier = Modifier.size(26.dp)) }
                            Text(item.titulo, color = c.purple, fontSize = fs(11), fontWeight = FontWeight.ExtraBold, modifier = Modifier.offset(y = (-23).dp).padding(top = 3.dp))
                        } else {
                            Box(
                                Modifier.size(width = 52.dp, height = 30.dp).clip(RoundedCornerShape(15.dp)).background(if (ativo) c.purpleLight else Color.Transparent),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(if (ativo) item.icone else item.iconeVazio, item.titulo, tint = if (ativo) c.purple else c.textMuted, modifier = Modifier.size(21.dp))
                            }
                            Text(
                                item.titulo, color = if (ativo) c.purple else c.textMuted, fontSize = fs(11),
                                fontWeight = if (ativo) FontWeight.ExtraBold else FontWeight.SemiBold, modifier = Modifier.padding(top = 3.dp),
                            )
                        }
                    }
                }
            }
        }
    }

    MenuPerfil(perfilAberto) { perfilAberto = false }
}

// Menu do avatar: perfil, ajuda, tema, fonte, notificações e sair
@Composable
private fun MenuPerfil(aberto: Boolean, onFechar: () -> Unit) {
    val c = Zen.cores
    val app = LocalApp.current
    val nav = LocalNav.current
    val cfg = LocalConfigUi.current
    val usuario by app.sessao.usuario.collectAsState()
    FolhaInferior(aberto, onFechar) {
        Row(
            Modifier.fillMaxWidth().padding(bottom = 14.dp).clip(RoundedCornerShape(20.dp)).background(c.purpleSoft).padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Avatar(usuario?.nome, 56.dp)
            Column(Modifier.weight(1f).padding(start = 14.dp)) {
                Text(
                    (usuario?.nome ?: "").split(" ").joinToString(" ") { it.replaceFirstChar { ch -> ch.uppercase() } },
                    color = c.text, fontSize = fs(18), fontWeight = FontWeight.ExtraBold,
                )
                Text(usuario?.email ?: "", color = c.textMuted, fontSize = fs(13), modifier = Modifier.padding(top = 1.dp))
                val cargo = usuario?.cargo
                if (!cargo.isNullOrEmpty()) {
                    Text(
                        cargo, color = Color.White, fontSize = fs(11), fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(top = 6.dp).clip(RoundedCornerShape(999.dp)).background(c.purple).padding(horizontal = 8.dp, vertical = 2.dp),
                    )
                }
            }
        }
        GrupoMenu {
            ItemMenuPerfil(Icons.Outlined.Person, "Meu Perfil") { onFechar(); nav.abrir(Rotas.PERFIL) }
            ItemMenuPerfil(Icons.AutoMirrored.Rounded.HelpOutline, "Central de Ajuda") { onFechar(); nav.abrir(Rotas.AJUDA) }
        }
        Text(
            "CONFIGURAÇÕES", color = c.textMuted, fontSize = fs(12), fontWeight = FontWeight.ExtraBold, letterSpacing = 0.6.sp,
            modifier = Modifier.padding(start = 4.dp, top = 4.dp, bottom = 6.dp),
        )
        GrupoMenu {
            SwitchMenu(if (cfg.escuro) Icons.Rounded.DarkMode else Icons.Outlined.LightMode, "Tema escuro", cfg.escuro) { cfg.alternarTema() }
            SwitchMenu(Icons.Rounded.TextFields, "Fonte grande", cfg.fonteGrande) { cfg.alternarFonte() }
            SwitchMenu(
                if (cfg.notificacoes) Icons.Outlined.Notifications else Icons.Outlined.NotificationsOff,
                "Notificações", cfg.notificacoes,
            ) { cfg.alternarNotificacoes() }
            ItemMenuPerfil(Icons.Outlined.Language, "Idioma", valor = "PT-BR", semSeta = true, onClick = null)
        }
        Row(
            Modifier.fillMaxWidth().padding(top = 4.dp).clip(RoundedCornerShape(16.dp)).background(c.dangerLight)
                .clickable {
                    onFechar()
                    app.sessao.sair()
                    nav.reiniciar(Rotas.LOGIN)
                }
                .padding(vertical = 14.dp),
            horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(Icons.AutoMirrored.Rounded.Logout, null, tint = c.danger, modifier = Modifier.size(20.dp))
            Text("Sair da conta", color = c.danger, fontWeight = FontWeight.ExtraBold, fontSize = fs(15), modifier = Modifier.padding(start = 8.dp))
        }
    }
}

@Composable
private fun GrupoMenu(conteudo: @Composable ColumnScope.() -> Unit) {
    Column(Modifier.fillMaxWidth().padding(bottom = 12.dp).clip(RoundedCornerShape(18.dp)).background(Zen.cores.field).padding(horizontal = 10.dp), content = conteudo)
}

@Composable
private fun ItemMenuPerfil(icone: ImageVector, texto: String, valor: String? = null, semSeta: Boolean = false, onClick: (() -> Unit)?) {
    val c = Zen.cores
    Row(
        Modifier.fillMaxWidth().then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier).padding(vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.padding(end = 12.dp).size(34.dp).clip(RoundedCornerShape(10.dp)).background(c.purpleLight), contentAlignment = Alignment.Center) {
            Icon(icone, null, tint = c.purple, modifier = Modifier.size(19.dp))
        }
        Text(texto, color = c.text, fontSize = fs(15), fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
        if (valor != null) Text(valor, color = c.textMuted, fontSize = fs(13), fontWeight = FontWeight.Bold, modifier = Modifier.padding(end = 6.dp))
        if (!semSeta) Icon(Icons.Rounded.ChevronRight, null, tint = c.textMuted, modifier = Modifier.size(18.dp))
    }
}

@Composable
private fun SwitchMenu(icone: ImageVector, texto: String, ativo: Boolean, onClick: () -> Unit) {
    val c = Zen.cores
    Row(Modifier.fillMaxWidth().clickable(onClick = onClick).padding(vertical = 11.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.padding(end = 12.dp).size(34.dp).clip(RoundedCornerShape(10.dp)).background(c.purpleLight), contentAlignment = Alignment.Center) {
            Icon(icone, null, tint = c.purple, modifier = Modifier.size(19.dp))
        }
        Text(texto, color = c.text, fontSize = fs(15), fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
        Box(Modifier.size(width = 44.dp, height = 26.dp).clip(RoundedCornerShape(13.dp)).background(if (ativo) c.purple else c.border).padding(3.dp)) {
            Box(Modifier.offset(x = if (ativo) 18.dp else 0.dp).size(20.dp).clip(CircleShape).background(Color.White))
        }
    }
}

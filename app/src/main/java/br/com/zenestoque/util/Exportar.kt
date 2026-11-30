package br.com.zenestoque.util

import android.content.Context
import android.content.Intent
import android.print.PrintAttributes
import android.print.PrintManager
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.core.content.FileProvider
import br.com.zenestoque.data.repository.Secao
import java.io.File
import java.text.NumberFormat
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter

// Exportação de relatórios (versão 4), sem bibliotecas extras.
// - Excel: arquivo .csv separado por ";" com acentos (o Excel abre direto),
//   enviado pelo menu de compartilhar (WhatsApp, e-mail, Drive...).
// - PDF: página formatada enviada para a impressão do Android, que tem a
//   opção "Salvar como PDF".

private fun celula(v: Any?): String {
    if (v == null) return ""
    val texto = if (v is Number) v.toString().replace('.', ',') else v.toString()
    return if (Regex("[\";\n]").containsMatchIn(texto)) "\"${texto.replace("\"", "\"\"")}\"" else texto
}

// secoes: título, colunas e linhas de cada tabela
fun montarCSV(titulo: String, secoes: List<Secao>): String {
    val partes = mutableListOf(celula(titulo), "")
    secoes.forEach { s ->
        partes += celula(s.titulo)
        partes += s.colunas.joinToString(";") { celula(it) }
        s.linhas.forEach { l -> partes += l.joinToString(";") { celula(it) } }
        partes += ""
    }
    return partes.joinToString("\r\n")
}

private fun esc(v: Any?) = (v ?: "").toString().replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;")

private val numeroBR = NumberFormat.getNumberInstance(LOCALE_BR).apply {
    minimumFractionDigits = 2
    maximumFractionDigits = 2
}

private fun fmt(v: Any?): Any? = when (v) {
    is Double, is Float -> numeroBR.format(v)
    else -> v
}

fun montarHTML(titulo: String, subtitulo: String, secoes: List<Secao>): String {
    val corpo = secoes.joinToString("") { s ->
        val linhas = if (s.linhas.isEmpty()) "<tr><td colspan=\"${s.colunas.size}\">Sem registros</td></tr>"
        else s.linhas.joinToString("") { l ->
            "<tr>" + l.joinToString("") { v -> "<td class=\"${if (v is Number) "n" else ""}\">${esc(fmt(v))}</td>" } + "</tr>"
        }
        "<h2>${esc(s.titulo)}</h2><table><thead><tr>${s.colunas.joinToString("") { "<th>${esc(it)}</th>" }}</tr></thead><tbody>$linhas</tbody></table>"
    }
    val agora = LocalDateTime.now().format(DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm:ss"))
    return """<!doctype html><html lang="pt-BR"><head><meta charset="utf-8">
<title>${esc(titulo)}</title>
<style>
  body{font-family:Arial,Helvetica,sans-serif;color:#1f1640;margin:28px;font-size:12px}
  h1{color:#5a2fb0;margin:0 0 4px;font-size:22px} .sub{color:#6b6480;margin-bottom:18px}
  h2{font-size:15px;margin:22px 0 8px;color:#3b2a6b;border-bottom:2px solid #e6e1f0;padding-bottom:4px}
  table{width:100%;border-collapse:collapse} th{background:#f1ecfb;text-align:left;padding:6px;font-size:11px}
  td{padding:6px;border-bottom:1px solid #eee} td.n{text-align:right;white-space:nowrap}
  .rodape{margin-top:24px;color:#999;font-size:10px}
</style></head><body>
<h1>${esc(titulo)}</h1><div class="sub">${esc(subtitulo)}</div>
$corpo
<div class="rodape">Gerado pelo ZenEstoque em $agora</div>
</body></html>"""
}

// Grava o CSV (com BOM para o Excel reconhecer os acentos) e abre o
// "compartilhar" do Android
fun exportarExcel(context: Context, nomeArquivo: String, titulo: String, secoes: List<Secao>) {
    val pasta = File(context.cacheDir, "relatorios").apply { mkdirs() }
    val arquivo = File(pasta, "$nomeArquivo.csv")
    arquivo.writeText("﻿" + montarCSV(titulo, secoes), Charsets.UTF_8)
    val uri = FileProvider.getUriForFile(context, "${context.packageName}.arquivos", arquivo)
    val envio = Intent(Intent.ACTION_SEND).apply {
        type = "text/csv"
        putExtra(Intent.EXTRA_STREAM, uri)
        putExtra(Intent.EXTRA_SUBJECT, titulo)
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
    context.startActivity(Intent.createChooser(envio, "Enviar $nomeArquivo.csv"))
}

// A WebView precisa continuar viva até a impressão começar
private var webViewImpressao: WebView? = null

// Monta a página e abre a impressão do Android ("Salvar como PDF")
fun exportarPDF(context: Context, nomeArquivo: String, titulo: String, subtitulo: String, secoes: List<Secao>) {
    val web = WebView(context)
    webViewImpressao = web
    web.webViewClient = object : WebViewClient() {
        override fun onPageFinished(view: WebView, url: String?) {
            val impressao = context.getSystemService(Context.PRINT_SERVICE) as PrintManager
            impressao.print(
                nomeArquivo,
                view.createPrintDocumentAdapter(nomeArquivo),
                PrintAttributes.Builder().setMediaSize(PrintAttributes.MediaSize.ISO_A4).build(),
            )
            webViewImpressao = null
        }
    }
    web.loadDataWithBaseURL(null, montarHTML(titulo, subtitulo, secoes), "text/html", "UTF-8", null)
}

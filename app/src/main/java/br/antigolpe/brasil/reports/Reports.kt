package br.antigolpe.brasil.reports

import android.content.Context
import android.content.Intent
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import androidx.core.content.FileProvider
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** Gera PDFs simples (A4) no próprio aparelho e compartilha. */
object Reports {
    fun pdf(ctx: Context, name: String, lines: List<String>): File {
        val doc = PdfDocument()
        val title = Paint().apply { textSize = 15f; typeface = Typeface.DEFAULT_BOLD }
        val body = Paint().apply { textSize = 9.5f; typeface = Typeface.MONOSPACE }
        val wrapped = lines.flatMap { if (it.length <= 98) listOf(it) else it.chunked(98) }
        var pageNo = 1
        var page = doc.startPage(PdfDocument.PageInfo.Builder(595, 842, pageNo).create())
        var y = 48f
        wrapped.forEachIndexed { i, line ->
            if (y > 805) {
                doc.finishPage(page); pageNo++
                page = doc.startPage(PdfDocument.PageInfo.Builder(595, 842, pageNo).create()); y = 48f
            }
            page.canvas.drawText(line, 36f, y, if (i == 0) title else body)
            y += if (i == 0) 24f else 13f
        }
        doc.finishPage(page)
        val dir = File(ctx.cacheDir, "relatorios").apply { mkdirs() }
        val f = File(dir, "$name.pdf")
        f.outputStream().use { doc.writeTo(it) }
        doc.close()
        return f
    }

    fun share(ctx: Context, f: File) {
        val uri = FileProvider.getUriForFile(ctx, ctx.packageName + ".files", f)
        val send = Intent(Intent.ACTION_SEND).setType("application/pdf").putExtra(Intent.EXTRA_STREAM, uri)
            .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        ctx.startActivity(Intent.createChooser(send, "Compartilhar relatório").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    }

    fun stamp(): String = SimpleDateFormat("yyyy-MM-dd_HHmm", Locale.US).format(Date())
}

package com.wateera.app.core.export

import android.content.Context
import android.graphics.Paint
import android.graphics.pdf.PdfDocument
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import com.wateera.app.core.database.NoteBlock
import com.wateera.app.core.database.NoteBlockType
import com.wateera.app.core.database.NoteEntity
import java.io.File

object NoteExporter {
    fun toMarkdown(note: NoteEntity, blocks: List<NoteBlock>): String = buildString {
        appendLine("# ${note.title}")
        if (note.category.isNotBlank()) appendLine("> التصنيف: ${note.category}")
        if (note.tagsCsv.isNotBlank()) appendLine("> الوسوم: ${note.tagsCsv}")
        appendLine()
        blocks.forEach { block ->
            when (block.type) {
                NoteBlockType.HEADING_1 -> appendLine("# ${block.content}")
                NoteBlockType.HEADING_2 -> appendLine("## ${block.content}")
                NoteBlockType.HEADING_3 -> appendLine("### ${block.content}")
                NoteBlockType.BULLET -> appendLine("- ${block.content}")
                NoteBlockType.CHECKLIST -> appendLine("- [${if (block.checked) "x" else " "}] ${block.content}")
                NoteBlockType.CALLOUT -> appendLine("> 💡 ${block.content}")
                NoteBlockType.CODE -> {
                    appendLine("```")
                    appendLine(block.content)
                    appendLine("```")
                }
                NoteBlockType.TABLE -> appendLine(block.content)
                NoteBlockType.PARAGRAPH -> appendLine(block.content)
            }
            appendLine()
        }
    }

    fun exportMarkdownFile(context: Context, note: NoteEntity, blocks: List<NoteBlock>): File {
        val dir = File(context.cacheDir, "exports").apply { mkdirs() }
        val safeName = note.title.replace(Regex("[^\\p{L}\\p{N}_-]+"), "_").take(40).ifBlank { "note" }
        val file = File(dir, "$safeName.md")
        file.writeText(toMarkdown(note, blocks), Charsets.UTF_8)
        return file
    }

    fun exportPdfFile(context: Context, note: NoteEntity, blocks: List<NoteBlock>): File {
        val dir = File(context.cacheDir, "exports").apply { mkdirs() }
        val safeName = note.title.replace(Regex("[^\\p{L}\\p{N}_-]+"), "_").take(40).ifBlank { "note" }
        val file = File(dir, "$safeName.pdf")

        val doc = PdfDocument()
        val pageInfo = PdfDocument.PageInfo.Builder(595, 842, 1).create()
        val page = doc.startPage(pageInfo)
        val canvas = page.canvas

        val titlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            textSize = 20f
            isFakeBoldText = true
            color = android.graphics.Color.parseColor("#0F4C5C")
        }
        val bodyPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            textSize = 13f
            color = android.graphics.Color.parseColor("#182026")
        }

        var y = 48f
        val contentWidth = 515
        val titleLayout = StaticLayout.Builder.obtain(note.title, 0, note.title.length, titlePaint, contentWidth)
            .setAlignment(Layout.Alignment.ALIGN_NORMAL)
            .build()
        canvas.save()
        canvas.translate(40f, y)
        titleLayout.draw(canvas)
        canvas.restore()
        y += titleLayout.height + 16f

        blocks.forEach { block ->
            val prefix = when (block.type) {
                NoteBlockType.CHECKLIST -> if (block.checked) "☑ " else "☐ "
                NoteBlockType.BULLET -> "• "
                NoteBlockType.CALLOUT -> "💡 "
                else -> ""
            }
            val text = "$prefix${block.content}".ifBlank { " " }
            val layout = StaticLayout.Builder.obtain(text, 0, text.length, bodyPaint, contentWidth)
                .setAlignment(Layout.Alignment.ALIGN_NORMAL)
                .build()
            if (y + layout.height < 800f) {
                canvas.save()
                canvas.translate(40f, y)
                layout.draw(canvas)
                canvas.restore()
                y += layout.height + 10f
            }
        }

        doc.finishPage(page)
        file.outputStream().use { doc.writeTo(it) }
        doc.close()
        return file
    }
}

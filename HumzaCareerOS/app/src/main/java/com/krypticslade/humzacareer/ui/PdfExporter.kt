package com.krypticslade.humzacareer.ui

import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import java.io.OutputStream

object PdfExporter {
    fun write(output: OutputStream, name: String, track: String, lines: List<String>) {
        val document = PdfDocument()
        val pageWidth = 595
        val pageHeight = 842
        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = android.graphics.Color.rgb(13, 62, 40)
            textSize = 23f
            typeface = Typeface.create("sans-serif", Typeface.BOLD)
        }
        val subPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = android.graphics.Color.rgb(63, 90, 76)
            textSize = 10f
            typeface = Typeface.create("sans-serif", Typeface.NORMAL)
        }
        val headingPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = android.graphics.Color.rgb(14, 122, 75)
            textSize = 10f
            typeface = Typeface.create("sans-serif", Typeface.BOLD)
        }
        val bodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = android.graphics.Color.rgb(35, 43, 39)
            textSize = 9.5f
            typeface = Typeface.create("sans-serif", Typeface.NORMAL)
        }
        val dividerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = android.graphics.Color.rgb(205, 222, 212)
            strokeWidth = 1f
        }

        var pageNumber = 0
        var page = newPage(document, pageWidth, pageHeight, pageNumber++)
        var canvas = page.canvas
        var y = drawHeader(canvas, name, track, titlePaint, subPaint, dividerPaint)
        val sectionTitles = setOf("CONTACT", "PROFESSIONAL SUMMARY", "EDUCATION", "SKILLS", "PROJECTS", "CERTIFICATIONS")

        fun nextPage() {
            finishPage(document, page, pageHeight, subPaint, dividerPaint, pageNumber)
            page = newPage(document, pageWidth, pageHeight, pageNumber++)
            canvas = page.canvas
            y = drawHeader(canvas, name, track, titlePaint, subPaint, dividerPaint, continued = true)
        }

        lines.forEach { raw ->
            val text = raw.trim()
            if (text.isBlank()) return@forEach
            if (text in sectionTitles) {
                if (y > pageHeight - 75f) nextPage()
                y += 7f
                canvas.drawText(text, 42f, y, headingPaint)
                y += 13f
            } else {
                val words = text.split(Regex("\\s+"))
                var current = ""
                words.forEach { word ->
                    val candidate = if (current.isEmpty()) word else "$current $word"
                    if (bodyPaint.measureText(candidate) > 505f && current.isNotEmpty()) {
                        if (y > pageHeight - 55f) nextPage()
                        canvas.drawText(current, 42f, y, bodyPaint)
                        y += 13f
                        current = word
                    } else current = candidate
                }
                if (current.isNotEmpty()) {
                    if (y > pageHeight - 55f) nextPage()
                    canvas.drawText(current, 42f, y, bodyPaint)
                    y += 13f
                }
            }
        }
        finishPage(document, page, pageHeight, subPaint, dividerPaint, pageNumber)
        document.writeTo(output)
        document.close()
    }

    private fun newPage(document: PdfDocument, width: Int, height: Int, number: Int): PdfDocument.Page {
        val page = document.startPage(PdfDocument.PageInfo.Builder(width, height, number + 1).create())
        page.canvas.drawColor(android.graphics.Color.WHITE)
        return page
    }

    private fun drawHeader(
        canvas: android.graphics.Canvas,
        name: String,
        track: String,
        titlePaint: Paint,
        subPaint: Paint,
        dividerPaint: Paint,
        continued: Boolean = false
    ): Float {
        var y = 58f
        canvas.drawText(name.ifBlank { "Your Name" }, 42f, y, titlePaint)
        y += 21f
        canvas.drawText(if (continued) "$track · continued" else track, 42f, y, subPaint)
        y += 18f
        canvas.drawLine(42f, y, 553f, y, dividerPaint)
        return y + 19f
    }

    private fun finishPage(
        document: PdfDocument,
        page: PdfDocument.Page,
        pageHeight: Int,
        subPaint: Paint,
        dividerPaint: Paint,
        pageNumber: Int
    ) {
        page.canvas.drawLine(42f, pageHeight - 28f, 553f, pageHeight - 28f, dividerPaint)
        page.canvas.drawText("HUMZA CAREER OS · Review all details before submitting · $pageNumber", 42f, pageHeight - 14f, subPaint)
        document.finishPage(page)
    }
}

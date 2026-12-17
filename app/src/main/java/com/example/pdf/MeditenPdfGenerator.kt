package com.example.pdf

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import com.example.R
import com.example.domain.model.Bon
import com.example.domain.model.BonKind
import com.example.util.DateUtils
import java.io.File
import java.io.FileOutputStream

object MeditenPdfGenerator {

    private const val PAGE_WIDTH = 595
    private const val PAGE_HEIGHT = 842
    private const val MARGIN_X = 24f
    private const val RIGHT_X = PAGE_WIDTH - MARGIN_X
    private const val CONTENT_WIDTH = RIGHT_X - MARGIN_X // 547f

    private const val COLOR_BLUE = 0xFF0070C0.toInt()
    private const val COLOR_DARK_BLUE = 0xFF003B73.toInt()
    private const val COLOR_LABEL_DARK = 0xFF222222.toInt()

    fun generateSingleBonPdf(context: Context, bon: Bon): File {
        return generateBonsPdf(context, listOf(bon), "${bon.id}.pdf")
    }

    fun generateBonsPdf(context: Context, bons: List<Bon>, fileName: String): File {
        val pdfDir = File(context.cacheDir, "pdfs").apply { mkdirs() }
        val outFile = File(pdfDir, fileName)

        val logoBitmap = BitmapFactory.decodeResource(context.resources, R.drawable.logo_mediten)
        val document = PdfDocument()

        try {
            bons.forEachIndexed { index, bon ->
                val pageInfo = PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, index + 1).create()
                val page = document.startPage(pageInfo)
                drawBonPage(page.canvas, bon, logoBitmap)
                document.finishPage(page)
            }
            FileOutputStream(outFile).use { fos ->
                document.writeTo(fos)
            }
        } finally {
            document.close()
            logoBitmap?.recycle()
        }

        return outFile
    }

    private fun drawBonPage(canvas: Canvas, bon: Bon, logo: Bitmap?) {
        canvas.drawColor(Color.WHITE)

        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.BLACK
            style = Paint.Style.STROKE
            strokeWidth = 0.9f
        }

        val thinBorderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.BLACK
            style = Paint.Style.STROKE
            strokeWidth = 0.65f
        }

        val blueTitlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = COLOR_BLUE
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textSize = 13.5f
        }

        val darkBlueNumberPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = COLOR_DARK_BLUE
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textSize = 13.5f
        }

        val sectionHeaderPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = COLOR_BLUE
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textSize = 9.5f
            textAlign = Paint.Align.CENTER
        }

        val headerTextPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = COLOR_LABEL_DARK
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textSize = 8.5f
        }

        val labelPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = COLOR_LABEL_DARK
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
            textSize = 7.6f
        }

        val valueBoldPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.BLACK
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textSize = 8.0f
        }

        // 1. HEADER (y = 18f .. 64f)
        if (logo != null) {
            val logoHeight = 38f
            val logoWidth = logoHeight * (logo.width.toFloat() / logo.height.toFloat().coerceAtLeast(1f))
            val dstRect = RectF(MARGIN_X, 20f, MARGIN_X + logoWidth, 20f + logoHeight)
            canvas.drawBitmap(logo, null, dstRect, Paint(Paint.FILTER_BITMAP_FLAG))
        }

        drawCenteredTextInRect(
            canvas = canvas,
            text = "Matériels, réactifs & Consommables de laboratoires",
            rect = RectF(125f, 20f, 435f, 58f),
            paint = TextPaint(headerTextPaint).apply { textSize = 8.6f }
        )
        drawCenteredTextInRect(
            canvas = canvas,
            text = "Installation & Maintenance",
            rect = RectF(440f, 20f, RIGHT_X, 58f),
            paint = TextPaint(headerTextPaint).apply {
                textSize = 8.6f
                color = COLOR_BLUE
            }
        )

        // 2. LARGE BORDERED BOX (top = 68f .. bottom = 774f)
        val boxTop = 68f
        val boxBottom = 774f
        canvas.drawRect(MARGIN_X, boxTop, RIGHT_X, boxBottom, borderPaint)

        // a. "RAPPORT D'INTERVENTION S.A.V" + "N° 0000294"
        val titleBottom = 94f
        val titleText = "RAPPORT D'INTERVENTION S.A.V"
        val numText = "N° ${bon.id}"
        val gap = 22f
        val totalTitleW = blueTitlePaint.measureText(titleText) + gap + darkBlueNumberPaint.measureText(numText)
        val titleStartX = MARGIN_X + (CONTENT_WIDTH - totalTitleW) / 2f
        val titleBaseline = getCenteredBaseline(boxTop, titleBottom, blueTitlePaint)
        canvas.drawText(titleText, titleStartX, titleBaseline, blueTitlePaint)
        canvas.drawText(
            numText,
            titleStartX + blueTitlePaint.measureText(titleText) + gap,
            titleBaseline,
            darkBlueNumberPaint
        )
        canvas.drawLine(MARGIN_X, titleBottom, RIGHT_X, titleBottom, borderPaint)

        // b. Type line (94f .. 118f)
        val typeBottom = 118f
        if (bon.kind == BonKind.DECHARGE) {
            val dechargePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.BLACK
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                textSize = 13f
                textAlign = Paint.Align.CENTER
            }
            val base = getCenteredBaseline(titleBottom, typeBottom, dechargePaint)
            canvas.drawText("DÉCHARGE", MARGIN_X + CONTENT_WIDTH / 2f, base, dechargePaint)
        } else {
            val cbPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.BLACK
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                textSize = 9.5f
            }
            val centerY = (titleBottom + typeBottom) / 2f
            drawCheckboxWithLabel(
                canvas = canvas,
                boxLeft = MARGIN_X + 150f,
                centerY = centerY,
                boxSize = 10f,
                label = "CURATIF",
                checked = bon.kind == BonKind.CURATIF,
                borderPaint = borderPaint,
                textPaint = cbPaint
            )
            drawCheckboxWithLabel(
                canvas = canvas,
                boxLeft = MARGIN_X + 315f,
                centerY = centerY,
                boxSize = 10f,
                label = "PREVENTIF",
                checked = bon.kind == BonKind.PREVENTIF,
                borderPaint = borderPaint,
                textPaint = cbPaint
            )
        }
        canvas.drawLine(MARGIN_X, typeBottom, RIGHT_X, typeBottom, borderPaint)

        // c. Two columns (118f .. 300f, height 182f -> 7 rows of 26f)
        val colsTop = typeBottom
        val colsBottom = 300f
        val midX = MARGIN_X + CONTENT_WIDTH / 2f
        val stripWidth = 18f

        canvas.drawLine(midX, colsTop, midX, colsBottom, borderPaint)

        // Left vertical label "CLIENT"
        val leftStripRight = MARGIN_X + stripWidth
        canvas.drawLine(leftStripRight, colsTop, leftStripRight, colsBottom, borderPaint)
        drawVerticalBlueLabel(canvas, "CLIENT", MARGIN_X, colsTop, leftStripRight, colsBottom)

        // Right vertical label "INSTALLATION"
        val rightStripRight = midX + stripWidth
        canvas.drawLine(rightStripRight, colsTop, rightStripRight, colsBottom, borderPaint)
        drawVerticalBlueLabel(canvas, "INSTALLATION", midX, colsTop, rightStripRight, colsBottom)

        // Left column 7 rows
        val leftRows = listOf(
            "ORGANISME :" to bon.organisme,
            "SERVICE :" to bon.service,
            "RESPONSABLE :" to bon.responsable,
            "ADRESSE :" to bon.adresse,
            "DATE D'APPEL / ENTREE :" to DateUtils.formatDisplay(bon.dateAppel).ifBlank { bon.dateAppel },
            "MARCHE N° :" to bon.marche,
            "BON DE COMMANDE N° :" to bon.bc
        )
        val rowH = (colsBottom - colsTop) / 7f // 26f
        leftRows.forEachIndexed { idx, (lbl, valText) ->
            val yTop = colsTop + idx * rowH
            val yBot = yTop + rowH
            if (idx > 0) {
                canvas.drawLine(leftStripRight, yTop, midX, yTop, thinBorderPaint)
            }
            drawKeyValueCell(
                canvas = canvas,
                left = leftStripRight + 4f,
                top = yTop,
                right = midX - 4f,
                bottom = yBot,
                label = lbl,
                value = valText,
                labelPaint = labelPaint,
                valuePaint = valueBoldPaint
            )
        }

        // Right column: 5 device rows + 3x2 checkboxes grid
        val rightRows = listOf(
            "DESIGNATION :" to bon.designation,
            "MODELE :" to bon.modele,
            "MARQUE :" to bon.marque,
            "N° SERIE :" to bon.serie,
            "INV N° :" to bon.inv
        )
        rightRows.forEachIndexed { idx, (lbl, valText) ->
            val yTop = colsTop + idx * rowH
            val yBot = yTop + rowH
            if (idx > 0) {
                canvas.drawLine(rightStripRight, yTop, RIGHT_X, yTop, thinBorderPaint)
            }
            drawKeyValueCell(
                canvas = canvas,
                left = rightStripRight + 4f,
                top = yTop,
                right = RIGHT_X - 4f,
                bottom = yBot,
                label = lbl,
                value = valText,
                labelPaint = labelPaint,
                valuePaint = valueBoldPaint
            )
        }

        // 3x2 grid of checkboxes in rows 5 & 6 of right column
        val gridTop = colsTop + 5 * rowH
        val gridMidY = gridTop + rowH
        canvas.drawLine(rightStripRight, gridTop, RIGHT_X, gridTop, thinBorderPaint)
        canvas.drawLine(rightStripRight, gridMidY, RIGHT_X, gridMidY, thinBorderPaint)

        val gridW = RIGHT_X - rightStripRight
        val cellW = gridW / 3f
        canvas.drawLine(rightStripRight + cellW, gridTop, rightStripRight + cellW, colsBottom, thinBorderPaint)
        canvas.drawLine(rightStripRight + 2f * cellW, gridTop, rightStripRight + 2f * cellW, colsBottom, thinBorderPaint)

        val flagGrid = listOf(
            listOf("SC", "SG", "TT"),
            listOf("TE", "INST", "FOR")
        )
        val flagPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.BLACK
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textSize = 8.2f
        }
        flagGrid.forEachIndexed { rIdx, rowCodes ->
            val cy = gridTop + rIdx * rowH + rowH / 2f
            rowCodes.forEachIndexed { cIdx, code ->
                val cxStart = rightStripRight + cIdx * cellW + 10f
                val checked = bon.flags.any { it.equals(code, ignoreCase = true) }
                drawCheckboxWithLabel(
                    canvas = canvas,
                    boxLeft = cxStart,
                    centerY = cy,
                    boxSize = 9f,
                    label = code,
                    checked = checked,
                    borderPaint = borderPaint,
                    textPaint = flagPaint
                )
            }
        }
        canvas.drawLine(MARGIN_X, colsBottom, RIGHT_X, colsBottom, borderPaint)

        // d. Legend line (300f .. 316f)
        val legendBottom = 316f
        val legendPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = COLOR_LABEL_DARK
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
            textSize = 6.3f
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText(
            "SC: SOUS CONTRAT  SG: SOUS GARANTIE  TT: TRAVAUX TERMINES  TE: TRAVAUX EN COURS  INST: INSTALLATION  FOR: FORMATION",
            MARGIN_X + CONTENT_WIDTH / 2f,
            getCenteredBaseline(colsBottom, legendBottom, legendPaint),
            legendPaint
        )
        canvas.drawLine(MARGIN_X, legendBottom, RIGHT_X, legendBottom, borderPaint)

        // e. Two rows of 4 cells (316f .. 356f)
        val dtRowH = 20f
        val dtMidY = legendBottom + dtRowH
        val dtBottom = dtMidY + dtRowH
        val dtCol1 = MARGIN_X + 90f
        val dtCol2 = midX
        val dtCol3 = midX + 90f

        canvas.drawLine(MARGIN_X, dtMidY, RIGHT_X, dtMidY, thinBorderPaint)
        canvas.drawLine(dtCol1, legendBottom, dtCol1, dtBottom, thinBorderPaint)
        canvas.drawLine(dtCol2, legendBottom, dtCol2, dtBottom, borderPaint)
        canvas.drawLine(dtCol3, legendBottom, dtCol3, dtBottom, thinBorderPaint)

        drawCellLabel(canvas, "Date Début", MARGIN_X, legendBottom, dtCol1, dtMidY, labelPaint)
        drawCellValueCentered(canvas, DateUtils.formatDisplay(bon.debut), dtCol1, legendBottom, dtCol2, dtMidY, valueBoldPaint)
        drawCellLabel(canvas, "Date Fin", dtCol2, legendBottom, dtCol3, dtMidY, labelPaint)
        drawCellValueCentered(canvas, DateUtils.formatDisplay(bon.fin), dtCol3, legendBottom, RIGHT_X, dtMidY, valueBoldPaint)

        drawCellLabel(canvas, "Heure Début", MARGIN_X, dtMidY, dtCol1, dtBottom, labelPaint)
        drawCellValueCentered(canvas, bon.hDebut, dtCol1, dtMidY, dtCol2, dtBottom, valueBoldPaint)
        drawCellLabel(canvas, "Heure Fin", dtCol2, dtMidY, dtCol3, dtBottom, labelPaint)
        drawCellValueCentered(canvas, bon.hFin, dtCol3, dtMidY, RIGHT_X, dtBottom, valueBoldPaint)

        canvas.drawLine(MARGIN_X, dtBottom, RIGHT_X, dtBottom, borderPaint)

        // f. DESCRIPTION DE LA PANNE (356f .. 442f)
        val panneTitleBottom = 373f
        val panneBoxBottom = 442f
        canvas.drawText(
            "DESCRIPTION DE LA PANNE",
            MARGIN_X + CONTENT_WIDTH / 2f,
            getCenteredBaseline(dtBottom, panneTitleBottom, sectionHeaderPaint),
            sectionHeaderPaint
        )
        canvas.drawLine(MARGIN_X, panneTitleBottom, RIGHT_X, panneTitleBottom, thinBorderPaint)
        drawMultilineCenteredAutoFit(
            canvas = canvas,
            text = bon.panne,
            rect = RectF(MARGIN_X + 8f, panneTitleBottom + 4f, RIGHT_X - 8f, panneBoxBottom - 4f),
            baseTextSize = 9.5f,
            minTextSize = 6.5f
        )
        canvas.drawLine(MARGIN_X, panneBoxBottom, RIGHT_X, panneBoxBottom, borderPaint)

        // g. RESOLUTION DE LA PANNE (442f .. 556f)
        val resTitleBottom = 459f
        val resBoxBottom = 556f
        canvas.drawText(
            "RESOLUTION DE LA PANNE",
            MARGIN_X + CONTENT_WIDTH / 2f,
            getCenteredBaseline(panneBoxBottom, resTitleBottom, sectionHeaderPaint),
            sectionHeaderPaint
        )
        canvas.drawLine(MARGIN_X, resTitleBottom, RIGHT_X, resTitleBottom, thinBorderPaint)
        drawMultilineCenteredAutoFit(
            canvas = canvas,
            text = bon.resolution,
            rect = RectF(MARGIN_X + 8f, resTitleBottom + 4f, RIGHT_X - 8f, resBoxBottom - 4f),
            baseTextSize = 9.5f,
            minTextSize = 6.0f
        )
        canvas.drawLine(MARGIN_X, resBoxBottom, RIGHT_X, resBoxBottom, borderPaint)

        // h. PIECE DE RECHANGE (556f .. 692f)
        val pieceTitleBottom = 573f
        val pieceTableBottom = 692f
        canvas.drawText(
            "PIECE DE RECHANGE",
            MARGIN_X + CONTENT_WIDTH / 2f,
            getCenteredBaseline(resBoxBottom, pieceTitleBottom, sectionHeaderPaint),
            sectionHeaderPaint
        )
        canvas.drawLine(MARGIN_X, pieceTitleBottom, RIGHT_X, pieceTitleBottom, thinBorderPaint)

        // 1 header row + 6 data rows = 7 rows over 119f -> 17f per row
        val pRowH = (pieceTableBottom - pieceTitleBottom) / 7f
        val halfW = CONTENT_WIDTH / 2f
        val qteW = 34f
        val desW = 165f
        // Columns left half: MARGIN_X | +qteW | +desW | midX
        // Columns right half: midX | +qteW | +desW | RIGHT_X
        val lCol1 = MARGIN_X + qteW
        val lCol2 = lCol1 + desW
        val rCol1 = midX + qteW
        val rCol2 = rCol1 + desW

        canvas.drawLine(midX, pieceTitleBottom, midX, pieceTableBottom, borderPaint)
        canvas.drawLine(lCol1, pieceTitleBottom, lCol1, pieceTableBottom, thinBorderPaint)
        canvas.drawLine(lCol2, pieceTitleBottom, lCol2, pieceTableBottom, thinBorderPaint)
        canvas.drawLine(rCol1, pieceTitleBottom, rCol1, pieceTableBottom, thinBorderPaint)
        canvas.drawLine(rCol2, pieceTitleBottom, rCol2, pieceTableBottom, thinBorderPaint)

        val tableHeadPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.BLACK
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textSize = 7.0f
            textAlign = Paint.Align.CENTER
        }
        val thTop = pieceTitleBottom
        val thBot = thTop + pRowH
        val thBase = getCenteredBaseline(thTop, thBot, tableHeadPaint)
        canvas.drawText("QTE", (MARGIN_X + lCol1) / 2f, thBase, tableHeadPaint)
        canvas.drawText("DESIGNATION PIECE FOURNIES", (lCol1 + lCol2) / 2f, thBase, tableHeadPaint)
        canvas.drawText("REFERENCE", (lCol2 + midX) / 2f, thBase, tableHeadPaint)
        canvas.drawText("QTE", (midX + rCol1) / 2f, thBase, tableHeadPaint)
        canvas.drawText("DESIGNATION PIECE FOURNIES", (rCol1 + rCol2) / 2f, thBase, tableHeadPaint)
        canvas.drawText("REFERENCE", (rCol2 + RIGHT_X) / 2f, thBase, tableHeadPaint)

        val pieceCellPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.BLACK
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textSize = 7.4f
        }

        for (row in 0 until 6) {
            val yTop = pieceTitleBottom + (row + 1) * pRowH
            val yBot = yTop + pRowH
            canvas.drawLine(MARGIN_X, yTop, RIGHT_X, yTop, thinBorderPaint)

            bon.pieces.getOrNull(row)?.let { p ->
                drawCellValueCentered(canvas, p.q, MARGIN_X, yTop, lCol1, yBot, pieceCellPaint)
                drawSingleLineClipped(canvas, p.d, lCol1 + 3f, yTop, lCol2 - 3f, yBot, pieceCellPaint)
                drawSingleLineClipped(canvas, p.r, lCol2 + 3f, yTop, midX - 3f, yBot, pieceCellPaint)
            }
            bon.pieces.getOrNull(row + 6)?.let { p ->
                drawCellValueCentered(canvas, p.q, midX, yTop, rCol1, yBot, pieceCellPaint)
                drawSingleLineClipped(canvas, p.d, rCol1 + 3f, yTop, rCol2 - 3f, yBot, pieceCellPaint)
                drawSingleLineClipped(canvas, p.r, rCol2 + 3f, yTop, RIGHT_X - 3f, yBot, pieceCellPaint)
            }
        }
        canvas.drawLine(MARGIN_X, pieceTableBottom, RIGHT_X, pieceTableBottom, borderPaint)

        // i. Two signature boxes (692f .. 774f)
        canvas.drawLine(midX, pieceTableBottom, midX, boxBottom, borderPaint)
        val sigLabelPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.BLACK
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textSize = 8.2f
        }
        canvas.drawText("Signature du Client + Cachet :", MARGIN_X + 8f, pieceTableBottom + 14f, sigLabelPaint)
        canvas.drawText("Signature de Service Après Vente :", midX + 8f, pieceTableBottom + 14f, sigLabelPaint)

        if (bon.tech.isNotBlank()) {
            val techPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.BLACK
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                textSize = 9.0f
                textAlign = Paint.Align.CENTER
            }
            canvas.drawText(bon.tech, midX + halfW / 2f, boxBottom - 10f, techPaint)
        }

        // 3. FOOTER (4 lines, small, centered)
        val footerPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = COLOR_LABEL_DARK
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
            textSize = 6.5f
            textAlign = Paint.Align.CENTER
        }
        val footerLines = listOf(
            "Avenue Mohamed Taieb Naciri - Lot Al Massira Al hassania, rue 4 n°25 - RDC + 1er Etage - Oulfa - Casablanca",
            "Tél: 05 22 90 23 77 (LG) / 06 61 98 55 35   Fax: 05 22 89 69 90 - contact@mediten.net",
            "SARL au capital de 1.000.000,00Dhs - RC (casa):215937 - TP:37986811 - CNSS:8390619 - IF:1683615 - ICE:001525377000051",
            "RIB AttijariWafa Bank 007780000409400000102880"
        )
        val centerX = PAGE_WIDTH / 2f
        footerLines.forEachIndexed { idx, line ->
            canvas.drawText(line, centerX, 788f + idx * 10f, footerPaint)
        }
    }

    private fun drawVerticalBlueLabel(
        canvas: Canvas,
        text: String,
        left: Float,
        top: Float,
        right: Float,
        bottom: Float
    ) {
        val paint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = COLOR_BLUE
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textSize = 9.5f
            textAlign = Paint.Align.CENTER
        }
        canvas.save()
        val cx = (left + right) / 2f
        val cy = (top + bottom) / 2f
        canvas.rotate(-90f, cx, cy)
        val metrics = paint.fontMetrics
        val baselineOffset = -(metrics.ascent + metrics.descent) / 2f
        canvas.drawText(text, cx, cy + baselineOffset, paint)
        canvas.restore()
    }

    private fun drawCheckboxWithLabel(
        canvas: Canvas,
        boxLeft: Float,
        centerY: Float,
        boxSize: Float,
        label: String,
        checked: Boolean,
        borderPaint: Paint,
        textPaint: TextPaint
    ) {
        val top = centerY - boxSize / 2f
        val bottom = centerY + boxSize / 2f
        val right = boxLeft + boxSize
        canvas.drawRect(boxLeft, top, right, bottom, borderPaint)

        if (checked) {
            val xPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.BLACK
                style = Paint.Style.STROKE
                strokeWidth = 1.3f
                strokeCap = Paint.Cap.ROUND
            }
            val pad = 2f
            canvas.drawLine(boxLeft + pad, top + pad, right - pad, bottom - pad, xPaint)
            canvas.drawLine(boxLeft + pad, bottom - pad, right - pad, top + pad, xPaint)
        }

        val metrics = textPaint.fontMetrics
        val baseline = centerY - (metrics.ascent + metrics.descent) / 2f
        canvas.drawText(label, right + 5f, baseline, textPaint)
    }

    private fun drawKeyValueCell(
        canvas: Canvas,
        left: Float,
        top: Float,
        right: Float,
        bottom: Float,
        label: String,
        value: String,
        labelPaint: TextPaint,
        valuePaint: TextPaint
    ) {
        val labelW = labelPaint.measureText(label)
        val baseline = getCenteredBaseline(top, bottom, labelPaint)
        canvas.drawText(label, left, baseline, labelPaint)

        val valStart = left + labelW + 4f
        val availW = (right - valStart).coerceAtLeast(20f)
        if (value.isBlank()) return

        val fittedPaint = TextPaint(valuePaint)
        while (fittedPaint.measureText(value) > availW && fittedPaint.textSize > 6.0f) {
            fittedPaint.textSize -= 0.4f
        }
        if (fittedPaint.measureText(value) <= availW) {
            canvas.drawText(value, valStart, getCenteredBaseline(top, bottom, fittedPaint), fittedPaint)
        } else {
            // Wrap into 2 lines inside available width
            val smallPaint = TextPaint(valuePaint).apply { textSize = 6.3f }
            val layout = StaticLayout.Builder.obtain(value, 0, value.length, smallPaint, availW.toInt())
                .setAlignment(Layout.Alignment.ALIGN_NORMAL)
                .setMaxLines(2)
                .build()
            val ty = top + ((bottom - top) - layout.height) / 2f
            canvas.save()
            canvas.translate(valStart, ty.coerceAtLeast(top + 1f))
            layout.draw(canvas)
            canvas.restore()
        }
    }

    private fun drawCellLabel(
        canvas: Canvas,
        text: String,
        left: Float,
        top: Float,
        right: Float,
        bottom: Float,
        paint: TextPaint
    ) {
        val p = TextPaint(paint).apply { textAlign = Paint.Align.CENTER }
        canvas.drawText(text, (left + right) / 2f, getCenteredBaseline(top, bottom, p), p)
    }

    private fun drawCellValueCentered(
        canvas: Canvas,
        text: String,
        left: Float,
        top: Float,
        right: Float,
        bottom: Float,
        paint: TextPaint
    ) {
        if (text.isBlank()) return
        val availW = (right - left - 4f).coerceAtLeast(8f)
        val p = TextPaint(paint).apply { textAlign = Paint.Align.CENTER }
        while (p.measureText(text) > availW && p.textSize > 5.8f) {
            p.textSize -= 0.4f
        }
        canvas.drawText(text, (left + right) / 2f, getCenteredBaseline(top, bottom, p), p)
    }

    private fun drawSingleLineClipped(
        canvas: Canvas,
        text: String,
        left: Float,
        top: Float,
        right: Float,
        bottom: Float,
        paint: TextPaint
    ) {
        if (text.isBlank()) return
        val availW = (right - left).coerceAtLeast(10f)
        val p = TextPaint(paint)
        while (p.measureText(text) > availW && p.textSize > 5.6f) {
            p.textSize -= 0.3f
        }
        canvas.save()
        canvas.clipRect(left, top, right, bottom)
        canvas.drawText(text, left, getCenteredBaseline(top, bottom, p), p)
        canvas.restore()
    }

    private fun drawCenteredTextInRect(
        canvas: Canvas,
        text: String,
        rect: RectF,
        paint: TextPaint
    ) {
        val layout = StaticLayout.Builder.obtain(text, 0, text.length, paint, rect.width().toInt().coerceAtLeast(10))
            .setAlignment(Layout.Alignment.ALIGN_CENTER)
            .build()
        val y = rect.top + (rect.height() - layout.height) / 2f
        canvas.save()
        canvas.translate(rect.left, y)
        layout.draw(canvas)
        canvas.restore()
    }

    private fun drawMultilineCenteredAutoFit(
        canvas: Canvas,
        text: String,
        rect: RectF,
        baseTextSize: Float,
        minTextSize: Float
    ) {
        val trimmed = text.trim()
        if (trimmed.isEmpty()) return

        val maxW = rect.width().toInt().coerceAtLeast(20)
        val maxH = rect.height()
        var size = baseTextSize
        var layout: StaticLayout

        while (true) {
            val tp = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.BLACK
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                textSize = size
            }
            layout = StaticLayout.Builder.obtain(trimmed, 0, trimmed.length, tp, maxW)
                .setAlignment(Layout.Alignment.ALIGN_CENTER)
                .setLineSpacing(1.5f, 1.0f)
                .build()
            if (layout.height <= maxH || size <= minTextSize) {
                break
            }
            size -= 0.5f
        }

        val ty = rect.top + ((maxH - layout.height) / 2f).coerceAtLeast(0f)
        canvas.save()
        canvas.clipRect(rect)
        canvas.translate(rect.left, ty)
        layout.draw(canvas)
        canvas.restore()
    }

    private fun getCenteredBaseline(top: Float, bottom: Float, paint: Paint): Float {
        val centerY = (top + bottom) / 2f
        val metrics = paint.fontMetrics
        return centerY - (metrics.ascent + metrics.descent) / 2f
    }

    /**
     * Renders pages of a generated PDF into Bitmaps for in-app preview.
     */
    fun renderPdfThumbnails(file: File, maxWidthPx: Int = 1080): List<Bitmap> {
        val descriptor = android.os.ParcelFileDescriptor.open(
            file,
            android.os.ParcelFileDescriptor.MODE_READ_ONLY
        )
        val bitmaps = mutableListOf<Bitmap>()
        descriptor.use { pfd ->
            val renderer = android.graphics.pdf.PdfRenderer(pfd)
            renderer.use { r ->
                val count = r.pageCount.coerceAtMost(20)
                for (i in 0 until count) {
                    val page = r.openPage(i)
                    page.use { p ->
                        val scale = maxWidthPx.toFloat() / p.width.toFloat().coerceAtLeast(1f)
                        val w = (p.width * scale).toInt().coerceAtLeast(1)
                        val h = (p.height * scale).toInt().coerceAtLeast(1)
                        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
                        bmp.eraseColor(Color.WHITE)
                        p.render(bmp, null, null, android.graphics.pdf.PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                        bitmaps.add(bmp)
                    }
                }
            }
        }
        return bitmaps
    }
}

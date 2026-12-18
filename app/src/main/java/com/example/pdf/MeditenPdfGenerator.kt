package com.example.pdf

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.text.TextPaint
import com.example.R
import com.example.domain.model.Bon
import com.example.domain.model.BonKind
import com.example.util.DateUtils
import java.io.File
import java.io.FileOutputStream

/**
 * Mediten "RAPPORT D'INTERVENTION S.A.V" PDF.
 * Exact port of the web version: every coordinate below is in MILLIMETRES on an A4 page
 * (210 x 297). The canvas is scaled so 1 unit = 1 mm. Font sizes are given in points.
 */
object MeditenPdfGenerator {

    private const val PAGE_WIDTH = 595
    private const val PAGE_HEIGHT = 842
    private const val MM = 72f / 25.4f        // points per millimetre
    private const val PT = 25.4f / 72f        // millimetres per point

    private const val BL = 0xFF0070C0.toInt()
    private const val NUM_BLUE = 0xFF1F497D.toInt()

    private val X = floatArrayOf(4.1f, 13.7f, 44.8f, 60.4f, 96f, 106.5f, 137.6f, 169.4f, 201.2f)
    private val L = X[0]
    private val R = X[8]
    private val FLAGS = listOf("SC", "SG", "TT", "TE", "INST", "FOR")

    fun generateSingleBonPdf(context: Context, bon: Bon): File =
        generateBonsPdf(context, listOf(bon), "${bon.id}.pdf")

    fun generateBonsPdf(context: Context, bons: List<Bon>, fileName: String): File {
        val pdfDir = File(context.cacheDir, "pdfs").apply { mkdirs() }
        val outFile = File(pdfDir, fileName)
        val logo = BitmapFactory.decodeResource(context.resources, com.example.R.drawable.logo_mediten)
        val document = PdfDocument()
        try {
            bons.forEachIndexed { index, bon ->
                val info = PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, index + 1).create()
                val page = document.startPage(info)
                page.canvas.drawColor(Color.WHITE)
                page.canvas.scale(MM, MM)
                Pen(page.canvas).drawBon(bon, logo)
                document.finishPage(page)
            }
            FileOutputStream(outFile).use { document.writeTo(it) }
        } finally {
            document.close()
            logo?.recycle()
        }
        return outFile
    }

    private fun fr(iso: String): String = DateUtils.formatDisplay(iso).ifBlank { iso }

    private class Pen(val c: Canvas) {
        private val stroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.BLACK; style = Paint.Style.STROKE; strokeWidth = 0.25f
        }
        private val tp = TextPaint(Paint.ANTI_ALIAS_FLAG)

        private fun font(size: Float, bold: Boolean) {
            tp.typeface = Typeface.create(Typeface.SANS_SERIF, if (bold) Typeface.BOLD else Typeface.NORMAL)
            tp.textSize = size * PT
        }

        private fun split(text: String, maxW: Float): List<String> {
            val out = mutableListOf<String>()
            for (para in text.split("\n")) {
                var line = ""
                for (word in para.trim().split(Regex("\\s+")).filter { it.isNotEmpty() }) {
                    var w = word
                    val cand = if (line.isEmpty()) w else "$line $w"
                    if (tp.measureText(cand) <= maxW) { line = cand; continue }
                    if (line.isNotEmpty()) { out.add(line); line = "" }
                    while (tp.measureText(w) > maxW && w.length > 1) {
                        var n = w.length
                        while (n > 1 && tp.measureText(w.substring(0, n)) > maxW) n--
                        out.add(w.substring(0, n)); w = w.substring(n)
                    }
                    line = w
                }
                out.add(line)
            }
            return out
        }

        /** Equivalent of txt(): y is the baseline of the first line. */
        fun txt(
            lines: List<String>, x: Float, y: Float, s: Float = 9f, bold: Boolean = true,
            color: Int = Color.BLACK, align: Paint.Align = Paint.Align.LEFT, vertical: Boolean = false
        ) {
            font(s, bold); tp.color = color; tp.textAlign = align
            val lh = s * 1.15f * PT
            if (vertical) {
                c.save(); c.translate(x, y); c.rotate(-90f)
                lines.forEachIndexed { i, l -> c.drawText(l, 0f, i * lh, tp) }
                c.restore()
            } else {
                lines.forEachIndexed { i, l -> c.drawText(l, x, y + i * lh, tp) }
            }
        }

        fun txt(t: String, x: Float, y: Float, s: Float = 9f, bold: Boolean = true,
                color: Int = Color.BLACK, align: Paint.Align = Paint.Align.LEFT, vertical: Boolean = false) =
            txt(listOf(t), x, y, s, bold, color, align, vertical)

        /** Equivalent of fit(): centred in [x, x+w], shrinks the font until it fits `max` lines. */
        fun fit(t: String?, x: Float, y: Float, w: Float, s0: Float = 9f, max: Int = 2) {
            if (t.isNullOrEmpty()) return
            var s = s0
            font(s, true)
            var ls = split(t, w - 2f)
            while (ls.size > max && s > 5f) {
                s -= 0.5f
                font(s, true)
                ls = split(t, w - 2f)
            }
            txt(ls.take(max), x + w / 2f, y, s, align = Paint.Align.CENTER)
        }

        fun hl(y: Float, a: Float = L, b: Float = R) = c.drawLine(a, y, b, y, stroke)
        fun vl(x: Float, a: Float, b: Float) = c.drawLine(x, a, x, b, stroke)
        fun box(x: Float, y: Float, on: Boolean) {
            c.drawRect(x, y - 2.6f, x + 7f, y + 0.3f, stroke)
            if (on) txt("X", x + 3.5f, y - 0.15f, 7f, align = Paint.Align.CENTER)
        }

        fun drawBon(b: Bon, logo: Bitmap?) {
            val ctr = Paint.Align.CENTER
            if (logo != null) c.drawBitmap(logo, null, RectF(7f, 6f, 51f, 15.6f), Paint(Paint.FILTER_BITMAP_FLAG))
            txt(listOf("Matériels, réactifs &", "Consommables de", "laboratoires"), 78f, 10f, 9f, align = ctr)
            txt("Installation & Maintenance", 154f, 14.5f, 9f, align = ctr)
            c.drawRect(L, 26.7f, R, 26.7f + 246.3f, stroke)
            txt("RAPPORT D'INTERVENTION S.A.V", 72f, 30.7f, 10.5f, color = BL, align = ctr)
            txt("N° ${b.id}", 124f, 30.7f, 10.5f, color = NUM_BLUE, align = ctr)

            if (b.kind == BonKind.DECHARGE) {
                txt("DÉCHARGE", (L + R) / 2f, 36.2f, 13f, align = ctr)
            } else {
                box(43f, 36f, b.kind == BonKind.CURATIF)
                txt("CURATIF", 65f, 36f, 10.5f, bold = false, align = ctr)
                box(112f, 36f, b.kind != BonKind.CURATIF)
                txt("PREVENTIF", 139f, 36f, 10.5f, bold = false, align = ctr)
            }

            hl(37.5f); hl(85.5f)
            vl(X[1], 37.5f, 85.5f); vl(X[4], 37.5f, 85.5f); vl(X[5], 37.5f, 85.5f)
            txt("CLIENT", 10.4f, 61.5f, 11f, color = BL, vertical = true)
            txt("INSTALLATION", 102.7f, 76f, 11f, color = BL, vertical = true)

            listOf(
                Triple("ORGANISME :", b.organisme, 46.5f), Triple("SERVICE :", b.service, 52f),
                Triple("RESPONSIBLE :", b.responsable, 57.5f), Triple("ADRESSE :", b.adresse, 63f)
            ).forEach { (k, v, y) -> txt(k, 14.3f, y, 6.5f); fit(v, X[2], y - 0.5f, X[4] - X[2], 7.5f) }

            listOf(
                Triple("MODEL :", b.modele, 51.5f), Triple("MARQUE :", b.marque, 57f),
                Triple("N° SERIE :", b.serie, 62.5f), Triple("INV  N° :", b.inv, 73f)
            ).forEach { (k, v, y) -> txt(k, 108f, y, 6.5f); fit(v, X[6], y - 0.5f, R - X[6], 7.5f, 1) }
            txt("DESIGNATION :", 108f, 44f, 6.5f)
            fit(b.designation, X[6], 40.8f, R - X[6], 7.5f, 3)

            hl(69.7f, X[1], X[4]); hl(75f, X[1], X[4]); hl(80.2f, X[1], X[4]); vl(X[2], 69.7f, 85.5f)
            listOf(
                Triple("DATE D'APPEL / ENTREE", fr(b.dateAppel), 73.3f),
                Triple("MARCHE  N° :", b.marche, 78.6f),
                Triple("BON DE COMMANDE N°", b.bc, 83.9f)
            ).forEach { (k, v, y) -> txt(k, 14.3f, y, 5.8f); fit(v, X[2], y, X[4] - X[2], 7.5f, 1) }

            hl(75f, X[5], R); hl(80.2f, X[5], R); vl(X[6], 75f, 85.5f); vl(X[7], 75f, 85.5f)
            FLAGS.forEachIndexed { i, f ->
                val x = floatArrayOf(X[5], X[6], X[7])[i % 3]
                val y = if (i < 3) 79f else 84.2f
                box(x + 2.5f, y, b.flags.contains(f))
                txt(f, x + 13f, y, 9f)
            }
            txt("SC: SOUS CONTRAT   SG: SOUS GARANTIE   TT: TRAVAUX TERMINES   TE: TRAVAUX EN COURS   INST: INSTALLATION   FOR: FORMATION",
                (L + R) / 2f, 89.8f, 6.6f, align = ctr)

            listOf(92.2f, 97.3f, 102.7f, 108f, 151.3f, 156.7f, 202.8f, 208.2f, 213.3f).forEach { hl(it) }
            vl(X[2], 92.2f, 102.7f); vl(X[4], 92.2f, 102.7f); vl(X[6], 92.2f, 102.7f)
            txt("Date Début", 24.5f, 96f, align = ctr); fit(fr(b.debut), X[2], 96f, X[4] - X[2], 9f, 1)
            txt("Date Fin", 117f, 96f, align = ctr); fit(fr(b.fin), X[6], 96f, R - X[6], 9f, 1)
            txt("Heure Début", 24.5f, 101.3f, align = ctr); fit(b.hDebut, X[2], 101.3f, X[4] - X[2], 9f, 1)
            txt("Heure Fin", 117f, 101.3f, align = ctr); fit(b.hFin, X[6], 101.3f, R - X[6], 9f, 1)

            val mid = (L + R) / 2f
            txt("DESCRIPTION DE LA PANNE", mid, 106.7f, 9.5f, color = BL, align = ctr)
            txt("RESOLUTION DE LA PANNE", mid, 155.4f, 9.5f, color = BL, align = ctr)
            txt("PIECE DE RECHANGE", mid, 206.9f, 9.5f, color = BL, align = ctr)
            para(b.panne, 108f, 151.3f, mid)
            para(b.resolution, 156.7f, 202.8f, mid)

            listOf(13.7f, 60.4f, 96f, 106.5f, 169.4f).forEach { vl(it, 208.2f, 245.1f) }
            val heads = listOf(
                Triple("QTE", L, 13.7f), Triple("DESIGNATION PIECE FOURNIES", 13.7f, 60.4f), Triple("REFERENCE", 60.4f, 96f),
                Triple("QTE", 96f, 106.5f), Triple("DESIGNATION PIECE FOURNIES", 106.5f, 169.4f), Triple("REFERENCE", 169.4f, R)
            )
            heads.forEach { (t, a, z) -> txt(t, (a + z) / 2f, 211.9f, 6.5f, align = ctr) }
            for (i in 1..6) hl(213.3f + i * 5.3f)
            b.pieces.take(12).forEachIndexed { i, p ->
                val o = if (i < 6) 0 else 3
                val y = 217f + (i % 6) * 5.3f
                listOf(p.q, p.d, p.r).forEachIndexed { j, v ->
                    fit(v, heads[o + j].second, y, heads[o + j].third - heads[o + j].second, 7.5f, 1)
                }
            }

            vl(X[6], 245.1f, 273f)
            txt("Signature du Client +  Cachet :", (L + X[6]) / 2f, 248.8f, 8f, align = ctr)
            txt("Signature de Service Après Vente :", (X[6] + R) / 2f, 248.8f, 8f, align = ctr)
            fit(b.tech, X[6], 271f, R - X[6], 10f, 1)
            txt(
                listOf(
                    "Avenue Mohamed Taieb Naciri - Lot Al Massira Al hassania, rue 4 n°25 - RDC + 1er Etage - Oulfa - Casablanca",
                    "Tél: 05 22 90 23 77 (LG) / 06 61 98 55 35   Fax: 05 22 89 69 90 - contact@mediten.net",
                    "SARL au capital de 1.000.000,00Dhs - RC (casa):215937 - TP:37986811 - CNSS:8390619 - IF:1683615 - ICE:001525377000051",
                    "RIB AttijariWafa Bank 007780000409400000102880"
                ), mid, 279f, 6.8f, bold = false, align = ctr
            )
        }

        private fun para(t: String, a: Float, z: Float, mid: Float) {
            if (t.isBlank()) return
            var s = 10f
            font(s, true)
            var ls = split(t, R - L - 8f)
            while (ls.size * s * 0.41f >= z - a - 4f && s > 5f) {
                s -= 0.5f
                font(s, true)
                ls = split(t, R - L - 8f)
            }
            txt(ls, mid, (a + z) / 2f - (ls.size - 1) * s * 0.2f + 1f, s, align = Paint.Align.CENTER)
        }
    }

    /** Renders pages of a generated PDF into Bitmaps for in-app preview. */
    fun renderPdfThumbnails(file: File, maxWidthPx: Int = 1080): List<Bitmap> {
        val descriptor = android.os.ParcelFileDescriptor.open(file, android.os.ParcelFileDescriptor.MODE_READ_ONLY)
        val bitmaps = mutableListOf<Bitmap>()
        descriptor.use { pfd ->
            val renderer = android.graphics.pdf.PdfRenderer(pfd)
            renderer.use { r ->
                for (i in 0 until r.pageCount.coerceAtMost(20)) {
                    r.openPage(i).use { p ->
                        val scale = maxWidthPx.toFloat() / p.width.toFloat().coerceAtLeast(1f)
                        val bmp = Bitmap.createBitmap(
                            (p.width * scale).toInt().coerceAtLeast(1),
                            (p.height * scale).toInt().coerceAtLeast(1), Bitmap.Config.ARGB_8888
                        )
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

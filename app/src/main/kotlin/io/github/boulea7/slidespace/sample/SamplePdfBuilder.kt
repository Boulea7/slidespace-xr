package io.github.boulea7.slidespace.sample

import android.graphics.Canvas
import android.graphics.Color as AndroidColor
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.text.StaticLayout
import android.text.TextPaint
import io.github.boulea7.slidespace.domain.NormalizedPoint
import java.io.File
import java.io.FileOutputStream
import java.security.MessageDigest
import java.nio.file.Files
import java.nio.file.StandardCopyOption

/**
 * Renders the pure-Kotlin [SampleDeckContent] into an original 16:9 PDF with
 * `android.graphics.pdf.PdfDocument` (SPEC 7.2 / S18, task WP6).
 *
 * The layout is fully fixed (960×540 pt pages, deterministic positions, no
 * timestamps or randomness) so two builds of the same content produce identical
 * SHA-256 bytes; `SamplePdfBuilderInstrumentedTest` locks that on device. The
 * colour ints mirror [io.github.boulea7.slidespace.tokens.SlideTokens] hex
 * values (the PDF painter only depends on android.graphics).
 *
 * Each page draws: white paper background, bilingual title block (zh bold +
 * en meta), a light hairline divider, the bilingual bullet blocks (zh then
 * en, wrapped with [StaticLayout]), a self-drawn diagram panel selected by
 * [SamplePage.diagram], and a brand/footer page number. Diagram labels use
 * language-neutral notation (W1/W2, percentages, MB, SHA-256, MIT,
 * coordinates, arrows); all natural-language prose comes from the bilingual
 * [SampleDeckContent] tables.
 *
 * The PDF is written to `<output>.tmp`, flushed + `fd.sync()`ed and renamed
 * over [outputFile] (atomic-ish replace with a NIO fallback); the returned
 * value is the SHA-256 of the produced file bytes.
 */
class SamplePdfBuilder {

    /** Build the sample PDF at [outputFile] and return its content SHA-256 hex. */
    fun build(outputFile: File): String {
        outputFile.parentFile?.mkdirs()
        val document = PdfDocument()
        try {
            SampleDeckContent.pages.forEach { page ->
                val info = PdfDocument.PageInfo.Builder(
                    SampleDeckContent.PAGE_WIDTH_PT,
                    SampleDeckContent.PAGE_HEIGHT_PT,
                    page.index + 1,
                ).create()
                val pdfPage = document.startPage(info)
                drawPage(pdfPage.canvas, page)
                document.finishPage(pdfPage)
            }
            val tmp = File(outputFile.parentFile, outputFile.name + TMP_SUFFIX)
            FileOutputStream(tmp).use { output ->
                document.writeTo(output)
                output.flush()
                output.fd.sync()
            }
            if (!tmp.renameTo(outputFile)) {
                Files.move(tmp.toPath(), outputFile.toPath(), StandardCopyOption.REPLACE_EXISTING)
            }
        } finally {
            document.close()
        }
        return sha256Hex(outputFile.readBytes())
    }

    // ------------------------------------------------------------------
    // Page composition
    // ------------------------------------------------------------------

    private fun drawPage(canvas: Canvas, page: SamplePage) {
        // Pure white paper background (PDF white pages blend with the canvas).
        canvas.drawRect(0f, 0f, PAGE_W, PAGE_H, paint(PdfColors.Paper2))

        drawHeader(canvas, page)
        drawDivider(canvas)
        drawBullets(canvas, page)
        drawDiagramPanel(canvas, page)
        drawFooter(canvas, page)
    }

    private fun drawHeader(canvas: Canvas, page: SamplePage) {
        // Small brand mark: deep-teal rounded tile with a cyan laser dot.
        val tile = RectF(MARGIN, 36f, MARGIN + 40f, 76f)
        canvas.drawRoundRect(tile, 12f, 12f, paint(PdfColors.BrandInk))
        canvas.drawCircle(MARGIN + 20f, 56f, 7f, paint(PdfColors.LaserCyan))
        canvas.drawCircle(MARGIN + 20f, 56f, 2.6f, paint(PdfColors.Paper2))

        drawText(canvas, page.titleZh, MARGIN + 56f, 62f, TITLE_ZH_SIZE, PdfColors.Ink1, bold = true)
        drawText(canvas, page.titleEn, MARGIN + 56f, 88f, TITLE_EN_SIZE, PdfColors.Ink3)
    }

    private fun drawDivider(canvas: Canvas) {
        val paint = paint(PdfColors.HairlineStrong)
        paint.strokeWidth = 1.2f
        canvas.drawLine(MARGIN, 108f, PAGE_W - MARGIN, 108f, paint)
    }

    private fun drawBullets(canvas: Canvas, page: SamplePage) {
        var y = ZH_BULLET_TOP
        page.bulletsZh.forEach { bullet ->
            drawBulletDot(canvas, MARGIN + 4f, y - 5f, PdfColors.LaserCyanInk)
            val height = drawWrapped(
                canvas = canvas,
                text = bullet,
                x = MARGIN + 22f,
                y = y,
                width = TEXT_WIDTH - 22,
                sizePt = ZH_BULLET_SIZE,
                color = PdfColors.Ink2,
            )
            y += maxOf(height.toFloat(), ZH_BULLET_STEP) + BULLET_GAP
        }

        var enY = EN_BULLET_TOP
        page.bulletsEn.forEach { bullet ->
            drawBulletDot(canvas, MARGIN + 4f, enY - 4f, PdfColors.BrandInkStrong)
            val height = drawWrapped(
                canvas = canvas,
                text = bullet,
                x = MARGIN + 22f,
                y = enY,
                width = TEXT_WIDTH - 22,
                sizePt = EN_BULLET_SIZE,
                color = PdfColors.Ink3,
            )
            enY += maxOf(height.toFloat(), EN_BULLET_STEP) + EN_BULLET_GAP
        }
    }

    private fun drawFooter(canvas: Canvas, page: SamplePage) {
        drawText(
            canvas,
            SampleDeckContent.FOOTER_BRAND,
            MARGIN,
            PAGE_H - 20f,
            FOOTER_SIZE,
            PdfColors.Ink3,
        )
        drawText(
            canvas,
            "${page.index + 1} / ${SampleDeckContent.PAGE_COUNT}",
            PAGE_W - MARGIN,
            PAGE_H - 20f,
            FOOTER_SIZE,
            PdfColors.BrandInkStrong,
            bold = true,
            align = Paint.Align.RIGHT,
        )
    }

    // ------------------------------------------------------------------
    // Diagram panel + per-kind drawings
    // ------------------------------------------------------------------

    private fun drawDiagramPanel(canvas: Canvas, page: SamplePage) {
        val panel = RectF(MARGIN, PANEL_TOP, PAGE_W - MARGIN, PANEL_BOTTOM)
        // White glass card with a light hairline rim and cool shadow-ish edge.
        canvas.drawRoundRect(panel, 20f, 20f, paint(PdfColors.GlassCard))
        val rim = paint(PdfColors.HairlineStrong)
        rim.style = Paint.Style.STROKE
        rim.strokeWidth = 1.4f
        canvas.drawRoundRect(panel, 20f, 20f, rim)

        when (page.diagram) {
            SampleDiagram.TITLE_MARK -> drawBrandMark(canvas, cx = CENTER_X, cy = PANEL_CENTER_Y, scale = 1f)
            SampleDiagram.IMPORT_FLOW -> drawImportFlow(canvas)
            SampleDiagram.HASH_PRIVACY -> drawHashPrivacy(canvas)
            SampleDiagram.WINDOW_TOPOLOGY -> drawWindowTopology(canvas)
            SampleDiagram.FLIP_CHANNELS -> drawFlipZones(canvas)
            SampleDiagram.NOTES_TIMER -> drawNotesTimer(canvas)
            SampleDiagram.LASER_GRID -> drawLaserGrid(canvas, page.laserPoint)
            SampleDiagram.RESUME_CARD -> drawResumeCard(canvas)
            SampleDiagram.BILINGUAL -> drawBilingual(canvas)
            SampleDiagram.STABILITY_LICENSE -> drawStability(canvas)
            SampleDiagram.LICENSE_START -> drawLicenseStart(canvas)
        }
    }

    private fun drawBrandMark(canvas: Canvas, cx: Float, cy: Float, scale: Float) {
        val size = 132f * scale
        val card = RectF(cx - size / 2, cy - size / 2, cx + size / 2, cy + size / 2)
        canvas.drawRoundRect(card, 30f * scale, 30f * scale, paint(PdfColors.GlassStrong))
        val rim = paint(PdfColors.BrandInk)
        rim.style = Paint.Style.STROKE
        rim.strokeWidth = 2.5f * scale
        canvas.drawRoundRect(card, 30f * scale, 30f * scale, rim)
        // Spotlight ring + laser core.
        val ring = paint(PdfColors.LaserCyan)
        ring.style = Paint.Style.STROKE
        ring.strokeWidth = 3f * scale
        canvas.drawCircle(cx, cy, 40f * scale, ring)
        canvas.drawCircle(cx, cy, 22f * scale, paint(PdfColors.LaserCyan))
        canvas.drawCircle(cx, cy, 8f * scale, paint(PdfColors.Paper2))
    }

    private fun drawImportFlow(canvas: Canvas) {
        val boxW = 210f
        val boxH = 84f
        val y = PANEL_CENTER_Y - boxH / 2
        val centers = listOf(190f, CENTER_X, 770f)
        val labels = listOf("SAF  PDF", "SHA-256", "W1  SHOW")
        centers.forEachIndexed { i, cx ->
            val rect = RectF(cx - boxW / 2, y, cx + boxW / 2, y + boxH)
            val fill = if (i == 1) PdfColors.BrandInk else PdfColors.Paper2
            canvas.drawRoundRect(rect, 18f, 18f, paint(fill))
            val stroke = paint(PdfColors.BrandInk)
            stroke.style = Paint.Style.STROKE
            stroke.strokeWidth = 2f
            canvas.drawRoundRect(rect, 18f, 18f, stroke)
            drawText(
                canvas, labels[i], cx, y + boxH / 2 + 6f, 19f,
                if (i == 1) PdfColors.Paper2 else PdfColors.BrandInkStrong,
                bold = true, align = Paint.Align.CENTER,
            )
            if (i < centers.size - 1) drawArrow(canvas, cx + boxW / 2 + 14f, PANEL_CENTER_Y, cx + boxW / 2 + 52f, PANEL_CENTER_Y)
        }
    }

    private fun drawHashPrivacy(canvas: Canvas) {
        // Document icon.
        val doc = RectF(150f, PANEL_CENTER_Y - 52f, 250f, PANEL_CENTER_Y + 52f)
        canvas.drawRoundRect(doc, 10f, 10f, paint(PdfColors.Paper2))
        val docRim = paint(PdfColors.BrandInk)
        docRim.style = Paint.Style.STROKE
        docRim.strokeWidth = 2f
        canvas.drawRoundRect(doc, 10f, 10f, docRim)
        repeat(4) { i ->
            val ly = PANEL_CENTER_Y - 28f + i * 16f
            canvas.drawLine(168f, ly, 232f, ly, paint(PdfColors.HairlineStrong).apply { strokeWidth = 3f })
        }
        drawArrow(canvas, 272f, PANEL_CENTER_Y, 350f, PANEL_CENTER_Y)
        // Hash box.
        val hash = RectF(360f, PANEL_CENTER_Y - 40f, 600f, PANEL_CENTER_Y + 40f)
        canvas.drawRoundRect(hash, 16f, 16f, paint(PdfColors.BrandSoft))
        drawText(canvas, "decks/<sha256>.pdf", CENTER_X, PANEL_CENTER_Y + 7f, 17f, PdfColors.BrandInkStrong, bold = true, align = Paint.Align.CENTER)
        drawArrow(canvas, 622f, PANEL_CENTER_Y, 700f, PANEL_CENTER_Y)
        // Shield + check.
        drawShield(canvas, cx = 760f, cy = PANEL_CENTER_Y, scale = 1f)
    }

    private fun drawWindowTopology(canvas: Canvas) {
        // W1 big audience window.
        val w1 = RectF(110f, PANEL_TOP + 22f, 520f, PANEL_BOTTOM - 22f)
        canvas.drawRoundRect(w1, 18f, 18f, paint(PdfColors.Paper2))
        val rim = paint(PdfColors.BrandInk)
        rim.style = Paint.Style.STROKE
        rim.strokeWidth = 2.5f
        canvas.drawRoundRect(w1, 18f, 18f, rim)
        drawText(canvas, "W1  Audience", w1.centerX(), w1.top + 34f, 18f, PdfColors.BrandInk, bold = true, align = Paint.Align.CENTER)
        // Mini 16:9 canvas inside W1.
        val mini = RectF(w1.left + 28f, w1.top + 52f, w1.right - 28f, w1.bottom - 24f)
        canvas.drawRoundRect(mini, 10f, 10f, paint(PdfColors.CanvasPaper))
        val miniRim = paint(PdfColors.HairlineStrong)
        miniRim.style = Paint.Style.STROKE
        miniRim.strokeWidth = 1.2f
        canvas.drawRoundRect(mini, 10f, 10f, miniRim)
        drawText(canvas, "1280 × 720 dp", mini.centerX(), mini.centerY() + 5f, 15f, PdfColors.Ink3, align = Paint.Align.CENTER)

        // W2 presenter window.
        val w2 = RectF(560f, PANEL_TOP + 22f, 890f, PANEL_TOP + 108f)
        canvas.drawRoundRect(w2, 16f, 16f, paint(PdfColors.GlassStrong))
        canvas.drawRoundRect(w2, 16f, 16f, rim)
        drawText(canvas, "W2  Presenter · 1000×760", w2.centerX(), w2.top + 34f, 15f, PdfColors.BrandInkStrong, bold = true, align = Paint.Align.CENTER)
        // Settings subwindow strip.
        val sub = RectF(560f, PANEL_TOP + 122f, 890f, PANEL_BOTTOM - 22f)
        canvas.drawRoundRect(sub, 14f, 14f, paint(PdfColors.GlassCard))
        canvas.drawRoundRect(sub, 14f, 14f, miniRim)
        drawText(canvas, "Settings  Subwindow · 380 dp", sub.centerX(), sub.centerY() + 5f, 14f, PdfColors.Ink2, align = Paint.Align.CENTER)

        // Two-way sync connector.
        val sync = paint(PdfColors.LaserCyanInk)
        sync.strokeWidth = 2.5f
        canvas.drawLine(528f, PANEL_CENTER_Y, 552f, PANEL_CENTER_Y, sync)
        drawArrowHead(canvas, 552f, PANEL_CENTER_Y, direction = 1f, paint = sync)
        drawArrowHead(canvas, 528f, PANEL_CENTER_Y, direction = -1f, paint = sync)
    }

    private fun drawFlipZones(canvas: Canvas) {
        // Channel glyphs above the canvas.
        drawText(canvas, "←  →      Space      Pad      Gaze + Pinch", CENTER_X, PANEL_TOP + 26f, 16f, PdfColors.Ink2, bold = true, align = Paint.Align.CENTER)
        // Mini 16:9 canvas with the two 12% flip hot zones.
        val canvasRect = RectF(250f, PANEL_CENTER_Y - 54f, 710f, PANEL_CENTER_Y + 54f)
        canvas.drawRoundRect(canvasRect, 14f, 14f, paint(PdfColors.CanvasPaper))
        val zonePaint = paint(PdfColors.BrandSoft)
        val zoneW = canvasRect.width() * FLIP_ZONE_FRACTION
        canvas.drawRoundRect(RectF(canvasRect.left, canvasRect.top, canvasRect.left + zoneW, canvasRect.bottom), 14f, 14f, zonePaint)
        canvas.drawRoundRect(RectF(canvasRect.right - zoneW, canvasRect.top, canvasRect.right, canvasRect.bottom), 14f, 14f, zonePaint)
        val rim = paint(PdfColors.HairlineStrong)
        rim.style = Paint.Style.STROKE
        rim.strokeWidth = 1.4f
        canvas.drawRoundRect(canvasRect, 14f, 14f, rim)
        drawText(canvas, "12%", canvasRect.left + zoneW / 2, canvasRect.centerY() + 5f, 14f, PdfColors.BrandInkStrong, bold = true, align = Paint.Align.CENTER)
        drawText(canvas, "12%", canvasRect.right - zoneW / 2, canvasRect.centerY() + 5f, 14f, PdfColors.BrandInkStrong, bold = true, align = Paint.Align.CENTER)
        // Central laser landing dot.
        canvas.drawCircle(canvasRect.centerX(), canvasRect.centerY(), 6f, paint(PdfColors.LaserCyan))
    }

    private fun drawNotesTimer(canvas: Canvas) {
        // Notes card with lines and a 500 ms tag.
        val notes = RectF(120f, PANEL_TOP + 26f, 470f, PANEL_BOTTOM - 26f)
        canvas.drawRoundRect(notes, 16f, 16f, paint(PdfColors.GlassStrong))
        val rim = paint(PdfColors.HairlineStrong)
        rim.style = Paint.Style.STROKE
        rim.strokeWidth = 1.4f
        canvas.drawRoundRect(notes, 16f, 16f, rim)
        repeat(5) { i ->
            val ly = notes.top + 40f + i * 22f
            val end = notes.right - 30f - (if (i == 4) 90f else 0f)
            canvas.drawLine(notes.left + 24f, ly, end, ly, paint(PdfColors.HairlineStrong).apply { strokeWidth = 4f })
        }
        val tag = RectF(notes.right - 96f, notes.bottom - 40f, notes.right - 20f, notes.bottom - 14f)
        canvas.drawRoundRect(tag, 12f, 12f, paint(PdfColors.BrandSoft))
        drawText(canvas, "500 ms", tag.centerX(), tag.centerY() + 5f, 13f, PdfColors.BrandInkStrong, bold = true, align = Paint.Align.CENTER)

        // Timer ring with monospace mm:ss.
        val cx = 690f
        val cy = PANEL_CENTER_Y
        val ring = paint(PdfColors.LaserCyan)
        ring.style = Paint.Style.STROKE
        ring.strokeWidth = 8f
        canvas.drawCircle(cx, cy, 56f, ring)
        val track = paint(PdfColors.Track)
        track.style = Paint.Style.STROKE
        track.strokeWidth = 8f
        canvas.drawCircle(cx, cy, 56f, track)
        // Progress arc (~75%).
        val arc = paint(PdfColors.BrandInk)
        arc.style = Paint.Style.STROKE
        arc.strokeWidth = 8f
        arc.strokeCap = Paint.Cap.ROUND
        canvas.drawArc(RectF(cx - 56f, cy - 56f, cx + 56f, cy + 56f), -90f, 270f, false, arc)
        drawText(canvas, "01:00", cx, cy + 7f, 24f, PdfColors.BrandInk, bold = true, align = Paint.Align.CENTER, monospace = true)
        drawText(canvas, "T  pause     R  reset", cx, PANEL_BOTTOM - 18f, 14f, PdfColors.Ink2, align = Paint.Align.CENTER)
    }

    private fun drawLaserGrid(canvas: Canvas, point: NormalizedPoint?) {
        val grid = RectF(300f, PANEL_TOP + 18f, 660f, PANEL_BOTTOM - 18f)
        canvas.drawRoundRect(grid, 12f, 12f, paint(PdfColors.CanvasPaper))
        val gridLine = paint(PdfColors.Hairline)
        gridLine.strokeWidth = 1f
        repeat(4) { i ->
            val t = i / 4f
            val x = grid.left + grid.width() * t
            val y = grid.top + grid.height() * t
            canvas.drawLine(x, grid.top, x, grid.bottom, gridLine)
            canvas.drawLine(grid.left, y, grid.right, y, gridLine)
        }
        val rim = paint(PdfColors.HairlineStrong)
        rim.style = Paint.Style.STROKE
        rim.strokeWidth = 1.4f
        canvas.drawRoundRect(grid, 12f, 12f, rim)
        drawText(canvas, "0,0", grid.left + 6f, grid.top + 16f, 11f, PdfColors.Ink3)
        drawText(canvas, "1,1", grid.right - 6f, grid.bottom - 6f, 11f, PdfColors.Ink3, align = Paint.Align.RIGHT)

        val nx: Float = (point?.x ?: 0.62).toFloat()
        val ny: Float = (point?.y ?: 0.42).toFloat()
        val px = grid.left + grid.width() * nx
        val py = grid.top + grid.height() * ny
        // Spotlight ring + soft glow + laser core.
        val ring = paint(PdfColors.LaserCyan).apply { alpha = 150 }
        ring.style = Paint.Style.STROKE
        ring.strokeWidth = 3f
        canvas.drawCircle(px, py, 34f, ring)
        canvas.drawCircle(px, py, 15f, paint(PdfColors.LaserCyanGlow).apply { alpha = 110 })
        canvas.drawCircle(px, py, 6f, paint(PdfColors.LaserCyan))
        drawText(canvas, "(${"%.2f".format(nx)}, ${"%.2f".format(ny)})", px + 40f, py - 26f, 14f, PdfColors.LaserCyanInk, bold = true)

        // Side notation.
        drawText(canvas, "ray ∩ plane", 150f, PANEL_CENTER_Y - 10f, 16f, PdfColors.Ink2, bold = true)
        drawText(canvas, "→ normalized", 150f, PANEL_CENTER_Y + 14f, 14f, PdfColors.Ink3)
        drawText(canvas, "L + arrows", 770f, PANEL_CENTER_Y - 10f, 16f, PdfColors.Ink2, bold = true)
        drawText(canvas, "O spotlight", 770f, PANEL_CENTER_Y + 14f, 14f, PdfColors.Ink3)
    }

    private fun drawResumeCard(canvas: Canvas) {
        val card = RectF(250f, PANEL_TOP + 24f, 710f, PANEL_BOTTOM - 24f)
        canvas.drawRoundRect(card, 20f, 20f, paint(PdfColors.GlassStrong))
        val rim = paint(PdfColors.BrandInk)
        rim.style = Paint.Style.STROKE
        rim.strokeWidth = 2f
        canvas.drawRoundRect(card, 20f, 20f, rim)
        // Page glyph with the remembered page highlighted.
        val page = RectF(card.left + 40f, card.top + 30f, card.left + 150f, card.bottom - 30f)
        canvas.drawRoundRect(page, 10f, 10f, paint(PdfColors.Paper2))
        val pageRim = paint(PdfColors.HairlineStrong)
        pageRim.style = Paint.Style.STROKE
        pageRim.strokeWidth = 1.4f
        canvas.drawRoundRect(page, 10f, 10f, pageRim)
        repeat(4) { i ->
            val ly = page.top + 30f + i * 20f
            canvas.drawLine(page.left + 16f, ly, page.right - 16f, ly, paint(PdfColors.HairlineStrong).apply { strokeWidth = 3f })
        }
        val highlight = RectF(page.left + 10f, page.top + 66f, page.right - 10f, page.top + 88f)
        canvas.drawRoundRect(highlight, 8f, 8f, paint(PdfColors.BrandSoft))
        drawText(canvas, "N", page.centerX(), highlight.centerY() + 5f, 15f, PdfColors.BrandInkStrong, bold = true, align = Paint.Align.CENTER)
        // Resume prompt pill.
        val pill = RectF(card.left + 190f, card.centerY() - 30f, card.right - 40f, card.centerY() + 30f)
        canvas.drawRoundRect(pill, 28f, 28f, paint(PdfColors.BrandInk))
        drawText(canvas, "Resume  ·  Page N", pill.centerX(), pill.centerY() + 7f, 19f, PdfColors.Paper2, bold = true, align = Paint.Align.CENTER)
        drawArrow(canvas, card.left + 168f, card.centerY(), card.left + 186f, card.centerY())
    }

    private fun drawBilingual(canvas: Canvas) {
        val zh = RectF(170f, PANEL_TOP + 24f, 450f, PANEL_BOTTOM - 24f)
        val en = RectF(510f, PANEL_TOP + 24f, 790f, PANEL_BOTTOM - 24f)
        listOf(zh to SampleDeckContent.LANGUAGE_CODE_ZH, en to "EN").forEach { (rect, code) ->
            canvas.drawRoundRect(rect, 20f, 20f, paint(PdfColors.GlassStrong))
            val rim = paint(PdfColors.BrandInk)
            rim.style = Paint.Style.STROKE
            rim.strokeWidth = 2f
            canvas.drawRoundRect(rect, 20f, 20f, rim)
            drawText(canvas, code, rect.centerX(), rect.top + 52f, 34f, PdfColors.BrandInk, bold = true, align = Paint.Align.CENTER)
            repeat(3) { i ->
                val ly = rect.top + 84f + i * 20f
                canvas.drawLine(rect.left + 36f, ly, rect.right - 36f - (if (i == 2) 70f else 0f), ly, paint(PdfColors.HairlineStrong).apply { strokeWidth = 4f })
            }
        }
        drawArrow(canvas, 462f, PANEL_CENTER_Y, 498f, PANEL_CENTER_Y)
        drawText(canvas, "zh / en  parity", CENTER_X, PANEL_BOTTOM - 8f, 13f, PdfColors.Ink3, align = Paint.Align.CENTER)
    }

    private fun drawStability(canvas: Canvas) {
        // Stable render-time line chart (left).
        val chart = RectF(110f, PANEL_TOP + 20f, 480f, PANEL_BOTTOM - 20f)
        canvas.drawRoundRect(chart, 16f, 16f, paint(PdfColors.GlassStrong))
        val axis = paint(PdfColors.HairlineStrong)
        axis.strokeWidth = 1.6f
        canvas.drawLine(chart.left + 30f, chart.top + 24f, chart.left + 30f, chart.bottom - 24f, axis)
        canvas.drawLine(chart.left + 30f, chart.bottom - 24f, chart.right - 20f, chart.bottom - 24f, axis)
        val line = paint(PdfColors.LaserCyanInk)
        line.style = Paint.Style.STROKE
        line.strokeWidth = 3.5f
        line.strokeJoin = Paint.Join.ROUND
        val path = android.graphics.Path()
        val points = listOf(0.05f to 0.7f, 0.25f to 0.62f, 0.45f to 0.66f, 0.65f to 0.55f, 0.85f to 0.58f, 0.97f to 0.52f)
        points.forEachIndexed { i, (fx, fy) ->
            val x = chart.left + 30f + (chart.width() - 50f) * fx
            val y = chart.top + 24f + (chart.height() - 48f) * fy
            if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
        }
        canvas.drawPath(path, line)
        drawText(canvas, "30 min  stable", chart.left + 40f, chart.top + 22f, 14f, PdfColors.Ink2, bold = true)

        // Byte-budget chips (right column, top).
        val chips = listOf("PAGE  48 MB", "THUMB  16 MB")
        chips.forEachIndexed { i, label ->
            val top = PANEL_TOP + 20f + i * 54f
            val chip = RectF(520f, top, 890f, top + 44f)
            canvas.drawRoundRect(chip, 16f, 16f, paint(PdfColors.BrandSoft))
            drawText(canvas, label, chip.centerX(), chip.centerY() + 7f, 18f, PdfColors.BrandInkStrong, bold = true, align = Paint.Align.CENTER, monospace = true)
        }
        // Zero-permission shield + label (right column, bottom).
        drawShield(canvas, cx = 566f, cy = PANEL_BOTTOM - 34f, scale = 0.62f)
        drawText(canvas, "0 permission", 606f, PANEL_BOTTOM - 30f, 16f, PdfColors.Ink2, bold = true)
    }

    private fun drawLicenseStart(canvas: Canvas) {
        drawBrandMark(canvas, cx = CENTER_X - 150f, cy = PANEL_CENTER_Y, scale = 0.85f)
        // MIT badge.
        val badge = RectF(CENTER_X - 10f, PANEL_CENTER_Y - 52f, CENTER_X + 250f, PANEL_CENTER_Y + 12f)
        canvas.drawRoundRect(badge, 20f, 20f, paint(PdfColors.BrandInk))
        drawText(canvas, "MIT License", badge.centerX(), badge.centerY() + 8f, 24f, PdfColors.Paper2, bold = true, align = Paint.Align.CENTER)
        drawText(canvas, "Copyright (c) 2026 Boulea7", badge.centerX(), badge.bottom + 30f, 15f, PdfColors.Ink2, align = Paint.Align.CENTER)
        // Play arrow hint.
        val play = android.graphics.Path().apply {
            moveTo(CENTER_X + 70f, PANEL_CENTER_Y + 40f)
            lineTo(CENTER_X + 70f, PANEL_CENTER_Y + 72f)
            lineTo(CENTER_X + 98f, PANEL_CENTER_Y + 56f)
            close()
        }
        canvas.drawPath(play, paint(PdfColors.LaserCyan))
    }

    // ------------------------------------------------------------------
    // Canvas primitives
    // ------------------------------------------------------------------

    private fun drawArrow(canvas: Canvas, x1: Float, y: Float, x2: Float, y2: Float) {
        val paint = paint(PdfColors.LaserCyanInk)
        paint.strokeWidth = 3f
        canvas.drawLine(x1, y, x2, y, paint)
        drawArrowHead(canvas, x2, y, direction = 1f, paint = paint)
    }

    private fun drawArrowHead(canvas: Canvas, tipX: Float, y: Float, direction: Float, paint: Paint) {
        val size = 10f
        val path = android.graphics.Path().apply {
            moveTo(tipX, y)
            lineTo(tipX - direction * size, y - size * 0.7f)
            lineTo(tipX - direction * size, y + size * 0.7f)
            close()
        }
        canvas.drawPath(path, paint)
    }

    private fun drawShield(canvas: Canvas, cx: Float, cy: Float, scale: Float) {
        val w = 44f * scale
        val h = 52f * scale
        val path = android.graphics.Path().apply {
            moveTo(cx, cy - h / 2)
            lineTo(cx + w / 2, cy - h / 4)
            lineTo(cx + w / 2, cy + h / 6)
            cubicTo(cx + w / 2, cy + h / 2, cx + w / 6, cy + h / 2 + 6f * scale, cx, cy + h / 2)
            cubicTo(cx - w / 6, cy + h / 2 + 6f * scale, cx - w / 2, cy + h / 2, cx - w / 2, cy + h / 6)
            lineTo(cx - w / 2, cy - h / 4)
            close()
        }
        canvas.drawPath(path, paint(PdfColors.BrandInk))
        val check = paint(PdfColors.Paper2)
        check.style = Paint.Style.STROKE
        check.strokeWidth = 4f * scale
        check.strokeCap = Paint.Cap.ROUND
        canvas.drawLine(cx - 12f * scale, cy, cx - 3f * scale, cy + 10f * scale, check)
        canvas.drawLine(cx - 3f * scale, cy + 10f * scale, cx + 14f * scale, cy - 10f * scale, check)
    }

    private fun drawBulletDot(canvas: Canvas, cx: Float, cy: Float, color: Int) {
        canvas.drawCircle(cx, cy, 4.5f, paint(color))
    }

    private fun drawText(
        canvas: Canvas,
        text: String,
        x: Float,
        y: Float,
        sizePt: Float,
        color: Int,
        bold: Boolean = false,
        align: Paint.Align = Paint.Align.LEFT,
        monospace: Boolean = false,
    ) {
        val paint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            textSize = sizePt
            this.color = color
            textAlign = align
            typeface = when {
                monospace -> Typeface.create("monospace", if (bold) Typeface.BOLD else Typeface.NORMAL)
                bold -> Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                else -> Typeface.DEFAULT
            }
        }
        canvas.drawText(text, x, y, paint)
    }

    /** Draw wrapped text with [StaticLayout]; returns the laid-out height. */
    private fun drawWrapped(
        canvas: Canvas,
        text: String,
        x: Float,
        y: Float,
        width: Int,
        sizePt: Float,
        color: Int,
    ): Int {
        val textPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            textSize = sizePt
            this.color = color
            typeface = Typeface.DEFAULT
        }
        val layout = StaticLayout.Builder
            .obtain(text, 0, text.length, textPaint, width)
            .setLineSpacing(0f, LINE_SPACING_MULTIPLIER)
            .setIncludePad(false)
            .build()
        canvas.save()
        canvas.translate(x, y)
        layout.draw(canvas)
        canvas.restore()
        return layout.height
    }

    private fun paint(color: Int): Paint = Paint(Paint.ANTI_ALIAS_FLAG).apply { this.color = color }

    private fun sha256Hex(bytes: ByteArray): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(bytes)
        val hex = "0123456789abcdef"
        return digest.joinToString("") { b ->
            val value = b.toInt() and 0xFF
            "${hex[value shr 4]}${hex[value and 0x0F]}"
        }
    }

    private companion object {
        const val TMP_SUFFIX: String = ".tmp"

        // Page geometry (points; 960x540 = 16:9).
        const val PAGE_W: Float = 960f
        const val PAGE_H: Float = 540f
        const val MARGIN: Float = 56f
        const val TEXT_WIDTH: Int = 848

        // Typography (pt).
        const val TITLE_ZH_SIZE: Float = 27f
        const val TITLE_EN_SIZE: Float = 14f
        const val ZH_BULLET_SIZE: Float = 15.5f
        const val EN_BULLET_SIZE: Float = 12f
        const val FOOTER_SIZE: Float = 10.5f
        const val LINE_SPACING_MULTIPLIER: Float = 1.3f

        // Bullet vertical rhythm (keeps both language blocks above the panel).
        const val ZH_BULLET_TOP: Float = 132f
        const val ZH_BULLET_STEP: Float = 20f
        const val BULLET_GAP: Float = 5f
        const val EN_BULLET_TOP: Float = 238f
        const val EN_BULLET_STEP: Float = 16f
        const val EN_BULLET_GAP: Float = 3f

        // Diagram panel band.
        const val PANEL_TOP: Float = 320f
        const val PANEL_BOTTOM: Float = 502f
        const val PANEL_CENTER_Y: Float = (PANEL_TOP + PANEL_BOTTOM) / 2f
        const val CENTER_X: Float = 480f
        const val FLIP_ZONE_FRACTION: Float = 0.12f

        // Palette mirrors SlideTokens (ARGB ints).
        object PdfColors {
            val Paper2: Int = AndroidColor.parseColor("#FFFFFF")
            val CanvasPaper: Int = AndroidColor.parseColor("#FFFFFF")
            val GlassCard: Int = AndroidColor.parseColor("#CCFFFFFF")
            val GlassStrong: Int = AndroidColor.parseColor("#F5FFFFFF")
            val BrandInk: Int = AndroidColor.parseColor("#0B534D")
            val BrandInkStrong: Int = AndroidColor.parseColor("#083F3B")
            val Ink1: Int = AndroidColor.parseColor("#172A28")
            val Ink2: Int = AndroidColor.parseColor("#3A4F4C")
            val Ink3: Int = AndroidColor.parseColor("#5F726F")
            val LaserCyan: Int = AndroidColor.parseColor("#12B5AC")
            val LaserCyanGlow: Int = AndroidColor.parseColor("#37E0D6")
            val LaserCyanInk: Int = AndroidColor.parseColor("#0B6E69")
            val BrandSoft: Int = AndroidColor.parseColor("#1F0B534D")
            val Hairline: Int = AndroidColor.parseColor("#140B3F3B")
            val HairlineStrong: Int = AndroidColor.parseColor("#260B3F3B")
            val Track: Int = AndroidColor.parseColor("#1A0B3F3B")
        }
    }
}

package com.kitchen.app.data

import android.content.Context
import android.content.res.Resources
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.net.Uri
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import android.text.TextUtils
import androidx.core.content.FileProvider
import com.kitchen.app.R
import xyz.whiledo.yui.design.R as YuiR
import com.kitchen.app.domain.Category
import com.kitchen.app.domain.UnitType
import com.kitchen.app.domain.amountText
import com.kitchen.app.domain.minutesText
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.OutputStream

/**
 * Малює сторінку рецепта у PDF (A4) без сторонніх бібліотек: шапка з логотипом, фото,
 * інгредієнти в картці, пронумеровані кроки, нотатки й водяний знак «Kitchen» на кожній сторінці.
 */
class RecipePdfExporter(
    private val context: Context,
    private val photos: PhotoStorage,
) {
    fun suggestedFileName(title: String): String {
        val clean = title.replace(Regex("[\\\\/:*?\"<>|\\p{Cntrl}]"), " ").trim().replace(Regex("\\s+"), " ")
        return clean.take(60).ifBlank { "YuiPeachy" } + ".pdf"
    }

    suspend fun writeTo(uri: Uri, recipe: RecipeWithDetails) = withContext(Dispatchers.IO) {
        val out = context.contentResolver.openOutputStream(uri, "wt") ?: error("open failed")
        out.use { write(recipe, it) }
    }

    suspend fun createShareUri(recipe: RecipeWithDetails): Uri = withContext(Dispatchers.IO) {
        val dir = File(context.cacheDir, "share").apply { mkdirs() }
        dir.listFiles()?.forEach { it.delete() }
        val file = File(dir, suggestedFileName(recipe.recipe.title))
        file.outputStream().use { write(recipe, it) }
        FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
    }

    private fun write(recipe: RecipeWithDetails, out: OutputStream) {
        val document = PdfDocument()
        try {
            RecipePage(context.resources, photos, document, recipe).render()
            document.writeTo(out)
        } finally {
            document.close()
        }
    }

    private class RecipePage(
        private val res: Resources,
        private val photos: PhotoStorage,
        private val document: PdfDocument,
        private val recipe: RecipeWithDetails,
    ) {
        // Палітра застосунку, трохи спокійніша для друку.
        private val background = 0xFFFFF8FA.toInt()
        private val powder = 0xFFF8D9E4.toInt()
        private val border = 0xFFE8B4C7.toInt()
        private val raspberry = 0xFFB5154F.toInt()
        private val burgundy = 0xFF4A1228.toInt()
        private val muted = 0xFF7A3E55.toInt()

        private val rubikBold = res.getFont(YuiR.font.rubik_bold)
        private val rubikSemi = res.getFont(YuiR.font.rubik_semibold)
        private val nunito = res.getFont(YuiR.font.nunito_regular)
        private val nunitoSemi = res.getFont(YuiR.font.nunito_semibold)
        private val nunitoBold = res.getFont(YuiR.font.nunito_bold)
        private val lobster = res.getFont(YuiR.font.lobster)

        private val fill = Paint(Paint.ANTI_ALIAS_FLAG)
        private val stroke = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeWidth = 1f; color = border }

        private var pageNumber = 0
        private lateinit var page: PdfDocument.Page
        private lateinit var canvas: Canvas
        private var y = 0f

        private val usableBottom = PAGE_H - 62f

        fun render() {
            newPage()
            drawTitleBlock()
            drawPhoto()
            drawDescription()
            drawIngredients()
            drawSteps()
            drawNotes()
            finishPage()
        }

        // ---------- Сторінки ----------

        private fun newPage() {
            if (pageNumber > 0) finishPage()
            pageNumber++
            page = document.startPage(PdfDocument.PageInfo.Builder(PAGE_W.toInt(), PAGE_H.toInt(), pageNumber).create())
            canvas = page.canvas
            canvas.drawColor(background)
            y = if (pageNumber == 1) drawHeader() else MARGIN + 6f
        }

        private fun finishPage() {
            drawWatermark()
            drawFooter()
            document.finishPage(page)
        }

        private fun ensure(height: Float) {
            if (y + height > usableBottom) newPage()
        }

        /** Рожева шапка з логотипом і категорією; повертає Y, з якого починається вміст. */
        private fun drawHeader(): Float {
            fill.color = powder
            canvas.drawRoundRect(RectF(-40f, -40f, PAGE_W + 40f, 92f), 30f, 30f, fill)

            val logo = textPaint(lobster, 30f, raspberry)
            canvas.drawText(res.getString(R.string.app_name), MARGIN, 62f, logo)

            val pill = textPaint(nunitoBold, 12f, burgundy)
            val category = TextUtils.ellipsize(
                Category.parseAll(recipe.recipe.category).joinToString(" · ") { res.getString(it.labelRes) },
                pill, 300f, TextUtils.TruncateAt.END,
            ).toString()
            val w = pill.measureText(category) + 28f
            fill.color = background
            canvas.drawRoundRect(RectF(PAGE_W - MARGIN - w, 44f, PAGE_W - MARGIN, 70f), 13f, 13f, fill)
            canvas.drawText(category, PAGE_W - MARGIN - w + 14f, 61.5f, pill)
            return 92f + 28f
        }

        private fun drawTitleBlock() {
            val title = layout(recipe.recipe.title, textPaint(rubikBold, 30f, burgundy), CONTENT_W, mult = 1.05f)
            drawLayout(title, MARGIN)
            y += 12f

            val pills = buildList {
                recipe.recipe.timeMinutes?.let { add(res.minutesText(it)) }
                recipe.recipe.temperatureCelsius?.let { add(res.getString(R.string.temperature_format, it)) }
                if (recipe.recipe.cookedCount > 0) {
                    add(res.getQuantityString(R.plurals.cooked_times, recipe.recipe.cookedCount, recipe.recipe.cookedCount))
                }
                val ing = recipe.ingredients.size
                val steps = recipe.steps.size
                add(res.getQuantityString(R.plurals.ingredients_count, ing, ing))
                add(res.getQuantityString(R.plurals.steps_count, steps, steps))
            }
            val paint = textPaint(nunitoSemi, 12f, burgundy)
            var x = MARGIN
            ensure(34f)
            for (text in pills) {
                val w = paint.measureText(text) + 26f
                if (x + w > PAGE_W - MARGIN) {
                    x = MARGIN
                    y += 32f
                    ensure(34f)
                }
                fill.color = powder
                canvas.drawRoundRect(RectF(x, y, x + w, y + 26f), 13f, 13f, fill)
                canvas.drawText(text, x + 13f, y + 17.5f, paint)
                x += w + 8f
            }
            y += 26f + 22f
        }

        private fun drawPhoto() {
            val name = recipe.recipe.photoFile ?: return
            val file = photos.file(name)
            if (!file.exists()) return
            val bitmap = decode(file, 1400) ?: return
            try {
                val height = 250f
                ensure(height + 24f)
                val dst = RectF(MARGIN, y, MARGIN + CONTENT_W, y + height)
                val targetRatio = CONTENT_W / height
                val srcRatio = bitmap.width.toFloat() / bitmap.height
                val src = if (srcRatio > targetRatio) {
                    val w = (bitmap.height * targetRatio).toInt()
                    Rect((bitmap.width - w) / 2, 0, (bitmap.width + w) / 2, bitmap.height)
                } else {
                    val h = (bitmap.width / targetRatio).toInt()
                    Rect(0, (bitmap.height - h) / 2, bitmap.width, (bitmap.height + h) / 2)
                }
                canvas.save()
                canvas.clipPath(Path().apply { addRoundRect(dst, 24f, 24f, Path.Direction.CW) })
                canvas.drawBitmap(bitmap, src, dst, Paint(Paint.FILTER_BITMAP_FLAG or Paint.ANTI_ALIAS_FLAG))
                canvas.restore()
                canvas.drawRoundRect(dst, 24f, 24f, stroke)
                y += height + 26f
            } finally {
                bitmap.recycle()
            }
        }

        private fun drawDescription() {
            val text = recipe.recipe.description.trim()
            if (text.isEmpty()) return
            drawLayout(layout(text, textPaint(nunito, 14f, burgundy), CONTENT_W, mult = 1.25f), MARGIN)
            y += 22f
        }

        // ---------- Інгредієнти ----------

        private fun drawSectionTitle(text: String) {
            ensure(90f)
            fill.color = raspberry
            canvas.drawRoundRect(RectF(MARGIN, y + 2f, MARGIN + 5f, y + 22f), 2.5f, 2.5f, fill)
            canvas.drawText(text, MARGIN + 14f, y + 19f, textPaint(rubikSemi, 19f, burgundy))
            y += 36f
        }

        private fun drawIngredients() {
            val rows = recipe.ingredientsSorted
            if (rows.isEmpty()) return
            val rowH = 30f
            // Не залишаємо заголовок із двома рядками внизу сторінки — переносимо блок цілком.
            ensure(36f + minOf(rows.size, 6) * rowH + 24f + 24f)
            drawSectionTitle(res.getString(R.string.section_ingredients))

            val padding = 12f
            val namePaint = textPaint(nunitoSemi, 14f, burgundy)
            val amountPaint = textPaint(nunitoBold, 14f, raspberry).apply { textAlign = Paint.Align.RIGHT }
            var index = 0
            while (index < rows.size) {
                var fit = ((usableBottom - y - padding * 2) / rowH).toInt()
                if (fit < 2) {
                    newPage()
                    fit = ((usableBottom - y - padding * 2) / rowH).toInt()
                }
                val count = minOf(fit, rows.size - index)
                val height = count * rowH + padding * 2
                fill.color = powder
                canvas.drawRoundRect(RectF(MARGIN, y, MARGIN + CONTENT_W, y + height), 22f, 22f, fill)
                for (k in 0 until count) {
                    val item = rows[index + k]
                    val rowTop = y + padding + k * rowH
                    val baseline = rowTop + 20f
                    val amount = res.amountText(item.quantity, UnitType.fromCode(item.unit))
                    val amountWidth = if (amount.isEmpty()) 0f else amountPaint.measureText(amount)
                    val maxName = CONTENT_W - 40f - amountWidth - 16f
                    val name = TextUtils.ellipsize(item.name, namePaint, maxName, TextUtils.TruncateAt.END).toString()
                    canvas.drawText(name, MARGIN + 20f, baseline, namePaint)
                    if (amount.isNotEmpty()) canvas.drawText(amount, MARGIN + CONTENT_W - 20f, baseline, amountPaint)
                    if (k < count - 1) {
                        val line = rowTop + rowH - 1f
                        canvas.drawLine(MARGIN + 20f, line, MARGIN + CONTENT_W - 20f, line, stroke.apply { alpha = 150 })
                        stroke.alpha = 255
                    }
                }
                y += height + 24f
                index += count
                if (index < rows.size) newPage()
            }
            y += 6f
        }

        // ---------- Кроки ----------

        private fun drawSteps() {
            val steps = recipe.stepsSorted
            if (steps.isEmpty()) return
            drawSectionTitle(res.getString(R.string.tab_instructions))

            val textPaint = textPaint(nunito, 14f, burgundy)
            val numberPaint = textPaint(rubikBold, 13f, 0xFFFFFFFF.toInt()).apply { textAlign = Paint.Align.CENTER }
            val usableHeight = usableBottom - (MARGIN + 6f)
            steps.forEachIndexed { index, step ->
                val layout = layout(step.text, textPaint, CONTENT_W - 44f, mult = 1.28f)
                val block = maxOf(layout.height.toFloat(), 28f)
                if (block <= usableHeight) ensure(block + 4f) else ensure(80f)

                fill.color = raspberry
                canvas.drawCircle(MARGIN + 14f, y + 14f, 14f, fill)
                canvas.drawText((index + 1).toString(), MARGIN + 14f, y + 18.5f, numberPaint)
                drawLayout(layout, MARGIN + 44f, topPad = 3f)
                y += 16f
            }
            y += 6f
        }

        // ---------- Нотатки ----------

        private fun drawNotes() {
            val text = recipe.recipe.notes.trim()
            if (text.isEmpty()) return
            val layout = layout(text, textPaint(nunito, 13.5f, burgundy), CONTENT_W - 40f, mult = 1.25f)
            val height = layout.height + 56f
            if (height > usableBottom - (MARGIN + 6f)) {
                drawSectionTitle(res.getString(R.string.section_notes))
                drawLayout(layout(text, textPaint(nunito, 13.5f, burgundy), CONTENT_W, mult = 1.25f), MARGIN)
                return
            }
            ensure(height)
            fill.color = powder
            canvas.drawRoundRect(RectF(MARGIN, y, MARGIN + CONTENT_W, y + height), 22f, 22f, fill)
            canvas.drawText(res.getString(R.string.section_notes), MARGIN + 20f, y + 28f, textPaint(rubikSemi, 15f, raspberry))
            canvas.save()
            canvas.translate(MARGIN + 20f, y + 40f)
            layout.draw(canvas)
            canvas.restore()
            y += height + 10f
        }

        // ---------- Оздоблення сторінки ----------

        private fun drawWatermark() {
            val paint = textPaint(lobster, 104f, raspberry).apply {
                textAlign = Paint.Align.CENTER
                alpha = 30
            }
            canvas.save()
            canvas.rotate(-32f, PAGE_W / 2f, PAGE_H / 2f)
            canvas.drawText(res.getString(R.string.app_name), PAGE_W / 2f, PAGE_H / 2f + 44f, paint)
            canvas.restore()
        }

        private fun drawFooter() {
            val line = PAGE_H - 46f
            canvas.drawLine(MARGIN, line, PAGE_W - MARGIN, line, stroke)
            canvas.drawText(res.getString(R.string.app_name), MARGIN, PAGE_H - 22f, textPaint(lobster, 16f, raspberry))
            val number = textPaint(nunitoSemi, 11f, muted).apply { textAlign = Paint.Align.RIGHT }
            canvas.drawText(pageNumber.toString(), PAGE_W - MARGIN, PAGE_H - 24f, number)
        }

        // ---------- Допоміжне ----------

        private fun textPaint(typeface: Typeface, size: Float, color: Int) = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            this.typeface = typeface
            textSize = size
            this.color = color
        }

        private fun layout(text: CharSequence, paint: TextPaint, width: Float, mult: Float = 1f): StaticLayout =
            StaticLayout.Builder.obtain(text, 0, text.length, paint, width.toInt())
                .setAlignment(Layout.Alignment.ALIGN_NORMAL)
                .setLineSpacing(0f, mult)
                .setIncludePad(false)
                .build()

        /** Малює абзац із перенесенням рядків на наступні сторінки. */
        private fun drawLayout(layout: StaticLayout, x: Float, topPad: Float = 0f) {
            var line = 0
            while (line < layout.lineCount) {
                val available = usableBottom - y - topPad
                var end = line - 1
                while (end + 1 < layout.lineCount &&
                    layout.getLineBottom(end + 1) - layout.getLineTop(line) <= available
                ) {
                    end++
                }
                if (end < line) {
                    newPage()
                    continue
                }
                val top = layout.getLineTop(line).toFloat()
                val bottom = layout.getLineBottom(end).toFloat()
                canvas.save()
                canvas.translate(x, y + topPad - top)
                canvas.clipRect(0f, top, layout.width.toFloat(), bottom)
                layout.draw(canvas)
                canvas.restore()
                y += topPad + (bottom - top)
                line = end + 1
                if (line < layout.lineCount) newPage()
            }
        }

        private fun decode(file: File, maxSide: Int): Bitmap? {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(file.path, bounds)
            if (bounds.outWidth <= 0) return null
            var sample = 1
            while (maxOf(bounds.outWidth, bounds.outHeight) / (sample * 2) >= maxSide) sample *= 2
            return BitmapFactory.decodeFile(file.path, BitmapFactory.Options().apply { inSampleSize = sample })
        }
    }

    private companion object {
        const val PAGE_W = 595f
        const val PAGE_H = 842f
        const val MARGIN = 40f
        const val CONTENT_W = PAGE_W - MARGIN * 2
    }
}

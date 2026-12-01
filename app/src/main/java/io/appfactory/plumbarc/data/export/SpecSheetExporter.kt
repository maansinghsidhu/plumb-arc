package io.appfactory.plumbarc.data.export

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import io.appfactory.plumbarc.data.local.db.SurfaceLogEntity
import io.appfactory.plumbarc.domain.engine.SlopeMathEngine
import io.appfactory.plumbarc.domain.model.MiterResult
import io.appfactory.plumbarc.domain.model.SlopeUnit
import io.appfactory.plumbarc.domain.model.StairResult
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.util.Locale

data class SpecSheetExportResult(
    val file: File,
    val mimeType: String,
    val summary: String,
)

/**
 * Generates printable Jobsite Angle & Stair Spec Sheets as PDF or PNG using Android's
 * built-in PdfDocument and Bitmap Canvas — zero external dependencies, 100% offline.
 */
class SpecSheetExporter(
    private val context: Context,
) {
    suspend fun exportPdf(
        logs: List<SurfaceLogEntity>,
        miter: MiterResult?,
        stair: StairResult?,
    ): Result<SpecSheetExportResult> =
        withContext(Dispatchers.IO) {
            runCatching {
                val exportDir = File(context.cacheDir, "exports").apply { mkdirs() }
                val outFile = File(exportDir, "plumbarc-spec-sheet-${System.currentTimeMillis()}.pdf")
                val document = PdfDocument()
                val pageInfo = PdfDocument.PageInfo.Builder(595, 842, 1).create()
                val page = document.startPage(pageInfo)
                drawSpecSheet(page.canvas, 595f, logs, miter, stair)
                document.finishPage(page)
                FileOutputStream(outFile).use { document.writeTo(it) }
                document.close()
                SpecSheetExportResult(
                    file = outFile,
                    mimeType = "application/pdf",
                    summary = "Exported PDF spec sheet (${outFile.name}, ${logs.size} logged surfaces).",
                )
            }
        }

    suspend fun exportPng(
        logs: List<SurfaceLogEntity>,
        miter: MiterResult?,
        stair: StairResult?,
    ): Result<SpecSheetExportResult> =
        withContext(Dispatchers.IO) {
            runCatching {
                val exportDir = File(context.cacheDir, "exports").apply { mkdirs() }
                val outFile = File(exportDir, "plumbarc-spec-sheet-${System.currentTimeMillis()}.png")
                val bitmap = Bitmap.createBitmap(1080, 1520, Bitmap.Config.ARGB_8888)
                val canvas = Canvas(bitmap)
                canvas.scale(1080f / 595f, 1520f / 842f)
                drawSpecSheet(canvas, 595f, logs, miter, stair)
                FileOutputStream(outFile).use { stream ->
                    bitmap.compress(Bitmap.CompressFormat.PNG, 100, stream)
                }
                bitmap.recycle()
                SpecSheetExportResult(
                    file = outFile,
                    mimeType = "image/png",
                    summary = "Exported PNG spec sheet (${outFile.name}, ${logs.size} logged surfaces).",
                )
            }
        }

    private fun drawSpecHeader(
        canvas: Canvas,
        width: Float,
    ) {
        canvas.drawColor(Color.parseColor("#F6F8FA"))
        val headerPaint =
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#101316")
                style = Paint.Style.FILL
            }
        canvas.drawRect(0f, 0f, width, 84f, headerPaint)

        val titlePaint =
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#84CC16")
                textSize = 22f
                typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
            }
        canvas.drawText("PLUMBARC // JOBSITE SPEC SHEET", 28f, 44f, titlePaint)

        val subPaint =
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#A6B3C0")
                textSize = 11f
            }
        canvas.drawText("Calibrated Surface Angles, Miter Cut Table & Stair Layout", 28f, 66f, subPaint)
    }

    private fun drawSpecSheet(
        canvas: Canvas,
        width: Float,
        logs: List<SurfaceLogEntity>,
        miter: MiterResult?,
        stair: StairResult?,
    ) {
        drawSpecHeader(canvas, width)
        val sectionPaint =
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#12161A")
                textSize = 14f
                typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            }
        val bodyPaint =
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#2B343D")
                textSize = 11.5f
                typeface = Typeface.MONOSPACE
            }

        var y = 116f
        if (miter != null) {
            canvas.drawText("MITER & CROWN SAW SETTINGS", 28f, y, sectionPaint)
            y += 20f
            canvas.drawText(miter.sawTableSettingLabel, 28f, y, bodyPaint)
            y += 16f
            canvas.drawText(
                String.format(
                    Locale.US,
                    "Corner: %.1f° | Spring: %.0f° | Mode: %s",
                    miter.wallCornerDeg,
                    miter.springAngleDeg,
                    miter.mode.label,
                ),
                28f,
                y,
                bodyPaint,
            )
            y += 28f
        }

        if (stair != null) {
            canvas.drawText("STAIR STRINGER LAYOUT", 28f, y, sectionPaint)
            y += 20f
            canvas.drawText(
                String.format(
                    Locale.US,
                    "Risers: %d @ %.2f\" | Treads: %d @ %.2f\" | Stringer: %.1f\"",
                    stair.riserCount,
                    stair.actualRiserIn,
                    stair.treadCount,
                    stair.treadRunIn,
                    stair.stringerLengthIn,
                ),
                28f,
                y,
                bodyPaint,
            )
            y += 16f
            canvas.drawText(
                String.format(
                    Locale.US,
                    "Pitch: %.1f° | Plumb Cut: %.1f° | Heel Cut: %.1f° | IRC: %s",
                    stair.pitchDeg,
                    stair.plumbCutDeg,
                    stair.heelCutDeg,
                    if (stair.isIrcCompliant) "PASS" else "CHECK",
                ),
                28f,
                y,
                bodyPaint,
            )
            y += 28f
        }

        drawLoggedAnglesSection(canvas, y, logs, sectionPaint, bodyPaint)
    }

    private fun drawLoggedAnglesSection(
        canvas: Canvas,
        startY: Float,
        logs: List<SurfaceLogEntity>,
        sectionPaint: Paint,
        bodyPaint: Paint,
    ) {
        var y = startY
        canvas.drawText("LOGGED SURFACE ANGLES (${logs.size})", 28f, y, sectionPaint)
        y += 22f
        if (logs.isEmpty()) {
            canvas.drawText("No surface angles logged yet.", 28f, y, bodyPaint)
        } else {
            logs.take(18).forEach { item ->
                val unit = runCatching { SlopeUnit.valueOf(item.unitName) }.getOrDefault(SlopeUnit.DEGREES)
                val formatted = SlopeMathEngine.formatReading(item.activeAngleDeg, unit)
                val line = "[${item.projectTag}] ${item.title} — $formatted (Roll ${
                    String.format(Locale.US, "%.1f°", item.rollDeg)
                }, Pitch ${String.format(Locale.US, "%.1f°", item.pitchDeg)})"
                canvas.drawText(line.take(78), 28f, y, bodyPaint)
                y += 18f
            }
        }
    }
}

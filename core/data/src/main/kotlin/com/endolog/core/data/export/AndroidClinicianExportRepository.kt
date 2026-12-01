package com.endolog.core.data.export

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.net.Uri
import androidx.core.content.FileProvider
import com.endolog.core.domain.export.ClinicianExportFormatter
import com.endolog.core.domain.export.ClinicianExportRepository
import com.endolog.core.domain.export.ClinicianPdfResult
import com.endolog.core.domain.export.ExportSnapshot
import com.endolog.core.domain.export.ExportTimelineMarkerType
import com.endolog.core.domain.export.VersionADocumentPlan
import com.endolog.core.domain.export.VersionBDocumentPlan
import com.endolog.core.domain.log.AppLogger
import com.endolog.core.domain.model.BleedingLevel
import com.endolog.core.domain.time.AppDispatchers
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.File
import java.io.FileOutputStream
import java.time.temporal.ChronoUnit
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.withContext

/**
 * M6 T27/T28 offline PDF generator using Android PdfDocument (T00 decision).
 * Stores generated PDFs in app-private files/exports/<snapshotId>/<neutralFilename>
 * and exposes them strictly via FileProvider content:// URIs.
 */
@Singleton
class AndroidClinicianExportRepository @Inject constructor(
  @ApplicationContext private val context: Context,
  private val dispatchers: AppDispatchers,
  private val logger: AppLogger,
) : ClinicianExportRepository {

  override suspend fun generateOnePageSummaryPdf(snapshot: ExportSnapshot): ClinicianPdfResult =
    withContext(dispatchers.io) {
      try {
        val plan = ClinicianExportFormatter.formatVersionASections(snapshot)
        val outFile = exportFileForSnapshot(snapshot.snapshotId, plan.filename)
        val document = PdfDocument()
        try {
          val pageInfo = PdfDocument.PageInfo.Builder(A4_PORTRAIT_W, A4_PORTRAIT_H, 1).create()
          val page = document.startPage(pageInfo)
          drawVersionAPage(page.canvas, plan)
          document.finishPage(page)

          FileOutputStream(outFile).use { stream ->
            document.writeTo(stream)
            stream.flush()
          }
        } finally {
          document.close()
        }

        val uri = fileProviderUri(outFile)
        logger.event("clinician_summary_pdf_generated", "pages=1")
        ClinicianPdfResult.Success(
          uriString = uri.toString(),
          fileName = plan.filename,
          pageCount = 1,
          generatedAt = snapshot.generatedAt,
          snapshotId = snapshot.snapshotId,
        )
      } catch (e: Exception) {
        logger.error("clinician_summary_pdf_failed", e)
        ClinicianPdfResult.Failure("Unable to generate the One-Page Clinician Summary PDF.")
      }
    }

  override suspend fun generateTimelinePdf(snapshot: ExportSnapshot): ClinicianPdfResult =
    withContext(dispatchers.io) {
      try {
        val plan = ClinicianExportFormatter.formatVersionBPlan(snapshot)
        val outFile = exportFileForSnapshot(snapshot.snapshotId, plan.filename)
        val document = PdfDocument()
        val totalPages: Int
        try {
          val overflowRows = mutableListOf<String>()
          val page1Info = PdfDocument.PageInfo.Builder(A4_LANDSCAPE_W, A4_LANDSCAPE_H, 1).create()
          val page1 = document.startPage(page1Info)
          drawVersionBTimelinePage(page1.canvas, snapshot, plan, overflowRows)
          document.finishPage(page1)

          var pageNum = 1
          var cursor = 0
          while (cursor < overflowRows.size) {
            pageNum++
            val nextInfo =
              PdfDocument.PageInfo.Builder(A4_LANDSCAPE_W, A4_LANDSCAPE_H, pageNum).create()
            val nextPage = document.startPage(nextInfo)
            cursor = drawVersionBOverflowEventsPage(nextPage.canvas, plan, overflowRows, cursor, pageNum)
            document.finishPage(nextPage)
          }
          totalPages = pageNum

          FileOutputStream(outFile).use { stream ->
            document.writeTo(stream)
            stream.flush()
          }
        } finally {
          document.close()
        }

        val uri = fileProviderUri(outFile)
        logger.event("clinician_timeline_pdf_generated", "pages=$totalPages")
        ClinicianPdfResult.Success(
          uriString = uri.toString(),
          fileName = plan.filename,
          pageCount = totalPages,
          generatedAt = snapshot.generatedAt,
          snapshotId = snapshot.snapshotId,
        )
      } catch (e: Exception) {
        logger.error("clinician_timeline_pdf_failed", e)
        ClinicianPdfResult.Failure("Unable to generate the 90-Day Visual Timeline PDF.")
      }
    }

  override suspend fun copyPdfToSafUri(
    sourceUriString: String,
    targetUriString: String,
  ): Boolean =
    withContext(dispatchers.io) {
      try {
        val src = Uri.parse(sourceUriString)
        val dst = Uri.parse(targetUriString)
        val input = context.contentResolver.openInputStream(src) ?: return@withContext false
        val output = context.contentResolver.openOutputStream(dst) ?: run {
          input.close()
          return@withContext false
        }
        input.use { inStream ->
          output.use { outStream ->
            inStream.copyTo(outStream)
            outStream.flush()
          }
        }
        logger.event("clinician_pdf_copied_to_saf")
        true
      } catch (e: Exception) {
        logger.error("clinician_pdf_saf_copy_failed", e)
        false
      }
    }

  private fun exportFileForSnapshot(
    snapshotId: String,
    neutralFilename: String,
  ): File {
    val root = File(context.filesDir, "exports/$snapshotId")
    root.mkdirs()
    return File(root, neutralFilename)
  }

  private fun fileProviderUri(file: File): Uri =
    FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)

  private fun drawVersionAPage(
    canvas: Canvas,
    plan: VersionADocumentPlan,
  ) {
    val margin = 36f
    val contentWidth = A4_PORTRAIT_W - margin * 2f
    val paints = createPaints()

    // Background warm paper accent strip at top
    canvas.drawRect(0f, 0f, A4_PORTRAIT_W.toFloat(), 10f, paints.tealFill)

    var y = 38f
    canvas.drawText(plan.title, margin, y, paints.title)
    y += 18f

    plan.headerLines.forEach { line ->
      y = drawWrappedText(canvas, line, margin, y, contentWidth, 13f, paints.bodySmall)
    }
    y += 6f

    // Top Question Callout Box
    val tqLines = wrapLines(plan.topQuestionText, contentWidth - 24f, paints.calloutBody)
    val tqHeight = 28f + tqLines.size * 15f
    val tqRect = RectF(margin, y, margin + contentWidth, y + tqHeight)
    canvas.drawRoundRect(tqRect, 8f, 8f, paints.clayTintFill)
    canvas.drawRoundRect(tqRect, 8f, 8f, paints.clayBorder)
    canvas.drawText("TOP QUESTION FOR REVIEW", margin + 12f, y + 17f, paints.clayLabel)
    var tqY = y + 33f
    tqLines.forEach { line ->
      canvas.drawText(line, margin + 12f, tqY, paints.calloutBody)
      tqY += 15f
    }
    y += tqHeight + 14f

    // Symptom & Impact Snapshot
    y = drawSectionHeader(canvas, "Symptom & Impact Snapshot", margin, y, contentWidth, paints)
    plan.symptomLines.forEach { line ->
      y = drawWrappedText(canvas, "• $line", margin + 4f, y, contentWidth - 8f, 13.5f, paints.body)
    }
    y += 10f

    // Treatment & Adherence
    y = drawSectionHeader(canvas, "Treatment, Adherence & Relief", margin, y, contentWidth, paints)
    plan.treatmentLines.forEach { line ->
      y = drawWrappedText(canvas, "• $line", margin + 4f, y, contentWidth - 8f, 13.5f, paints.body)
    }

    // Optional Included Notes / Life Events (strictly gated by RedactionEngine)
    if (plan.optionalLines.isNotEmpty() && y < A4_PORTRAIT_H - 96f) {
      y += 10f
      y = drawSectionHeader(canvas, "Included Notes & Context", margin, y, contentWidth, paints)
      for (line in plan.optionalLines) {
        if (y >= A4_PORTRAIT_H - 52f) break
        y = drawWrappedText(canvas, "• $line", margin + 4f, y, contentWidth - 8f, 13f, paints.bodySmall)
      }
    }

    // Footer
    canvas.drawLine(margin, A4_PORTRAIT_H - 36f, A4_PORTRAIT_W - margin, A4_PORTRAIT_H - 36f, paints.divider)
    canvas.drawText(
      "Generated offline by EndoLog · Descriptive summary only, not a diagnosis · Page 1 of 1",
      margin,
      A4_PORTRAIT_H - 20f,
      paints.caption,
    )
  }

  private fun drawVersionBTimelinePage(
    canvas: Canvas,
    snapshot: ExportSnapshot,
    plan: VersionBDocumentPlan,
    overflowRowsOut: MutableList<String>,
  ) {
    val margin = 32f
    val contentWidth = A4_LANDSCAPE_W - margin * 2f
    val paints = createPaints()

    canvas.drawRect(0f, 0f, A4_LANDSCAPE_W.toFloat(), 8f, paints.tealFill)
    var y = 32f
    canvas.drawText(plan.title, margin, y, paints.title)
    y += 15f
    canvas.drawText(plan.subtitle, margin, y, paints.bodySmall)
    y += 14f
    y = drawWrappedText(canvas, plan.topQuestionLine, margin, y, contentWidth, 13f, paints.calloutBody)
    y += 6f

    // Synchronised horizontal timeline area
    val labelColWidth = 112f
    val chartLeft = margin + labelColWidth
    val chartRight = A4_LANDSCAPE_W - margin
    val chartWidth = chartRight - chartLeft
    val totalDays = ChronoUnit.DAYS.between(snapshot.startDate, snapshot.endDate).coerceAtLeast(1L)

    fun xForDate(date: java.time.LocalDate): Float {
      val offset = ChronoUnit.DAYS.between(snapshot.startDate, date).coerceIn(0L, totalDays)
      return chartLeft + (offset.toFloat() / totalDays.toFloat()) * chartWidth
    }

    // Pain track (0-10)
    val painTop = y
    val painHeight = 96f
    val painBottom = painTop + painHeight
    canvas.drawText("Daily Pain (0-10)", margin, painTop + 14f, paints.sectionTitle)
    canvas.drawRect(chartLeft, painTop, chartRight, painBottom, paints.chartBg)
    canvas.drawRect(chartLeft, painTop, chartRight, painBottom, paints.divider)

    // Horizontal grid lines 0, 5, 10
    listOf(0, 5, 10).forEach { level ->
      val ly = painBottom - (level / 10f) * (painHeight - 12f) - 6f
      canvas.drawLine(chartLeft, ly, chartRight, ly, paints.gridLine)
      canvas.drawText(level.toString(), chartLeft - 18f, ly + 3f, paints.caption)
    }

    // Highlight flare days + draw pain curve
    var prevX: Float? = null
    var prevY: Float? = null
    snapshot.dailyCheckIns.forEach { day ->
      val x = xForDate(day.date)
      if (day.isFlareDay) {
        canvas.drawRect(x - 3f, painTop + 1f, x + 3f, painBottom - 1f, paints.flareBandFill)
      }
      val pain = day.overallPain
      if (pain != null) {
        val py = painBottom - (pain.coerceIn(0, 10) / 10f) * (painHeight - 12f) - 6f
        if (prevX != null && prevY != null) {
          canvas.drawLine(prevX!!, prevY!!, x, py, paints.painLine)
        }
        canvas.drawCircle(x, py, 3f, if (day.isFlareDay) paints.clayFill else paints.tealFill)
        prevX = x
        prevY = py
      }
    }
    y = painBottom + 10f

    // Optional Bleeding track (only when StateResolver says showBleedingTracking == true)
    if (plan.showBleedingTrack) {
      val bleedHeight = 26f
      canvas.drawText("Bleeding", margin, y + 16f, paints.bodySmall)
      canvas.drawRect(chartLeft, y, chartRight, y + bleedHeight, paints.divider)
      snapshot.dailyCheckIns.forEach { day ->
        val b = day.bleedingLevel
        if (b != null && b != BleedingLevel.NONE && b != BleedingLevel.NOT_APPLICABLE) {
          val bx = xForDate(day.date)
          val code =
            when (b) {
              BleedingLevel.SPOTTING -> "S"
              BleedingLevel.LIGHT -> "L"
              BleedingLevel.MODERATE -> "M"
              BleedingLevel.HEAVY -> "H"
              BleedingLevel.CLOTS -> "C"
              BleedingLevel.AFTER_SEX -> "I"
              BleedingLevel.NONE, BleedingLevel.NOT_APPLICABLE -> ""
            }
          if (code.isNotEmpty()) {
            canvas.drawCircle(bx, y + 13f, 7f, paints.clayTintFill)
            canvas.drawText(code, bx - 3f, y + 16f, paints.caption)
          }
        }
      }
      y += bleedHeight + 6f
    }

    // Flares + Med/Treatment + Surgeries/Scans track
    val medTrackHeight = 28f
    canvas.drawText("Flares / Meds / Scans", margin, y + 17f, paints.bodySmall)
    canvas.drawRect(chartLeft, y, chartRight, y + medTrackHeight, paints.divider)
    snapshot.timelineMarkers
      .filter { it.type != ExportTimelineMarkerType.LIFE_EVENT }
      .forEach { marker ->
        val mx = xForDate(marker.date)
        val tag =
          when (marker.type) {
            ExportTimelineMarkerType.FLARE_START -> "F"
            ExportTimelineMarkerType.TREATMENT_CHANGE -> "T"
            ExportTimelineMarkerType.SURGERY -> "S"
            ExportTimelineMarkerType.SCAN_REVIEW -> "R"
            ExportTimelineMarkerType.RESCUE_MED -> "M"
            ExportTimelineMarkerType.LIFE_EVENT -> ""
          }
        val paint =
          if (marker.type == ExportTimelineMarkerType.FLARE_START || marker.type == ExportTimelineMarkerType.SURGERY) {
            paints.clayFill
          } else {
            paints.tealFill
          }
        canvas.drawCircle(mx, y + 14f, 6.5f, paint)
        canvas.drawText(tag, mx - 3f, y + 17f, paints.whiteCaption)
      }
    y += medTrackHeight + 6f

    // Life Events track (ONLY when toggled on)
    if (plan.showLifeEventsTrack) {
      val lifeHeight = 26f
      canvas.drawText("Life Events", margin, y + 16f, paints.bodySmall)
      canvas.drawRect(chartLeft, y, chartRight, y + lifeHeight, paints.divider)
      val lifeMarkers =
        snapshot.timelineMarkers.filter { it.type == ExportTimelineMarkerType.LIFE_EVENT }
      if (lifeMarkers.isEmpty()) {
        canvas.drawText("No life events logged in range", chartLeft + 8f, y + 16f, paints.caption)
      } else {
        lifeMarkers.forEach { marker ->
          val lx = xForDate(marker.date)
          canvas.drawCircle(lx, y + 13f, 6f, paints.tealFill)
          canvas.drawText("L", lx - 2.5f, y + 16f, paints.whiteCaption)
        }
      }
      y += lifeHeight + 6f
    }

    // Shared date axis ticks
    canvas.drawLine(chartLeft, y, chartRight, y, paints.axisLine)
    val midDate = snapshot.startDate.plusDays(totalDays / 2L)
    canvas.drawText(snapshot.startDate.toString(), chartLeft, y + 12f, paints.caption)
    canvas.drawText(midDate.toString(), chartLeft + chartWidth / 2f - 28f, y + 12f, paints.caption)
    canvas.drawText(snapshot.endDate.toString(), chartRight - 58f, y + 12f, paints.caption)
    y += 24f

    // Legend
    val legend =
      buildString {
        append("Legend: F=Flare  T=Treatment change  M=Rescue med  S=Surgery  R=Scan/Review")
        if (plan.showLifeEventsTrack) append("  L=Life event")
      }
    canvas.drawText(legend, margin, y, paints.caption)
    y += 16f

    // Chronological event list (first rows on page 1, remainder overflows to page 2+)
    y = drawSectionHeader(canvas, "Chronological Events", margin, y, contentWidth, paints)
    if (plan.eventRows.isEmpty()) {
      canvas.drawText("No timeline events recorded in this date range.", margin, y, paints.bodySmall)
    } else {
      for (i in plan.eventRows.indices) {
        if (y > A4_LANDSCAPE_H - 42f) {
          overflowRowsOut.addAll(plan.eventRows.subList(i, plan.eventRows.size))
          break
        }
        y = drawWrappedText(canvas, "• ${plan.eventRows[i]}", margin + 4f, y, contentWidth - 8f, 12.5f, paints.bodySmall)
      }
    }

    canvas.drawText(
      "Generated offline by EndoLog · Descriptive timeline only · Page 1",
      margin,
      A4_LANDSCAPE_H - 16f,
      paints.caption,
    )
  }

  private fun drawVersionBOverflowEventsPage(
    canvas: Canvas,
    plan: VersionBDocumentPlan,
    rows: List<String>,
    startIndex: Int,
    pageNum: Int,
  ): Int {
    val margin = 32f
    val contentWidth = A4_LANDSCAPE_W - margin * 2f
    val paints = createPaints()

    canvas.drawRect(0f, 0f, A4_LANDSCAPE_W.toFloat(), 8f, paints.tealFill)
    var y = 32f
    canvas.drawText("${plan.title} — Events (continued)", margin, y, paints.title)
    y += 22f

    var index = startIndex
    while (index < rows.size && y <= A4_LANDSCAPE_H - 42f) {
      y = drawWrappedText(canvas, "• ${rows[index]}", margin + 4f, y, contentWidth - 8f, 13f, paints.bodySmall)
      index++
    }

    canvas.drawText(
      "Generated offline by EndoLog · Page $pageNum",
      margin,
      A4_LANDSCAPE_H - 16f,
      paints.caption,
    )
    return index
  }

  private fun drawSectionHeader(
    canvas: Canvas,
    title: String,
    x: Float,
    startY: Float,
    width: Float,
    paints: PdfPaints,
  ): Float {
    canvas.drawText(title, x, startY, paints.sectionTitle)
    canvas.drawLine(x, startY + 4f, x + width, startY + 4f, paints.tealRule)
    return startY + 18f
  }

  private fun drawWrappedText(
    canvas: Canvas,
    text: String,
    x: Float,
    startY: Float,
    maxWidth: Float,
    lineHeight: Float,
    paint: Paint,
  ): Float {
    var y = startY
    for (line in wrapLines(text, maxWidth, paint)) {
      canvas.drawText(line, x, y, paint)
      y += lineHeight
    }
    return y
  }

  private fun wrapLines(
    text: String,
    maxWidth: Float,
    paint: Paint,
  ): List<String> {
    if (text.isBlank()) return listOf("")
    val words = text.split(Regex("\\s+"))
    val lines = mutableListOf<String>()
    var current = StringBuilder()
    for (word in words) {
      val candidate = if (current.isEmpty()) word else "$current $word"
      if (paint.measureText(candidate) <= maxWidth) {
        current = StringBuilder(candidate)
      } else {
        if (current.isNotEmpty()) {
          lines += current.toString()
        }
        current = StringBuilder(word)
      }
    }
    if (current.isNotEmpty()) {
      lines += current.toString()
    }
    return lines
  }

  private class PdfPaints(
    val title: Paint,
    val sectionTitle: Paint,
    val body: Paint,
    val bodySmall: Paint,
    val calloutBody: Paint,
    val caption: Paint,
    val whiteCaption: Paint,
    val clayLabel: Paint,
    val tealFill: Paint,
    val clayFill: Paint,
    val clayTintFill: Paint,
    val flareBandFill: Paint,
    val chartBg: Paint,
    val divider: Paint,
    val gridLine: Paint,
    val axisLine: Paint,
    val tealRule: Paint,
    val clayBorder: Paint,
    val painLine: Paint,
  )

  private fun createPaints(): PdfPaints {
    val teal = Color.rgb(15, 107, 94)
    val clay = Color.rgb(194, 106, 74)
    val ink = Color.rgb(28, 26, 23)
    val mutedInk = Color.rgb(90, 86, 80)

    return PdfPaints(
      title = Paint().apply {
        color = ink
        textSize = 15f
        typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        isAntiAlias = true
      },
      sectionTitle = Paint().apply {
        color = teal
        textSize = 11.5f
        typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        isAntiAlias = true
      },
      body = Paint().apply {
        color = ink
        textSize = 9.8f
        typeface = Typeface.SANS_SERIF
        isAntiAlias = true
      },
      bodySmall = Paint().apply {
        color = mutedInk
        textSize = 9.2f
        typeface = Typeface.SANS_SERIF
        isAntiAlias = true
      },
      calloutBody = Paint().apply {
        color = ink
        textSize = 10.5f
        typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        isAntiAlias = true
      },
      caption = Paint().apply {
        color = mutedInk
        textSize = 8f
        typeface = Typeface.SANS_SERIF
        isAntiAlias = true
      },
      whiteCaption = Paint().apply {
        color = Color.WHITE
        textSize = 7.5f
        typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        isAntiAlias = true
      },
      clayLabel = Paint().apply {
        color = clay
        textSize = 8.5f
        typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        isAntiAlias = true
      },
      tealFill = Paint().apply {
        color = teal
        style = Paint.Style.FILL
        isAntiAlias = true
      },
      clayFill = Paint().apply {
        color = clay
        style = Paint.Style.FILL
        isAntiAlias = true
      },
      clayTintFill = Paint().apply {
        color = Color.rgb(251, 243, 239)
        style = Paint.Style.FILL
        isAntiAlias = true
      },
      flareBandFill = Paint().apply {
        color = Color.argb(40, 194, 106, 74)
        style = Paint.Style.FILL
      },
      chartBg = Paint().apply {
        color = Color.rgb(250, 247, 242)
        style = Paint.Style.FILL
      },
      divider = Paint().apply {
        color = Color.rgb(229, 223, 213)
        style = Paint.Style.STROKE
        strokeWidth = 1f
      },
      gridLine = Paint().apply {
        color = Color.rgb(235, 230, 222)
        style = Paint.Style.STROKE
        strokeWidth = 0.7f
      },
      axisLine = Paint().apply {
        color = mutedInk
        style = Paint.Style.STROKE
        strokeWidth = 1f
      },
      tealRule = Paint().apply {
        color = teal
        style = Paint.Style.STROKE
        strokeWidth = 1.2f
      },
      clayBorder = Paint().apply {
        color = clay
        style = Paint.Style.STROKE
        strokeWidth = 1.2f
        isAntiAlias = true
      },
      painLine = Paint().apply {
        color = teal
        style = Paint.Style.STROKE
        strokeWidth = 2f
        isAntiAlias = true
      },
    )
  }

  companion object {
    const val A4_PORTRAIT_W = 595
    const val A4_PORTRAIT_H = 842
    const val A4_LANDSCAPE_W = 842
    const val A4_LANDSCAPE_H = 595
  }
}

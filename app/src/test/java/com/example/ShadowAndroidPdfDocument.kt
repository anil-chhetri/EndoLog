package com.example

import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.pdf.PdfDocument
import java.io.OutputStream
import java.nio.charset.StandardCharsets
import java.util.WeakHashMap
import org.robolectric.annotation.Implementation
import org.robolectric.annotation.Implements
import org.robolectric.annotation.RealObject
import org.robolectric.util.ReflectionHelpers

@Implements(PdfDocument::class)
class ShadowAndroidPdfDocument {

  private var closed = false
  private var currentPage: PdfDocument.Page? = null
  private val finishedPages = mutableListOf<PageRecord>()

  private data class PageRecord(
    val pageInfo: PdfDocument.PageInfo,
    val canvas: RecordingPdfCanvas,
  )

  @Implementation
  fun __constructor__() {
    closed = false
  }

  @Implementation
  fun startPage(pageInfo: PdfDocument.PageInfo?): PdfDocument.Page {
    check(!closed) { "document is closed!" }
    check(currentPage == null) { "Current page not finished" }
    val info = requireNotNull(pageInfo) { "pageInfo must not be null" }
    val canvas = RecordingPdfCanvas()
    val page = ReflectionHelpers.newInstance(PdfDocument.Page::class.java)
    ShadowAndroidPdfDocumentPage.bind(page, canvas, info)
    currentPage = page
    return page
  }

  @Implementation
  fun finishPage(page: PdfDocument.Page?) {
    check(!closed) { "document is closed!" }
    val active = currentPage
    check(active != null && active === page) { "invalid page passed to finishPage" }
    val canvas = ShadowAndroidPdfDocumentPage.canvasFor(active)
    val info = ShadowAndroidPdfDocumentPage.infoFor(active)
    finishedPages += PageRecord(pageInfo = info, canvas = canvas)
    currentPage = null
  }

  @Implementation
  fun writeTo(out: OutputStream?) {
    check(!closed) { "document is closed!" }
    check(currentPage == null) { "Current page not finished" }
    val stream = requireNotNull(out) { "output stream must not be null" }
    val bodyText =
      finishedPages.joinToString("\n") { record ->
        record.canvas.drawnTexts.joinToString("\n")
      }
    val safeText = bodyText.replace("(", "\\(").replace(")", "\\)")
    val pdf =
      buildString {
        append("%PDF-1.4\n")
        append("1 0 obj << /Type /Catalog /Pages 2 0 R >> endobj\n")
        append("2 0 obj << /Type /Pages /Count ${finishedPages.size} >> endobj\n")
        append("3 0 obj << /Title (EndoLog Clinician Report) >> endobj\n")
        append("4 0 obj << /Length ${safeText.length} >> stream\n")
        append("BT ($safeText) Tj ET\n")
        append("endstream endobj\n")
        append("%%EOF\n")
      }
    stream.write(pdf.toByteArray(StandardCharsets.UTF_8))
  }

  @Implementation
  fun close() {
    check(currentPage == null) { "Current page not finished" }
    closed = true
  }
}

@Implements(PdfDocument.Page::class)
class ShadowAndroidPdfDocumentPage {

  @RealObject
  private lateinit var realPage: PdfDocument.Page

  @Implementation
  fun getCanvas(): Canvas = canvasFor(realPage)

  @Implementation
  fun getInfo(): PdfDocument.PageInfo = infoFor(realPage)

  companion object {
    private val pageBindings = WeakHashMap<PdfDocument.Page, Pair<RecordingPdfCanvas, PdfDocument.PageInfo>>()

    fun bind(
      page: PdfDocument.Page,
      canvas: RecordingPdfCanvas,
      info: PdfDocument.PageInfo,
    ) {
      pageBindings[page] = canvas to info
    }

    fun canvasFor(page: PdfDocument.Page): RecordingPdfCanvas =
      requireNotNull(pageBindings[page]?.first) { "Unbound PdfDocument.Page canvas" }

    fun infoFor(page: PdfDocument.Page): PdfDocument.PageInfo =
      requireNotNull(pageBindings[page]?.second) { "Unbound PdfDocument.Page info" }
  }
}

class RecordingPdfCanvas : Canvas() {
  val drawnTexts = mutableListOf<String>()

  override fun drawText(
    text: String,
    x: Float,
    y: Float,
    paint: Paint,
  ) {
    drawnTexts += text
    super.drawText(text, x, y, paint)
  }
}

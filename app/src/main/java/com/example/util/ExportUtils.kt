package com.example.util

import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.Paint
import android.graphics.pdf.PdfDocument
import android.net.Uri
import android.os.Bundle
import android.os.CancellationSignal
import android.os.ParcelFileDescriptor
import android.print.PageRange
import android.print.PrintAttributes
import android.print.PrintDocumentAdapter
import android.print.PrintDocumentInfo
import android.print.PrintManager
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import androidx.core.content.FileProvider
import com.example.model.AppSettings
import com.example.model.AuditLog
import com.example.model.Branch
import com.example.model.CaseMember
import com.example.model.DiyahCase
import com.example.model.Family
import com.example.model.Member
import com.example.model.Payment
import com.example.model.Tribe
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream

object ExportUtils {

  private fun csvEscape(value: String): String {
    val clean = value.replace("\"", "\"\"").replace("\n", " ")
    return "\"$clean\""
  }

  fun buildMembersCsv(
    members: List<Member>,
    branchesById: Map<String, Branch>,
    familiesById: Map<String, Family>,
    adultAgeThreshold: Int,
  ): String {
    val sb = StringBuilder("\uFEFF")
    sb.appendLine("رقم العضوية,الاسم الكامل,الفخذ,العائلة,العمر,التصنيف,الهاتف الأساسي,الهاتف البديل,الحالة")
    members.forEach { m ->
      val hasBirthDate = ClanFormatters.hasKnownBirthDate(m.birthDateMillis)
      val age = ClanFormatters.calculateAgeYears(m.birthDateMillis)
      val ageText = if (hasBirthDate) age.toString() else "غير محدد"
      val ageLabel = when {
        !hasBirthDate -> "غير محدد التاريخ"
        ClanFormatters.isAdult(m.birthDateMillis, adultAgeThreshold) -> "بالغ"
        else -> "غير بالغ"
      }
      val branch = branchesById[m.branchId]?.name ?: "-"
      val family = familiesById[m.familyId]?.name ?: "-"
      sb.appendLine(
        listOf(
          m.membershipNumber,
          m.fullLineageName,
          branch,
          family,
          ageText,
          ageLabel,
          m.primaryPhone,
          m.secondaryPhone ?: "",
          m.statusEnum.arabicLabel,
        ).joinToString(",") { csvEscape(it) }
      )
    }
    return sb.toString()
  }

  fun buildCaseStatementCsv(
    diyahCase: DiyahCase,
    caseMembers: List<CaseMember>,
  ): String {
    val summary = DiyahMath.summarizeCase(diyahCase, caseMembers)
    val sb = StringBuilder("\uFEFF")
    sb.appendLine("القضية,${csvEscape(diyahCase.title)},المرجع,${csvEscape(diyahCase.referenceNumber)}")
    sb.appendLine(
      "المبلغ الإجمالي المستهدف,${diyahCase.targetAmount},عدد الرؤوس المشمولة,${summary.includedCount},حصة الفرد,${csvEscape(summary.formattedPerHeadShare())},الموزع في الحصص,${summary.totalSharesAmount},إجمالي المحصل,${summary.totalCollectedAmount},المتبقي الفعلي,${summary.totalRemainingAmount}"
    )
    sb.appendLine(
      "عدد الممتنعين,${summary.refusedCount},عدد المعفيين,${summary.exemptedCount},عدد غير الداخلين,${summary.notIncludedCount},المبلغ المعفى,${summary.totalExemptedAmount},مدفوع مستبعد/معفى محفوظ,${summary.excludedPaidAmount + summary.exemptedPaidAmount}"
    )
    sb.appendLine()
    sb.appendLine("الاسم,الفخذ,العائلة,الحصة (د.ع),المدفوع (د.ع),المتبقي الفعلي (د.ع),الحالة,سبب الإعفاء/الامتناع/الاستبعاد,الجهة المعتمدة")
    caseMembers.forEach { cm ->
      val reasonNote = listOfNotNull(
        cm.exemptionReason,
        cm.refusalReason?.let { r -> cm.refusalNotes?.let { n -> "$r ($n)" } ?: r },
        cm.exclusionReason,
      ).firstOrNull().orEmpty()
      sb.appendLine(
        listOf(
          cm.memberName,
          cm.branchName,
          cm.familyName,
          cm.effectiveShareForTotals.toString(),
          cm.paidAmount.toString(),
          cm.effectiveRemainingForTotals.toString(),
          cm.statusEnum.arabicLabel,
          reasonNote,
          cm.exemptionApprovedBy ?: cm.excludedByName ?: cm.addedByName ?: "",
        ).joinToString(",") { csvEscape(it) }
      )
    }
    return sb.toString()
  }

  fun buildPaymentsCsv(payments: List<Payment>): String {
    val sb = StringBuilder("\uFEFF")
    sb.appendLine("التاريخ,النوع,الفرد,القضية,المبلغ (د.ع),المستلم,رقم الإيصال,المسجل,ملاحظات")
    payments.forEach { p ->
      sb.appendLine(
        listOf(
          ClanFormatters.formatDate(p.paymentDateMillis),
          p.typeEnum.arabicLabel,
          p.memberName,
          p.caseTitle,
          p.amount.toString(),
          p.receiverName,
          p.receiptNumber ?: "",
          p.recordedByName,
          p.notes ?: "",
        ).joinToString(",") { csvEscape(it) }
      )
    }
    return sb.toString()
  }

  fun generatePdfReportBytes(
    title: String,
    subtitle: String,
    summaryLines: List<String>,
    headers: List<String>,
    rows: List<List<String>>,
  ): ByteArray {
    val doc = PdfDocument()
    val pageWidth = 595
    val pageHeight = 842
    val margin = 32f
    val contentWidth = (pageWidth - margin * 2).toInt()

    val titlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
      color = Color.parseColor("#1A1917")
      textSize = 18f
      isFakeBoldText = true
    }
    val subPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
      color = Color.parseColor("#6B665D")
      textSize = 11f
    }
    val bodyPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
      color = Color.parseColor("#1A1917")
      textSize = 10f
    }
    val headerBgPaint = Paint().apply {
      color = Color.parseColor("#1A1917")
      style = Paint.Style.FILL
    }
    val headerTextPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
      color = Color.WHITE
      textSize = 10f
      isFakeBoldText = true
    }
    val rowAltPaint = Paint().apply {
      color = Color.parseColor("#FAF8F4")
      style = Paint.Style.FILL
    }
    val linePaint = Paint().apply {
      color = Color.parseColor("#B58E44")
      strokeWidth = 1.5f
    }
    val rowDividerPaint = Paint().apply {
      color = Color.parseColor("#E4DFD6")
      strokeWidth = 0.7f
    }

    var pageNumber = 1
    var pageInfo = PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNumber).create()
    var page = doc.startPage(pageInfo)
    var canvas = page.canvas
    var y = margin

    fun startNewPage() {
      doc.finishPage(page)
      pageNumber++
      pageInfo = PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNumber).create()
      page = doc.startPage(pageInfo)
      canvas = page.canvas
      y = margin
    }

    fun buildRtlLayout(text: String, paint: TextPaint, width: Int): StaticLayout =
      StaticLayout.Builder.obtain(text, 0, text.length, paint, width.coerceAtLeast(20))
        .setAlignment(Layout.Alignment.ALIGN_OPPOSITE)
        .setIncludePad(false)
        .build()

    fun drawRtlText(text: String, paint: TextPaint, xLeft: Float, width: Int, startY: Float): Float {
      val layout = buildRtlLayout(text, paint, width)
      canvas.save()
      canvas.translate(xLeft, startY)
      layout.draw(canvas)
      canvas.restore()
      return startY + layout.height
    }

    y = drawRtlText("الديوان العشائري الرقمي — $title", titlePaint, margin, contentWidth, y) + 4f
    y = drawRtlText(subtitle, subPaint, margin, contentWidth, y) + 8f
    canvas.drawLine(margin, y, pageWidth - margin, y, linePaint)
    y += 12f

    summaryLines.forEach { line ->
      val lineLayout = buildRtlLayout(line, bodyPaint, contentWidth)
      if (y + lineLayout.height > pageHeight - margin - 40f) {
        startNewPage()
      }
      canvas.save()
      canvas.translate(margin, y)
      lineLayout.draw(canvas)
      canvas.restore()
      y += lineLayout.height + 4f
    }
    y += 10f

    val colCount = headers.size.coerceAtLeast(1)
    val colWidth = contentWidth / colCount

    fun drawTableHeader() {
      canvas.drawRect(margin, y, pageWidth - margin, y + 24f, headerBgPaint)
      headers.forEachIndexed { idx, h ->
        // Draw right-to-left columns
        val colLeft = pageWidth - margin - (idx + 1) * colWidth
        drawRtlText(h, headerTextPaint, colLeft + 4f, colWidth - 8, y + 6f)
      }
      y += 26f
    }

    if (y > pageHeight - margin - 40f) {
      startNewPage()
    }
    drawTableHeader()

    rows.forEachIndexed { rowIdx, row ->
      val cellLayouts = row.take(colCount).map { cell ->
        buildRtlLayout(cell, bodyPaint, colWidth - 8)
      }
      val maxTextHeight = cellLayouts.maxOfOrNull { it.height } ?: 14
      val rowHeight = maxOf(22f, maxTextHeight + 10f)

      if (y + rowHeight > pageHeight - margin - 12f) {
        startNewPage()
        drawTableHeader()
      }
      if (rowIdx % 2 == 1) {
        canvas.drawRect(margin, y, pageWidth - margin, y + rowHeight, rowAltPaint)
      }
      cellLayouts.forEachIndexed { colIdx, layout ->
        val colLeft = pageWidth - margin - (colIdx + 1) * colWidth
        canvas.save()
        canvas.translate(colLeft + 4f, y + 5f)
        layout.draw(canvas)
        canvas.restore()
      }
      canvas.drawLine(margin, y + rowHeight, pageWidth - margin, y + rowHeight, rowDividerPaint)
      y += rowHeight + 1f
    }

    doc.finishPage(page)
    val out = java.io.ByteArrayOutputStream()
    doc.writeTo(out)
    doc.close()
    return out.toByteArray()
  }

  fun shareBytes(
    context: Context,
    fileName: String,
    mimeType: String,
    bytes: ByteArray,
  ) {
    val exportDir = File(context.cacheDir, "exports").apply { mkdirs() }
    val file = File(exportDir, fileName)
    FileOutputStream(file).use { it.write(bytes) }
    val uri: Uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
    val intent = Intent(Intent.ACTION_SEND).apply {
      type = mimeType
      putExtra(Intent.EXTRA_STREAM, uri)
      addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
    context.startActivity(Intent.createChooser(intent, "تصدير ومشاركة الملف"))
  }

  fun printPdfBytes(
    context: Context,
    jobName: String,
    pdfBytes: ByteArray,
  ) {
    val printManager = context.getSystemService(Context.PRINT_SERVICE) as? PrintManager ?: return
    val adapter = object : PrintDocumentAdapter() {
      override fun onLayout(
        oldAttributes: PrintAttributes?,
        newAttributes: PrintAttributes?,
        cancellationSignal: CancellationSignal?,
        callback: LayoutResultCallback?,
        extras: Bundle?,
      ) {
        if (cancellationSignal?.isCanceled == true) {
          callback?.onLayoutCancelled()
          return
        }
        val info = PrintDocumentInfo.Builder("$jobName.pdf")
          .setContentType(PrintDocumentInfo.CONTENT_TYPE_DOCUMENT)
          .build()
        callback?.onLayoutFinished(info, true)
      }

      override fun onWrite(
        pages: Array<out PageRange>?,
        destination: ParcelFileDescriptor?,
        cancellationSignal: CancellationSignal?,
        callback: WriteResultCallback?,
      ) {
        try {
          FileOutputStream(destination?.fileDescriptor).use { out ->
            out.write(pdfBytes)
          }
          callback?.onWriteFinished(arrayOf(PageRange.ALL_PAGES))
        } catch (e: Exception) {
          callback?.onWriteFailed(e.message)
        }
      }
    }
    printManager.print(jobName, adapter, PrintAttributes.Builder().build())
  }

  fun buildFullBackupJson(
    branches: List<Branch>,
    families: List<Family>,
    members: List<Member>,
    cases: List<DiyahCase>,
    caseMembers: List<CaseMember>,
    payments: List<Payment>,
    tribe: Tribe? = null,
    settings: AppSettings? = null,
    auditLogs: List<AuditLog> = emptyList(),
  ): String {
    val root = JSONObject()
    root.put("version", 2)
    root.put("exportedAtMillis", System.currentTimeMillis())

    if (tribe != null) {
      root.put(
        "tribe",
        JSONObject().apply {
          put("id", tribe.id)
          put("name", tribe.name)
          put("description", tribe.description)
        }
      )
    }

    if (settings != null) {
      root.put(
        "app_settings",
        JSONObject().apply {
          put("id", settings.id)
          put("adultAgeThreshold", settings.adultAgeThreshold)
          put("currencyCode", settings.currencyCode)
          put("privacyPolicyText", settings.privacyPolicyText)
          put("retentionPolicyDays", settings.retentionPolicyDays)
        }
      )
    }

    val branchesArr = JSONArray()
    branches.forEach { b ->
      branchesArr.put(
        JSONObject().apply {
          put("id", b.id)
          put("name", b.name)
          put("notes", b.notes ?: "")
          put("archived", b.archived)
        }
      )
    }
    root.put("branches", branchesArr)

    val familiesArr = JSONArray()
    families.forEach { f ->
      familiesArr.put(
        JSONObject().apply {
          put("id", f.id)
          put("branchId", f.branchId)
          put("name", f.name)
          put("headPhone", f.headPhone ?: "")
          put("notes", f.notes ?: "")
          put("archived", f.archived)
        }
      )
    }
    root.put("families", familiesArr)

    val membersArr = JSONArray()
    members.forEach { m ->
      membersArr.put(
        JSONObject().apply {
          put("id", m.id)
          put("branchId", m.branchId)
          put("familyId", m.familyId)
          put("membershipNumber", m.membershipNumber)
          put("fullName", m.fullLineageName)
          put("fatherName", "-")
          put("grandFatherName", "-")
          put("birthDateMillis", m.birthDateMillis)
          put("primaryPhone", m.primaryPhone)
          put("secondaryPhone", m.secondaryPhone ?: "")
          put("notes", m.notes ?: "")
          put("consentRecorded", m.consentRecorded)
          put("status", m.status)
        }
      )
    }
    root.put("members", membersArr)

    val casesArr = JSONArray()
    cases.forEach { c ->
      casesArr.put(
        JSONObject().apply {
          put("id", c.id)
          put("referenceNumber", c.referenceNumber)
          put("title", c.title)
          put("description", c.description ?: "")
          put("targetAmount", c.targetAmount)
          put("totalSharesAmount", c.totalSharesAmount)
          put("totalCollectedAmount", c.totalCollectedAmount)
          put("includedCount", c.includedCount)
          put("status", c.status)
        }
      )
    }
    root.put("cases", casesArr)

    val cmArr = JSONArray()
    caseMembers.forEach { cm ->
      cmArr.put(
        JSONObject().apply {
          put("id", cm.id)
          put("caseId", cm.caseId)
          put("memberId", cm.memberId)
          put("branchId", cm.branchId)
          put("familyId", cm.familyId)
          put("memberName", cm.memberName)
          put("branchName", cm.branchName)
          put("familyName", cm.familyName)
          put("shareAmount", cm.shareAmount)
          put("paidAmount", cm.paidAmount)
          put("remainingAmount", cm.remainingAmount)
          put("paymentStatus", cm.paymentStatus)
          put("exemptionReason", cm.exemptionReason ?: "")
          put("exemptionApprovedBy", cm.exemptionApprovedBy ?: "")
          put("refusalReason", cm.refusalReason ?: "")
          put("refusalNotes", cm.refusalNotes ?: "")
          put("exclusionReason", cm.exclusionReason ?: "")
          put("addedByUid", cm.addedByUid ?: "")
          put("addedByName", cm.addedByName ?: "")
          put("excludedByUid", cm.excludedByUid ?: "")
          put("excludedByName", cm.excludedByName ?: "")
        }
      )
    }
    root.put("case_members", cmArr)

    val payArr = JSONArray()
    payments.forEach { p ->
      payArr.put(
        JSONObject().apply {
          put("id", p.id)
          put("caseId", p.caseId)
          put("caseMemberId", p.caseMemberId)
          put("memberId", p.memberId)
          put("memberName", p.memberName)
          put("caseTitle", p.caseTitle)
          put("amount", p.amount)
          put("paymentType", p.paymentType)
          put("reversedPaymentId", p.reversedPaymentId ?: "")
          put("paymentDateMillis", p.paymentDateMillis)
          put("receiverName", p.receiverName)
          put("receiptNumber", p.receiptNumber ?: "")
          put("notes", p.notes ?: "")
        }
      )
    }
    root.put("payments", payArr)

    val auditArr = JSONArray()
    auditLogs.forEach { log ->
      auditArr.put(
        JSONObject().apply {
          put("id", log.id)
          put("actorUid", log.actorUid)
          put("actorName", log.actorName)
          put("actionType", log.actionType)
          put("entityType", log.entityType)
          put("entityId", log.entityId)
          put("summary", log.summary)
          put("oldValue", log.oldValue ?: "")
          put("newValue", log.newValue ?: "")
          put("createdAtMillis", log.createdAt?.toDate()?.time ?: 0L)
        }
      )
    }
    root.put("audit_logs", auditArr)

    root.put(
      "integrity",
      JSONObject().apply {
        put("branches", branches.size)
        put("families", families.size)
        put("members", members.size)
        put("cases", cases.size)
        put("caseMembers", caseMembers.size)
        put("payments", payments.size)
        put("auditLogs", auditLogs.size)
      }
    )

    return root.toString(2)
  }
}

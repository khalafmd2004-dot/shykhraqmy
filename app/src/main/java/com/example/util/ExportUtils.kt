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
import com.example.model.Branch
import com.example.model.CaseMember
import com.example.model.DiyahCase
import com.example.model.Family
import com.example.model.Member
import com.example.model.Payment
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
    sb.appendLine("رقم العضوية,الاسم الكامل,اسم الأب,اسم الجد,الفخذ,العائلة,العمر,التصنيف,الهاتف الأساسي,الهاتف البديل,الحالة")
    members.forEach { m ->
      val age = ClanFormatters.calculateAgeYears(m.birthDateMillis)
      val ageLabel = if (age >= adultAgeThreshold) "بالغ" else "غير بالغ"
      val branch = branchesById[m.branchId]?.name ?: "-"
      val family = familiesById[m.familyId]?.name ?: "-"
      sb.appendLine(
        listOf(
          m.membershipNumber,
          m.fullName,
          m.fatherName,
          m.grandFatherName,
          branch,
          family,
          age.toString(),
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
    val sb = StringBuilder("\uFEFF")
    sb.appendLine("القضية,${csvEscape(diyahCase.title)},المرجع,${csvEscape(diyahCase.referenceNumber)}")
    sb.appendLine("المبلغ المستهدف,${diyahCase.targetAmount},إجمالي الحصص,${diyahCase.totalSharesAmount},المحصل,${diyahCase.totalCollectedAmount}")
    sb.appendLine()
    sb.appendLine("الاسم,الفخذ,العائلة,الحصة (د.ع),المدفوع (د.ع),المتبقي (د.ع),الحالة,سبب الإعفاء/الامتناع/الاستبعاد,الجهة المعتمدة")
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
          cm.shareAmount.toString(),
          cm.paidAmount.toString(),
          cm.remainingAmount.toString(),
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
      color = Color.parseColor("#173D30")
      textSize = 18f
      isFakeBoldText = true
    }
    val subPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
      color = Color.parseColor("#5A665E")
      textSize = 11f
    }
    val bodyPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
      color = Color.parseColor("#202923")
      textSize = 10f
    }
    val headerBgPaint = Paint().apply {
      color = Color.parseColor("#173D30")
      style = Paint.Style.FILL
    }
    val headerTextPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
      color = Color.WHITE
      textSize = 10f
      isFakeBoldText = true
    }
    val rowAltPaint = Paint().apply {
      color = Color.parseColor("#F6F7F5")
      style = Paint.Style.FILL
    }
    val linePaint = Paint().apply {
      color = Color.parseColor("#D6B77A")
      strokeWidth = 1.5f
    }

    var pageNumber = 1
    var pageInfo = PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNumber).create()
    var page = doc.startPage(pageInfo)
    var canvas = page.canvas
    var y = margin

    fun drawRtlText(text: String, paint: TextPaint, xLeft: Float, width: Int, startY: Float): Float {
      val layout = StaticLayout.Builder.obtain(text, 0, text.length, paint, width.coerceAtLeast(20))
        .setAlignment(Layout.Alignment.ALIGN_OPPOSITE)
        .setIncludePad(false)
        .build()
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
      y = drawRtlText(line, bodyPaint, margin, contentWidth, y) + 4f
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

    drawTableHeader()

    rows.forEachIndexed { rowIdx, row ->
      if (y > pageHeight - margin - 40f) {
        doc.finishPage(page)
        pageNumber++
        pageInfo = PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNumber).create()
        page = doc.startPage(pageInfo)
        canvas = page.canvas
        y = margin
        drawTableHeader()
      }
      if (rowIdx % 2 == 1) {
        canvas.drawRect(margin, y, pageWidth - margin, y + 22f, rowAltPaint)
      }
      var maxBottom = y + 20f
      row.take(colCount).forEachIndexed { colIdx, cell ->
        val colLeft = pageWidth - margin - (colIdx + 1) * colWidth
        val bottom = drawRtlText(cell, bodyPaint, colLeft + 4f, colWidth - 8, y + 5f)
        if (bottom + 4f > maxBottom) maxBottom = bottom + 4f
      }
      y = maxBottom + 2f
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
  ): String {
    val root = JSONObject()
    root.put("version", 1)
    root.put("exportedAtMillis", System.currentTimeMillis())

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
          put("fullName", m.fullName)
          put("fatherName", m.fatherName)
          put("grandFatherName", m.grandFatherName)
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

    return root.toString(2)
  }
}

package com.example.util

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.core.content.FileProvider
import com.example.data.Grievance
import com.example.data.Meeting
import com.example.data.MeetingRsvp
import com.example.data.School
import com.example.data.TaskAssignment
import com.example.data.TaskSubmission
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class ExportedFileRecord(
    val fileName: String,
    val mimeType: String,
    val formatLabel: String,
    val shareUri: Uri,
    val savedToDownloads: Boolean,
    val rowCount: Int,
    val timestampLabel: String
)

object ReportExporter {

    private val dateTimeFmt = SimpleDateFormat("dd-MM-yyyy HH:mm", Locale.getDefault())
    private val fileStampFmt = SimpleDateFormat("yyyyMMdd_HHmm", Locale.getDefault())

    private fun escapeXml(input: String): String =
        input.replace("&", "&amp;")
            .replace("<", "&lt;")
            .replace(">", "&gt;")
            .replace("\"", "&quot;")
            .replace("'", "&apos;")

    /**
     * Generates a standards-compliant Excel 2003 XML SpreadsheetML (.xls) file with UTF-8 encoding
     * so Tamil & English text render cleanly in Microsoft Excel, Google Sheets, and LibreOffice.
     */
    private fun buildExcelXml(
        sheetName: String,
        title: String,
        headers: List<String>,
        rows: List<List<String>>
    ): ByteArray {
        val sb = StringBuilder()
        sb.append("<?xml version=\"1.0\" encoding=\"UTF-8\"?>\n")
        sb.append("<?mso-application progid=\"Excel.Sheet\"?>\n")
        sb.append("<Workbook xmlns=\"urn:schemas-microsoft-com:office:spreadsheet\"\n")
        sb.append(" xmlns:o=\"urn:schemas-microsoft-com:office:office\"\n")
        sb.append(" xmlns:x=\"urn:schemas-microsoft-com:office:excel\"\n")
        sb.append(" xmlns:ss=\"urn:schemas-microsoft-com:office:spreadsheet\">\n")
        sb.append(" <Styles>\n")
        sb.append("  <Style ss:ID=\"Title\"><Font ss:Bold=\"1\" ss:Size=\"13\" ss:Color=\"#0B5D4B\"/></Style>\n")
        sb.append("  <Style ss:ID=\"Header\"><Font ss:Bold=\"1\" ss:Color=\"#FFFFFF\"/><Interior ss:Color=\"#0B5D4B\" ss:Pattern=\"Solid\"/></Style>\n")
        sb.append("  <Style ss:ID=\"Cell\"><Alignment ss:WrapText=\"1\" ss:Vertical=\"Center\"/></Style>\n")
        sb.append(" </Styles>\n")
        val safeSheet = sheetName.replace(Regex("[\\\\/*?:\\[\\]]"), "").take(30).ifBlank { "Report" }
        sb.append(" <Worksheet ss:Name=\"${escapeXml(safeSheet)}\">\n")
        sb.append("  <Table>\n")
        headers.forEach { _ -> sb.append("   <Column ss:AutoFitWidth=\"1\" ss:Width=\"130\"/>\n") }
        sb.append("   <Row><Cell ss:StyleID=\"Title\"><Data ss:Type=\"String\">${escapeXml(title)}</Data></Cell></Row>\n")
        sb.append("   <Row><Cell><Data ss:Type=\"String\">Generated: ${escapeXml(dateTimeFmt.format(Date()))}</Data></Cell></Row>\n")
        sb.append("   <Row/>\n")
        sb.append("   <Row>")
        headers.forEach { h ->
            sb.append("<Cell ss:StyleID=\"Header\"><Data ss:Type=\"String\">${escapeXml(h)}</Data></Cell>")
        }
        sb.append("</Row>\n")
        rows.forEach { row ->
            sb.append("   <Row>")
            row.forEach { cell ->
                val isNumeric = cell.toLongOrNull() != null && cell.length <= 9 && !cell.startsWith("0")
                val dataType = if (isNumeric) "Number" else "String"
                sb.append("<Cell ss:StyleID=\"Cell\"><Data ss:Type=\"$dataType\">${escapeXml(cell)}</Data></Cell>")
            }
            sb.append("</Row>\n")
        }
        sb.append("  </Table>\n")
        sb.append(" </Worksheet>\n")
        sb.append("</Workbook>\n")
        return sb.toString().toByteArray(Charsets.UTF_8)
    }

    /**
     * Generates a multi-page A4 PDF report using Android PdfDocument.
     */
    private fun buildPdfBytes(
        title: String,
        subtitle: String,
        headers: List<String>,
        rows: List<List<String>>
    ): ByteArray {
        val document = PdfDocument()
        val pageWidth = 842 // A4 Landscape for wide school tables
        val pageHeight = 595
        val margin = 32f
        val usableWidth = pageWidth - margin * 2
        val colCount = headers.size.coerceAtLeast(1)
        val colWidth = usableWidth / colCount

        val headerBgPaint = Paint().apply { color = Color.parseColor("#0B5D4B") }
        val altRowPaint = Paint().apply { color = Color.parseColor("#F3F7F5") }
        val borderPaint = Paint().apply {
            color = Color.parseColor("#CFDAD4")
            strokeWidth = 0.8f
        }
        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#0B5D4B")
            textSize = 16f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        val subPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#42524C")
            textSize = 10f
        }
        val headerTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 9.5f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        val cellPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#18231F")
            textSize = 9f
        }

        val rowsPerPage = 19
        val chunks = if (rows.isEmpty()) listOf(emptyList()) else rows.chunked(rowsPerPage)

        chunks.forEachIndexed { pageIndex, pageRows ->
            val pageInfo = PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageIndex + 1).create()
            val page = document.startPage(pageInfo)
            val canvas = page.canvas

            canvas.drawText("KALVI CONNECT • BEO OFFICE REPORT", margin, 36f, subPaint)
            canvas.drawText(title.take(85), margin, 56f, titlePaint)
            canvas.drawText("$subtitle  |  Generated: ${dateTimeFmt.format(Date())}  |  Page ${pageIndex + 1}/${chunks.size}", margin, 72f, subPaint)

            var y = 88f
            val rowHeight = 23f

            // Header bar
            canvas.drawRect(margin, y, pageWidth - margin, y + rowHeight, headerBgPaint)
            headers.forEachIndexed { cIdx, h ->
                val x = margin + cIdx * colWidth + 4f
                canvas.drawText(h.take(18), x, y + 15f, headerTextPaint)
            }
            y += rowHeight

            if (pageRows.isEmpty()) {
                canvas.drawText("No records available for this selection.", margin + 8f, y + 20f, subPaint)
            } else {
                pageRows.forEachIndexed { rIdx, row ->
                    if (rIdx % 2 == 1) {
                        canvas.drawRect(margin, y, pageWidth - margin, y + rowHeight, altRowPaint)
                    }
                    row.forEachIndexed { cIdx, value ->
                        val x = margin + cIdx * colWidth + 4f
                        val maxChars = (colWidth / 5.4f).toInt().coerceIn(8, 32)
                        val clipped = if (value.length > maxChars) value.take(maxChars - 1) + "…" else value
                        canvas.drawText(clipped, x, y + 15f, cellPaint)
                    }
                    canvas.drawLine(margin, y + rowHeight, pageWidth - margin, y + rowHeight, borderPaint)
                    y += rowHeight
                }
            }
            document.finishPage(page)
        }

        val out = java.io.ByteArrayOutputStream()
        document.writeTo(out)
        document.close()
        return out.toByteArray()
    }

    private fun persistAndBuildRecord(
        context: Context,
        fileName: String,
        mimeType: String,
        formatLabel: String,
        bytes: ByteArray,
        rowCount: Int
    ): ExportedFileRecord {
        // 1. Always write shareable copy to cacheDir/exports for FileProvider
        val exportDir = File(context.cacheDir, "exports").apply { mkdirs() }
        val cacheFile = File(exportDir, fileName)
        FileOutputStream(cacheFile).use { it.write(bytes) }
        val shareUri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            cacheFile
        )

        // 2. Also save directly into public Downloads/KalviConnect via MediaStore (zero permissions on API 29+)
        var savedToDownloads = false
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            try {
                val values = ContentValues().apply {
                    put(MediaStore.Downloads.DISPLAY_NAME, fileName)
                    put(MediaStore.Downloads.MIME_TYPE, mimeType)
                    put(MediaStore.Downloads.RELATIVE_PATH, "${Environment.DIRECTORY_DOWNLOADS}/KalviConnect")
                    put(MediaStore.Downloads.IS_PENDING, 1)
                }
                val resolver = context.contentResolver
                val uri = resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)
                if (uri != null) {
                    resolver.openOutputStream(uri)?.use { it.write(bytes) }
                    values.clear()
                    values.put(MediaStore.Downloads.IS_PENDING, 0)
                    resolver.update(uri, values, null, null)
                    savedToDownloads = true
                }
            } catch (_: Exception) {
                savedToDownloads = false
            }
        }

        return ExportedFileRecord(
            fileName = fileName,
            mimeType = mimeType,
            formatLabel = formatLabel,
            shareUri = shareUri,
            savedToDownloads = savedToDownloads,
            rowCount = rowCount,
            timestampLabel = dateTimeFmt.format(Date())
        )
    }

    fun exportTaskSubmissions(
        context: Context,
        task: TaskAssignment?,
        submissions: List<TaskSubmission>,
        asPdf: Boolean
    ): ExportedFileRecord {
        val taskTitle = task?.title ?: "All Tasks"
        val headers = listOf(
            "S.No", "School Code", "UDISE", "School Name", "Cluster",
            "Teacher", task?.metricLabel?.ifBlank { "Metric 1" } ?: "Metric 1",
            task?.secondaryMetricLabel?.ifBlank { "Metric 2" } ?: "Metric 2",
            "Status", "Remarks", "Submitted At"
        )
        val sorted = submissions.sortedBy { it.createdAt?.seconds ?: 0L }
        val rows = sorted.mapIndexed { idx, s ->
            val ts = s.updatedAt?.toDate() ?: s.createdAt?.toDate()
            listOf(
                (idx + 1).toString(),
                s.schoolCode,
                s.udiseCode,
                s.schoolName,
                s.clusterName,
                s.teacherName,
                s.metricValue.toString(),
                s.secondaryMetricValue.toString(),
                s.status,
                s.reportSummary,
                ts?.let { dateTimeFmt.format(it) } ?: "-"
            )
        }
        val stamp = fileStampFmt.format(Date())
        return if (asPdf) {
            val bytes = buildPdfBytes(
                title = "Submitted Reports: $taskTitle",
                subtitle = "Total Submitted Schools: ${rows.size}",
                headers = headers,
                rows = rows
            )
            persistAndBuildRecord(
                context, "Kalvi_Submissions_$stamp.pdf", "application/pdf", "PDF", bytes, rows.size
            )
        } else {
            val bytes = buildExcelXml(
                sheetName = "Submissions",
                title = "Kalvi Connect - Submitted Reports ($taskTitle)",
                headers = headers,
                rows = rows
            )
            persistAndBuildRecord(
                context, "Kalvi_Submissions_$stamp.xls", "application/vnd.ms-excel", "XLS", bytes, rows.size
            )
        }
    }

    fun exportPendingSchools(
        context: Context,
        task: TaskAssignment?,
        pendingSchools: List<School>,
        asPdf: Boolean
    ): ExportedFileRecord {
        val taskTitle = task?.title ?: "Active Task"
        val headers = listOf("S.No", "School Code", "UDISE", "School Name", "Tamil Name", "Cluster", "Type", "Headmaster", "Status")
        val rows = pendingSchools.mapIndexed { idx, sc ->
            listOf(
                (idx + 1).toString(),
                sc.schoolCode,
                sc.udiseCode,
                sc.schoolName,
                sc.schoolNameTa,
                sc.clusterName,
                sc.schoolType,
                sc.headmasterName,
                "NOT SUBMITTED"
            )
        }
        val stamp = fileStampFmt.format(Date())
        return if (asPdf) {
            val bytes = buildPdfBytes(
                title = "Non-Submitted (Pending) Schools: $taskTitle",
                subtitle = "Pending Schools Count: ${rows.size}",
                headers = headers,
                rows = rows
            )
            persistAndBuildRecord(
                context, "Kalvi_PendingSchools_$stamp.pdf", "application/pdf", "PDF", bytes, rows.size
            )
        } else {
            val bytes = buildExcelXml(
                sheetName = "PendingSchools",
                title = "Kalvi Connect - Non-Submitted Schools ($taskTitle)",
                headers = headers,
                rows = rows
            )
            persistAndBuildRecord(
                context, "Kalvi_PendingSchools_$stamp.xls", "application/vnd.ms-excel", "XLS", bytes, rows.size
            )
        }
    }

    fun exportMasterSchoolCompliance(
        context: Context,
        schools: List<School>,
        submissions: List<TaskSubmission>,
        totalTasks: Int,
        asPdf: Boolean
    ): ExportedFileRecord {
        val headers = listOf("S.No", "Code", "UDISE", "School Name", "Cluster", "Type", "Headmaster", "Submitted Tasks", "Compliance %")
        val subsBySchool = submissions.groupBy { it.schoolCode }
        val denom = totalTasks.coerceAtLeast(1)
        val rows = schools.mapIndexed { idx, sc ->
            val count = subsBySchool[sc.schoolCode]?.map { it.taskId }?.distinct()?.size ?: 0
            val pct = ((count * 100) / denom).coerceAtMost(100)
            listOf(
                (idx + 1).toString(),
                sc.schoolCode,
                sc.udiseCode,
                sc.schoolName,
                sc.clusterName,
                sc.schoolType,
                sc.headmasterName,
                "$count / $totalTasks",
                "$pct%"
            )
        }
        val stamp = fileStampFmt.format(Date())
        return if (asPdf) {
            val bytes = buildPdfBytes(
                title = "100-School Master Compliance Register",
                subtitle = "Total Schools: ${schools.size} • Total Tasks: $totalTasks",
                headers = headers,
                rows = rows
            )
            persistAndBuildRecord(
                context, "Kalvi_100Schools_Compliance_$stamp.pdf", "application/pdf", "PDF", bytes, rows.size
            )
        } else {
            val bytes = buildExcelXml(
                sheetName = "100Schools",
                title = "Kalvi Connect - 100 Schools Compliance Sheet",
                headers = headers,
                rows = rows
            )
            persistAndBuildRecord(
                context, "Kalvi_100Schools_Compliance_$stamp.xls", "application/vnd.ms-excel", "XLS", bytes, rows.size
            )
        }
    }

    fun exportGrievances(
        context: Context,
        grievances: List<Grievance>,
        asPdf: Boolean
    ): ExportedFileRecord {
        val headers = listOf("S.No", "School Code", "School Name", "Teacher", "Category", "Priority", "Subject", "Status", "BEO Response", "Date")
        val rows = grievances.mapIndexed { idx, g ->
            listOf(
                (idx + 1).toString(),
                g.schoolCode,
                g.schoolName,
                g.teacherName,
                g.category,
                g.priority,
                g.subject,
                g.status,
                g.beoResponse ?: "-",
                g.createdAt?.toDate()?.let { dateTimeFmt.format(it) } ?: "-"
            )
        }
        val stamp = fileStampFmt.format(Date())
        return if (asPdf) {
            val bytes = buildPdfBytes(
                title = "Teacher Grievances Register",
                subtitle = "Total Grievances: ${rows.size}",
                headers = headers,
                rows = rows
            )
            persistAndBuildRecord(
                context, "Kalvi_Grievances_$stamp.pdf", "application/pdf", "PDF", bytes, rows.size
            )
        } else {
            val bytes = buildExcelXml(
                sheetName = "Grievances",
                title = "Kalvi Connect - Teacher Grievances Register",
                headers = headers,
                rows = rows
            )
            persistAndBuildRecord(
                context, "Kalvi_Grievances_$stamp.xls", "application/vnd.ms-excel", "XLS", bytes, rows.size
            )
        }
    }

    fun exportMeetingsAttendance(
        context: Context,
        meetings: List<Meeting>,
        rsvps: List<MeetingRsvp>,
        asPdf: Boolean
    ): ExportedFileRecord {
        val meetingMap = meetings.associateBy { it.id }
        val headers = listOf("S.No", "Meeting Title", "Type", "Date & Time", "Venue", "School Code", "School Name", "Teacher", "Status")
        val rows = rsvps.mapIndexed { idx, r ->
            val m = meetingMap[r.meetingId]
            listOf(
                (idx + 1).toString(),
                m?.title ?: r.meetingId,
                m?.meetingType ?: "MEETING",
                "${m?.dateText ?: ""} ${m?.timeText ?: ""}".trim(),
                m?.venue ?: "-",
                r.schoolCode,
                r.schoolName,
                r.teacherName,
                r.attendanceStatus
            )
        }
        val stamp = fileStampFmt.format(Date())
        return if (asPdf) {
            val bytes = buildPdfBytes(
                title = "Meetings & Training Attendance",
                subtitle = "Confirmed / Attended Records: ${rows.size}",
                headers = headers,
                rows = rows
            )
            persistAndBuildRecord(
                context, "Kalvi_Meetings_$stamp.pdf", "application/pdf", "PDF", bytes, rows.size
            )
        } else {
            val bytes = buildExcelXml(
                sheetName = "Meetings",
                title = "Kalvi Connect - Meetings & Training Attendance",
                headers = headers,
                rows = rows
            )
            persistAndBuildRecord(
                context, "Kalvi_Meetings_$stamp.xls", "application/vnd.ms-excel", "XLS", bytes, rows.size
            )
        }
    }

    fun shareExportedFile(context: Context, record: ExportedFileRecord) {
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = record.mimeType
            putExtra(Intent.EXTRA_STREAM, record.shareUri)
            putExtra(Intent.EXTRA_SUBJECT, record.fileName)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, "Share ${record.fileName}"))
    }
}

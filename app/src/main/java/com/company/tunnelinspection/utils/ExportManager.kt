package com.company.tunnelinspection.utils

import android.content.Context
import android.content.Intent
import android.content.SharedPreferences
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.pdf.PdfDocument
import android.net.Uri
import android.provider.DocumentsContract
import androidx.core.content.FileProvider
import com.company.tunnelinspection.database.*
import org.apache.poi.ss.usermodel.*
import org.apache.poi.xssf.usermodel.XSSFWorkbook
import java.io.*
import java.text.SimpleDateFormat
import java.util.*

class ExportManager(private val context: Context) {

    companion object {
        private const val PREFS_NAME = "export_prefs"
        private const val KEY_DIR = "export_dir"
        private const val KEY_TREE_URI = "export_tree_uri"
        private const val FILE_PROVIDER_AUTHORITY = "com.company.tunnelinspection.fileprovider"

        const val MIME_XLSX = "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"
        const val MIME_PDF = "application/pdf"
        const val MIME_CSV = "text/csv"
    }

    private val prefs: SharedPreferences =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    // 默认导出目录：App 私有外部存储，Android 11+ 也能直接写，无需额外权限
    private var exportDir: File = File(
        prefs.getString(KEY_DIR, null)
            ?: (context.getExternalFilesDir(null) ?: context.filesDir).absolutePath
    )

    // 若用户用系统文件夹选择器(SAF)选了目录，则优先用 treeUri（可写到任意公共目录）
    private var treeUri: Uri? = prefs.getString(KEY_TREE_URI, null)?.let { Uri.parse(it) }

    // 最近一次写入的 Uri（SAF 模式下用于分享）
    private var lastWrittenUri: Uri? = null

    /** 当前导出位置的文字描述，给用户看（默认不含文件名） */
    fun getExportLocationDescription(fileName: String? = null): String {
        val base = if (treeUri != null) {
            "已选文件夹: ${readableTree(treeUri!!)}"
        } else {
            "默认目录: ${exportDir.absolutePath}"
        }
        return if (fileName != null) "$base/$fileName" else base
    }

    /** 把 SAF treeUri 转成人类可读的路径文字，如 "Download/巡检导出" 或 "内部存储" */
    private fun readableTree(tree: Uri): String {
        return try {
            val docId = DocumentsContract.getTreeDocumentId(tree)
            // docId 形如 "primary:Download/foo" 或 "home:..." 或 "primary:"（根）
            val seg = docId.substringAfter(":", missingDelimiterValue = "")
            if (seg.isEmpty()) "内部存储" else seg
        } catch (e: Exception) {
            tree.toString()
        }
    }

    /** 以本地目录方式设置导出位置（持久化） */
    fun setExportDirectory(dir: File) {
        exportDir = dir
        treeUri = null
        lastWrittenUri = null
        prefs.edit()
            .putString(KEY_DIR, dir.absolutePath)
            .remove(KEY_TREE_URI)
            .apply()
    }

    /** 以 SAF treeUri 方式设置导出位置（持久化读写权限） */
    fun setExportTreeUri(uri: Uri) {
        try {
            context.contentResolver.takePersistableUriPermission(
                uri,
                Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
            )
        } catch (e: Exception) {
            // 部分机型/Uri 不支持持久化，忽略即可（本次会话仍可用）
        }
        treeUri = uri
        lastWrittenUri = null
        prefs.edit()
            .putString(KEY_TREE_URI, uri.toString())
            .remove(KEY_DIR)
            .apply()
    }

    /**
     * 按当前导出位置打开一个输出流：
     * - SAF 模式：在所选目录下 createDocument 并返回输出流
     * - 本地模式：在 exportDir 下用 FileOutputStream
     */
    private fun openOutput(fileName: String, mimeType: String): OutputStream {
        val tree = treeUri
        if (tree != null) {
            val cr = context.contentResolver
            // 关键：把 treeUri 解析成它根目录对应的 document Uri，
            // 再作为 createDocument 的 parent，文件才会写到用户选中的“确切目录”。
            // 直接用 treeUri 当 parent 在部分 provider（如 Downloads/公共目录）会写偏或失败。
            val parentDoc = try {
                DocumentsContract.buildDocumentUriUsingTree(
                    tree,
                    DocumentsContract.getTreeDocumentId(tree)
                )
            } catch (e: Exception) {
                tree
            }
            val docUri = DocumentsContract.createDocument(cr, parentDoc, mimeType, fileName)
                ?: throw IOException("无法在所选文件夹创建文件: $fileName（可能无写入权限，请重选文件夹并允许）")
            lastWrittenUri = docUri
            return cr.openOutputStream(docUri)
                ?: throw IOException("无法打开输出流: $fileName")
        }
        if (!exportDir.exists()) exportDir.mkdirs()
        lastWrittenUri = null
        return FileOutputStream(File(exportDir, fileName))
    }

    /** 取得用于分享/打开的 Uri（SAF 模式用 doc uri，本地模式用 FileProvider） */
    fun getShareUri(fileName: String): Uri {
        val tree = treeUri
        if (tree != null && lastWrittenUri != null) {
            return lastWrittenUri!!
        }
        return FileProvider.getUriForFile(
            context,
            FILE_PROVIDER_AUTHORITY,
            File(exportDir, fileName)
        )
    }

    /** 判断最近一次导出文件是否存在（分享前用） */
    fun outputFileExists(fileName: String): Boolean {
        return if (treeUri != null) lastWrittenUri != null
        else File(exportDir, fileName).exists()
    }

    /**
     * 手动估算列宽，替代 POI 的 autoSizeColumn。
     * 注意：autoSizeColumn 内部依赖 java.awt.font.FontRenderContext，Android 运行时没有 AWT，
     * 调用会抛 NoClassDefFoundError 导致崩溃，所以坚决不能调用。
     */
    private fun autoSizeColumnsSafe(sheet: Sheet, columnCount: Int) {
        for (col in 0 until columnCount) {
            var maxLen = 0
            for (r in 0..sheet.lastRowNum) {
                val row = sheet.getRow(r) ?: continue
                val cell = row.getCell(col) ?: continue
                val len = cell.toString().length
                if (len > maxLen) maxLen = len
            }
            // 宽度单位 = 1/256 字符宽；+2 留边距；上限 60 字符；下限 2000
            val width = ((minOf(maxLen, 60) + 2) * 256).coerceAtLeast(2000)
            sheet.setColumnWidth(col, width)
        }
    }

    private fun readPhotoBytes(path: String): ByteArray? {
        return try {
            val clean = if (path.startsWith("file://")) path.removePrefix("file://") else path
            val file = File(clean)
            if (file.exists()) {
                file.readBytes()
            } else {
                val uri = Uri.parse(clean)
                if (uri.scheme == "content") {
                    context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
                } else {
                    null
                }
            }
        } catch (e: Exception) {
            null
        }
    }

    fun exportToExcel(
        records: List<InspectionRecord>,
        fileName: String = "巡检记录.xlsx",
        includePhotos: Boolean = false
    ) {
        val workbook = XSSFWorkbook()
        val sheet = workbook.createSheet("管廊巡检记录")

        // 原始数据列（不含照片列）
        val dataHeaders = listOf(
            "ID", "巡检员", "巡检时间", "管廊分区", "结构状态",
            "设备状态", "管线状态", "温度", "湿度",
            "异常描述", "严重程度", "照片数量", "备注"
        )
        // 若包含照片：按“最大照片数”动态追加 照片1/照片2/... 列，照片横向排布在同一行
        val maxPhotos = if (includePhotos) records.maxOfOrNull { it.photos.size } ?: 0 else 0
        val headers = if (maxPhotos > 0) {
            dataHeaders + (1..maxPhotos).map { "照片$it" }
        } else {
            dataHeaders
        }
        val dataColCount = dataHeaders.size

        val headerRow = sheet.createRow(0)
        headers.forEachIndexed { index, header ->
            val cell = headerRow.createCell(index)
            cell.setCellValue(header)
            val headerStyle = workbook.createCellStyle()
            headerStyle.setFillForegroundColor(IndexedColors.LIGHT_BLUE.index)
            headerStyle.setFillPattern(FillPatternType.SOLID_FOREGROUND)
            cell.cellStyle = headerStyle
        }

        records.forEachIndexed { rowIndex, record ->
            val row = sheet.createRow(rowIndex + 1)
            row.createCell(0).setCellValue(record.id.toString())
            row.createCell(1).setCellValue(record.userId)
            row.createCell(2).setCellValue(
                SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault()).format(record.inspectionTime)
            )
            row.createCell(3).setCellValue(record.tunnelSection)
            row.createCell(4).setCellValue(record.structureStatus)
            row.createCell(5).setCellValue(record.equipmentStatus)
            row.createCell(6).setCellValue(record.pipelineStatus)
            row.createCell(7).setCellValue(record.temperature?.toString() ?: "")
            row.createCell(8).setCellValue(record.humidity?.toString() ?: "")
            row.createCell(9).setCellValue(record.abnormalDescription ?: "")
            row.createCell(10).setCellValue(record.abnormalSeverity.toString())
            row.createCell(11).setCellValue(record.photos.size.toString())
            row.createCell(12).setCellValue(record.note ?: "")
        }

        // 列宽：数据列按内容估算（不碰 AWT）；照片列固定宽度
        autoSizeColumnsSafe(sheet, dataColCount)
        for (i in 0 until maxPhotos) {
            sheet.setColumnWidth(dataColCount + i, 18 * 256)
        }

        // 把照片插进对应单元格（XSSF 绘图层，不依赖 AWT，不会像 autoSizeColumn 那样崩）
        if (maxPhotos > 0) {
            val drawing = sheet.createDrawingPatriarch()
            // 每张缩略图固定约 96×72 像素（EMU = 像素 × 9525），确保稳定可见、不依赖单元格尺寸
            val thumbW = 96 * 9525
            val thumbH = 72 * 9525
            records.forEachIndexed { rowIndex, record ->
                record.photos.forEachIndexed label@{ i, path ->
                    val bytes = readPhotoBytes(path) ?: return@label
                    val picType = if (path.endsWith(".png", true))
                        XSSFWorkbook.PICTURE_TYPE_PNG else XSSFWorkbook.PICTURE_TYPE_JPEG
                    val picIdx = workbook.addPicture(bytes, picType)
                    val col = dataColCount + i
                    val rowPos = rowIndex + 1
                    // 锚点落在当前单元格内：左上角(0,0)，右下角在单元格内 (thumbW, thumbH)，固定尺寸稳定可见
                    val anchor = drawing.createAnchor(0, 0, thumbW, thumbH, col, rowPos, col, rowPos)
                    anchor.anchorType = ClientAnchor.AnchorType.MOVE_AND_RESIZE
                    drawing.createPicture(anchor, picIdx)
                    // 行高留出缩略图空间（约 76pt）
                    sheet.getRow(rowPos)?.height = (76 * 20).toShort()
                }
            }
        }

        openOutput(fileName, MIME_XLSX).use { fos -> workbook.write(fos) }
        workbook.close()
    }

    fun exportToPDF(
        records: List<InspectionRecord>,
        fileName: String = "巡检报告.pdf",
        includePhotos: Boolean = false
    ) {
        // 用 Android 原生 PdfDocument 生成“真正的” PDF（带 %PDF 头、可被阅读器打开），
        // 而不是把纯文本写成 .pdf 后缀（那样任何阅读器都会报“格式错误/无法打开”）。
        val pdf = PdfDocument()
        val pageWidth = 595   // A4 @ 72dpi
        val pageHeight = 842
        val left = 40f
        val lineHeight = 18f
        val bottomMargin = 60f
        val photoMaxH = 300f  // 单张照片最大显示高度(pt)
        val photoGap = 8f

        val titlePaint = Paint().apply {
            textSize = 16f
            color = Color.BLACK
            isFakeBoldText = true
            isAntiAlias = true
        }
        val textPaint = Paint().apply {
            textSize = 11f
            color = Color.BLACK
            isAntiAlias = true
        }
        val captionPaint = Paint().apply {
            textSize = 10f
            color = Color.GRAY
            isAntiAlias = true
        }

        var pageNumber = 1
        var pageInfo = PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNumber).create()
        var page = pdf.startPage(pageInfo)
        var canvas = page.canvas
        var y = 50f

        fun ensureSpace(needed: Float) {
            if (y + needed > pageHeight - bottomMargin) {
                pdf.finishPage(page)
                pageNumber++
                pageInfo = PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNumber).create()
                page = pdf.startPage(pageInfo)
                canvas = page.canvas
                y = 50f
            }
        }

        // 把一张照片绘制到 PDF 当前位置（解码时已按内存安全缩放）
        fun drawPhoto(path: String, indexLabel: String) {
            val bmp = decodePhoto(path) ?: return
            val availW = pageWidth - 2 * left
            var drawW = availW
            var drawH = (bmp.height * (availW / bmp.width.toFloat())).coerceAtMost(photoMaxH)
            val needNow = drawH + photoGap + captionPaint.textSize
            // 当前页放不下就等比压到能放下（最小 0.2 避免过碎），仍放不下则翻页
            if (y + needNow > pageHeight - bottomMargin) {
                val fit = ((pageHeight - bottomMargin - y - photoGap - captionPaint.textSize) / drawH)
                    .coerceIn(0.2f, 1f)
                drawH *= fit
                drawW *= fit
            }
            ensureSpace(drawH + photoGap + captionPaint.textSize)
            canvas.drawBitmap(bmp, null, RectF(left, y, left + drawW, y + drawH), null)
            y += drawH + 4f
            canvas.drawText(indexLabel, left, y, captionPaint)
            y += captionPaint.textSize + photoGap
            bmp.recycle()
        }

        canvas.drawText("管廊巡检报告", left, y, titlePaint)
        y += 28f
        canvas.drawText(
            "生成时间: ${SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault()).format(Date())}",
            left, y, textPaint
        )
        y += lineHeight + 6f

        if (records.isEmpty()) {
            canvas.drawText("（无巡检记录）", left, y, textPaint)
            y += lineHeight
        } else {
            records.forEach { record ->
                val lines = listOf(
                    "巡检ID: ${record.id}",
                    "巡检员: ${record.userId}",
                    "巡检时间: ${SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault()).format(record.inspectionTime)}",
                    "管廊分区: ${record.tunnelSection}",
                    "结构状态: ${record.structureStatus}",
                    "设备状态: ${record.equipmentStatus}",
                    "管线状态: ${record.pipelineStatus}",
                    "温度: ${record.temperature?.toString() ?: "未记录"}",
                    "湿度: ${record.humidity?.toString() ?: "未记录"}",
                    "气体检测: ${if (record.hasGasDetection) "${record.gasType} - ${record.gasValue}" else "未检测"}",
                    "异常描述: ${record.abnormalDescription ?: "无异常"}",
                    "严重程度: ${record.abnormalSeverity}",
                    "照片数量: ${record.photos.size} 张",
                    "备注: ${record.note ?: "无备注"}",
                    "------------------------"
                )
                lines.forEach { line ->
                    ensureSpace(lineHeight)
                    canvas.drawText(line, left, y, textPaint)
                    y += lineHeight
                }
                // 照片附件
                if (includePhotos && record.photos.isNotEmpty()) {
                    ensureSpace(lineHeight)
                    canvas.drawText("照片附件:", left, y, textPaint)
                    y += lineHeight
                    record.photos.forEachIndexed { i, p ->
                        drawPhoto(p, "  (${i + 1}/${record.photos.size})")
                    }
                }
                y += 8f
            }
        }

        pdf.finishPage(page)

        val buf = ByteArrayOutputStream()
        pdf.writeTo(buf)
        pdf.close()

        openOutput(fileName, MIME_PDF).use { it.write(buf.toByteArray()) }
    }

    /** 内存安全地把照片解码成 Bitmap：先读 bounds，再按最大边长缩放，避免 OOM */
    private fun decodePhoto(path: String): Bitmap? {
        return try {
            val bytes = readPhotoBytes(path) ?: return null
            val opts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size, opts)
            opts.inSampleSize = computeSampleSize(opts.outWidth, opts.outHeight, 1024)
            opts.inJustDecodeBounds = false
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size, opts)
        } catch (e: Exception) {
            null
        }
    }

    /** 计算 inSampleSize，使解码后最长边不超过 maxDim（2 的幂，向下取整） */
    private fun computeSampleSize(w: Int, h: Int, maxDim: Int): Int {
        if (w <= 0 || h <= 0) return 1
        var sample = 1
        val larger = maxOf(w, h)
        while (larger / (sample + 1) > maxDim) sample++
        return sample
    }

    fun exportToCSV(records: List<InspectionRecord>, fileName: String = "巡检数据.csv") {
        val csvContent = StringBuilder()
        csvContent.append("ID,巡检员,巡检时间,管廊分区,结构状态,设备状态,管线状态,温度,湿度,异常描述,严重程度,照片数量,备注\n")

        records.forEach { record ->
            csvContent.append("${record.id},${record.userId},${SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault()).format(record.inspectionTime)},${record.tunnelSection},${record.structureStatus},${record.equipmentStatus},${record.pipelineStatus},${record.temperature ?: ""},${record.humidity ?: ""},${record.abnormalDescription ?: ""},${record.abnormalSeverity},${record.photos.size},${record.note ?: ""}\n")
        }

        openOutput(fileName, MIME_CSV).use { os ->
            os.write(csvContent.toString().toByteArray(Charsets.UTF_8))
        }
    }

    fun exportStatistics(records: List<InspectionRecord>, fileName: String = "巡检统计.xlsx") {
        val workbook = XSSFWorkbook()
        val sheet = workbook.createSheet("巡检统计")

        val titleRow = sheet.createRow(0)
        titleRow.createCell(0).setCellValue("管廊巡检统计分析")

        val statsRow1 = sheet.createRow(1)
        statsRow1.createCell(0).setCellValue("总巡检次数")
        statsRow1.createCell(1).setCellValue(records.size.toString())

        val statsRow2 = sheet.createRow(2)
        statsRow2.createCell(0).setCellValue("异常巡检次数")
        statsRow2.createCell(1).setCellValue(
            records.count { it.abnormalSeverity != Severity.NORMAL }.toDouble().toString()
        )

        val severityStatsRow = sheet.createRow(3)
        severityStatsRow.createCell(0).setCellValue("严重程度分布")

        val severityCounts = records.groupBy { it.abnormalSeverity }.mapValues { it.value.size }
        var rowIndex = 4
        severityCounts.forEach { (severity, count) ->
            val row = sheet.createRow(rowIndex++)
            row.createCell(0).setCellValue(severity.toString())
            row.createCell(1).setCellValue(count.toDouble().toString())
        }

        var sectionRowIndex = rowIndex + 1
        val sectionStatsRow = sheet.createRow(sectionRowIndex++)
        sectionStatsRow.createCell(0).setCellValue("管廊分区分布")

        val sectionCounts = records.groupBy { it.tunnelSection }.mapValues { it.value.size }
        sectionCounts.forEach { (section, count) ->
            val row = sheet.createRow(sectionRowIndex++)
            row.createCell(0).setCellValue(section)
            row.createCell(1).setCellValue(count.toDouble().toString())
        }

        autoSizeColumnsSafe(sheet, 2)

        openOutput(fileName, MIME_XLSX).use { fos -> workbook.write(fos) }
        workbook.close()
    }
}

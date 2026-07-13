package com.company.tunnelinspection

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.view.View
import android.widget.*
import androidx.appcompat.app.AppCompatActivity
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.FileProvider
import androidx.lifecycle.lifecycleScope
import com.company.tunnelinspection.database.*
import com.company.tunnelinspection.utils.ExportManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.*

class ExportActivity : AppCompatActivity() {
    
    private lateinit var db: AppDatabase
    private lateinit var exportManager: ExportManager
    
    private lateinit var exportTypeSpinner: Spinner
    private lateinit var startDateEdit: EditText
    private lateinit var endDateEdit: EditText
    private lateinit var sectionSpinner: Spinner
    private lateinit var exportButton: Button
    private lateinit var progressBar: ProgressBar
        private lateinit var exportPathEdit: EditText
        private lateinit var pickFolderButton: Button
        private lateinit var includePhotosCheckbox: CheckBox

    // SAF 文件夹选择器返回：改用 Activity Result API（替代已弃用的 startActivityForResult/onActivityResult）
    private val folderPickerLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == RESULT_OK) {
            val uri = result.data?.data
            if (uri != null) {
                exportManager.setExportTreeUri(uri)
                exportPathEdit.setText(exportManager.getExportLocationDescription())
                showToast("已设置导出文件夹")
            } else {
                showToast("未选择文件夹")
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_export)
        
        db = AppDatabase.getDatabase(this)
        exportManager = ExportManager(this)
        
        initializeViews()
        setupListeners()
        setupSpinners()
    }
    
    private fun initializeViews() {
        exportTypeSpinner = findViewById(R.id.exportTypeSpinner)
        startDateEdit = findViewById(R.id.startDateEdit)
        endDateEdit = findViewById(R.id.endDateEdit)
        sectionSpinner = findViewById(R.id.sectionSpinner)
        exportButton = findViewById(R.id.exportButton)
        progressBar = findViewById(R.id.progressBar)
        exportPathEdit = findViewById(R.id.exportPathEdit)
        pickFolderButton = findViewById(R.id.pickFolderButton)
        includePhotosCheckbox = findViewById(R.id.includePhotosCheckbox)
        includePhotosCheckbox.isChecked = true // 巡检导出默认带现场照片
        // 显示当前导出位置
        exportPathEdit.setText(exportManager.getExportLocationDescription())
        
        // 设置默认日期
        val dateFormat = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
        startDateEdit.setText(dateFormat.format(Date(System.currentTimeMillis() - 30L * 24 * 60 * 60 * 1000)))
        endDateEdit.setText(dateFormat.format(Date()))
    }
    
    private fun setupSpinners() {
        // 导出类型
        val exportTypes = arrayOf("Excel格式", "PDF格式", "CSV格式", "统计分析")
        val exportTypeAdapter = ArrayAdapter(this, android.R.layout.simple_spinner_item, exportTypes)
        exportTypeAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
        exportTypeSpinner.adapter = exportTypeAdapter

        // 管廊分区改为读库（不再写死 A-E区）；"全部" 为导出时的虚拟选项，单独前置
        loadSections()
    }

    private fun loadSections() {
        lifecycleScope.launch {
            val names = withContext(Dispatchers.IO) {
                db.sectionDao().getAllSections().map { it.name }
            }
            val options = listOf("全部") + names
            val sectionAdapter = ArrayAdapter(
                this@ExportActivity,
                android.R.layout.simple_spinner_item,
                options
            )
            sectionAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
            sectionSpinner.adapter = sectionAdapter
        }
    }

    private fun setupListeners() {
        exportButton.setOnClickListener {
            exportData()
        }

        pickFolderButton.setOnClickListener {
            // 用系统文件夹选择器(SAF)选任意导出目录，Android 11+ 也能写到公共目录
            val intent = Intent(Intent.ACTION_OPEN_DOCUMENT_TREE)
            intent.addFlags(
                Intent.FLAG_GRANT_READ_URI_PERMISSION
                        or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
            )
            folderPickerLauncher.launch(intent)
        }
    }

    private fun exportData() {
        // 读取界面输入必须在主线程
        val startDate = startDateEdit.text.toString()
        val endDate = endDateEdit.text.toString()
        val section = sectionSpinner.selectedItem?.toString() ?: "全部"
        val exportType = exportTypeSpinner.selectedItem.toString()
        val includePhotos = includePhotosCheckbox.isChecked

        progressBar.visibility = View.VISIBLE
        lifecycleScope.launch(Dispatchers.IO) {
            try {
                val dateFormat = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
                val startDateLong = dateFormat.parse(startDate)!!.time
                // 结束日期默认是今天 yyyy-MM-dd，解析出来是当天 00:00:00；
                // 若直接 BETWEEN，今天白天录入的数据会被排除。这里把结束时间推到当天 23:59:59.999，
                // 确保“今天”的数据也能被查出来（这正是之前 Excel 只有表头、没有内容的原因）。
                val endDateLong = dateFormat.parse(endDate)!!.time + 24L * 60 * 60 * 1000 - 1

                // 查询数据（Room suspend 函数，自动在 IO 调度）
                val rawRecords = if (section == "全部") {
                    db.inspectionDao().getRecordsByDateRange(startDateLong, endDateLong)
                } else {
                    db.inspectionDao().getRecordsBySection(section)
                }
                // 照片的权威来源是独立的 photos 表。导出前用它填充每条记录的 photos 字段，
                // 避免 InspectionRecord.photos（JSON 列）缺失/为空时 Excel/PDF 完全没有图片。
                val records = rawRecords.map { rec ->
                    val paths = db.photoDao().getPhotosByInspection(rec.id).map { it.photoPath }
                    if (paths.isEmpty()) rec else rec.copy(photos = paths)
                }

                // 没有数据就不要生成空文件，明确告诉用户
                if (records.isEmpty()) {
                    withContext(Dispatchers.Main) {
                        exportPathEdit.setText(exportManager.getExportLocationDescription())
                        showToast("查询范围内没有巡检记录，未生成文件")
                        progressBar.visibility = View.GONE
                    }
                    return@launch
                }

                // 导出数据：POI/PDF 生成是重活，已在 IO 线程执行，避免主线程 ANR
                when (exportType) {
                    "Excel格式" -> {
                        exportManager.exportToExcel(
                            records,
                            "巡检记录_${startDate}_${endDate}.xlsx",
                            includePhotos
                        )
                        withContext(Dispatchers.Main) { showToast("Excel导出成功") }
                    }
                    "PDF格式" -> {
                        exportManager.exportToPDF(
                            records,
                            "巡检报告_${startDate}_${endDate}.pdf",
                            includePhotos
                        )
                        withContext(Dispatchers.Main) { showToast("PDF导出成功") }
                    }
                    "CSV格式" -> {
                        exportManager.exportToCSV(records, "巡检数据_${startDate}_${endDate}.csv")
                        withContext(Dispatchers.Main) { showToast("CSV导出成功") }
                    }
                    "统计分析" -> {
                        exportManager.exportStatistics(records, "巡检统计_${startDate}_${endDate}.xlsx")
                        withContext(Dispatchers.Main) { showToast("统计分析导出成功") }
                    }
                }

                // 刷新导出位置显示（含文件名），让用户确认实际保存位置
                val savedFile = when (exportType) {
                    "Excel格式" -> "巡检记录_${startDate}_${endDate}.xlsx"
                    "PDF格式" -> "巡检报告_${startDate}_${endDate}.pdf"
                    "CSV格式" -> "巡检数据_${startDate}_${endDate}.csv"
                    "统计分析" -> "巡检统计_${startDate}_${endDate}.xlsx"
                    else -> null
                }
                withContext(Dispatchers.Main) {
                    if (savedFile != null) {
                        exportPathEdit.setText(exportManager.getExportLocationDescription(savedFile))
                    }
                    // 分享文件（涉及 startActivity，必须在主线程）
                    shareExportFile(exportType, startDate, endDate)
                    progressBar.visibility = View.GONE
                }

            } catch (e: Exception) {
                withContext(Dispatchers.Main) {
                    exportPathEdit.setText(exportManager.getExportLocationDescription())
                    showToast("导出失败: ${e.message}")
                    progressBar.visibility = View.GONE
                }
            }
        }
    }
    
    private fun shareExportFile(exportType: String, startDate: String, endDate: String) {
        val (fileName, mime) = when (exportType) {
            "Excel格式" -> "巡检记录_${startDate}_${endDate}.xlsx" to ExportManager.MIME_XLSX
            "PDF格式" -> "巡检报告_${startDate}_${endDate}.pdf" to ExportManager.MIME_PDF
            "CSV格式" -> "巡检数据_${startDate}_${endDate}.csv" to ExportManager.MIME_CSV
            "统计分析" -> "巡检统计_${startDate}_${endDate}.xlsx" to ExportManager.MIME_XLSX
            else -> "export_file" to "*/*"
        }

        if (!exportManager.outputFileExists(fileName)) {
            showToast("导出文件不存在")
            return
        }

        val uri = exportManager.getShareUri(fileName)
        val shareIntent = Intent(Intent.ACTION_SEND)
        shareIntent.type = mime
        shareIntent.putExtra(Intent.EXTRA_STREAM, uri)
        shareIntent.putExtra(Intent.EXTRA_SUBJECT, fileName)
        shareIntent.putExtra(Intent.EXTRA_TEXT, "管廊巡检数据导出")
        // 授权接收方临时读取（FileProvider / SAF 的 content Uri 都需要）
        shareIntent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)

        try {
            startActivity(Intent.createChooser(shareIntent, "分享导出文件"))
        } catch (e: Exception) {
            showToast("分享失败: ${e.message}")
        }
    }
    
    private fun showToast(message: String) {
        Toast.makeText(this, message, Toast.LENGTH_SHORT).show()
    }
}
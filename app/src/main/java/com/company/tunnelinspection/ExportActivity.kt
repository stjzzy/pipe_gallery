package com.company.tunnelinspection

import android.content.Intent
import android.os.Bundle
import android.widget.*
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.company.tunnelinspection.database.*
import com.company.tunnelinspection.utils.ExportManager
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date

class ExportActivity : AppCompatActivity() {
    
    private lateinit var db: AppDatabase
    private lateinit var exportManager: ExportManager
    
    private lateinit var exportTypeSpinner: Spinner
    private lateinit var startDateEdit: EditText
    private lateinit var endDateEdit: EditText
    private lateinit var sectionSpinner: Spinner
    private lateinit var exportButton: Button
    private lateinit var progressBar: ProgressBar
    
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
        
        // 设置默认日期
        val dateFormat = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
        startDateEdit.setText(dateFormat.format(Date(System.currentTimeMillis() - 30 * 24 * 60 * 60 * 1000)))
        endDateEdit.setText(dateFormat.format(Date()))
    }
    
    private fun setupSpinners() {
        // 导出类型
        val exportTypes = arrayOf("Excel格式", "PDF格式", "CSV格式", "统计分析")
        val exportTypeAdapter = ArrayAdapter(this, android.R.layout.simple_spinner_item, exportTypes)
        exportTypeAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
        exportTypeSpinner.adapter = exportTypeAdapter
        
        // 管廊分区
        val sections = arrayOf("全部", "A区", "B区", "C区", "D区", "E区")
        val sectionAdapter = ArrayAdapter(this, android.R.layout.simple_spinner_item, sections)
        sectionAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
        sectionSpinner.adapter = sectionAdapter
    }
    
    private fun setupListeners() {
        exportButton.setOnClickListener {
            exportData()
        }
    }
    
    private fun exportData() {
        lifecycleScope.launch {
            progressBar.visibility = View.VISIBLE
            
            try {
                // 获取查询条件
                val startDate = startDateEdit.text.toString()
                val endDate = endDateEdit.text.toString()
                val section = sectionSpinner.selectedItem.toString()
                val exportType = exportTypeSpinner.selectedItem.toString()
                
                val dateFormat = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
                val startDateLong = dateFormat.parse(startDate).time
                val endDateLong = dateFormat.parse(endDate).time
                
                // 查询数据
                val records = if (section == "全部") {
                    db.inspectionDao().getRecordsByDateRange(startDateLong, endDateLong)
                } else {
                    db.inspectionDao().getRecordsBySection(section)
                }
                
                // 导出数据
                when (exportType) {
                    "Excel格式" -> {
                        exportManager.exportToExcel(records, "巡检记录_${startDate}_${endDate}.xlsx")
                        showToast("Excel导出成功")
                    }
                    "PDF格式" -> {
                        exportManager.exportToPDF(records, "巡检报告_${startDate}_${endDate}.pdf")
                        showToast("PDF导出成功")
                    }
                    "CSV格式" -> {
                        exportManager.exportToCSV(records, "巡检数据_${startDate}_${endDate}.csv")
                        showToast("CSV导出成功")
                    }
                    "统计分析" -> {
                        exportManager.exportStatistics(records, "巡检统计_${startDate}_${endDate}.xlsx")
                        showToast("统计分析导出成功")
                    }
                }
                
                // 分享文件
                shareExportFile(exportType)
                
            } catch (e: Exception) {
                showToast("导出失败: ${e.message}")
            } finally {
                progressBar.visibility = View.GONE
            }
        }
    }
    
    private fun shareExportFile(exportType: String) {
        val fileName = when (exportType) {
            "Excel格式" -> "巡检记录_${startDateEdit.text}_${endDateEdit.text}.xlsx"
            "PDF格式" -> "巡检报告_${startDateEdit.text}_${endDateEdit.text}.pdf"
            "CSV格式" -> "巡检数据_${startDateEdit.text}_${endDateEdit.text}.csv"
            "统计分析" -> "巡检统计_${startDateEdit.text}_${endDateEdit.text}.xlsx"
            else -> "export_file"
        }
        
        val file = File(getExternalFilesDir(null), fileName)
        if (file.exists()) {
            val shareIntent = Intent(Intent.ACTION_SEND)
            shareIntent.type = "*/*"
            shareIntent.putExtra(Intent.EXTRA_STREAM, Uri.fromFile(file))
            shareIntent.putExtra(Intent.EXTRA_SUBJECT, fileName)
            shareIntent.putExtra(Intent.EXTRA_TEXT, "管廊巡检数据导出")
            
            startActivity(Intent.createChooser(shareIntent, "分享导出文件"))
        } else {
            showToast("导出文件不存在")
        }
    }
    
    private fun showToast(message: String) {
        Toast.makeText(this, message, Toast.LENGTH_SHORT).show()
    }
}
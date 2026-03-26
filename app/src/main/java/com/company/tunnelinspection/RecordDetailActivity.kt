package com.company.tunnelinspection

import android.os.Bundle
import android.widget.Button
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.GlobalScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import com.company.tunnelinspection.database.*

class RecordDetailActivity : AppCompatActivity() {
    
    private lateinit var db: AppDatabase
    private var recordId: Long = -1
    
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_record_detail)
        
        db = AppDatabase.getDatabase(this)
        recordId = intent.getLongExtra("record_id", -1)
        
        loadRecordDetail()
        
        findViewById<Button>(R.id.editButton).setOnClickListener {
            // 跳转到编辑页面
            val intent = Intent(this, InspectionActivity::class.java)
            intent.putExtra("record_id", recordId)
            startActivity(intent)
        }
        
        findViewById<Button>(R.id.exportButton).setOnClickListener {
            // 导出单个记录
            exportRecord()
        }
        
        findViewById<Button>(R.id.deleteButton).setOnClickListener {
            deleteRecord()
        }
    }
    
    private fun loadRecordDetail() {
        GlobalScope.launch(Dispatchers.IO) {
            val record = db.inspectionDao().getRecordById(recordId)
            
            if (record != null) {
                withContext(Dispatchers.Main) {
                    displayRecord(record)
                }
            }
        }
    }
    
    private fun displayRecord(record: InspectionRecord) {
        findViewById<TextView>(R.id.sectionTextView).text = record.tunnelSection
        
        val dateFormat = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault())
        findViewById<TextView>(R.id.dateTextView).text = dateFormat.format(record.inspectionTime)
        
        findViewById<TextView>(R.id.inspectorTextView).text = record.userId
        
        findViewById<TextView>(R.id.structureTextView).text = record.structureStatus
        findViewById<TextView>(R.id.equipmentTextView).text = record.equipmentStatus
        findViewById<TextView>(R.id.pipelineTextView).text = record.pipelineStatus
        
        findViewById<TextView>(R.id.temperatureTextView).text = record.temperature?.toString() ?: "未记录"
        findViewById<TextView>(R.id.humidityTextView).text = record.humidity?.toString() ?: "未记录"
        
        findViewById<TextView>(R.id.gasTextView).text = if (record.hasGasDetection) {
            "${record.gasType}: ${record.gasValue}"
        } else {
            "未检测"
        }
        
        findViewById<TextView>(R.id.descriptionTextView).text = record.abnormalDescription ?: "无异常"
        
        findViewById<TextView>(R.id.severityTextView).text = record.abnormalSeverity.toString()
        findViewById<TextView>(R.id.noteTextView).text = record.note ?: "无备注"
        
        findViewById<TextView>(R.id.photosTextView).text = "${record.photos.size} 张照片"
    }
    
    private fun exportRecord() {
        GlobalScope.launch(Dispatchers.IO) {
            val record = db.inspectionDao().getRecordById(recordId)
            
            if (record != null) {
                withContext(Dispatchers.Main) {
                    // 导出单个记录
                    val exportManager = ExportManager(this)
                    exportManager.exportToPDF(listOf(record), "record_${record.id}.pdf")
                    
                    Toast.makeText(this, "记录导出成功", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }
    
    private fun deleteRecord() {
        AlertDialog.Builder(this)
            .setTitle("确认删除")
            .setMessage("确定要删除这条巡检记录吗？")
            .setPositiveButton("删除") { _, _ ->
                GlobalScope.launch(Dispatchers.IO) {
                    db.inspectionDao().deleteRecord(recordId)
                    
                    withContext(Dispatchers.Main) {
                        Toast.makeText(this, "记录已删除", Toast.LENGTH_SHORT).show()
                        finish()
                    }
                }
            }
            .setNegativeButton("取消", null)
            .show()
    }
}
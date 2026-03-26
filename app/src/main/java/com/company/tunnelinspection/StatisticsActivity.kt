package com.company.tunnelinspection

import android.os.Bundle
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.company.tunnelinspection.database.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date

class StatisticsActivity : AppCompatActivity() {
    
    private lateinit var db: AppDatabase
    private lateinit var totalRecordsTextView: TextView
    private lateinit var abnormalRecordsTextView: TextView
    private lateinit var pendingTasksTextView: TextView
    private lateinit var completedTasksTextView: TextView
    private lateinit var overdueTasksTextView: TextView
    
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_statistics)
        
        db = AppDatabase.getDatabase(this)
        
        totalRecordsTextView = findViewById(R.id.totalRecordsTextView)
        abnormalRecordsTextView = findViewById(R.id.abnormalRecordsTextView)
        pendingTasksTextView = findViewById(R.id.pendingTasksTextView)
        completedTasksTextView = findViewById(R.id.completedTasksTextView)
        overdueTasksTextView = findViewById(R.id.overdueTasksTextView)
        
        loadStatistics()
    }
    
    private fun loadStatistics() {
        lifecycleScope.launch(Dispatchers.IO) {
            val totalRecords = db.inspectionDao().getAllRecords()
            val abnormalRecords = db.inspectionDao().getAbnormalRecords()
            val pendingTasks = db.taskDao().getPendingTasks()
            val completedTasks = db.taskDao().getCompletedTasks()
            val overdueTasks = db.taskDao().getOverdueTasks()
            
            withContext(Dispatchers.Main) {
                totalRecordsTextView.text = "总巡检记录: ${totalRecords.size}"
                abnormalRecordsTextView.text = "异常记录: ${abnormalRecords.size}"
                pendingTasksTextView.text = "待处理任务: ${pendingTasks.size}"
                completedTasksTextView.text = "已完成任务: ${completedTasks.size}"
                overdueTasksTextView.text = "超期任务: ${overdueTasks.size}"
            }
        }
    }
    
    private fun generateStatisticsReport(): String {
        val report = StringBuilder()
        val dateFormat = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault())
        
        lifecycleScope.launch(Dispatchers.IO) {
            val records = db.inspectionDao().getAllRecords()
            val tasks = db.taskDao().getAllTasks()
            
            report.append("管廊巡检统计分析报告\n")
            report.append("生成时间: ${dateFormat.format(Date())}\n\n")
            
            report.append("统计概览\n")
            report.append("===============\n")
            
            val totalRecords = records.size
            val abnormalRecords = records.count { it.abnormalSeverity != Severity.NORMAL }
            val pendingTasks = tasks.count { it.status == TaskStatus.PENDING }
            val completedTasks = tasks.count { it.status == TaskStatus.COMPLETED }
            val overdueTasks = tasks.count { it.status == TaskStatus.OVERDUE }
            
            report.append("总巡检记录: ${totalRecords}\n")
            report.append("异常记录: ${abnormalRecords}\n")
            report.append("异常率: ${abnormalRecords / totalRecords * 100}%\n")
            report.append("待处理任务: ${pendingTasks}\n")
            report.append("已完成任务: ${completedTasks}\n")
            report.append("超期任务: ${overdueTasks}\n\n")
            
            report.append("异常类型分布\n")
            report.append("===============\n")
            
            val severityCounts = records.groupBy { it.abnormalSeverity }.mapValues { it.value.size }
            severityCounts.forEach { (severity, count) ->
                report.append("${severity}: ${count} (${count / totalRecords * 100}%)\n")
            }
            
            report.append("\n")
            
            report.append("巡检员统计\n")
            report.append("===============\n")
            
            val inspectorCounts = records.groupBy { it.userId }.mapValues { it.value.size }
            inspectorCounts.forEach { (inspector, count) ->
                report.append("${inspector}: ${count} 条记录\n")
            }
            
            report.append("\n")
            
            report.append("管廊分区统计\n")
            report.append("===============\n")
            
            val sectionCounts = records.groupBy { it.tunnelSection }.mapValues { it.value.size }
            sectionCounts.forEach { (section, count) ->
                report.append("${section}: ${count} 条记录\n")
            }
        }
        
        return report.toString()
    }
}
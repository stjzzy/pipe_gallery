package com.company.tunnelinspection

import android.content.Intent
import android.os.Bundle
import android.widget.Button
import android.widget.TextView
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.company.tunnelinspection.database.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.*

class StatisticsActivity : AppCompatActivity() {

    private lateinit var db: AppDatabase
    private lateinit var totalRecordsTextView: TextView
    private lateinit var abnormalRecordsTextView: TextView
    private lateinit var pendingTasksTextView: TextView
    private lateinit var completedTasksTextView: TextView
    private lateinit var overdueTasksTextView: TextView
    private lateinit var normalCountTextView: TextView
    private lateinit var minorCountTextView: TextView
    private lateinit var seriousCountTextView: TextView
    private lateinit var criticalCountTextView: TextView
    private lateinit var sectionACountTextView: TextView
    private lateinit var sectionBCountTextView: TextView
    private lateinit var sectionCCountTextView: TextView
    private lateinit var sectionDCountTextView: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_statistics)

        db = AppDatabase.getDatabase(this)

        totalRecordsTextView = findViewById(R.id.totalRecordsTextView)
        abnormalRecordsTextView = findViewById(R.id.abnormalRecordsTextView)
        pendingTasksTextView = findViewById(R.id.pendingTasksTextView)
        completedTasksTextView = findViewById(R.id.completedTasksTextView)
        overdueTasksTextView = findViewById(R.id.overdueTasksTextView)
        normalCountTextView = findViewById(R.id.normalCountTextView)
        minorCountTextView = findViewById(R.id.minorCountTextView)
        seriousCountTextView = findViewById(R.id.seriousCountTextView)
        criticalCountTextView = findViewById(R.id.criticalCountTextView)
        sectionACountTextView = findViewById(R.id.sectionACountTextView)
        sectionBCountTextView = findViewById(R.id.sectionBCountTextView)
        sectionCCountTextView = findViewById(R.id.sectionCCountTextView)
        sectionDCountTextView = findViewById(R.id.sectionDCountTextView)

        findViewById<Button>(R.id.refreshButton).setOnClickListener {
            loadStatistics()
        }

        findViewById<Button>(R.id.exportStatisticsButton).setOnClickListener {
            exportReport()
        }

        loadStatistics()
    }

    private fun loadStatistics() {
        lifecycleScope.launch(Dispatchers.IO) {
            val records = db.inspectionDao().getAllRecords()
            val tasks = db.taskDao().getAllTasks()

            val totalRecords = records.size
            val abnormalRecords = records.count { it.abnormalSeverity != Severity.NORMAL }
            val pendingTasks = tasks.count { it.status == TaskStatus.PENDING }
            val completedTasks = tasks.count { it.status == TaskStatus.COMPLETED }
            val overdueTasks = tasks.count { it.status == TaskStatus.OVERDUE }

            val severityCount = records.groupingBy { it.abnormalSeverity }.eachCount()
            val sectionCount = records.groupingBy { it.tunnelSection }.eachCount()

            withContext(Dispatchers.Main) {
                totalRecordsTextView.text = "总巡检记录: $totalRecords"
                abnormalRecordsTextView.text = "异常记录: $abnormalRecords"
                pendingTasksTextView.text = "待处理任务: $pendingTasks"
                completedTasksTextView.text = "已完成任务: $completedTasks"
                overdueTasksTextView.text = "超期任务: $overdueTasks"

                normalCountTextView.text = "正常记录: ${severityCount[Severity.NORMAL] ?: 0}"
                minorCountTextView.text = "轻微异常: ${severityCount[Severity.MINOR] ?: 0}"
                seriousCountTextView.text = "严重异常: ${severityCount[Severity.SERIOUS] ?: 0}"
                criticalCountTextView.text = "紧急异常: ${severityCount[Severity.CRITICAL] ?: 0}"

                sectionACountTextView.text = "A区记录: ${sectionCount["A区"] ?: 0}"
                sectionBCountTextView.text = "B区记录: ${sectionCount["B区"] ?: 0}"
                sectionCCountTextView.text = "C区记录: ${sectionCount["C区"] ?: 0}"
                sectionDCountTextView.text = "D区记录: ${sectionCount["D区"] ?: 0}"
            }
        }
    }

    private fun exportReport() {
        lifecycleScope.launch(Dispatchers.IO) {
            val report = generateStatisticsReport()
            withContext(Dispatchers.Main) {
                AlertDialog.Builder(this@StatisticsActivity)
                    .setTitle("统计分析报告")
                    .setMessage(report)
                    .setPositiveButton("分享") { _, _ ->
                        val sendIntent = Intent(Intent.ACTION_SEND).apply {
                            type = "text/plain"
                            putExtra(Intent.EXTRA_TITLE, "管廊巡检统计分析报告")
                            putExtra(Intent.EXTRA_TEXT, report)
                        }
                        startActivity(Intent.createChooser(sendIntent, "分享报告"))
                    }
                    .setNegativeButton("关闭", null)
                    .show()
            }
        }
    }

    private suspend fun generateStatisticsReport(): String {
        val report = StringBuilder()
        val dateFormat = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault())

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

        report.append("总巡检记录: $totalRecords\n")
        report.append("异常记录: $abnormalRecords\n")
        report.append("异常率: ${if (totalRecords > 0) abnormalRecords.toDouble() / totalRecords * 100 else 0.0}%\n")
        report.append("待处理任务: $pendingTasks\n")
        report.append("已完成任务: $completedTasks\n")
        report.append("超期任务: $overdueTasks\n\n")

        report.append("异常类型分布\n")
        report.append("===============\n")

        val severityCounts = records.groupBy { it.abnormalSeverity }.mapValues { it.value.size }
        severityCounts.forEach { (severity, count) ->
            report.append("$severity: $count (${if (totalRecords > 0) count.toDouble() / totalRecords * 100 else 0.0}%)\n")
        }

        report.append("\n")

        report.append("巡检员统计\n")
        report.append("===============\n")

        val inspectorCounts = records.groupBy { it.userId }.mapValues { it.value.size }
        inspectorCounts.forEach { (inspector, count) ->
            report.append("$inspector: $count 条记录\n")
        }

        report.append("\n")

        report.append("管廊分区统计\n")
        report.append("===============\n")

        val sectionCounts = records.groupBy { it.tunnelSection }.mapValues { it.value.size }
        sectionCounts.forEach { (section, count) ->
            report.append("$section: $count 条记录\n")
        }

        return report.toString()
    }
}

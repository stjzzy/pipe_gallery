package com.company.tunnelinspection

import android.os.Bundle
import android.widget.Button
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.company.tunnelinspection.database.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.*

class TaskDetailActivity : AppCompatActivity() {
    
    private lateinit var db: AppDatabase
    private var taskId: Long = -1
    private lateinit var startTaskButton: Button
    
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_task_detail)
        
        db = AppDatabase.getDatabase(this)
        taskId = intent.getLongExtra("task_id", -1)
        startTaskButton = findViewById(R.id.startTaskButton)
        
        startTaskButton.setOnClickListener {
            // 开始任务
            startTask()
        }
    }

    override fun onResume() {
        super.onResume()
        // 从巡检返回后刷新，状态与已关联巡检数实时更新
        loadTaskDetail()
    }
    
    private fun loadTaskDetail() {
        lifecycleScope.launch {
            val data = withContext(Dispatchers.IO) {
                val task = db.taskDao().getTaskById(taskId)
                val count = if (task != null) db.inspectionDao().getRecordCountByTask(taskId.toString()) else 0
                task to count
            }
            val (task, count) = data
            if (task != null) {
                displayTask(task, count)
            }
        }
    }
    
    private fun displayTask(task: InspectionTask, linkedRecordCount: Int) {
        findViewById<TextView>(R.id.taskNameTextView).text = task.taskName
        findViewById<TextView>(R.id.sectionTextView).text = "巡检区域：${task.tunnelSection}"
        findViewById<TextView>(R.id.statusTextView).text = "状态：${statusLabel(task.status)}"
        findViewById<TextView>(R.id.priorityTextView).text = "优先级：${task.priority.name}"
        
        val dateFormat = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
        findViewById<TextView>(R.id.startDateTextView).text = "开始：${dateFormat.format(task.startDate)}"
        findViewById<TextView>(R.id.endDateTextView).text = "结束：${task.endDate?.let { dateFormat.format(it) } ?: "进行中"}"
        
        findViewById<TextView>(R.id.typeTextView).text = "类型：${task.inspectionType.name}"
        findViewById<TextView>(R.id.noteTextView).text = "备注：${task.notes ?: "无"}"
        findViewById<TextView>(R.id.linkedRecordsTextView).text = "已关联巡检记录：${linkedRecordCount} 条"

        // 已完成的任务不再允许发起巡检
        if (task.status == TaskStatus.COMPLETED) {
            startTaskButton.isEnabled = false
            startTaskButton.text = "任务已完成"
        } else {
            startTaskButton.isEnabled = true
            startTaskButton.text = "开始巡检"
        }
    }

    private fun statusLabel(status: TaskStatus): String = when (status) {
        TaskStatus.PENDING -> "待处理"
        TaskStatus.IN_PROGRESS -> "进行中"
        TaskStatus.COMPLETED -> "已完成"
        TaskStatus.OVERDUE -> "超期"
    }
    
    private fun startTask() {
        lifecycleScope.launch {
            // 发起巡检前把任务从「待处理」置为「进行中」
            withContext(Dispatchers.IO) { db.taskDao().markInProgress(taskId) }
            // 跳转到巡检页面并关联该任务
            val intent = android.content.Intent(this@TaskDetailActivity, InspectionActivity::class.java)
            intent.putExtra("task_id", taskId)
            startActivity(intent)
        }
    }
}

package com.company.tunnelinspection

import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.company.tunnelinspection.database.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.*

class TaskListActivity : AppCompatActivity() {
    
    private lateinit var db: AppDatabase
    private lateinit var recyclerView: RecyclerView
    private lateinit var adapter: TaskAdapter
    
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_task_list)
        
        db = AppDatabase.getDatabase(this)
        recyclerView = findViewById(R.id.taskListView)
        
        setupRecyclerView()
    }

    override fun onResume() {
        super.onResume()
        // 每次回到列表都刷新，保证从巡检返回后任务状态（进行中/已完成）实时更新
        loadTasks()
    }
    
    private fun setupRecyclerView() {
        recyclerView.layoutManager = LinearLayoutManager(this)
        adapter = TaskAdapter { task ->
            // 点击任务进入详情
            val intent = Intent(this, TaskDetailActivity::class.java)
            intent.putExtra("task_id", task.id)
            startActivity(intent)
        }
        recyclerView.adapter = adapter
    }
    
    private fun loadTasks() {
        // 从数据库加载真实任务（示例任务已由 TunnelInspectionApp 首启落库）
        lifecycleScope.launch {
            val tasks = withContext(Dispatchers.IO) { db.taskDao().getAllTasks() }
            adapter.setTasks(tasks)
        }
    }
}

class TaskAdapter(private val onItemClick: (InspectionTask) -> Unit) : RecyclerView.Adapter<TaskAdapter.ViewHolder>() {
    
    private var tasks: List<InspectionTask> = emptyList()
    
    fun setTasks(tasks: List<InspectionTask>) {
        this.tasks = tasks
        notifyDataSetChanged()
    }
    
    class ViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        val taskNameTextView: TextView = itemView.findViewById(R.id.taskNameTextView)
        val sectionTextView: TextView = itemView.findViewById(R.id.sectionTextView)
        val statusTextView: TextView = itemView.findViewById(R.id.statusTextView)
        val priorityTextView: TextView = itemView.findViewById(R.id.priorityTextView)
        val dateTextView: TextView = itemView.findViewById(R.id.dateTextView)
    }
    
    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val view = LayoutInflater.from(parent.context).inflate(R.layout.item_task, parent, false)
        return ViewHolder(view)
    }
    
    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val task = tasks[position]
        
        holder.taskNameTextView.text = task.taskName
        holder.sectionTextView.text = task.tunnelSection
        
        // 设置状态颜色
        when (task.status) {
            TaskStatus.PENDING -> holder.statusTextView.setTextColor(holder.itemView.context.getColor(R.color.status_pending))
            TaskStatus.IN_PROGRESS -> holder.statusTextView.setTextColor(holder.itemView.context.getColor(R.color.status_in_progress))
            TaskStatus.COMPLETED -> holder.statusTextView.setTextColor(holder.itemView.context.getColor(R.color.status_completed))
            TaskStatus.OVERDUE -> holder.statusTextView.setTextColor(holder.itemView.context.getColor(R.color.status_overdue))
        }
        holder.statusTextView.text = task.status.name
        
        // 设置优先级颜色
        when (task.priority) {
            Priority.LOW -> holder.priorityTextView.setTextColor(holder.itemView.context.getColor(R.color.text_secondary))
            Priority.NORMAL -> holder.priorityTextView.setTextColor(holder.itemView.context.getColor(R.color.primary))
            Priority.HIGH -> holder.priorityTextView.setTextColor(holder.itemView.context.getColor(R.color.warning))
            Priority.URGENT -> holder.priorityTextView.setTextColor(holder.itemView.context.getColor(R.color.error))
        }
        holder.priorityTextView.text = task.priority.name
        
        val dateFormat = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
        holder.dateTextView.text = dateFormat.format(task.startDate)
        
        holder.itemView.setOnClickListener {
            onItemClick(task)
        }
    }
    
    override fun getItemCount(): Int = tasks.size
}
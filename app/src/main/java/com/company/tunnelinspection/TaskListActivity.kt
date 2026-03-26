package com.company.tunnelinspection

import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.company.tunnelinspection.database.*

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
        // 从数据库加载任务
        adapter.setTasks(getSampleTasks())
    }
    
    private fun getSampleTasks(): List<InspectionTask> {
        return listOf(
            InspectionTask(
                taskName = "A区日常巡检",
                tunnelSection = "A区",
                assignedTo = "张三",
                startDate = Date(),
                inspectionType = InspectionType.DAILY,
                priority = Priority.NORMAL,
                status = TaskStatus.PENDING
            ),
            InspectionTask(
                taskName = "B区专项检查",
                tunnelSection = "B区",
                assignedTo = "李四",
                startDate = Date(),
                inspectionType = InspectionType.SPECIAL,
                priority = Priority.HIGH,
                status = TaskStatus.IN_PROGRESS
            ),
            InspectionTask(
                taskName = "C区定期巡检",
                tunnelSection = "C区",
                assignedTo = "王五",
                startDate = Date(),
                endDate = Date(System.currentTimeMillis() + 7 * 24 * 60 * 60 * 1000),
                inspectionType = InspectionType.REGULAR,
                priority = Priority.NORMAL,
                status = TaskStatus.COMPLETED
            ),
            InspectionTask(
                taskContains "D区应急巡检",
                tunnelSection = "D区",
                assignedTo = "赵六",
                startDate = Date(),
                inspectionType = InspectionType.EMERGENCY,
                priority = Priority.URGENT,
                status = TaskStatus.PENDING
            )
        )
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
            TaskStatus.PENDING -> holder.statusTextView.setTextColor(getColor(R.color.status_pending))
            TaskStatus.IN_PROGRESS -> holder.statusTextView.setTextColor(getColor(R.color.status_in_progress))
            TaskStatus.COMPLETED -> holder.statusTextView.setTextColor(getColor(R.color.status_completed))
            TaskStatus.OVERDUE -> holder.statusTextView.setTextColor(getColor(R.color.status_overdue))
        }
        holder.statusTextView.text = task.status.name
        
        // 设置优先级颜色
        when (task.priority) {
            Priority.LOW -> holder.priorityTextView.setTextColor(getColor(R.color.text_secondary))
            Priority.NORMAL -> holder.priorityTextView.setTextColor(getColor(R.color.primary))
            Priority.HIGH -> holder.priorityTextView.setTextColor(getColor(R.color.warning))
            Priority.URGENT -> holder.priorityTextView.setTextColor(getColor(R.color.error))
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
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
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import com.company.tunnelinspection.database.*
import java.text.SimpleDateFormat
import java.util.*

class RecordListActivity : AppCompatActivity() {
    
    private lateinit var db: AppDatabase
    private lateinit var recyclerView: RecyclerView
    private lateinit var adapter: RecordAdapter
    
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_record_list)
        
        db = AppDatabase.getDatabase(this)
        recyclerView = findViewById(R.id.recordListView)
        
        setupRecyclerView()
        loadRecords()
    }
    
    private fun setupRecyclerView() {
        recyclerView.layoutManager = LinearLayoutManager(this)
        adapter = RecordAdapter { record ->
            // 点击记录进入详情
            val intent = Intent(this, RecordDetailActivity::class.java)
            intent.putExtra("record_id", record.id)
            startActivity(intent)
        }
        recyclerView.adapter = adapter
    }
    
    private fun loadRecords() {
        lifecycleScope.launch(Dispatchers.IO) {
            val records = db.inspectionDao().getAllRecords()
            withContext(Dispatchers.Main) {
                adapter.setRecords(records)
            }
        }
    }
}

class RecordAdapter(private val onItemClick: (InspectionRecord) -> Unit) : RecyclerView.Adapter<RecordAdapter.ViewHolder>() {
    
    private var records: List<InspectionRecord> = emptyList()
    
    fun setRecords(records: List<InspectionRecord>) {
        this.records = records
        notifyDataSetChanged()
    }
    
    class ViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        val sectionTextView: TextView = itemView.findViewById(R.id.sectionTextView)
        val dateTextView: TextView = itemView.findViewById(R.id.dateTextView)
        val inspectorTextView: TextView = itemView.findViewById(R.id.inspectorTextView)
        val severityTextView: TextView = itemView.findViewById(R.id.severityTextView)
        val photosTextView: TextView = itemView.findViewById(R.id.photosTextView)
        val descriptionTextView: TextView = itemView.findViewById(R.id.descriptionTextView)
    }
    
    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val view = LayoutInflater.from(parent.context).inflate(R.layout.item_record, parent, false)
        return ViewHolder(view)
    }
    
    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val record = records[position]
        
        holder.sectionTextView.text = record.tunnelSection
        
        val dateFormat = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault())
        holder.dateTextView.text = dateFormat.format(record.inspectionTime)
        
        holder.inspectorTextView.text = record.userId
        
        // 设置严重程度颜色
        when (record.abnormalSeverity) {
            Severity.NORMAL -> holder.severityTextView.setTextColor(holder.itemView.context.getColor(R.color.severity_normal))
            Severity.MINOR -> holder.severityTextView.setTextColor(holder.itemView.context.getColor(R.color.severity_minor))
            Severity.SERIOUS -> holder.severityTextView.setTextColor(holder.itemView.context.getColor(R.color.severity_serious))
            Severity.CRITICAL -> holder.severityTextView.setTextColor(holder.itemView.context.getColor(R.color.severity_critical))
        }
        holder.severityTextView.text = record.abnormalSeverity.name
        
        holder.photosTextView.text = "${record.photos.size} 张照片"
        
        holder.descriptionTextView.text = record.abnormalDescription ?: "无异常"
        
        holder.itemView.setOnClickListener {
            onItemClick(record)
        }
    }
    
    override fun getItemCount(): Int = records.size
}
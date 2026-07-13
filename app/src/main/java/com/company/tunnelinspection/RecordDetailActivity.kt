package com.company.tunnelinspection

import android.app.Dialog
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.os.Bundle
import android.util.TypedValue
import android.view.ViewGroup
import android.view.Window
import android.widget.Button
import android.widget.HorizontalScrollView
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import com.company.tunnelinspection.database.*
import com.company.tunnelinspection.utils.ExportManager
import android.content.Intent
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import java.io.File
import java.text.SimpleDateFormat
import java.util.*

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
        lifecycleScope.launch(Dispatchers.IO) {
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
        
        findViewById<TextView>(R.id.photosTextView).text = "现场照片: ${record.photos.size} 张"

        renderPhotos(record.photos)
    }

    /**
     * 展示巡检照片缩略图：在 IO 线程安全解码（inSampleSize 防 OOM），
     * 切回主线程逐张加入横向容器，点击可看大图。文件缺失的照片自动跳过。
     */
    private fun renderPhotos(photoPaths: List<String>) {
        val scrollView = findViewById<HorizontalScrollView>(R.id.photosScrollView)
        val container = findViewById<LinearLayout>(R.id.photosContainer)
        container.removeAllViews()

        val existing = photoPaths.filter { File(it).exists() }
        if (existing.isEmpty()) {
            scrollView.visibility = android.view.View.GONE
            return
        }

        val sizePx = dp(96)
        val marginPx = dp(8)

        lifecycleScope.launch {
            val thumbs = withContext(Dispatchers.IO) {
                existing.map { path -> path to decodeSampled(path, sizePx, sizePx) }
            }
            scrollView.visibility = android.view.View.VISIBLE
            thumbs.forEach { (path, bmp) ->
                if (bmp == null) return@forEach
                val iv = ImageView(this@RecordDetailActivity).apply {
                    layoutParams = LinearLayout.LayoutParams(sizePx, sizePx).also {
                        it.marginEnd = marginPx
                    }
                    scaleType = ImageView.ScaleType.CENTER_CROP
                    setImageBitmap(bmp)
                    setOnClickListener { showFullImage(path) }
                }
                container.addView(iv)
            }
        }
    }

    /** 点击缩略图后全屏查看大图（同样安全解码，最长边限制到屏幕像素级别）。 */
    private fun showFullImage(path: String) {
        lifecycleScope.launch {
            val bmp = withContext(Dispatchers.IO) { decodeSampled(path, 1080, 1920) } ?: return@launch
            val dialog = Dialog(this@RecordDetailActivity, android.R.style.Theme_Black_NoTitleBar_Fullscreen)
            dialog.requestWindowFeature(Window.FEATURE_NO_TITLE)
            val iv = ImageView(this@RecordDetailActivity).apply {
                layoutParams = ViewGroup.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.MATCH_PARENT
                )
                scaleType = ImageView.ScaleType.FIT_CENTER
                setBackgroundColor(0xFF000000.toInt())
                setImageBitmap(bmp)
                setOnClickListener { dialog.dismiss() }
            }
            dialog.setContentView(iv)
            dialog.show()
        }
    }

    /** 按目标尺寸计算 inSampleSize 后解码，尽量小内存加载缩略图。 */
    private fun decodeSampled(path: String, reqW: Int, reqH: Int): Bitmap? {
        return try {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(path, bounds)
            if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null

            var sample = 1
            var halfW = bounds.outWidth / 2
            var halfH = bounds.outHeight / 2
            while (halfW / sample >= reqW && halfH / sample >= reqH) {
                sample *= 2
            }

            val opts = BitmapFactory.Options().apply { inSampleSize = sample }
            BitmapFactory.decodeFile(path, opts)
        } catch (e: Exception) {
            null
        }
    }

    private fun dp(value: Int): Int =
        TypedValue.applyDimension(
            TypedValue.COMPLEX_UNIT_DIP,
            value.toFloat(),
            resources.displayMetrics
        ).toInt()
    
    private fun exportRecord() {
        lifecycleScope.launch(Dispatchers.IO) {
            val record = db.inspectionDao().getRecordById(recordId)

            if (record != null) {
                // 导出单个记录：POI/PDF 生成是重活，放在 IO 线程，避免主线程 ANR
                val exportManager = ExportManager(this@RecordDetailActivity)
                exportManager.exportToPDF(listOf(record), "record_${record.id}.pdf", includePhotos = true)

                withContext(Dispatchers.Main) {
                    Toast.makeText(this@RecordDetailActivity, "记录导出成功", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    private fun deleteRecord() {
        AlertDialog.Builder(this)
            .setTitle("确认删除")
            .setMessage("确定要删除这条巡检记录吗？")
            .setPositiveButton("删除") { _, _ ->
                lifecycleScope.launch(Dispatchers.IO) {
                    db.inspectionDao().deleteRecord(recordId)

                    withContext(Dispatchers.Main) {
                        Toast.makeText(this@RecordDetailActivity, "记录已删除", Toast.LENGTH_SHORT).show()
                        finish()
                    }
                }
            }
            .setNegativeButton("取消", null)
            .show()
    }
}
package com.company.tunnelinspection

import android.content.Intent
import android.os.Bundle
import android.widget.Button
import androidx.appcompat.app.AppCompatActivity

class MainActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)
        
        // 检查用户是否已登录
        val userManager = UserManager.getInstance(this)
        if (!userManager.isLoggedIn()) {
            // 跳转到登录页面
            startActivity(Intent(this, LoginActivity::class.java))
            finish()
        } else {
            // 显示主界面
            setupUI()
        }
    }
    
    private fun setupUI() {
        val btnTaskList = findViewById<Button>(R.id.btnTaskList)
        val btnNewInspection = findViewById<Button>(R.id.btnNewInspection)
        val btnRecordList = findViewById<Button>(R.id.btnRecordList)
        val btnExport = findViewById<Button>(R.id.btnExport)
        val btnProfile = findViewById<Button>(R.id.btnProfile)
        
        btnTaskList.setOnClickListener {
            startActivity(Intent(this, TaskListActivity::class.java))
        }
        
        btnNewInspection.setOnClickListener {
            startActivity(Intent(this, InspectionActivity::class.java))
        }
        
        btnRecordList.setOnClickListener {
            startActivity(Intent(this, RecordListActivity::class.java))
        }
        
        btnExport.setOnClickListener {
            startActivity(Intent(this, ExportActivity::class.java))
        }
        
        btnProfile.setOnClickListener {
            startActivity(Intent(this, ProfileActivity::partialclass.java))
        }
    }
}
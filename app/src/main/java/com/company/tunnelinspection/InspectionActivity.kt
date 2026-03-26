package com.company.tunnelinspection

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.location.Location
import android.os.Bundle
import android.view.View
import android.widget.*
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.lifecycle.lifecycleScope
import com.company.tunnelinspection.database.*
import kotlinx.coroutines.launch
import java.util.Date

class InspectionActivity : AppCompatActivity() {
    
    private lateinit var db: AppDatabase
    private lateinit var locationManager: LocationManager
    private lateinit var photoManager: PhotoManager
    private lateinit var inspectionViewModel: InspectionViewModel
    
    private lateinit var sectionSpinner: Spinner
    private lateinit var structureStatusEdit: EditText
    private lateinit var equipmentStatusEdit: EditText
    private lateinit var pipelineStatusEdit: EditText
    private lateinit var temperatureEdit: EditText
    private lateinit var humidityEdit: EditText
    private lateinit var gasDetectionCheckbox: CheckBox
    private lateinit var gasTypeEdit: EditText
    private lateinit var gasValueEdit: EditText
    private lateinit var abnormalDescriptionEdit: EditText
    private lateinit var severitySpinner: Spinner
    private lateinit var noteEdit: EditText
    private lateinit var takePhotoButton: Button
    private lateinit var saveButton: Button
    private lateinit var submitButton: Button
    private lateinit var photosListView: ListView
    
    private val photos = mutableList<String>()
    private var currentLatitude = 0.0
    private var currentLongitude = 0.0
    
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_inspection)
        
        // 初始化组件
        db = AppDatabase.getDatabase(this)
        locationManager = LocationManager(this)
        photoManager = PhotoManager(this)
        
        // 初始化视图
        initializeViews()
        
        // 检查位置权限
        checkLocationPermissions()
        
        // 获取当前位置
        updateLocation()
        
        // 设置监听器
        setupListeners()
        
        // 加载已有照片
        loadPhotos()
    }
    
    private fun initializeViews() {
        sectionSpinner = findViewById(R.id.sectionSpinner)
        structureStatusEdit = findViewById(R.id.structureStatusEdit)
        equipmentStatusEdit = findViewById(R.id.equipmentStatusEdit)
        pipelineStatusEdit = findViewById(R.id.pipelineStatusEdit)
        temperatureEdit = findViewById(R.id.temperatureEdit)
        humidityEdit = findViewById(R.id.humidityEdit)
        gasDetectionCheckbox = findViewById(R.id.gasDetectionCheckbox)
        gasTypeEdit = findViewById(R.id.gasTypeEdit)
        gasValueEdit = findViewById(R.id.gasValueEdit)
        abnormalDescriptionEdit = findViewById(R.id.abnormalDescriptionEdit)
        severitySpinner = findViewById(R.id.severitySpinner)
        noteEdit = findViewById(R.id.noteEdit)
        takePhotoButton = findViewById(R.id.takePhotoButton)
        saveButton = findViewById(R.id.saveButton)
        submitButton = findViewById(R.id.submitButton)
        photosListView = findViewById(R.id.photosListView)
        
        // 设置下拉菜单
        setupSpinners()
        
        // 气体检测复选框监听
        gasDetectionCheckbox.setOnCheckedChangeListener { _, isChecked ->
            gasTypeEdit.isEnabled = isChecked
            gasValueEdit.isEnabled = isChecked
        }
    }
    
    private fun setupSpinners() {
        // 管廊分区列表（示例数据）
        val sections = arrayOf("A区", "B区", "C区", "D区", "E区")
        val sectionAdapter = ArrayAdapter(this, android.R.layout.simple_spinner_item, sections)
        sectionAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
        sectionSpinner.adapter = sectionAdapter
        
        // 严重程度列表
        val severityLevels = arrayOf("正常", "轻微异常", "严重异常", "紧急异常")
        val severityAdapter = ArrayAdapter(this, android.R.layout.simple_spinner_item, severityLevels)
        severityAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
        severitySpinner.adapter = severityAdapter
    }
    
    private fun checkLocationPermissions() {
        if (ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.ACCESS_FINE_LOCATION
            ) != PackageManager.PERMISSION_GRANTED
        ) {
            ActivityCompat.requestPermissions(
                this,
                arrayOf(Manifest.permission.ACCESS_FINE_LOCATION),
                LOCATION_PERMISSION_REQUEST
            )
        }
    }
    
    private fun updateLocation() {
        locationManager.getCurrentLocation { location ->
            if (location != null) {
                currentLatitude = location.latitude
                currentLongitude = location.longitude
                
                findViewById<TextView>(R.id.locationTextView).text = 
                    "位置: ${currentLatitude}, ${currentLongitude}"
            }
        }
    }
    
    private fun setupListeners() {
        takePhotoButton.setOnClickListener {
            if (ContextCompat.checkSelfPermission(
                    this,
                    Manifest.permission.CAMERA
                ) != PackageManager.PERMISSION_GRANTED
            ) {
                ActivityCompat.requestPermissions(
                    this,
                    arrayOf(Manifest.permission.CAMERA),
                    CAMERA_PERMISSION_REQUEST
                )
            } else {
                startCameraActivity()
            }
        }
        
        saveButton.setOnClickListener {
            saveRecordAsDraft()
        }
        
        submitButton.setOnClickListener {
            submitRecord()
        }
    }
    
    private fun startCameraActivity() {
        val intent = Intent(this, CameraActivity::class.java)
        startActivityForResult(intent, CAMERA_ACTIVITY_REQUEST)
    }
    
    private fun loadPhotos() {
        val adapter = ArrayAdapter(this, android.R.layout.simple_list_item_1, photos)
        photosListView.adapter = adapter
        
        photosListView.setOnItemClickListener { _, _, position, _ ->
            // 预览照片
            photoManager.showPhotoPreview(photos[position])
        }
    }
    
    private fun saveRecordAsDraft() {
        lifecycleScope.launch {
            val record = createInspectionRecord(RecordStatus.DRAFT)
            val recordId = db.inspectionDao().insertRecord(record)
            
            // 保存照片关联
            for (photoPath in photos) {
                db.photoDao().insertPhoto(
                    InspectionPhoto(
                        inspectionId = recordId,
                        photoPath = photoPath,
                        photoTime = Date(),
                        latitude = currentLatitude,
                        longitude = currentLongitude
                    )
                )
            }
            
            Toast.makeText(
                this,
                "记录已保存为草稿",
                Toast.LENGTH_SHORT
            ).show()
        }
    }
    
    private fun submitRecord() {
        lifecycleScope.launch {
            val record = createInspectionRecord(RecordStatus.SUBMITTED)
            val recordId = db.inspectionDao().insertRecord(record)
            
            // 保存照片关联
            for (photoPath in photos) {
                db.photoDao().insertPhoto(
                    InspectionPhoto(
                        inspectionId = recordId,
                        photoPath = photoPath,
                        photoTime = Date(),
                        latitude = currentLatitude,
                        longitude = currentLongitude
                    )
                )
            }
            
            Toast.makeText(
                this,
                "记录已提交",
                Toast.LENGTH_SHORT
            ).show()
            
            // 返回主页面
            finish()
        }
    }
    
    private fun createInspectionRecord(status: RecordStatus): InspectionRecord {
        val userId = UserManager.getInstance(this).getCurrentUser()?.userId ?: "unknown"
        
        val severity = when (severitySpinner.selectedItem.toString()) {
            "正常" -> Severity.NORMAL
            "轻微异常" -> Severity.MINOR
            "严重异常" -> Severity.SERIOUS
            "紧急异常" -> Severity.CRITICAL
            else -> Severity.NORMAL
        }
        
        return InspectionRecord(
            userId = userId,
            inspectionTime = Date(),
            latitude = currentLatitude,
            longitude = currentLongitude,
            tunnelSection = sectionSpinner.selectedItem.toString(),
            structureStatus = structureStatusEdit.text.toString(),
            equipmentStatus = equipmentStatusEdit.text.toString(),
            pipelineStatus = pipelineStatusEdit.text.toString(),
            temperature = temperatureEdit.text.toString().toDoubleOrNull(),
            humidity = humidityEdit.text.toString().toDoubleOrNull(),
            hasGasDetection = gasDetectionCheckbox.isChecked,
            gasType = gasDetectionCheckbox.isChecked ? gasTypeEdit.text.toString() : null,
            gasValue = gasDetectionCheckbox.isChecked ? gasValueEdit.text.toString().toDoubleOrNull() : null,
            abnormalDescription = abnormalDescriptionEdit.text.toString(),
            abnormalSeverity = severity,
            photos = photos,
            status = status,
            note = noteEdit.text.toString()
        )
    }
    
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        
        if (requestCode == CAMERA_ACTIVITY_REQUEST && resultCode == RESULT_OK) {
            val photoPath = data?.getStringExtra("photo_path")
            if (photoPath != null) {
                photos.add(photoPath)
                loadPhotos()
            }
        }
    }
    
    override fun onRequestPermissionsResult(
        requestCode: Int,
        permissions: Array<String>,
        grantResults: IntArray
    ) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        
        if (requestCode == LOCATION_PERMISSION_REQUEST) {
            if (grantResults.isNotEmpty() && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                updateLocation()
            }
        } else if (requestCode == CAMERA_PERMISSION_REQUEST) {
            if (grantResults.isNotEmpty() && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                startCameraActivity()
            }
        }
    }
    
    companion object {
        private const val LOCATION_PERMISSION_REQUEST = 1001
        private const val CAMERA_PERMISSION_REQUEST = 1002
        private const val CAMERA_ACTIVITY_REQUEST = 1003
    }
}
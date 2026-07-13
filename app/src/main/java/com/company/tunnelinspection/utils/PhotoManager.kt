package com.company.tunnelinspection.utils

import android.content.Context
import android.widget.Toast
import java.io.File
import java.text.SimpleDateFormat
import java.util.*

class PhotoManager(private val context: Context) {
    
    fun getPhotoFilePath(): String {
        val timeStamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.getDefault()).format(Date())
        val storageDir = context.getExternalFilesDir(null)
        val photoFile = File(storageDir, "Tunnel_Inspection_${timeStamp}.jpg")
        
        return photoFile.absolutePath
    }
    
    fun createPhotoFile(): File {
        val timeStamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.getDefault()).format(Date())
        val storageDir = context.getExternalFilesDir(null)
        
        if (storageDir?.exists() == false) {
            storageDir?.mkdirs()
        }
        
        val photoDir = File(storageDir ?: context.filesDir, "photos")
        if (!photoDir.exists()) {
            photoDir.mkdirs()
        }
        
        return File(photoDir, "Tunnel_${timeStamp}.jpg")
    }
    
    fun savePhotoInfo(photoPath: String, latitude: Double?, longitude: Double?, description: String?) {
        val photoInfo = """
            照片路径: $photoPath
            拍摄时间: ${SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault()).format(Date())}
            位置: ${latitude}, $longitude
            描述: $description
        """.trimIndent()
        
        val infoFile = File(photoPath.replace(".jpg", ".txt"))
        infoFile.writeText(photoInfo)
    }
    
    fun showPhotoPreview(photoPath: String) {
        // 这里可以实现照片预览功能
        Toast.makeText(context, "预览照片: $photoPath", Toast.LENGTH_SHORT).show()
    }
    
    fun getPhotoCount(): Int {
        val photoDir = File(context.getExternalFilesDir(null), "photos")
        if (!photoDir.exists()) {
            return 0
        }
        
        return photoDir.listFiles { file -> file.name.endsWith(".jpg") }.size
    }
    
    fun deletePhoto(photoPath: String): Boolean {
        val photoFile = File(photoPath)
        return photoFile.delete()
    }
    
    fun compressPhoto(photoPath: String, maxSizeKB: Int = 1024): String {
        // 这里可以实现照片压缩功能
        return photoPath
    }
    
    fun addWatermark(photoPath: String, watermarkText: String): String {
        // 这里可以实现添加水印功能
        val timestamp = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault()).format(Date())
        val finalWatermark = "$watermarkText\n拍摄时间: $timestamp"
        
        // 实际实现需要图像处理库
        return photoPath
    }
}
package com.company.tunnelinspection.utils

import android.content.Context
import android.content.Intent
import android.net.Uri
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class ExportUtils(private val context: Context) {
    
    fun exportToExcelFile(records: List<InspectionRecord>, fileName: String): File {
        val workbook = XSSFWorkbook()
        val sheet = workbook.createSheet("管廊巡检记录")
        
        // 创建标题行
        val headerRow = sheet.createRow(0)
        val headers = listOf(
            "ID", "巡检员", "巡检时间", "管廊分区", "结构状态", 
            "设备状态", "管线状态", "温度", "湿度", 
            "气体检测", "气体类型", "气体浓度", 
            "异常描述", "严重程度", "照片数量", "备注"
        )
        
        headers.forEachIndexed { index, header ->
            val cell = headerRow.createCell(index)
            cell.setCellValue(header)
            val headerStyle = workbook.createCellStyle()
            headerStyle.setFillForegroundColor(IndexedColors.LIGHT_BLUE.index)
            headerStyle.setFillPattern(FillPatternType.SOLID_FOREGROUND)
            cell.cellStyle = headerStyle
        }
        
        // 填充数据
        records.forEachIndexed { rowIndex, record ->
            val row = sheet.createRow(rowIndex + 1)
            
            row.createCell(0).setCellValue(record.id.toString())
            row.createCell(1).setCellValue(record.userId)
            row.createCell(2).setCellValue(
                SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault()).format(record.inspectionTime)
            )
            row.createCell(3).setCellValue(record.tunnelSection)
            row.createCell(4).setCellValue(record.structureStatus)
            row.createCell(5).setCellValue(record.equipmentStatus)
            row.createCell(6).setCellValue(record.pipelineStatus)
            row.createCell(7).setCellValue(record.temperature?.toString() ?: "")
            row.createCell(8).setCellValue(record.humidity?.toString() ?: "")
            row.createCell(9).setCellValue(record.hasGasDetection.toString())
            row.createCell(10).setCellValue(record.gasType ?: "")
            row.createCell(11).setCellValue(record.gasValue?.toString() ?: "")
            row.createCell(12).setCellValue(record.abnormalDescription ?: "")
            row.createCell(13).setCellValue(record.abnormalSeverity.toString())
            row.createCell(14).setCellValue(record.photos.size.toString())
            row.createCell(15).setCellValue(record.note ?: "")
        }
        
        // 自动调整列宽
        headers.forEachIndexed { index, _ ->
            sheet.autoSizeColumn(index)
        }
        
        // 保存文件
        val file = File(context.getExternalFilesDir(null), fileName)
        FileOutputStream(file).use { fos ->
            workbook.write(fos)
        }
        workbook.close()
        
        return file
    }
    
    fun exportToPDFFile(records: List<InspectionRecord>, fileName: String): File {
        val pdfContent = StringBuilder()
        pdfContent.append("管廊巡检报告\n\n")
        pdfContent.append("生成时间: ${SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault()).format(Date())}\n")
        pdfContent.append("报告编号: TIR-${System.currentTimeMillis()}\n\n")
        
        pdfContent.append("==============================\n\n")
        
        records.forEach { record ->
            pdfContent.append("巡检记录ID: ${record.id}\n")
            pdfContent.append("巡检员: ${record.userId}\n")
            pdfContent.append("巡检时间: ${SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault()).format(record.inspectionTime)}\n")
            pdfContent.append("管廊分区: ${record.tunnelSection}\n")
            pdfContent.append("位置坐标: ${record.latitude}, ${record.longitude}\n")
            pdfContent.append("结构状态: ${record.structureStatus}\n")
            pdfContent.append("设备状态: ${record.equipmentStatus}\n")
            pdfContent.append("管线状态: ${record.pipelineStatus}\n")
            
            if (record.temperature != null) {
                pdfContent.append("温度: ${record.temperature}℃\n")
            }
            
            if (record.humidity != null) {
                pdfContent.append("湿度: ${record.humidity}%\n")
            }
            
            if (record.hasGasDetection) {
                pdfContent.append("气体检测: ${record.gasType} - ${record.gasValue}\n")
            }
            
            pdfContent.append("异常描述: ${record.abnormalDescription ?: "无异常"}\n")
            pdfContent.append("严重程度: ${record.abnormalSeverity}\n")
            pdfContent.append("照片数量: ${record.photos.size}张\n")
            pdfContent.append("备注: ${record.note ?: "无备注"}\n")
            pdfContent.append("==============================\n\n")
        }
        
        val file = File(context.getExternalFilesDir(null), fileName)
        file.writeText(pdfContent.toString())
        
        return file
    }
    
    fun exportToCSVFile(records: List<InspectionRecord>, fileName: String): File {
        val csvContent = StringBuilder()
        
        // 标题行
        csvContent.append("ID,巡检员,巡检时间,管廊分区,结构状态,设备状态,管线状态,温度,湿度,气体检测,气体类型,气体浓度,异常描述,严重程度,照片数量,备注\n")
        
        // 数据行
        records.forEach { record ->
            csvContent.append("${record.id},${record.userId},${SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault()).format(record.inspectionTime)},${record.tunnelSection},${record.structureStatus},${record.equipmentStatus},${record.pipelineStatus},${record.temperature ?: ""},${record.humidity ?: ""},${record.hasGasDetection},${record.gasType ?: ""},${record.gasValue ?: ""},${record.abnormalDescription ?: ""},${record.abnormalSeverity},${record.photos.size},${record.note ?: ""}\n")
        }
        
        val file = File(context.getExternalFilesDir(null), fileName)
        file.writeText(csvContent.toString())
        
        return file
    }
    
    fun shareFile(file: File) {
        val shareIntent = Intent(Intent.ACTION_SEND)
        shareIntent.type = "*/*"
        shareIntent.putExtra(Intent.EXTRA_STREAM, Uri.fromFile(file))
        shareIntent.putExtra(Intent.EXTRA_SUBJECT, file.name)
        shareIntent.putExtra(Intent.EXTRA_TEXT, "管廊巡检数据导出")
        
        context.startActivity(Intent.createChooser(shareIntent, "分享导出文件"))
    }
}
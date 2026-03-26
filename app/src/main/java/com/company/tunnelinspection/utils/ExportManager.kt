package com.company.tunnelinspection.utils

import android.content.Context
import com.company.tunnelinspection.database.*
import org.apache.poi.ss.usermodel.*
import org.apache.poi.xssf.usermodel.XSSFWorkbook
import java.io.FileOutputStream
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date

class ExportManager(private val context: Context) {
    
    fun exportToExcel(records: List<InspectionRecord>, fileName: String = "巡检记录.xlsx") {
        val workbook = XSSFWorkbook()
        val sheet = workbook.createSheet("管廊巡检记录")
        
        // 创建标题行
        val headerRow = sheet.createRow(0)
        val headers = listOf(
            "ID", "巡检员", "巡检时间", "管廊分区", "结构状态", 
            "设备状态", "管线状态", "温度", "湿度", 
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
            row.createCell(8).setCellRadio(record.humidity?.toString() ?: "")
            row.createCell(9).setCellValue(record.abnormalDescription ?: "")
            row.createCell(10).setCellValue(record.abnormalSeverity.toString())
            row.createCell(11).setCellValue(record.photos.size.toString())
            row.createCell(12).setCellValue(record.note ?: "")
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
    }
    
    fun exportToPDF(records: List<InspectionRecord>, fileName: String = "巡检报告.pdf") {
        // 这里需要PDF库实现
        // 暂时返回简单的文本文件
        val pdfContent = StringBuilder()
        pdfContent.append("管廊巡检报告\n\n")
        pdfContent.append("生成时间: ${SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault()).format(Date())}\n\n")
        
        records.forEach { record ->
            pdfContent.append("巡检ID: ${record.id}\n")
            pdfContent.append("巡检员: ${record.userId}\n")
            pdfContent.append("巡检时间: ${SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault()).format(record.inspectionTime)}\n")
            pdfContent.append("管廊分区: ${record.tunnelSection}\n")
            pdfContent.append("结构状态: ${record.structureStatus}\n")
            pdfContent.append("设备状态: ${record.equipmentStatus}\n")
            pdfContent.append("管线状态: ${record.pipelineStatus}\n")
            pdfContent.append("异常描述: ${record.abnormalDescription ?: ""}\n")
            pdfContent.append("严重程度: ${record.abnormalSeverity}\n")
            pdfContent.append("备注: ${record.note ?: ""}\n")
            pdfContent.append("------------------------\n\n")
        }
        
        val file = File(context.getExternalFilesDir(null), fileName)
        file.writeText(pdfContent.toString())
    }
    
    fun exportToCSV(records: List<InspectionRecord>, fileName: String = "巡检数据.csv") {
        val csvContent = StringBuilder()
        
        // 标题行
        csvContent.append("ID,巡检员,巡检时间,管廊分区,结构状态,设备状态,管线状态,温度,湿度,异常描述,严重程度,照片数量,备注\n")
        
        // 数据行
        records.forEach { record ->
            csvContent.append("${record.id},${record.userId},${SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault()).format(record.inspectionTime)},${record.tunnelSection},${record.structureStatus},${record.equipmentStatus},${record.pipelineStatus},${record.temperature ?: ""},${record.humidity ?: ""},${record.abnormalDescription ?: ""},${record.abnormalSeverity},${record.photos.size},${record.note ?: ""}\n")
        }
        
        val file = File(context.getExternalFilesDir(null), fileName)
        file.writeText(csvContent.toString())
    }
    
    fun exportStatistics(records: List<InspectionRecord>, fileName: String = "巡检统计.xlsx") {
        val workbook = XSSFWorkbook()
        val sheet = workbook.createSheet("巡检统计")
        
        // 统计标题
        val titleRow = sheet.createRow(0)
        titleRow.createCell(0).setCellValue("管廊巡检统计分析")
        
        // 统计数据
        val statsRow1 = sheet.createRow(1)
        statsRow1.createCell(0).setCellValue("总巡检次数")
        statsRow1.createCell(1).setCellValue(records.size.toString())
        
        val statsRow2 = sheet.createRow(2)
        statsRow2.createCell(0).setCellValue("异常巡检次数")
        statsRow2.createCell(1).setCellValue(
            records.count { it.abnormalSeverity != Severity.NORMAL }
        )
        
        // 按严重程度统计
        val severityStatsRow = sheet.createRow(3)
        severityStatsRow.createCell(0).setCellValue("严重程度分布")
        
        val severityCounts = records.groupBy { it.abnormalSeverity }.mapValues { it.value.size }
        severityCounts.forEachIndexed { index, entry ->
            sheet.createRow(4 + index).createCell(0).setCellValue(entry.key.toString())
            sheet.createRow(4 + index).createCell(1).setCellValue(entry.value.toString())
        }
        
        // 按管廊分区统计
        val sectionStatsRow = sheet.createRow(severityCounts.size + 5)
        sectionStatsRow.createCell(0).setCellValue("管廊分区分布")
        
        val sectionCounts = records.groupBy { it.tunnelSection }.mapValues { it.value.size }
        sectionCounts.forEachIndexed { index, entry ->
            sheet.createRow(severityCounts.size + 6 + index).createCell(0).setCellValue(entry.key)
            sheet.createRow(severityCounts.size + 6 + index).createCell(1).setCellValue(entry.value.toString())
        }
        
        // 保存文件
        val file = File(context.getExternalFilesDir(null), fileName)
        FileOutputStream(file).use { fos ->
            workbook.write(fos)
        }
        workbook.close()
    }
}
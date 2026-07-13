package com.company.tunnelinspection.database

import androidx.room.Entity
import androidx.room.PrimaryKey
import androidx.room.TypeConverters
import java.util.Date

@Entity(tableName = "inspections")
data class InspectionRecord(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val userId: String,                    // 巡检员ID
    val taskId: String? = null,           // 任务ID
    val inspectionTime: Date,             // 巡检时间
    val latitude: Double,                  // 纬度
    val longitude: Double,                 // 经度
    val tunnelSection: String,             // 管廊分区
    val structureStatus: String = "正常",   // 结构状态
    val equipmentStatus: String = "正常",   // 设备状态
    val pipelineStatus: String = "正常",    // 管线状态
    val temperature: Double? = null,      // 温度
    val humidity: Double? = null,         // 湿度
    val hasGasDetection: Boolean = false,  // 是否检测到有害气体
    val gasType: String? = null,           // 气体类型
    val gasValue: Double? = null,          // 气体浓度
    val abnormalDescription: String? = null, // 异常描述
    val abnormalSeverity: Severity = Severity.NORMAL, // 严重程度
    val photos: List<String> = emptyList(), // 照片路径列表
    val status: RecordStatus = RecordStatus.COMPLETED, // 记录状态
    val note: String? = null               // 备注
)

@Entity(tableName = "tasks")
data class InspectionTask(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val taskName: String,                  // 任务名称
    val tunnelSection: String,             // 巡检区域
    val assignedTo: String,                 // 分配人员
    val startDate: Date,                   // 开始时间
    val endDate: Date? = null,             // 结束时间
    val inspectionType: InspectionType,    // 巡检类型
    val priority: Priority = Priority.NORMAL, // 优先级
    val status: TaskStatus = TaskStatus.PENDING, // 任务状态
    val notes: String? = null              // 备注
)

@Entity(tableName = "users")
data class User(
    @PrimaryKey val userId: String,
    val username: String,
    val password: String,
    val role: Role,                        // 用户角色
    val phoneNumber: String? = null,
    val email: String? = null,
    val department: String? = null,
    val lastLoginTime: Date? = null
)

@Entity(tableName = "photos")
data class InspectionPhoto(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val inspectionId: Long,                 // 巡检记录ID
    val photoPath: String,                  // 照片路径
    val photoTime: Date,                    // 拍照时间
    val latitude: Double,                  // 拍照位置纬度
    val longitude: Double,                 // 拍照位置经度
    val description: String? = null        // 照片描述
)

/**
 * 管廊分区：原写死在界面（A区..E区），现改为读库，便于后续扩展/管理。
 */
@Entity(tableName = "sections")
data class Section(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,                       // 分区名称，如 "A区"
    val sortOrder: Int = 0                  // 展示顺序
)

// 枚举类型
enum class Severity {
    NORMAL,     // 正常
    MINOR,      // 轻微异常
    SERIOUS,    // 严重异常
    CRITICAL    // 紧急异常
}

enum class RecordStatus {
    COMPLETED,  // 已完成
    DRAFT,      // 草稿
    SUBMITTED,  // 已提交
    REVIEWED    // 已审核
}

enum class InspectionType {
    DAILY,      // 日常巡检
    REGULAR,    // 定期巡检
    SPECIAL,    // 专项巡检
    EMERGENCY   // 应急巡检
}

enum class Priority {
    LOW,        // 低优先级
    NORMAL,     // 正常优先级
    HIGH,       // 高优先级
    URGENT      // 紧急优先级
}

enum class TaskStatus {
    PENDING,    // 待处理
    IN_PROGRESS, // 进行中
    COMPLETED,  // 已完成
    OVERDUE     // 超期
}

enum class Role {
    INSPECTOR,  // 巡检员
    ADMIN,      // 管理员
    LEADER      // 领导
}
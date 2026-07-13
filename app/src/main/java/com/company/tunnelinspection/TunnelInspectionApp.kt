package com.company.tunnelinspection

import android.app.Application
import android.content.Context
import com.company.tunnelinspection.database.AppDatabase
import com.company.tunnelinspection.database.InspectionTask
import com.company.tunnelinspection.database.InspectionType
import com.company.tunnelinspection.database.Priority
import com.company.tunnelinspection.database.Role
import com.company.tunnelinspection.database.Section
import com.company.tunnelinspection.database.TaskStatus
import com.company.tunnelinspection.database.User
import com.company.tunnelinspection.utils.AppConfig
import com.company.tunnelinspection.utils.CrashReporter
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import java.util.Date

/**
 * 应用入口：挂载全局未捕获异常处理器，把崩溃堆栈落盘到 crash.log，
 * 方便在老机型上复现后定位问题。
 */
class TunnelInspectionApp : Application() {
    override fun onCreate() {
        super.onCreate()
        CrashReporter.install(this)
        seedDefaultDataIfNeeded()
    }

    /**
     * 首次启动预置基础数据（按表是否为空判断，可重复安全执行）：
     * - 默认巡检员账号（inspector/123456），供登录校验使用；
     * - 示例巡检任务落库（拿到真实自增 id），使任务列表与任务详情能真正打通巡检；
     * - 管廊分区 A区..E区，供分区下拉「读库」展示（取代写死）。
     * 采用按表空判断而非 SharedPreferences 标记位：当数据库因升级被
     * fallbackToDestructiveMigration 清空后，仍能在下次启动自动重建种子数据。
     */
    private fun seedDefaultDataIfNeeded() {
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            val db = AppDatabase.getDatabase(this@TunnelInspectionApp)
            val prefs = getSharedPreferences("app_prefs", MODE_PRIVATE)
            val dataWipedByUser = prefs.getBoolean("data_wiped_by_user", false)

            // 管廊分区
            if (db.sectionDao().count() == 0) {
                listOf("A区", "B区", "C区", "D区", "E区")
                    .forEachIndexed { index, name ->
                        db.sectionDao().insert(Section(name = name, sortOrder = index))
                    }
            }

            // 默认账号
            val userDao = db.userDao()
            if (userDao.getUserByUsername(AppConfig.DEFAULT_USERNAME) == null) {
                userDao.insertUser(
                    User(
                        userId = AppConfig.DEFAULT_USERNAME,
                        username = AppConfig.DEFAULT_USERNAME,
                        password = AppConfig.DEFAULT_PASSWORD,
                        role = Role.INSPECTOR
                    )
                )
            }

            // 示例任务（用户主动清空后不再自动重建示例数据）
            val taskDao = db.taskDao()
            if (!dataWipedByUser && taskDao.getAllTasks().isEmpty()) {
                val now = Date()
                listOf(
                    InspectionTask(
                        taskName = "A区日常巡检",
                        tunnelSection = "A区",
                        assignedTo = AppConfig.DEFAULT_USERNAME,
                        startDate = now,
                        inspectionType = InspectionType.DAILY,
                        priority = Priority.NORMAL,
                        status = TaskStatus.PENDING
                    ),
                    InspectionTask(
                        taskName = "B区专项检查",
                        tunnelSection = "B区",
                        assignedTo = AppConfig.DEFAULT_USERNAME,
                        startDate = now,
                        inspectionType = InspectionType.SPECIAL,
                        priority = Priority.HIGH,
                        status = TaskStatus.PENDING
                    ),
                    InspectionTask(
                        taskName = "C区定期巡检",
                        tunnelSection = "C区",
                        assignedTo = AppConfig.DEFAULT_USERNAME,
                        startDate = now,
                        endDate = Date(now.time + 7L * 24 * 60 * 60 * 1000),
                        inspectionType = InspectionType.REGULAR,
                        priority = Priority.NORMAL,
                        status = TaskStatus.PENDING
                    ),
                    InspectionTask(
                        taskName = "D区应急巡检",
                        tunnelSection = "D区",
                        assignedTo = AppConfig.DEFAULT_USERNAME,
                        startDate = now,
                        inspectionType = InspectionType.EMERGENCY,
                        priority = Priority.URGENT,
                        status = TaskStatus.PENDING
                    )
                ).forEach { taskDao.insertTask(it) }
            }
        }
    }
}

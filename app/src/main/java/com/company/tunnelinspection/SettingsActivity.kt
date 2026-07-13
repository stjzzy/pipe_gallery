package com.company.tunnelinspection

import android.net.Uri
import android.os.Bundle
import android.widget.*
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.documentfile.provider.DocumentFile
import androidx.lifecycle.lifecycleScope
import com.company.tunnelinspection.database.AppDatabase
import com.company.tunnelinspection.utils.UserManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

class SettingsActivity : AppCompatActivity() {

    private lateinit var userManager: UserManager
    private val settingsPrefs by lazy {
        getSharedPreferences("app_settings", MODE_PRIVATE)
    }

    // 各开关对应的持久化 key
    private val switchKeys = mapOf(
        R.id.offlineModeSwitch to "offline_mode",
        R.id.autoSyncSwitch to "auto_sync",
        R.id.photoCompressSwitch to "photo_compress",
        R.id.photoWatermarkSwitch to "photo_watermark",
        R.id.autoLocationSwitch to "auto_location",
        R.id.autoExportSwitch to "auto_export"
    )

    // 备份/恢复：让用户选择一个目标目录（SAF，无需存储权限）
    private val backupLauncher = registerForActivityResult(
        ActivityResultContracts.OpenDocumentTree()
    ) { uri -> if (uri != null) backupDatabase(uri) }

    private val restoreLauncher = registerForActivityResult(
        ActivityResultContracts.OpenDocumentTree()
    ) { uri -> if (uri != null) restoreDatabase(uri) }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_settings)

        userManager = UserManager.getInstance(this)

        setupSettings()
    }

    private fun setupSettings() {
        val currentUser = userManager.getCurrentUser()

        findViewById<TextView>(R.id.usernameTextView).text = currentUser?.username ?: "未登录"
        findViewById<TextView>(R.id.roleTextView).text = currentUser?.role ?: "巡检员"

        findViewById<Button>(R.id.logoutButton).setOnClickListener {
            userManager.logout()
            finish()
        }

        findViewById<Button>(R.id.changePasswordButton).setOnClickListener {
            showChangePasswordDialog()
        }

        // 数据管理：备份 / 恢复 / 清空
        findViewById<Button>(R.id.clearDatabaseButton).setOnClickListener { confirmClearDatabase() }
        findViewById<Button>(R.id.backupDataButton).setOnClickListener { backupLauncher.launch(null) }
        findViewById<Button>(R.id.restoreDataButton).setOnClickListener { restoreLauncher.launch(null) }

        // 开关：进入时从 SharedPreferences 恢复，变化时持久化（替代原 Toast 占位）
        switchKeys.forEach { (switchId, key) ->
            val switch = findViewById<Switch>(switchId)
            switch.isChecked = settingsPrefs.getBoolean(key, false)
            switch.setOnCheckedChangeListener { _, isChecked ->
                settingsPrefs.edit().putBoolean(key, isChecked).apply()
                Toast.makeText(this, switchHint(key, isChecked), Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun switchHint(key: String, isChecked: Boolean): String {
        val label = when (key) {
            "offline_mode" -> "离线模式"
            "auto_sync" -> "自动同步"
            "photo_compress" -> "照片压缩"
            "photo_watermark" -> "照片水印"
            "auto_location" -> "自动定位"
            "auto_export" -> "自动导出"
            else -> "设置"
        }
        return "$label: ${if (isChecked) "已开启" else "已关闭"}"
    }

    private fun confirmClearDatabase() {
        AlertDialog.Builder(this)
            .setTitle("清空数据库")
            .setMessage("将删除所有巡检记录、照片与任务数据，账号与分区配置保留。此操作不可恢复。")
            .setPositiveButton("确定") { _, _ -> clearDatabase() }
            .setNegativeButton("取消", null)
            .show()
    }

    private fun clearDatabase() {
        lifecycleScope.launch(Dispatchers.IO) {
            val database = AppDatabase.getDatabase(this@SettingsActivity)
            // 先删照片（引用巡检），再删巡检与任务
            database.photoDao().deleteAll()
            database.inspectionDao().deleteAll()
            database.taskDao().deleteAll()
            // 标记用户主动清空，避免种子逻辑重建示例任务
            getSharedPreferences("app_prefs", MODE_PRIVATE)
                .edit().putBoolean("data_wiped_by_user", true).apply()
            withContext(Dispatchers.Main) {
                Toast.makeText(this@SettingsActivity, "数据库已清空", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun backupDatabase(treeUri: Uri) {
        lifecycleScope.launch(Dispatchers.IO) {
            try {
                val database = AppDatabase.getDatabase(this@SettingsActivity)
                // 强制 WAL 落盘到主库文件，保证备份完整性
                database.openHelper.writableDatabase.execSQL("PRAGMA wal_checkpoint(FULL)")
                val dbDir = getDatabasePath("tunnel_inspection_db").parentFile
                    ?: throw IllegalStateException("找不到数据库目录")
                val tree = DocumentFile.fromTreeUri(this@SettingsActivity, treeUri)
                    ?: throw IllegalStateException("无法访问所选目录")
                // Room 数据库由主文件 + WAL + SHM 组成，一并备份
                val names = listOf("tunnel_inspection_db", "tunnel_inspection_db-wal", "tunnel_inspection_db-shm")
                var copied = 0
                for (name in names) {
                    val src = File(dbDir, name)
                    if (!src.exists()) continue
                    val dest = tree.createFile("application/octet-stream", name) ?: continue
                    contentResolver.openOutputStream(dest.uri).use { out ->
                        src.inputStream().use { it.copyTo(out!!) }
                    }
                    copied++
                }
                withContext(Dispatchers.Main) {
                    Toast.makeText(
                        this@SettingsActivity,
                        "已备份 $copied 个文件到所选目录",
                        Toast.LENGTH_SHORT
                    ).show()
                }
            } catch (e: Exception) {
                withContext(Dispatchers.Main) {
                    Toast.makeText(this@SettingsActivity, "备份失败: ${e.message}", Toast.LENGTH_LONG).show()
                }
            }
        }
    }

    private fun restoreDatabase(treeUri: Uri) {
        lifecycleScope.launch(Dispatchers.IO) {
            try {
                val tree = DocumentFile.fromTreeUri(this@SettingsActivity, treeUri)
                    ?: throw IllegalStateException("无法访问所选目录")
                val dbDir = getDatabasePath("tunnel_inspection_db").parentFile
                    ?: throw IllegalStateException("找不到数据库目录")
                val names = listOf("tunnel_inspection_db", "tunnel_inspection_db-wal", "tunnel_inspection_db-shm")
                var restored = 0
                for (name in names) {
                    val src = tree.findFile(name) ?: continue
                    val dest = File(dbDir, name)
                    contentResolver.openInputStream(src.uri).use { input ->
                        dest.outputStream().use { output ->
                            input!!.copyTo(output)
                        }
                    }
                    restored++
                }
                if (restored == 0) {
                    withContext(Dispatchers.Main) {
                        Toast.makeText(this@SettingsActivity, "所选目录未找到备份文件", Toast.LENGTH_LONG).show()
                    }
                    return@launch
                }
                // 关闭并重置实例，下次访问自动加载恢复的数据
                AppDatabase.resetInstance()
                withContext(Dispatchers.Main) {
                    Toast.makeText(this@SettingsActivity, "恢复成功，请重启应用", Toast.LENGTH_LONG).show()
                }
            } catch (e: Exception) {
                withContext(Dispatchers.Main) {
                    Toast.makeText(this@SettingsActivity, "恢复失败: ${e.message}", Toast.LENGTH_LONG).show()
                }
            }
        }
    }

    private fun showChangePasswordDialog() {
        AlertDialog.Builder(this)
            .setTitle("修改密码")
            .setMessage("请输入新的密码")
            .setView(createPasswordDialogLayout())
            .setPositiveButton("保存") { dialog, _ ->
                val alertDialog = dialog as AlertDialog
                val password = alertDialog.findViewById<EditText>(R.id.passwordEdit)?.text?.toString() ?: ""
                if (password.isBlank()) {
                    Toast.makeText(this, "密码不能为空", Toast.LENGTH_SHORT).show()
                    return@setPositiveButton
                }
                // 真正写回 users 表
                lifecycleScope.launch(Dispatchers.IO) {
                    val ok = userManager.changePassword(password)
                    withContext(Dispatchers.Main) {
                        Toast.makeText(
                            this@SettingsActivity,
                            if (ok) "密码已修改" else "修改失败，请重新登录后重试",
                            Toast.LENGTH_SHORT
                        ).show()
                    }
                }
            }
            .setNegativeButton("取消", null)
            .show()
    }

    private fun createPasswordDialogLayout(): LinearLayout {
        val layout = LinearLayout(this)
        layout.orientation = LinearLayout.VERTICAL
        layout.setPadding(16, 16, 16, 16)

        val passwordEdit = EditText(this)
        passwordEdit.id = R.id.passwordEdit
        passwordEdit.hint = "新密码"
        passwordEdit.inputType = android.text.InputType.TYPE_TEXT_VARIATION_PASSWORD
        passwordEdit.layoutParams = LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            LinearLayout.LayoutParams.WRAP_CONTENT
        )

        layout.addView(passwordEdit)

        return layout
    }
}

package com.company.tunnelinspection

import android.os.Bundle
import android.widget.*
import androidx.appcompat.app.AppCompatActivity

class SettingsActivity : AppCompatActivity() {
    
    private lateinit var userManager: UserManager
    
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
        
        findViewById<Switch>(R.id.offlineModeSwitch).setOnCheckedChangeListener { _, isChecked ->
            Toast.makeText(this, "离线模式: ${isChecked}", Toast.LENGTH_SHORT).show()
        }
        
        findViewById<Switch>(R.id.autoSyncSwitch).setOnCheckedChangeListener { _, isChecked ->
            Toast.makeText(this, "自动同步: ${isChecked}", Toast.LENGTH_SHORT).show()
        }
        
        findViewById<Switch>(R.id.photoCompressSwitch).setOnCheckedChangeListener { _, isChecked ->
            Toast.makeText(this, "照片压缩: ${isChecked}", Toast.LENGTH_SHORT).show()
        }
    }
    
    private fun showChangePasswordDialog() {
        AlertDialog.Builder(this)
            .setTitle("修改密码")
            .setMessage("请输入新的密码")
            .setView(createPasswordDialogLayout())
            .setPositiveButton("保存") { dialog, _ ->
                val password = dialog.findViewById<EditText>(R.id.passwordEdit).text.toString()
                Toast.makeText(this, "密码已修改", Toast.LENGTH_SHORT).show()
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
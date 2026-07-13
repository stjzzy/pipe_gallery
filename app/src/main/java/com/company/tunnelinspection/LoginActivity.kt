package com.company.tunnelinspection

import android.content.Intent
import android.os.Bundle
import android.widget.*
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.company.tunnelinspection.utils.UserManager
import com.company.tunnelinspection.utils.AppConfig
import com.company.tunnelinspection.database.Role
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class LoginActivity : AppCompatActivity() {
    
    private lateinit var usernameEdit: EditText
    private lateinit var passwordEdit: EditText
    private lateinit var loginButton: Button
    
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_login)
        
        usernameEdit = findViewById(R.id.usernameEdit)
        passwordEdit = findViewById(R.id.passwordEdit)
        loginButton = findViewById(R.id.loginButton)
        
        // 测试账号（凭据来自 AppConfig，便于集中维护）
        usernameEdit.setText(AppConfig.DEFAULT_USERNAME)
        passwordEdit.setText(AppConfig.DEFAULT_PASSWORD)
        
        loginButton.setOnClickListener {
            val username = usernameEdit.text.toString()
            val password = passwordEdit.text.toString()
            
            if (username.isEmpty() || password.isEmpty()) {
                Toast.makeText(this, "用户名和密码不能为空", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            
            // 走本地 users 表校验，IO 线程执行避免阻塞 UI
            lifecycleScope.launch(Dispatchers.IO) {
                val success = UserManager.getInstance(this@LoginActivity)
                    .login(username, password, Role.INSPECTOR)
                withContext(Dispatchers.Main) {
                    if (success) {
                        Toast.makeText(this@LoginActivity, "登录成功", Toast.LENGTH_SHORT).show()
                        // 跳转到主页面
                        val intent = Intent(this@LoginActivity, MainActivity::class.java)
                        startActivity(intent)
                        finish()
                    } else {
                        Toast.makeText(this@LoginActivity, "用户名或密码错误", Toast.LENGTH_SHORT).show()
                    }
                }
            }
        }
        
        // 已移除「快速登录」绕过入口：登录必须校验账号密码
    }
}
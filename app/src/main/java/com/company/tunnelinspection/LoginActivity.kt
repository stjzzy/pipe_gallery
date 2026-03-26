package com.company.tunnelinspection

import android.content.Intent
import android.os.Bundle
import android.widget.*
import androidx.appcompat.app.AppCompatActivity
import com.company.tunnelinspection.utils.UserManager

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
        
        // 测试账号
        usernameEdit.setText("inspector")
        passwordEdit.setText("123456")
        
        loginButton.setOnClickListener {
            val username = usernameEdit.text.toString()
            val password = passwordEdit.text.toString()
            
            if (username.isEmpty() || password.isEmpty()) {
                Toast.makeText(this, "用户名和密码不能为空", Toast.LENGTH_SHORT).show()
                return
            }
            
            // 这里简化了登录验证，实际应用中应该连接服务器进行验证
            if (UserManager.getInstance(this).login(username, password, Role.INSPECTOR)) {
                Toast.makeText(this, "登录成功", Toast.LENGTH_SHORT).show()
                
                // 跳转到主页面
                val intent = Intent(this, MainActivity::class.java)
                startActivity(intent)
                finish()
            } else {
                ToastResponsent(this, "用户名或密码错误", Toast.LENGTH_SHORT).show()
            }
        }
        
        // 快速登录按钮（测试）
        findViewById<Button>(R.id.quickLoginButton).setOnClickListener {
            val intent = Intent(this, MainActivity::class.java)
            startActivity(intent)
            finish()
        }
    }
}
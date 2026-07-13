package com.company.tunnelinspection.license

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.view.animation.AnimationUtils
import android.widget.Button
import android.widget.EditText
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.company.tunnelinspection.MainActivity
import com.company.tunnelinspection.R
import com.company.tunnelinspection.utils.CrashReporter

/**
 * 离线激活页：展示机器码、录入激活码、完成激活。
 */
class ActivationActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // 若上次有崩溃，弹窗提示并允许一键复制日志
        CrashReporter.promptIfPresent(this)

        // 已激活则直接回主界面
        if (LicenseValidator.isActivated(this)) {
            goMain()
            return
        }

        setContentView(R.layout.activity_activation)

        val tvMachineCode = findViewById<TextView>(R.id.tvMachineCode)
        val etActivationCode = findViewById<EditText>(R.id.etActivationCode)
        val btnCopy = findViewById<Button>(R.id.btnCopyMachineCode)
        val btnActivate = findViewById<Button>(R.id.btnActivate)

        val machine = LicenseValidator.getMachineCode(this)
        tvMachineCode.text = machine

        btnCopy.setOnClickListener {
            val cm = getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
            cm.setPrimaryClip(ClipData.newPlainText("machine_code", machine))
            Toast.makeText(this, getString(R.string.license_copied), Toast.LENGTH_SHORT).show()
        }

        btnActivate.setOnClickListener {
            val input = etActivationCode.text?.toString().orEmpty()
            val ok = LicenseValidator.activateIfValid(this, input)
            if (ok) {
                Toast.makeText(this, getString(R.string.license_activated_ok), Toast.LENGTH_SHORT).show()
                goMain()
            } else {
                etActivationCode.setBackgroundResource(R.drawable.edittext_error)
                etActivationCode.startAnimation(AnimationUtils.loadAnimation(this, R.anim.shake))
                Toast.makeText(this, getString(R.string.license_invalid_code), Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun goMain() {
        startActivity(Intent(this, MainActivity::class.java))
        finish()
    }
}


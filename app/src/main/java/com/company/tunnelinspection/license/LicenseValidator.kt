package com.company.tunnelinspection.license

import android.content.Context
import android.provider.Settings
import java.security.MessageDigest
import java.util.Locale

/**
 * 一机一码离线授权校验器：
 * - 机器码 = MD5(AndroidId) 取前 12 位，格式 XXXX-XXXX-XXXX
 * - 激活码 = MD5(机器码 + SECRET_SALT) 取前 12 位，格式 XXXX-XXXX-XXXX
 */
object LicenseValidator {
    fun getMachineCode(context: Context): String {
        val androidId = getAndroidId(context)
        val md5 = md5Hex(androidId)
        return format12(md5.substring(0, 12))
    }

    fun genActivationCode(machineCode: String, salt: String = LicenseConfig.getSalt()): String {
        // 机器码【保留 '-'】，与 Claw / ActivationGenerator.py 完全一致（盐由 LicenseConfig 决定：固定盐 或 按应用名派生）
        val md5 = md5Hex(machineCode.trim() + salt)
        return format12(md5.substring(0, 12))
    }

    fun checkActivationCode(context: Context, inputActivationCode: String): Boolean {
        val machine = getMachineCode(context)
        val expected = genActivationCode(machine)
        return normalizeCode(inputActivationCode) == normalizeCode(expected)
    }

    fun activateIfValid(context: Context, inputActivationCode: String): Boolean {
        if (!checkActivationCode(context, inputActivationCode)) return false

        val machine = getMachineCode(context)
        val expected = genActivationCode(machine)
        val sp = context.getSharedPreferences(LicenseConfig.PREFS_NAME, Context.MODE_PRIVATE)
        sp.edit()
            .putString(LicenseConfig.KEY_ACTIVATED_MACHINE, machine)
            .putString(LicenseConfig.KEY_ACTIVATED_CODE, expected)
            .apply()
        return true
    }

    /**
     * 是否已激活：
     * - 已存的 machine 必须等于当前设备 machine
     * - 已存的 code 必须等于当前设备按同盐计算得到的 expected code
     */
    fun isActivated(context: Context): Boolean {
        val sp = context.getSharedPreferences(LicenseConfig.PREFS_NAME, Context.MODE_PRIVATE)
        val savedMachine = sp.getString(LicenseConfig.KEY_ACTIVATED_MACHINE, null) ?: return false
        val savedCode = sp.getString(LicenseConfig.KEY_ACTIVATED_CODE, null) ?: return false

        val currentMachine = getMachineCode(context)
        if (normalizeCode(savedMachine) != normalizeCode(currentMachine)) return false

        val expected = genActivationCode(currentMachine)
        return normalizeCode(savedCode) == normalizeCode(expected)
    }

    private fun getAndroidId(context: Context): String {
        // Android 8.0+：ANDROID_ID 对“同签名同用户”稳定；恢复出厂/换用户会变（符合换设备语义）
        val id = Settings.Secure.getString(context.contentResolver, Settings.Secure.ANDROID_ID)
        return (id ?: "UNKNOWN_ANDROID_ID").trim()
    }

    private fun md5Hex(input: String): String {
        val md = MessageDigest.getInstance("MD5")
        val bytes = md.digest(input.toByteArray(Charsets.UTF_8))
        val sb = StringBuilder(bytes.size * 2)
        for (b in bytes) {
            sb.append(String.format("%02x", b))
        }
        return sb.toString().lowercase(Locale.US)
    }

    private fun format12(hex12: String): String {
        val s = hex12.uppercase(Locale.US)
        return "${s.substring(0, 4)}-${s.substring(4, 8)}-${s.substring(8, 12)}"
    }

    private fun normalizeCode(code: String): String {
        return code.trim().replace("-", "").uppercase(Locale.US)
    }
}


package com.company.tunnelinspection.license

import java.security.MessageDigest
import java.security.NoSuchAlgorithmException
import java.util.Locale

/**
 * 一机一码离线授权配置。
 *
 * 与 Claw / 空间管道弯头计算 / scripts/ActivationGenerator.py 同一套方案：
 *  - 机器码 = MD5(AndroidId) 取前12位 -> XXXX-XXXX-XXXX（保留 '-'）
 *  - 激活码 = MD5(机器码 + 盐) 取前12位 -> XXXX-XXXX-XXXX（机器码保留 '-'，与算号器一致）
 *
 * 盐值（两种方式，任选其一）：
 *  1) SECRET_SALT 留空 ""（默认，推荐）：按 APP_NAME 自动派生盐，
 *     盐 = MD5(SALT_PEPPER + APP_NAME) 取前24位大写，与开发者端算号器 --app 完全一致，免维护。
 *  2) SECRET_SALT 填固定串：与开发者端 --salt 一致（向后兼容）。
 *
 * 注意：盐等同“发卡权”，不要提交到公开仓库；
 *      一旦改盐（或改 APP_NAME 改变派生盐），旧激活码全部失效，需重新发卡。
 */
object LicenseConfig {
    /** 派生盐用的「胡椒」：所有应用共用一份，必须与 ActivationGenerator.py 的 SALT_PEPPER 完全一致（含大小写）。 */
    const val SALT_PEPPER: String = "FISSION_LICENSE_PEPPER_V1"

    /** 应用名称：用于派生盐，也展示在激活页。 */
    const val APP_NAME: String = "管廊巡检"

    /**
     * 密钥盐：留空 = 按 APP_NAME 自动派生；非空 = 固定盐（与开发者端 --salt 一致）。
     */
    const val SECRET_SALT: String = ""

    /** SharedPreferences 名称 */
    const val PREFS_NAME: String = "license_prefs"

    /** 存储字段 */
    const val KEY_ACTIVATED_MACHINE: String = "activated_machine"
    const val KEY_ACTIVATED_CODE: String = "activated_code"

    /** 取得当前生效的盐：SECRET_SALT 非空用固定盐，否则按 APP_NAME 自动派生。 */
    fun getSalt(): String {
        return if (SECRET_SALT.isNotEmpty()) SECRET_SALT else deriveSalt(APP_NAME)
    }

    /**
     * 根据应用名确定性派生盐：MD5(PEPPER + appName) 取前24位大写。
     * 与 ActivationGenerator.py 的 derive_salt_from_app() 完全一致（注意是大写）。
     */
    fun deriveSalt(appName: String): String {
        return try {
            val md = MessageDigest.getInstance("MD5")
            val d = md.digest((SALT_PEPPER + appName).toByteArray(Charsets.UTF_8))
            val sb = StringBuilder(d.size * 2)
            for (b in d) sb.append(String.format("%02X", b))
            sb.substring(0, 24)
        } catch (e: NoSuchAlgorithmException) {
            ""
        }
    }
}

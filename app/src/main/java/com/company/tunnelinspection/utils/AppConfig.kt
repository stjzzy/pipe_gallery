package com.company.tunnelinspection.utils

/**
 * 应用级可配置项。
 *
 * 登录凭据原来散落在 LoginActivity 与 UserManager 两处硬编码，维护易错。
 * 这里集中管理：上线前改 DEFAULT_USERNAME / DEFAULT_PASSWORD 即可，
 * 或后续接入远程配置 / 服务器校验时只改本文件。
 */
object AppConfig {
    /** 默认登录用户名（演示用，生产环境请改为服务器校验或读取远程配置） */
    const val DEFAULT_USERNAME: String = "inspector"

    /** 默认登录密码（演示用，切勿提交真实口令到仓库） */
    const val DEFAULT_PASSWORD: String = "123456"
}

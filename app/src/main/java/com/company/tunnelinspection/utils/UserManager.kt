package com.company.tunnelinspection.utils

import android.content.Context
import android.content.SharedPreferences
import com.company.tunnelinspection.database.AppDatabase
import com.company.tunnelinspection.database.Role
import java.util.Date

class UserManager(private val context: Context) {
    private val sharedPreferences: SharedPreferences = 
        context.getSharedPreferences("user_preferences", Context.MODE_PRIVATE)
    
    companion object {
        @Volatile
        private var INSTANCE: UserManager? = null
        
        fun getInstance(context: Context): UserManager {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: UserManager(context).also { INSTANCE = it }
            }
        }
    }
    
    /**
     * 登录校验：改为走本地 users 表（首启由 TunnelInspectionApp 预置默认账号）。
     * 调用方应在 IO 协程中调用（suspend），避免阻塞主线程。
     */
    suspend fun login(username: String, password: String, role: Role): Boolean {
        val userDao = AppDatabase.getDatabase(context).userDao()
        val user = userDao.getUserByUsername(username)
        val isValid = user != null && user.password == password && user.role == role
        if (isValid && user != null) {
            userDao.updateLastLoginTime(user.userId, Date())
            saveUserInfo(user.username, user.role)
            return true
        }
        return false
    }
    
    fun logout() {
        sharedPreferences.edit().clear().apply()
    }

    /**
     * 修改当前登录用户密码：写回 users 表。调用方应在 IO 协程中调用（suspend）。
     * 返回是否成功（用户不存在或新密码为空则失败）。
     */
    suspend fun changePassword(newPassword: String): Boolean {
        val current = getCurrentUser() ?: return false
        if (newPassword.isBlank()) return false
        val userDao = AppDatabase.getDatabase(context).userDao()
        val user = userDao.getUserById(current.userId) ?: return false
        userDao.updatePassword(user.userId, newPassword)
        return true
    }
    
    fun isLoggedIn(): Boolean {
        return sharedPreferences.getString("username", null) != null
    }
    
    fun getCurrentUser(): UserInfo? {
        if (!isLoggedIn()) return null
        
        return UserInfo(
            userId = sharedPreferences.getString("username", "") ?: "",
            username = sharedPreferences.getString("username", "") ?: "",
            role = sharedPreferences.getString("role", Role.INSPECTOR.name) ?: Role.INSPECTOR.name
        )
    }
    
    private fun saveUserInfo(username: String, role: Role) {
        sharedPreferences.edit()
            .putString("username", username)
            .putString("role", role.name)
            .apply()
    }
}

data class UserInfo(
    val userId: String,
    val username: String,
    val role: String
)
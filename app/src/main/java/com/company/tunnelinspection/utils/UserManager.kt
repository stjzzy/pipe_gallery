package com.company.tunnelinspection.utils

import android.content.Context
import android.content.SharedPreferences
import com.company.tunnelinspection.database.Role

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
    
    fun login(username: String, password: String, role: Role): Boolean {
        // 简单验证逻辑
        val isValid = username == "inspector" && password == "123456"
        
        if (isValid) {
            saveUserInfo(username, role)
            return true
        }
        return false
    }
    
    fun logout() {
        sharedPreferences.edit().clear().apply()
    }
    
    fun isLoggedIn(): Boolean {
        return sharedPreferences.getString("username", null) != null
    }
    
    fun getCurrentUser(): UserInfo? {
        if (!isLoggedIn()) return null
        
        return UserInfo(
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
    val username: String,
    val role: String
)
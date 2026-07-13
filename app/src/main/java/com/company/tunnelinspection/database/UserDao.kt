package com.company.tunnelinspection.database

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow
import java.util.Date

@Dao
interface UserDao {
    @Insert
    suspend fun insertUser(user: User): Long
    
    @Update
    suspend fun updateUser(user: User)
    
    @Query("SELECT * FROM users WHERE userId = :userId")
    suspend fun getUserById(userId: String): User?
    
    @Query("SELECT * FROM users WHERE username = :username")
    suspend fun getUserByUsername(username: String): User?
    
    @Query("SELECT * FROM users ORDER BY username ASC")
    suspend fun getAllUsers(): List<User>
    
    @Query("SELECT * FROM users WHERE role = :role ORDER BY username ASC")
    suspend fun getUsersByRole(role: Role): List<User>
    
    @Query("DELETE FROM users WHERE userId = :userId")
    suspend fun deleteUser(userId: String)
    
    @Query("SELECT COUNT(*) FROM users WHERE role = :role")
    suspend fun getUserCountByRole(role: Role): Int
    
    @Query("UPDATE users SET lastLoginTime = :time WHERE userId = :userId")
    suspend fun updateLastLoginTime(userId: String, time: Date)

    @Query("UPDATE users SET password = :newPassword WHERE userId = :userId")
    suspend fun updatePassword(userId: String, newPassword: String)
}
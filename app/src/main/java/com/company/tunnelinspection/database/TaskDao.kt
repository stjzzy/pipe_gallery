package com.company.tunnelinspection.database

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface TaskDao {
    @Insert
    suspend fun insertTask(task: InspectionTask): Long
    
    @Update
    suspend fun updateTask(task: InspectionTask)
    
    @Query("SELECT * FROM tasks ORDER BY startDate DESC")
    fun getAllTasks(): Flow<List<InspectionTask>>
    
    @Query("SELECT * FROM tasks WHERE id = :id")
    suspend fun getTaskById(id: Long): InspectionTask?
    
    @Query("SELECT * FROM tasks WHERE assignedTo = :userId ORDER BY startDate DESC")
    fun getTasksByUser(userId: String): Flow<List<InspectionTask>>
    
    @Query("SELECT * FROM tasks WHERE status = 'PENDING' ORDER BY startDate ASC")
    fun getPendingTasks(): Flow<List<InspectionTask>>
    
    @Query("SELECT * FROM tasks WHERE status = 'IN_PROGRESS' ORDER BY startDate DESC")
    fun getInProgressTasks(): Flow<List<InspectionTask>>
    
    @Query("SELECT * FROM tasks WHERE status = 'COMPLETED' ORDER BY endDate DESC")
    fun getCompletedTasks(): Flow<List<InspectionTask>>
    
    @Query("SELECT * FROM tasks WHERE status = 'OVERDUE' ORDER BY startDate DESC")
    fun getOverdueTasks(): Flow<List<InspectionTask>>
    
    @Query("SELECT * FROM tasks WHERE inspectionType = :type ORDER BY startDate DESC")
    fun getTasksByType(type: InspectionType): Flow<List<InspectionTask>>
    
    @Query("SELECT * FROM tasks WHERE priority = :priority ORDER BY startDate DESC")
    fun getTasksByPriority(priority: Priority): Flow<List<InspectionTask>>
    
    @Query("SELECT * FROM tasks WHERE tunnelSection = :section ORDER BY startDate DESC")
    fun getTasksBySection(section: String): Flow<List<InspectionTask>>
    
    @Query("DELETE FROM tasks WHERE id = :id")
    suspend fun deleteTask(id: Long)
    
    @Query("SELECT COUNT(*) FROM tasks WHERE status = 'COMPLETED'")
    suspend fun getCompletedTaskCount(): Int
    
    @1Query("SELECT COUNT(*) FROM tasks WHERE status = 'OVERDUE'")
    suspend fun getOverdueTaskCount(): Int
    
    @Query("SELECT COUNT(*) FROM tasks WHERE assignedTo = :userId")
    suspend fun getTaskCountByUser(userId: String): Int
    
    @Query("UPDATE tasks SET status = 'COMPLETED', endDate = :endDate WHERE id = :id")
    suspend fun completeTask(id: Long, endDate: Date)
}
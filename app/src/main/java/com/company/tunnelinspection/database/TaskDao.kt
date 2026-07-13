package com.company.tunnelinspection.database

import androidx.room.*
import kotlinx.coroutines.flow.Flow
import java.util.Date

@Dao
interface TaskDao {
    @Insert
    suspend fun insertTask(task: InspectionTask): Long
    
    @Update
    suspend fun updateTask(task: InspectionTask)
    
    @Query("SELECT * FROM tasks ORDER BY startDate DESC")
    suspend fun getAllTasks(): List<InspectionTask>
    
    @Query("SELECT * FROM tasks WHERE id = :id")
    suspend fun getTaskById(id: Long): InspectionTask?
    
    @Query("SELECT * FROM tasks WHERE assignedTo = :userId ORDER BY startDate DESC")
    suspend fun getTasksByUser(userId: String): List<InspectionTask>
    
    @Query("SELECT * FROM tasks WHERE status = 'PENDING' ORDER BY startDate ASC")
    suspend fun getPendingTasks(): List<InspectionTask>
    
    @Query("SELECT * FROM tasks WHERE status = 'IN_PROGRESS' ORDER BY startDate DESC")
    suspend fun getInProgressTasks(): List<InspectionTask>
    
    @Query("SELECT * FROM tasks WHERE status = 'COMPLETED' ORDER BY endDate DESC")
    suspend fun getCompletedTasks(): List<InspectionTask>
    
    @Query("SELECT * FROM tasks WHERE status = 'OVERDUE' ORDER BY startDate DESC")
    suspend fun getOverdueTasks(): List<InspectionTask>
    
    @Query("SELECT * FROM tasks WHERE inspectionType = :type ORDER BY startDate DESC")
    suspend fun getTasksByType(type: InspectionType): List<InspectionTask>
    
    @Query("SELECT * FROM tasks WHERE priority = :priority ORDER BY startDate DESC")
    suspend fun getTasksByPriority(priority: Priority): List<InspectionTask>
    
    @Query("SELECT * FROM tasks WHERE tunnelSection = :section ORDER BY startDate DESC")
    suspend fun getTasksBySection(section: String): List<InspectionTask>
    
    @Query("DELETE FROM tasks WHERE id = :id")
    suspend fun deleteTask(id: Long)

    @Query("DELETE FROM tasks")
    suspend fun deleteAll()
    
    @Query("SELECT COUNT(*) FROM tasks WHERE status = 'COMPLETED'")
    suspend fun getCompletedTaskCount(): Int
    
    @Query("SELECT COUNT(*) FROM tasks WHERE status = 'OVERDUE'")
    suspend fun getOverdueTaskCount(): Int
    
    @Query("SELECT COUNT(*) FROM tasks WHERE assignedTo = :userId")
    suspend fun getTaskCountByUser(userId: String): Int
    
    @Query("UPDATE tasks SET status = 'COMPLETED', endDate = :endDate WHERE id = :id")
    suspend fun completeTask(id: Long, endDate: Date)

    @Query("UPDATE tasks SET status = 'IN_PROGRESS' WHERE id = :id AND status = 'PENDING'")
    suspend fun markInProgress(id: Long)
}
package com.company.tunnelinspection.database

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface InspectionDao {
    @Insert
    suspend fun insertRecord(record: InspectionRecord): Long
    
    @Update
    suspend fun updateRecord(record: InspectionRecord)
    
    @Query("SELECT * FROM inspections ORDER BY inspectionTime DESC")
    fun getAllRecords(): Flow<List<InspectionRecord>>
    
    @Query("SELECT * FROM inspections WHERE id = :id")
    suspend fun getRecordById(id: Long): InspectionRecord?
    
    @Query("SELECT * FROM inspections WHERE userId = :userId ORDER BY inspectionTime DESC")
    fun getRecordsByUser(userId: String): Flow<List<InspectionRecord>>
    
    @Query("SELECT * FROM inspections WHERE abnormalSeverity != 'NORMAL' ORDER BY inspectionTime DESC")
    fun getAbnormalRecords(): Flow<List<InspectionRecord>>
    
    @Query("SELECT * FROM inspections WHERE tunnelSection = :section ORDER BY inspectionTime DESC")
    fun getRecordsBySection(section: String): Flow<List<InspectionRecord>>
    
    @Query("SELECT * FROM inspections WHERE inspectionTime BETWEEN :startDate AND :endDate ORDER BY inspectionTime DESC")
    fun getRecordsByDateRange(startDate: Long, endDate: Long): Flow<List<InspectionRecord>>
    
    @Query("DELETE FROM inspections WHERE id = :id")
    suspend fun deleteRecord(id: Long)
    
    @Query("SELECT COUNT(*) FROM inspections WHERE status = 'COMPLETED'")
    suspend fun getCompletedCount(): Int
    
    @Query("SELECT COUNT(*) FROM inspections WHERE abnormalSeverity != 'NORMAL'")
    suspend fun getAbnormalCount(): Int
    
    @Query("SELECT * FROM inspections WHERE status = 'DRAFT' ORDER BY inspectionTime DESC")
    fun getDraftRecords(): Flow<List<InspectionRecord>>
    
    @Query("SELECT * FROM inspections WHERE status = 'SUBMITTED' ORDER BY inspectionTime DESC")
    fun getSubmittedRecords(): Flow<List<InspectionRecord>>
}
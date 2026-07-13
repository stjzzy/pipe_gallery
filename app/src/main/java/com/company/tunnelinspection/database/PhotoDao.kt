package com.company.tunnelinspection.database

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface PhotoDao {
    @Insert
    suspend fun insertPhoto(photo: InspectionPhoto): Long
    
    @Update
    suspend fun updatePhoto(photo: InspectionPhoto)
    
    @Query("SELECT * FROM photos WHERE inspectionId = :inspectionId ORDER BY photoTime DESC")
    suspend fun getPhotosByInspection(inspectionId: Long): List<InspectionPhoto>
    
    @Query("SELECT * FROM photos WHERE id = :id")
    suspend fun getPhotoById(id: Long): InspectionPhoto?
    
    @Query("SELECT * FROM photos ORDER BY photoTime DESC")
    suspend fun getAllPhotos(): List<InspectionPhoto>
    
    @Query("DELETE FROM photos WHERE id = :id")
    suspend fun deletePhoto(id: Long)

    @Query("DELETE FROM photos")
    suspend fun deleteAll()
    
    @Query("DELETE FROM photos WHERE inspectionId = :inspectionId")
    suspend fun deletePhotosByInspection(inspectionId: Long)
    
    @Query("SELECT COUNT(*) FROM photos WHERE inspectionId = :inspectionId")
    suspend fun getPhotoCountByInspection(inspectionId: Long): Int
    
    @Query("SELECT COUNT(*) FROM photos WHERE photoTime BETWEEN :startDate AND :endDate")
    suspend fun getPhotoCountByDateRange(startDate: Long, endDate: Long): Int
    
    @Query("SELECT * FROM photos WHERE description LIKE :searchTerm ORDER BY photoTime DESC")
    suspend fun searchPhotos(searchTerm: String): List<InspectionPhoto>
}
package com.company.tunnelinspection.database

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query

@Dao
interface SectionDao {
    @Insert
    suspend fun insert(section: Section): Long

    @Query("SELECT * FROM sections ORDER BY sortOrder ASC, name ASC")
    suspend fun getAllSections(): List<Section>

    @Query("SELECT COUNT(*) FROM sections")
    suspend fun count(): Int

    @Query("SELECT * FROM sections WHERE name = :name LIMIT 1")
    suspend fun getByName(name: String): Section?
}

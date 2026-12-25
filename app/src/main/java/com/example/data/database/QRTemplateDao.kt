package com.example.data.database

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface QRTemplateDao {
    @Query("SELECT * FROM qr_templates ORDER BY createdAt DESC")
    fun getAllTemplates(): Flow<List<QRTemplateEntity>>

    @Query("SELECT * FROM qr_templates ORDER BY createdAt DESC")
    suspend fun getAllTemplatesOnce(): List<QRTemplateEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTemplate(template: QRTemplateEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAllTemplates(templates: List<QRTemplateEntity>)

    @Delete
    suspend fun deleteTemplate(template: QRTemplateEntity)
}

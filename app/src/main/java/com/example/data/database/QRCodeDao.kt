package com.example.data.database

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface QRCodeDao {
    @Query("SELECT * FROM qr_codes ORDER BY isPinned DESC, timestamp DESC")
    fun getAllQRCodes(): Flow<List<QRCodeEntity>>

    @Query("SELECT * FROM qr_codes ORDER BY isPinned DESC, timestamp DESC")
    suspend fun getAllQRCodesOnce(): List<QRCodeEntity>

    @Query("SELECT * FROM qr_codes WHERE isScanned = :isScanned ORDER BY isPinned DESC, timestamp DESC")
    fun getQRCodesFiltered(isScanned: Boolean): Flow<List<QRCodeEntity>>

    @Query(
        "SELECT * FROM qr_codes WHERE title LIKE '%' || :query || '%' OR content LIKE '%' || :query || '%' OR note LIKE '%' || :query || '%' OR tags LIKE '%' || :query || '%' ORDER BY isPinned DESC, timestamp DESC"
    )
    fun searchQRCodes(query: String): Flow<List<QRCodeEntity>>

    @Query("SELECT * FROM qr_codes WHERE content = :content AND isScanned = :isScanned ORDER BY timestamp DESC LIMIT 1")
    suspend fun findLatestByContent(content: String, isScanned: Boolean): QRCodeEntity?

    @Query("SELECT * FROM qr_codes WHERE content = :content ORDER BY timestamp DESC LIMIT 1")
    suspend fun findAnyByContent(content: String): QRCodeEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertQRCode(qrCode: QRCodeEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(qrCodes: List<QRCodeEntity>)

    @Update
    suspend fun updateQRCode(qrCode: QRCodeEntity)

    @Delete
    suspend fun deleteQRCode(qrCode: QRCodeEntity)

    @Query("DELETE FROM qr_codes WHERE id IN (:ids)")
    suspend fun deleteByIds(ids: List<Int>)

    @Query("DELETE FROM qr_codes")
    suspend fun clearAll()

    @Query("SELECT * FROM qr_codes WHERE id = :id LIMIT 1")
    suspend fun getQRCodeById(id: Int): QRCodeEntity?
}

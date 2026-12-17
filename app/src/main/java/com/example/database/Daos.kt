package com.example.database

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface IslamicContentDao {
    @Query("SELECT * FROM islamic_contents ORDER BY isApprovedForRender ASC, createdAt DESC")
    fun observeAll(): Flow<List<IslamicContentEntity>>

    @Query("SELECT COUNT(*) FROM islamic_contents WHERE isApprovedForRender = 1")
    fun observeApprovedCount(): Flow<Int>

    @Query("SELECT COUNT(*) FROM islamic_contents WHERE isApprovedForRender = 1 AND isUsed = 0")
    fun observeUnusedCount(): Flow<Int>

    @Query("SELECT COUNT(*) FROM islamic_contents WHERE isAiGenerated = 1 AND isApprovedForRender = 0")
    fun observePendingApprovalCount(): Flow<Int>

    @Query("SELECT * FROM islamic_contents WHERE isApprovedForRender = 1")
    suspend fun getAllApproved(): List<IslamicContentEntity>

    @Query("SELECT * FROM islamic_contents WHERE isAiGenerated = 1 AND isApprovedForRender = 0 ORDER BY createdAt DESC")
    suspend fun getPendingAiDrafts(): List<IslamicContentEntity>

    @Query("SELECT * FROM islamic_contents WHERE id = :id LIMIT 1")
    suspend fun getById(id: Long): IslamicContentEntity?

    @Query("SELECT EXISTS(SELECT 1 FROM islamic_contents WHERE contentHash = :hash)")
    suspend fun existsByHash(hash: String): Boolean

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entity: IslamicContentEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(entities: List<IslamicContentEntity>)

    @Update
    suspend fun update(entity: IslamicContentEntity)

    @Delete
    suspend fun delete(entity: IslamicContentEntity)

    @Query("UPDATE islamic_contents SET isUsed = 1, usedCount = usedCount + 1, lastUsedAt = :usedAt WHERE id = :id")
    suspend fun markUsed(id: Long, usedAt: Long)

    @Query("UPDATE islamic_contents SET isUsed = 0 WHERE isApprovedForRender = 1")
    suspend fun resetAllUsedFlags()

    @Query("UPDATE islamic_contents SET isApprovedForRender = 1 WHERE id = :id")
    suspend fun approveContent(id: Long)
}

@Dao
interface VideoTemplateDao {
    @Query("SELECT * FROM video_templates ORDER BY isDefault DESC, updatedAt DESC")
    fun observeAll(): Flow<List<VideoTemplateEntity>>

    @Query("SELECT * FROM video_templates WHERE isDefault = 1 LIMIT 1")
    fun observeDefault(): Flow<VideoTemplateEntity?>

    @Query("SELECT * FROM video_templates WHERE isDefault = 1 LIMIT 1")
    suspend fun getDefaultTemplate(): VideoTemplateEntity?

    @Query("SELECT * FROM video_templates WHERE id = :id LIMIT 1")
    suspend fun getById(id: Long): VideoTemplateEntity?

    @Query("SELECT * FROM video_templates")
    suspend fun getAllOnce(): List<VideoTemplateEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(template: VideoTemplateEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(templates: List<VideoTemplateEntity>)

    @Update
    suspend fun update(template: VideoTemplateEntity)

    @Delete
    suspend fun delete(template: VideoTemplateEntity)

    @Query("UPDATE video_templates SET isDefault = 0")
    suspend fun clearDefaultFlags()

    @Query("UPDATE video_templates SET isDefault = 1 WHERE id = :id")
    suspend fun setDefaultById(id: Long)
}

@Dao
interface GeneratedVideoDao {
    @Query("SELECT * FROM generated_videos ORDER BY createdAt DESC")
    fun observeAll(): Flow<List<GeneratedVideoEntity>>

    @Query("SELECT * FROM generated_videos WHERE dateKey = :dateKey AND status = 'COMPLETED' ORDER BY createdAt DESC")
    fun observeByDate(dateKey: String): Flow<List<GeneratedVideoEntity>>

    @Query("SELECT COUNT(*) FROM generated_videos WHERE dateKey = :dateKey AND status = 'COMPLETED'")
    fun observeCountForDate(dateKey: String): Flow<Int>

    @Query("SELECT COUNT(*) FROM generated_videos WHERE dateKey = :dateKey AND status = 'COMPLETED'")
    suspend fun getCompletedCountForDate(dateKey: String): Int

    @Query("SELECT EXISTS(SELECT 1 FROM generated_videos WHERE dateKey = :dateKey AND contentHash = :contentHash AND status = 'COMPLETED')")
    suspend fun wasHashUsedOnDate(dateKey: String, contentHash: String): Boolean

    @Query("SELECT EXISTS(SELECT 1 FROM generated_videos WHERE dateKey = :dateKey AND slotKey = :slotKey AND status = 'COMPLETED')")
    suspend fun isSlotCompletedForDate(dateKey: String, slotKey: String): Boolean

    @Query("SELECT * FROM generated_videos WHERE id = :id LIMIT 1")
    suspend fun getById(id: Long): GeneratedVideoEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(video: GeneratedVideoEntity): Long

    @Update
    suspend fun update(video: GeneratedVideoEntity)

    @Delete
    suspend fun delete(video: GeneratedVideoEntity)
}

@Dao
interface AutomationJobLogDao {
    @Query("SELECT * FROM automation_job_logs ORDER BY createdAt DESC LIMIT 30")
    fun observeRecentLogs(): Flow<List<AutomationJobLogEntity>>

    @Query("SELECT * FROM automation_job_logs WHERE jobId = :jobId LIMIT 1")
    suspend fun getByJobId(jobId: String): AutomationJobLogEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(log: AutomationJobLogEntity)
}

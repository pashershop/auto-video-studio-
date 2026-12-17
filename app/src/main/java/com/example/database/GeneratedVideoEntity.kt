package com.example.database

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "generated_videos")
data class GeneratedVideoEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val title: String,
    val filePath: String,
    val mediaStoreUri: String = "",
    val thumbnailPath: String = "",
    val dateKey: String,
    val slotKey: String,
    val category: String,
    val contentId: Long,
    val contentHash: String,
    val contentSourceType: String,
    val contentOriginLabel: String,
    val templateId: Long,
    val durationSeconds: Int,
    val width: Int,
    val height: Int,
    val fileSizeBytes: Long,
    val status: String = "COMPLETED",
    val errorMessage: String = "",
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "automation_job_logs")
data class AutomationJobLogEntity(
    @PrimaryKey val jobId: String,
    val dateKey: String,
    val slotKey: String,
    val status: String,
    val message: String,
    val contentHash: String = "",
    val createdAt: Long = System.currentTimeMillis(),
    val completedAt: Long = 0L
)

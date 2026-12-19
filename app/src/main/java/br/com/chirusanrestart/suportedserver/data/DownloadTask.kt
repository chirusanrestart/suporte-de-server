package br.com.chirusanrestart.suportedserver.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "download_tasks")
data class DownloadTask(
    @PrimaryKey val id: String,
    val ownerId: String,
    val title: String,
    val sourceUrl: String,
    val kind: TaskKind,
    val status: TaskStatus = TaskStatus.QUEUED,
    val progressPercent: Int = 0,
    val createdAtEpochMs: Long,
    val updatedAtEpochMs: Long
)

package br.com.chirusanrestart.suportedserver.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface TaskDao {
    @Query("SELECT * FROM download_tasks WHERE ownerId = :ownerId ORDER BY createdAtEpochMs DESC")
    fun observeForOwner(ownerId: String): Flow<List<DownloadTask>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(task: DownloadTask)

    @Query("UPDATE download_tasks SET status = :status, updatedAtEpochMs = :updatedAt WHERE id = :taskId AND ownerId = :ownerId")
    suspend fun updateStatus(taskId: String, ownerId: String, status: TaskStatus, updatedAt: Long)

    @Query("DELETE FROM download_tasks WHERE id = :taskId AND ownerId = :ownerId")
    suspend fun delete(taskId: String, ownerId: String)
}

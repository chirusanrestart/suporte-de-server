package br.com.chirusanrestart.suportedserver.data

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "download_history")
data class DownloadHistoryEntity(
    @PrimaryKey val id: String,
    val mediaUrl: String,
    val mode: String,
    val status: String,
    val receivedBytes: Long = 0L,
    val totalBytes: Long? = null,
    val filePath: String? = null,
    val fileName: String? = null,
    val errorMessage: String? = null,
    val createdAt: Long,
    val updatedAt: Long
)

@Dao
interface DownloadHistoryDao {
    @Query("SELECT * FROM download_history ORDER BY createdAt DESC")
    fun observeAll(): Flow<List<DownloadHistoryEntity>>

    @Query("SELECT * FROM download_history WHERE id = :id LIMIT 1")
    suspend fun findById(id: String): DownloadHistoryEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(item: DownloadHistoryEntity)

    @Query("DELETE FROM download_history WHERE id = :id")
    suspend fun deleteById(id: String)
}

@Database(
    entities = [DownloadHistoryEntity::class],
    version = 1,
    exportSchema = false
)
abstract class DownloadHistoryDatabase : RoomDatabase() {
    abstract fun downloadHistoryDao(): DownloadHistoryDao
}

object DownloadHistoryStore {
    private const val STATUS_QUEUED = "QUEUED"
    private const val STATUS_RUNNING = "RUNNING"
    private const val STATUS_WAITING_WIFI = "WAITING_WIFI"
    private const val STATUS_COMPLETED = "COMPLETED"
    private const val STATUS_FAILED = "FAILED"
    private const val STATUS_CANCELLED = "CANCELLED"

    @Volatile
    private var database: DownloadHistoryDatabase? = null

    private fun dao(context: Context): DownloadHistoryDao {
        val instance = database ?: synchronized(this) {
            database ?: Room.databaseBuilder(
                context.applicationContext,
                DownloadHistoryDatabase::class.java,
                "download-history.db"
            ).build().also { database = it }
        }
        return instance.downloadHistoryDao()
    }

    fun observeAll(context: Context): Flow<List<DownloadHistoryEntity>> =
        dao(context).observeAll()

    suspend fun insertQueued(
        context: Context,
        id: String,
        mediaUrl: String,
        mode: String
    ) {
        val now = System.currentTimeMillis()
        dao(context).upsert(
            DownloadHistoryEntity(
                id = id,
                mediaUrl = mediaUrl,
                mode = mode,
                status = STATUS_QUEUED,
                createdAt = now,
                updatedAt = now
            )
        )
    }

    suspend fun setRunning(context: Context, id: String) {
        update(context, id) {
            it.copy(status = STATUS_RUNNING, errorMessage = null, updatedAt = System.currentTimeMillis())
        }
    }

    suspend fun setWaitingForWifi(context: Context, id: String) {
        update(context, id) {
            it.copy(status = STATUS_WAITING_WIFI, updatedAt = System.currentTimeMillis())
        }
    }

    suspend fun setProgress(
        context: Context,
        id: String,
        receivedBytes: Long,
        totalBytes: Long?
    ) {
        update(context, id) {
            it.copy(
                status = STATUS_RUNNING,
                receivedBytes = receivedBytes,
                totalBytes = totalBytes,
                updatedAt = System.currentTimeMillis()
            )
        }
    }

    suspend fun setCompleted(
        context: Context,
        id: String,
        filePath: String,
        fileName: String
    ) {
        update(context, id) {
            it.copy(
                status = STATUS_COMPLETED,
                filePath = filePath,
                fileName = fileName,
                errorMessage = null,
                updatedAt = System.currentTimeMillis()
            )
        }
    }

    suspend fun setFailed(context: Context, id: String, message: String) {
        update(context, id) {
            it.copy(
                status = STATUS_FAILED,
                errorMessage = message,
                updatedAt = System.currentTimeMillis()
            )
        }
    }

    suspend fun setCancelled(context: Context, id: String) {
        update(context, id) {
            it.copy(status = STATUS_CANCELLED, updatedAt = System.currentTimeMillis())
        }
    }

    suspend fun delete(context: Context, id: String) {
        dao(context).deleteById(id)
    }

    private suspend fun update(
        context: Context,
        id: String,
        transform: (DownloadHistoryEntity) -> DownloadHistoryEntity
    ) {
        val historyDao = dao(context)
        val current = historyDao.findById(id) ?: return
        historyDao.upsert(transform(current))
    }
}

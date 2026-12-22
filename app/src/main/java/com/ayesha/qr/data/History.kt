package com.ayesha.qr.data

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Delete
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import kotlinx.coroutines.flow.Flow

/** One scanned or created code. [fg]/[bg] are the colours a created code was made with. */
@Entity(tableName = "history")
data class HistoryItem(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val content: String,
    val type: String,
    val scanned: Boolean,
    val createdAt: Long,
    val fg: Int? = null,
    val bg: Int? = null,
) {
    val qrType: QrType get() = QrType.entries.firstOrNull { it.name == type } ?: QrType.Text
}

@Dao
interface HistoryDao {
    @Query("SELECT * FROM history ORDER BY createdAt DESC")
    fun all(): Flow<List<HistoryItem>>

    @Insert
    suspend fun insert(item: HistoryItem): Long

    @Delete
    suspend fun delete(item: HistoryItem)

    @Query("DELETE FROM history WHERE content = :content AND scanned = :scanned")
    suspend fun deleteSame(content: String, scanned: Boolean)

    @Query("DELETE FROM history")
    suspend fun clear()
}

@Database(entities = [HistoryItem::class], version = 1, exportSchema = false)
abstract class AppDatabase : RoomDatabase() {
    abstract fun history(): HistoryDao

    companion object {
        @Volatile private var instance: AppDatabase? = null

        fun get(context: Context): AppDatabase = instance ?: synchronized(this) {
            instance ?: Room.databaseBuilder(context.applicationContext, AppDatabase::class.java, "qr.db").build().also { instance = it }
        }
    }
}

/** The history as the screens use it. Scanning or saving the same code again moves it to the top. */
class HistoryRepository(private val dao: HistoryDao) {
    val items: Flow<List<HistoryItem>> = dao.all()

    suspend fun record(content: String, scanned: Boolean, fg: Int? = null, bg: Int? = null) {
        dao.deleteSame(content, scanned)
        dao.insert(HistoryItem(content = content, type = QrType.detect(content).name, scanned = scanned, createdAt = System.currentTimeMillis(), fg = fg, bg = bg))
    }

    suspend fun delete(item: HistoryItem) = dao.delete(item)

    suspend fun clear() = dao.clear()
}

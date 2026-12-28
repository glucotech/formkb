package com.example.data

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

@Entity(tableName = "recent_exports")
data class ExportRecord(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val fileName: String,
    val presetTitle: String,
    val internalPath: String,
    val publicUriString: String,
    val format: String, // JPG, PNG, PDF
    val widthPx: Int,
    val heightPx: Int,
    val sizeBytes: Long,
    val timestamp: Long = System.currentTimeMillis(),
)

@Dao
interface ExportRecordDao {
    @Query("SELECT * FROM recent_exports ORDER BY timestamp DESC LIMIT 50")
    fun getAll(): Flow<List<ExportRecord>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(record: ExportRecord): Long

    @Query("DELETE FROM recent_exports WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM recent_exports")
    suspend fun clearAll()
}

@Database(entities = [ExportRecord::class], version = 1, exportSchema = false)
abstract class PortalSizeDatabase : RoomDatabase() {
    abstract fun exportRecordDao(): ExportRecordDao

    companion object {
        @Volatile
        private var INSTANCE: PortalSizeDatabase? = null

        fun getInstance(context: Context): PortalSizeDatabase =
            INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    PortalSizeDatabase::class.java,
                    "portalsize.db",
                ).build().also { INSTANCE = it }
            }
    }
}

class ExportRepository(private val dao: ExportRecordDao) {
    val recentExports: Flow<List<ExportRecord>> = dao.getAll()

    suspend fun recordExport(record: ExportRecord): Long = dao.insert(record)

    suspend fun deleteExport(id: Long) = dao.deleteById(id)

    suspend fun clearAllExports() = dao.clearAll()
}

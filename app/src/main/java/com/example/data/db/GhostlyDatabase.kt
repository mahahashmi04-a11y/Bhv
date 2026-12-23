package com.example.data.db

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "messages")
data class ChatMessageEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val role: String, // "user", "assistant", "system"
    val content: String,
    val provider: String, // "Gemini", "Groq", "Agent", "Local"
    val hasImage: Boolean = false,
    val timestamp: Long = System.currentTimeMillis()
)

@Entity(tableName = "agent_tasks")
data class AgentTaskEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val goal: String,
    val status: String, // "RUNNING", "PAUSED", "WAITING_USER", "COMPLETED", "FAILED", "STOPPED"
    val summary: String = "",
    val stepCount: Int = 0,
    val provider: String = "",
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "agent_steps",
    foreignKeys = [
        ForeignKey(
            entity = AgentTaskEntity::class,
            parentColumns = ["id"],
            childColumns = ["taskId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("taskId")]
)
data class AgentStepEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val taskId: Long,
    val stepIndex: Int,
    val actionType: String,
    val actionDetail: String,
    val thought: String,
    val status: String, // "OK", "WAITING", "ERROR"
    val timestamp: Long = System.currentTimeMillis()
)

@Dao
interface ChatDao {
    @Query("SELECT * FROM messages ORDER BY timestamp ASC")
    fun observeMessages(): Flow<List<ChatMessageEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(message: ChatMessageEntity): Long

    @Query("DELETE FROM messages")
    suspend fun clearAll()
}

@Dao
interface AgentDao {
    @Query("SELECT * FROM agent_tasks ORDER BY createdAt DESC")
    fun observeTasks(): Flow<List<AgentTaskEntity>>

    @Query("SELECT * FROM agent_steps WHERE taskId = :taskId ORDER BY stepIndex ASC, id ASC")
    fun observeStepsForTask(taskId: Long): Flow<List<AgentStepEntity>>

    @Query("SELECT * FROM agent_steps ORDER BY timestamp DESC LIMIT 40")
    fun observeRecentSteps(): Flow<List<AgentStepEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTask(task: AgentTaskEntity): Long

    @Query(
        "UPDATE agent_tasks SET status = :status, summary = :summary, stepCount = :stepCount, provider = :provider, updatedAt = :updatedAt WHERE id = :taskId"
    )
    suspend fun updateTask(
        taskId: Long,
        status: String,
        summary: String,
        stepCount: Int,
        provider: String,
        updatedAt: Long = System.currentTimeMillis()
    )

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertStep(step: AgentStepEntity): Long

    @Query("DELETE FROM agent_tasks WHERE id = :taskId")
    suspend fun deleteTask(taskId: Long)

    @Query("DELETE FROM agent_tasks")
    suspend fun clearAllTasks()
}

@Database(
    entities = [ChatMessageEntity::class, AgentTaskEntity::class, AgentStepEntity::class],
    version = 1,
    exportSchema = false
)
abstract class GhostlyDatabase : RoomDatabase() {
    abstract fun chatDao(): ChatDao
    abstract fun agentDao(): AgentDao

    companion object {
        @Volatile
        private var INSTANCE: GhostlyDatabase? = null

        fun getInstance(context: Context): GhostlyDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    GhostlyDatabase::class.java,
                    "ghostly.db"
                ).fallbackToDestructiveMigration(dropAllTables = true).build().also { INSTANCE = it }
            }
        }
    }
}

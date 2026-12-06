package com.builttolast.app.data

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
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "profile")
data class ProfileEntity(
    @PrimaryKey val id: Int = 1,
    val age: Int,
    val sex: String,
    val heightCm: Double,
    val bodyWeight: Double,
    val unit: String,
    val experience: String,
    /** Comma-separated Equipment names. */
    val equipment: String,
    /** Comma-separated ISO day numbers, 1 = Monday. */
    val trainingDays: String,
    val minutesPerSession: Int,
    val workoutHour: Int,
    val workoutMinute: Int,
    val goalMode: String,
    val focus: String,
    val targetMonths: Int,
    val startEpochDay: Long,
)

@Entity(tableName = "session")
data class SessionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    /** Position in the plan; the next workout is the number of finished ones. */
    val sequence: Int,
    val title: String,
    val week: Int,
    val phase: String,
    val epochDay: Long,
    val startedAt: Long,
    val finishedAt: Long? = null,
    /** 1 (very low) to 5 (great). */
    val energy: Int = 3,
    /** 1 (none) to 5 (very sore). */
    val soreness: Int = 2,
    val lighter: Boolean = false,
    val notes: String = "",
)

@Entity(tableName = "set_log")
data class SetEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val sessionId: Long,
    val exerciseId: String,
    val setNumber: Int,
    val weight: Double?,
    /** Reps, or seconds for timed holds, or minutes for cardio. */
    val reps: Int?,
    val unit: String,
    val loggedAt: Long,
)

/** A lasting swap: whenever the plan picks `originalId`, use `replacementId` instead. */
@Entity(tableName = "swap")
data class SwapEntity(
    @PrimaryKey val originalId: String,
    val replacementId: String,
)

@Dao
interface AppDao {
    @Query("SELECT * FROM profile WHERE id = 1")
    fun profile(): Flow<ProfileEntity?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun saveProfile(p: ProfileEntity)

    @Query("SELECT * FROM session ORDER BY startedAt DESC")
    fun sessions(): Flow<List<SessionEntity>>

    @Query("SELECT * FROM session WHERE finishedAt IS NULL ORDER BY startedAt DESC LIMIT 1")
    suspend fun openSession(): SessionEntity?

    @Query("SELECT COUNT(*) FROM session WHERE finishedAt IS NOT NULL")
    suspend fun finishedCount(): Int

    @Insert
    suspend fun insertSession(s: SessionEntity): Long

    @Update
    suspend fun updateSession(s: SessionEntity)

    @Query("DELETE FROM session WHERE id = :id")
    suspend fun deleteSession(id: Long)

    @Query("DELETE FROM set_log WHERE sessionId = :id")
    suspend fun deleteSetsFor(id: Long)

    @Query("SELECT * FROM session WHERE id = :id")
    suspend fun session(id: Long): SessionEntity?

    @Query("SELECT * FROM set_log ORDER BY loggedAt DESC")
    fun allSets(): Flow<List<SetEntity>>

    @Query("SELECT * FROM set_log WHERE sessionId = :sessionId ORDER BY exerciseId, setNumber")
    suspend fun setsFor(sessionId: Long): List<SetEntity>

    /** Sets for one exercise from finished sessions, newest session first. */
    @Query(
        """SELECT set_log.* FROM set_log JOIN session ON session.id = set_log.sessionId
           WHERE set_log.exerciseId = :exerciseId AND session.finishedAt IS NOT NULL
           ORDER BY session.startedAt DESC, set_log.setNumber ASC"""
    )
    suspend fun historyFor(exerciseId: String): List<SetEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSet(s: SetEntity): Long

    @Query("DELETE FROM set_log WHERE sessionId = :sessionId AND exerciseId = :exerciseId AND setNumber = :setNumber")
    suspend fun deleteSet(sessionId: Long, exerciseId: String, setNumber: Int)

    @Query("SELECT * FROM swap")
    fun swaps(): Flow<List<SwapEntity>>

    @Query("SELECT * FROM swap")
    suspend fun swapsNow(): List<SwapEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun saveSwap(s: SwapEntity)

    @Query("DELETE FROM swap WHERE originalId = :originalId")
    suspend fun clearSwap(originalId: String)
}

@Database(
    entities = [ProfileEntity::class, SessionEntity::class, SetEntity::class, SwapEntity::class],
    version = 1,
    exportSchema = false,
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun dao(): AppDao

    companion object {
        @Volatile private var instance: AppDatabase? = null

        fun get(context: Context): AppDatabase = instance ?: synchronized(this) {
            instance ?: Room.databaseBuilder(context.applicationContext, AppDatabase::class.java, "built_to_last.db")
                .build().also { instance = it }
        }
    }
}

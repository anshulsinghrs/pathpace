package com.example.data.local

import android.content.Context
import androidx.room.*
import com.example.data.model.ActivityEntity
import com.example.data.model.ChallengeEntity
import com.example.data.model.UserProfile
import kotlinx.coroutines.flow.Flow

@Dao
interface UserDao {
    @Query("SELECT * FROM user_profile WHERE id = :userId LIMIT 1")
    fun getUserProfile(userId: String = "current_user"): Flow<UserProfile?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertUserProfile(profile: UserProfile)
}

@Dao
interface ActivityDao {
    @Query("SELECT * FROM activities ORDER BY startTime DESC")
    fun getAllActivities(): Flow<List<ActivityEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertActivity(activity: ActivityEntity)

    @Query("DELETE FROM activities WHERE id = :id")
    suspend fun deleteActivityById(id: Long)

    @Query("SELECT SUM(distanceKm) FROM activities")
    fun getTotalDistance(): Flow<Double?>

    @Query("SELECT SUM(durationSec) FROM activities")
    fun getTotalDuration(): Flow<Long?>

    @Query("SELECT SUM(caloriesBurned) FROM activities")
    fun getTotalCalories(): Flow<Int?>
}

@Dao
interface ChallengeDao {
    @Query("SELECT * FROM challenges ORDER BY deadline ASC")
    fun getAllChallenges(): Flow<List<ChallengeEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertChallenge(challenge: ChallengeEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertChallenges(challenges: List<ChallengeEntity>)

    @Query("UPDATE challenges SET currentDistance = :currentDistance, isCompleted = :isCompleted, isSynced = 0 WHERE id = :id")
    suspend fun updateChallengeProgress(id: String, currentDistance: Double, isCompleted: Boolean)

}

@Database(
    entities = [UserProfile::class, ActivityEntity::class, ChallengeEntity::class],
    version = 1,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun userDao(): UserDao
    abstract fun activityDao(): ActivityDao
    abstract fun challengeDao(): ChallengeDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun getDatabase(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "path_pace_database"
                )
                    .fallbackToDestructiveMigration()
                    .build()
                INSTANCE = instance
                instance
            }
        }
    }
}

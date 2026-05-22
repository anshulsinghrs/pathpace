package com.example.data.repository

import com.example.data.local.ActivityDao
import com.example.data.local.ChallengeDao
import com.example.data.local.UserDao
import com.example.data.model.ActivityEntity
import com.example.data.model.ChallengeEntity
import com.example.data.model.UserProfile
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.firstOrNull
import java.util.UUID

class FitnessRepository(
    private val userDao: UserDao,
    private val activityDao: ActivityDao,
    private val challengeDao: ChallengeDao
) {
    val userProfile: Flow<UserProfile?> = userDao.getUserProfile()
    val allActivities: Flow<List<ActivityEntity>> = activityDao.getAllActivities()
    val allChallenges: Flow<List<ChallengeEntity>> = challengeDao.getAllChallenges()

    val totalDistance: Flow<Double?> = activityDao.getTotalDistance()
    val totalDuration: Flow<Long?> = activityDao.getTotalDuration()
    val totalCalories: Flow<Int?> = activityDao.getTotalCalories()

    private var syncToken: String = ""

    fun setSyncToken(token: String) {
        syncToken = token
    }

    fun getSyncToken(): String = syncToken

    // Sync user profile to the cloud
    suspend fun syncProfileWithCloud(): Boolean {
        if (syncToken.isEmpty()) return false
        try {
            val localProfile = userDao.getUserProfile().firstOrNull() ?: return false
            val api = com.example.data.api.RetrofitClient.getService()
            val updateReq = com.example.data.api.ProfileUpdateRequest(
                name = localProfile.name,
                bio = localProfile.bio,
                age = localProfile.age,
                gender = localProfile.gender,
                city = localProfile.city,
                fitnessLevel = localProfile.fitnessLevel,
                preferredActivity = localProfile.preferredActivity
            )
            val response = api.updateProfile("Bearer $syncToken", updateReq)
            if (response.isSuccessful && response.body() != null) {
                userDao.insertUserProfile(response.body()!!)
                return true
            }
        } catch (e: Exception) {
            android.util.Log.e("FitnessRepository", "Profile sync failed: ${e.localizedMessage}")
        }
        return false
    }

    // Sync unsynced activities to cloud and pull public social feed
    suspend fun syncActivitiesWithCloud(): Boolean {
        if (syncToken.isEmpty()) return false
        var anySuccess = false
        try {
            val api = com.example.data.api.RetrofitClient.getService()
            val localActivities = activityDao.getAllActivities().firstOrNull() ?: emptyList()
            
            // 1. Upload unsynced workouts
            val unsynced = localActivities.filter { !it.isSynced }
            for (act in unsynced) {
                val uploadReq = com.example.data.api.ActivityUploadRequest(
                    type = act.type,
                    startTime = act.startTime,
                    durationSec = act.durationSec,
                    distanceKm = act.distanceKm,
                    avgSpeedKmH = act.avgSpeedKmH,
                    caloriesBurned = act.caloriesBurned,
                    elevationGainM = act.elevationGainM,
                    routePointsString = act.routePointsString,
                    title = act.title,
                    privacy = act.privacy
                )
                val response = api.uploadActivity("Bearer $syncToken", uploadReq)
                if (response.isSuccessful && response.body() != null) {
                    val serverAct = response.body()!!
                    // Remove temporary unsynced entity, insert final synced entity with server ID
                    activityDao.deleteActivityById(act.id)
                    activityDao.insertActivity(serverAct.copy(isSynced = true))
                    anySuccess = true
                }
            }

            // 2. Load latest activities from global feed
            val feedResponse = api.getFeed("Bearer $syncToken")
            if (feedResponse.isSuccessful && feedResponse.body() != null) {
                val remoteActivities = feedResponse.body()!!
                val currentLocalActs = activityDao.getAllActivities().firstOrNull() ?: emptyList()
                val localIds = currentLocalActs.map { it.id }.toSet()
                
                for (remoteAct in remoteActivities) {
                    if (!localIds.contains(remoteAct.id)) {
                        activityDao.insertActivity(remoteAct.copy(isSynced = true))
                        anySuccess = true
                    }
                }
            }
            return true
        } catch (e: Exception) {
            android.util.Log.e("FitnessRepository", "Activity sync failed: ${e.localizedMessage}")
        }
        return anySuccess
    }

    // Sync challenge progress to cloud and fetch active challenges
    suspend fun syncChallengesWithCloud(): Boolean {
        if (syncToken.isEmpty()) return false
        var anySuccess = false
        try {
            val api = com.example.data.api.RetrofitClient.getService()
            val localChallenges = challengeDao.getAllChallenges().firstOrNull() ?: emptyList()
            
            // 1. Upload unsynced challenge updates
            val unsynced = localChallenges.filter { !it.isSynced }
            for (ch in unsynced) {
                val progressReq = com.example.data.api.ChallengeProgressRequest(
                    currentDistance = ch.currentDistance,
                    isCompleted = ch.isCompleted
                )
                val response = api.updateChallengeProgress("Bearer $syncToken", ch.id, progressReq)
                if (response.isSuccessful) {
                    challengeDao.insertChallenge(ch.copy(isSynced = true))
                    anySuccess = true
                }
            }

            // 2. Fetch challenges from cloud
            val chResponse = api.getChallenges("Bearer $syncToken")
            if (chResponse.isSuccessful && chResponse.body() != null) {
                val remoteChallenges = chResponse.body()!!
                val localMap = localChallenges.associateBy { it.id }
                
                for (remoteCh in remoteChallenges) {
                    val localCh = localMap[remoteCh.id]
                    if (localCh == null) {
                        challengeDao.insertChallenge(remoteCh.copy(isSynced = true))
                        anySuccess = true
                    } else if (remoteCh.currentDistance > localCh.currentDistance) {
                        challengeDao.insertChallenge(remoteCh.copy(isSynced = true))
                        anySuccess = true
                    }
                }
            }
            return true
        } catch (e: Exception) {
            android.util.Log.e("FitnessRepository", "Challenge sync failed: ${e.localizedMessage}")
        }
        return anySuccess
    }

    suspend fun saveUserProfile(profile: UserProfile) {
        userDao.insertUserProfile(profile)
    }

    suspend fun recordActivity(activity: ActivityEntity) {
        val unsyncedActivity = activity.copy(isSynced = false)
        activityDao.insertActivity(unsyncedActivity)
        // Also update challenges after writing activity
        updateChallengeProgresses(unsyncedActivity)
    }

    suspend fun deleteActivity(id: Long) {
        activityDao.deleteActivityById(id)
    }

    suspend fun addChallenge(challenge: ChallengeEntity) {
        challengeDao.insertChallenge(challenge.copy(isSynced = false))
    }

    private suspend fun updateChallengeProgresses(activity: ActivityEntity) {
        val challengesList = allChallenges.firstOrNull() ?: return
        for (challenge in challengesList) {
            if (challenge.isCompleted) continue
            
            val isMatchingCategory = when (challenge.category) {
                "CYCLING" -> activity.type.contains("CYCLING", ignoreCase = true)
                "WALKING" -> activity.type.contains("WALKING", ignoreCase = true) || activity.type.contains("RUNNING", ignoreCase = true)
                else -> true
            }

            if (isMatchingCategory) {
                val newDist = challenge.currentDistance + activity.distanceKm
                val completed = newDist >= challenge.targetDistance
                challengeDao.updateChallengeProgress(
                    id = challenge.id,
                    currentDistance = if (completed) challenge.targetDistance else newDist,
                    isCompleted = completed
                )
                
                // If a challenge is completed, also grant XP to user
                if (completed) {
                    val user = userProfile.firstOrNull()
                    if (user != null) {
                        val addedXp = 100
                        val rawXp = user.xp + addedXp
                        val newLevel = (rawXp / 200) + 1
                        val updatedUser = user.copy(
                            xp = rawXp,
                            level = newLevel
                        )
                        saveUserProfile(updatedUser)
                    }
                }
            }
        }
    }

    suspend fun populateInitialDataIfEmpty() {
        // Seed user profile if null
        val existingProfile = userProfile.firstOrNull()
        if (existingProfile == null) {
            val defaultProfile = UserProfile(
                name = "Ethan Brooks",
                email = "ethan.brooks@pathpace.com",
                bio = "Passionate cyclist and commuter. Training for the Big Sur annual cycle sprint. 🚲",
                age = 29,
                gender = "Male",
                city = "San Francisco, CA",
                fitnessLevel = "Athletic",
                preferredActivity = "CYCLING",
                xp = 350,
                level = 3,
                isPremium = false,
                profilePhotoUrl = ""
            )
            saveUserProfile(defaultProfile)
        }

        // Seed activities if empty
        val existingActivities = allActivities.firstOrNull()
        if (existingActivities.isNullOrEmpty()) {
            val defaultActivities = listOf(
                ActivityEntity(
                    type = "CYCLING",
                    startTime = System.currentTimeMillis() - 86400000L * 2, // 2 days ago
                    durationSec = 3600 + 1200, // 1h 20m
                    distanceKm = 24.5,
                    avgSpeedKmH = 18.3,
                    caloriesBurned = 620,
                    elevationGainM = 150.0,
                    routePointsString = "37.7749,-122.4194;37.7849,-122.4094;37.7949,-122.4194;37.8049,-122.4294",
                    title = "Scenic Golden Gate Cruise",
                    privacy = "PUBLIC",
                    likesCount = 8,
                    commentsCount = 2
                ),
                ActivityEntity(
                    type = "WALKING",
                    startTime = System.currentTimeMillis() - 86400000L, // Yesterday
                    durationSec = 2400, // 40 mins
                    distanceKm = 4.2,
                    avgSpeedKmH = 6.3,
                    caloriesBurned = 180,
                    elevationGainM = 45.0,
                    routePointsString = "37.7649,-122.4394;37.7699,-122.4354;37.7719,-122.4294",
                    title = "Lunch Walk through Mission District",
                    privacy = "PUBLIC",
                    likesCount = 4,
                    commentsCount = 0
                ),
                ActivityEntity(
                    type = "CYCLING",
                    startTime = System.currentTimeMillis() - 3600000L * 3, // 3 hours ago
                    durationSec = 1800, // 30 mins
                    distanceKm = 10.8,
                    avgSpeedKmH = 21.6,
                    caloriesBurned = 310,
                    elevationGainM = 85.0,
                    routePointsString = "37.7449,-122.4494;37.7499,-122.4454;37.7549,-122.4494",
                    title = "Commute to Downtown Office",
                    privacy = "PUBLIC",
                    likesCount = 2,
                    commentsCount = 1
                )
            )
            for (act in defaultActivities) {
                activityDao.insertActivity(act)
            }
        }

        // Seed challenges if empty
        val existingChallenges = allChallenges.firstOrNull()
        if (existingChallenges.isNullOrEmpty()) {
            val defaultChallenges = listOf(
                ChallengeEntity(
                    id = "challenge_weekly_cycle",
                    title = "Weekly Century Climb",
                    description = "Cycle 50 total kilometers this week to level up your aerobic fitness stamina and earn the Climb Master badge.",
                    targetDistance = 50.0,
                    currentDistance = 35.3, // pre-seeded
                    deadline = System.currentTimeMillis() + 86400000L * 4,
                    isCompleted = false,
                    type = "DISTANCE_CYCLING",
                    category = "CYCLING"
                ),
                ChallengeEntity(
                    id = "challenge_daily_walk",
                    title = "Urban Explorer Streak",
                    description = "Walk or run 10 kilometers to maintain your movement habit. Ideal for low-intensity recovery.",
                    targetDistance = 10.0,
                    currentDistance = 4.2, // pre-seeded from lunch walk
                    deadline = System.currentTimeMillis() + 86400000L * 2,
                    isCompleted = false,
                    type = "DISTANCE_WALKING",
                    category = "WALKING"
                ),
                ChallengeEntity(
                    id = "challenge_global_ride",
                    title = "Global Coast Rider Special",
                    description = "Participate with riders worldwide to accumulate distance. Goal: 100km total cycling activity.",
                    targetDistance = 100.0,
                    currentDistance = 35.3,
                    deadline = System.currentTimeMillis() + 86400000L * 12,
                    isCompleted = false,
                    type = "DISTANCE_CYCLING",
                    category = "CYCLING"
                )
            )
            challengeDao.insertChallenges(defaultChallenges)
        }
    }
}

package com.example.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "user_profile")
data class UserProfile(
    @PrimaryKey val id: String = "current_user",
    val name: String,
    val email: String,
    val bio: String = "",
    val age: Int = 28,
    val gender: String = "Not Specified",
    val city: String = "San Francisco, CA",
    val fitnessLevel: String = "Active Enthusiast",
    val preferredActivity: String = "CYCLING", // WALKING, CYCLING
    val xp: Int = 350,
    val level: Int = 3,
    val isPremium: Boolean = false,
    val profilePhotoUrl: String = "",
    val joinedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "activities")
data class ActivityEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val type: String, // WALKING, CYCLING, RUNNING, INDOOR_CYCLING
    val startTime: Long,
    val durationSec: Long,
    val distanceKm: Double,
    val avgSpeedKmH: Double,
    val caloriesBurned: Int,
    val elevationGainM: Double,
    val routePointsString: String = "", // formatted search trail, e.g. "lat1,lng1;lat2,lng2"
    val isSynced: Boolean = true,
    val isManual: Boolean = false,
    val photoUri: String? = null,
    val title: String,
    val privacy: String = "PUBLIC", // PUBLIC, PRIVATE
    val likesCount: Int = 0,
    val commentsCount: Int = 0
)

@Entity(tableName = "challenges")
data class ChallengeEntity(
    @PrimaryKey val id: String,
    val title: String,
    val description: String,
    val targetDistance: Double,
    val currentDistance: Double,
    val deadline: Long,
    val isCompleted: Boolean,
    val type: String, // STEP_COUNT, DISTANCE_CYCLING, DISTANCE_WALKING
    val category: String, // WALKING, CYCLING
    val isSynced: Boolean = true
)


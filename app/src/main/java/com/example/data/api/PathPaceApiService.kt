package com.example.data.api

import com.example.data.model.ActivityEntity
import com.example.data.model.ChallengeEntity
import com.example.data.model.UserProfile
import retrofit2.Response
import retrofit2.http.*

interface PathPaceApiService {

    @POST("api/auth/register")
    suspend fun register(
        @Body request: RegisterRequest
    ): Response<AuthResponse>

    @POST("api/auth/login")
    suspend fun login(
        @Body request: LoginRequest
    ): Response<AuthResponse>

    @POST("api/auth/oauth")
    suspend fun oauth(
        @Body request: OAuthRequest
    ): Response<AuthResponse>

    @GET("api/users/profile")
    suspend fun getProfile(
        @Header("Authorization") token: String
    ): Response<UserProfile>

    @PUT("api/users/profile")
    suspend fun updateProfile(
        @Header("Authorization") token: String,
        @Body profile: ProfileUpdateRequest
    ): Response<UserProfile>

    @GET("api/users/{id}/profile")
    suspend fun getOtherProfile(
        @Path("id") id: String
    ): Response<UserProfile>

    @GET("api/activities")
    suspend fun getMyActivities(
        @Header("Authorization") token: String
    ): Response<List<ActivityEntity>>

    @GET("api/activities/feed")
    suspend fun getFeed(
        @Header("Authorization") token: String
    ): Response<List<ActivityEntity>>

    @POST("api/activities")
    suspend fun uploadActivity(
        @Header("Authorization") token: String,
        @Body activity: ActivityUploadRequest
    ): Response<ActivityEntity>

    @DELETE("api/activities/{id}")
    suspend fun deleteActivity(
        @Header("Authorization") token: String,
        @Path("id") id: Long
    ): Response<MessageResponse>

    @POST("api/activities/{id}/like")
    suspend fun likeActivity(
        @Header("Authorization") token: String,
        @Path("id") id: Long
    ): Response<ActivityEntity>

    @POST("api/activities/{id}/comment")
    suspend fun commentOnActivity(
        @Header("Authorization") token: String,
        @Path("id") id: Long,
        @Body request: CommentRequest
    ): Response<ActivityEntity>

    @GET("api/challenges")
    suspend fun getChallenges(
        @Header("Authorization") token: String
    ): Response<List<ChallengeEntity>>

    @POST("api/challenges")
    suspend fun createChallenge(
        @Header("Authorization") token: String,
        @Body challenge: ChallengeCreateRequest
    ): Response<ChallengeEntity>

    @POST("api/challenges/{id}/progress")
    suspend fun updateChallengeProgress(
        @Header("Authorization") token: String,
        @Path("id") id: String,
        @Body request: ChallengeProgressRequest
    ): Response<ChallengeEntity>
}

// --- Request / Response Data Classes ---

data class RegisterRequest(
    val name: String,
    val email: String,
    val preferredActivity: String
)

data class LoginRequest(
    val email: String
)

data class OAuthRequest(
    val email: String,
    val name: String,
    val provider: String
)

data class AuthResponse(
    val token: String,
    val user: UserProfile
)

data class ProfileUpdateRequest(
    val name: String,
    val bio: String,
    val age: Int,
    val gender: String,
    val city: String,
    val fitnessLevel: String,
    val preferredActivity: String
)

data class ActivityUploadRequest(
    val type: String,
    val startTime: Long,
    val durationSec: Long,
    val distanceKm: Double,
    val avgSpeedKmH: Double,
    val caloriesBurned: Int,
    val elevationGainM: Double,
    val routePointsString: String,
    val title: String,
    val privacy: String = "PUBLIC"
)

data class CommentRequest(
    val text: String
)

data class ChallengeCreateRequest(
    val title: String,
    val description: String,
    val targetDistance: Double,
    val category: String,
    val type: String = "CUSTOM_CHALLENGE"
)

data class ChallengeProgressRequest(
    val currentDistance: Double,
    val isCompleted: Boolean
)

data class MessageResponse(
    val message: String
)

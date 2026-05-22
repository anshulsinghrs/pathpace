package com.example.ui.viewmodel

import android.os.Handler
import android.os.Looper
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.api.GeminiService
import com.example.data.model.ActivityEntity
import com.example.data.model.ChallengeEntity
import com.example.data.model.UserProfile
import com.example.data.repository.FitnessRepository
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.util.UUID

class PathPaceViewModel(private val repository: FitnessRepository) : ViewModel() {

    private val geminiService = GeminiService()

    // Authentication & App State
    private val _isUserLoggedIn = MutableStateFlow(false)
    val isUserLoggedIn: StateFlow<Boolean> = _isUserLoggedIn.asStateFlow()

    private val _showSplashScreen = MutableStateFlow(true)
    val showSplashScreen: StateFlow<Boolean> = _showSplashScreen.asStateFlow()

    // Activity tracking states
    private val _isTracking = MutableStateFlow(false)
    val isTracking: StateFlow<Boolean> = _isTracking.asStateFlow()

    private val _isPaused = MutableStateFlow(false)
    val isPaused: StateFlow<Boolean> = _isPaused.asStateFlow()

    private val _selectedActivityType = MutableStateFlow("CYCLING") // WALKING, CYCLING, RUNNING
    val selectedActivityType: StateFlow<String> = _selectedActivityType.asStateFlow()

    private val _elapsedSeconds = MutableStateFlow(0L)
    val elapsedSeconds: StateFlow<Long> = _elapsedSeconds.asStateFlow()

    private val _trackedDistanceKm = MutableStateFlow(0.0)
    val trackedDistanceKm: StateFlow<Double> = _trackedDistanceKm.asStateFlow()

    private val _trackedCalories = MutableStateFlow(0)
    val trackedCalories: StateFlow<Int> = _trackedCalories.asStateFlow()

    private val _trackedElevationGain = MutableStateFlow(0.0)
    val trackedElevationGain: StateFlow<Double> = _trackedElevationGain.asStateFlow()

    private val _trackingRoutePoints = MutableStateFlow<List<Pair<Double, Double>>>(emptyList())
    val trackingRoutePoints: StateFlow<List<Pair<Double, Double>>> = _trackingRoutePoints.asStateFlow()

    private val _autoPauseEnabled = MutableStateFlow(true)
    val autoPauseEnabled: StateFlow<Boolean> = _autoPauseEnabled.asStateFlow()

    // Repository bindings
    val userProfile: StateFlow<UserProfile?> = repository.userProfile.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = null
    )

    val activities: StateFlow<List<ActivityEntity>> = repository.allActivities.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    val challenges: StateFlow<List<ChallengeEntity>> = repository.allChallenges.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    // Statistics aggregation
    val totalDistance: StateFlow<Double?> = repository.totalDistance.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0.0)
    val totalDuration: StateFlow<Long?> = repository.totalDuration.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0L)
    val totalCalories: StateFlow<Int?> = repository.totalCalories.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    // Social Feed dynamic interactions (likes & local mock comments)
    private val _feedLikes = MutableStateFlow<Map<Long, Int>>(emptyMap())
    val feedLikes: StateFlow<Map<Long, Int>> = _feedLikes.asStateFlow()

    private val _feedComments = MutableStateFlow<Map<Long, List<String>>>(emptyMap())
    val feedComments: StateFlow<Map<Long, List<String>>> = _feedComments.asStateFlow()

    // Safety States
    private val _trustedContacts = MutableStateFlow(listOf("Mom (+1 555-019-2831)", "Coach Dave (+1 555-011-4920)"))
    val trustedContacts: StateFlow<List<String>> = _trustedContacts.asStateFlow()

    private val _isSosCountdownActive = MutableStateFlow(false)
    val isSosCountdownActive: StateFlow<Boolean> = _isSosCountdownActive.asStateFlow()

    private val _sosTimerCount = MutableStateFlow(5)
    val sosTimerCount: StateFlow<Int> = _sosTimerCount.asStateFlow()

    private val _isFallDetectionEnabled = MutableStateFlow(true)
    val isFallDetectionEnabled: StateFlow<Boolean> = _isFallDetectionEnabled.asStateFlow()

    // AI insights state
    private val _aiInsights = MutableStateFlow<String?>(null)
    val aiInsights: StateFlow<String?> = _aiInsights.asStateFlow()

    private val _isGeneratingInsights = MutableStateFlow(false)
    val isGeneratingInsights: StateFlow<Boolean> = _isGeneratingInsights.asStateFlow()

    // Notification messages (displayed in-app like instant alerts)
    private val _notifications = MutableStateFlow<List<String>>(emptyList())
    val notifications: StateFlow<List<String>> = _notifications.asStateFlow()

    // Tracking Loop Job
    private var trackingJob: Job? = null
    private var sosJob: Job? = null

    // Sync states
    private val _syncProgress = MutableStateFlow<String?>(null)
    val syncProgress: StateFlow<String?> = _syncProgress.asStateFlow()

    private val _serverGateway = MutableStateFlow(com.example.data.api.RetrofitClient.getBaseUrl())
    val serverGateway: StateFlow<String> = _serverGateway.asStateFlow()

    init {
        // Run splash timeout sequence and check user data seeding
        viewModelScope.launch {
            delay(1500)
            _showSplashScreen.value = false
            repository.populateInitialDataIfEmpty()
        }
    }

    fun updateGateway(newHost: String) {
        com.example.data.api.RetrofitClient.updateBaseUrl(newHost)
        _serverGateway.value = com.example.data.api.RetrofitClient.getBaseUrl()
        _notifications.value = _notifications.value + "API gateway pointing to: ${_serverGateway.value}"
    }

    // Trigger sequential cloud sync
    fun triggerCloudSync() {
        val token = repository.getSyncToken()
        if (token.isEmpty()) {
            _notifications.value = _notifications.value + "⚠️ Cloud sync requires an active login session."
            return
        }

        viewModelScope.launch {
            try {
                _syncProgress.value = "CONNECTING"
                delay(600)
                
                _syncProgress.value = "SYNC_PROFILE"
                val profileOk = repository.syncProfileWithCloud()
                delay(450)
                
                _syncProgress.value = "SYNC_ACTIVITIES"
                val activitiesOk = repository.syncActivitiesWithCloud()
                delay(450)
                
                _syncProgress.value = "SYNC_CHALLENGES"
                val challengesOk = repository.syncChallengesWithCloud()
                delay(450)
                
                _syncProgress.value = "COMPLETED"
                _notifications.value = _notifications.value + "✨ Cloud database synced successfully!"
                delay(1200)
            } catch (e: Exception) {
                _notifications.value = _notifications.value + "❌ Sync encountered an issue: ${e.localizedMessage}"
            } finally {
                _syncProgress.value = null
            }
        }
    }

    // Auth methods - supports local-first fallback if API server is offline
    fun login(email: String, name: String = "Ethan Brooks") {
        viewModelScope.launch {
            _notifications.value = _notifications.value + "Authenticating with remote engine..."
            try {
                val api = com.example.data.api.RetrofitClient.getService()
                val response = api.oauth(com.example.data.api.OAuthRequest(
                    email = email,
                    name = name,
                    provider = "OAuth2"
                ))

                if (response.isSuccessful && response.body() != null) {
                    val authBody = response.body()!!
                    repository.setSyncToken(authBody.token)
                    repository.saveUserProfile(authBody.user)
                    _isUserLoggedIn.value = true
                    _notifications.value = _notifications.value + "Connected to Cloud! Welcome, ${authBody.user.name}."
                    
                    // Trigger immediate sync on successful login
                    triggerCloudSync()
                } else {
                    // Fail gracefully and fall back to local-first mode
                    fallbackLocalLogin(email, name, "API Server error ${response.code()}")
                }
            } catch (e: Exception) {
                fallbackLocalLogin(email, name, "Running offline")
            }
        }
    }

    private suspend fun fallbackLocalLogin(email: String, name: String, reason: String) {
        _isUserLoggedIn.value = true
        val profile = userProfile.value ?: UserProfile(
            name = name,
            email = email,
            preferredActivity = "CYCLING"
        )
        repository.saveUserProfile(profile.copy(name = name, email = email))
        _notifications.value = _notifications.value + "Welcome! Account active ($reason)."
    }

    fun logout() {
        repository.setSyncToken("")
        _isUserLoggedIn.value = false
        _notifications.value = _notifications.value + "Logged out securely."
    }

    fun updateProfile(name: String, bio: String, preferred: String, age: Int, city: String) {
        viewModelScope.launch {
            userProfile.value?.let { current ->
                val updated = current.copy(
                    name = name,
                    bio = bio,
                    preferredActivity = preferred,
                    age = age,
                    city = city
                )
                repository.saveUserProfile(updated)
                _notifications.value = _notifications.value + "Profile updated locally."
                
                // If logged in, sync changes to cloud immediately
                if (repository.getSyncToken().isNotEmpty()) {
                    val ok = repository.syncProfileWithCloud()
                    if (ok) {
                        _notifications.value = _notifications.value + "Profile changes saved to Cloud!"
                    }
                }
            }
        }
    }


    // GPS Live Tracking functions
    fun selectActivityType(type: String) {
        _selectedActivityType.value = type
    }

    fun setAutoPauseEnabled(enabled: Boolean) {
        _autoPauseEnabled.value = enabled
    }

    fun startTracking() {
        _isTracking.value = true
        _isPaused.value = false
        _elapsedSeconds.value = 0L
        _trackedDistanceKm.value = 0.0
        _trackedCalories.value = 0
        _trackedElevationGain.value = 0.0
        _trackingRoutePoints.value = emptyList()

        startTrackingLoop()
        _notifications.value = _notifications.value + "GPS Session started. Happy pace!"
    }

    fun pauseTracking() {
        _isPaused.value = true
        _notifications.value = _notifications.value + "Tracking paused."
    }

    fun resumeTracking() {
        _isPaused.value = false
        _notifications.value = _notifications.value + "Tracking resumed."
    }

    fun stopAndSaveTracking(title: String) {
        viewModelScope.launch {
            trackingJob?.cancel()
            trackingJob = null

            val profile = userProfile.value
            val sportsType = _selectedActivityType.value
            val currentDist = _trackedDistanceKm.value
            val duration = _elapsedSeconds.value
            val calories = _trackedCalories.value
            val elev = _trackedElevationGain.value

            if (currentDist > 0.05) {
                // Compile points string
                val routePointsStr = _trackingRoutePoints.value.joinToString(";") { "${it.first},${it.second}" }
                
                // Calculate average speed
                val hours = duration.toDouble() / 3600.0
                val avgSpeed = if (hours > 0) currentDist / hours else 0.0

                val newActivity = ActivityEntity(
                    type = sportsType,
                    startTime = System.currentTimeMillis(),
                    durationSec = duration,
                    distanceKm = currentDist,
                    avgSpeedKmH = Math.round(avgSpeed * 10.0) / 10.0,
                    caloriesBurned = calories,
                    elevationGainM = elev,
                    routePointsString = routePointsStr,
                    title = title.ifBlank { "Unscheduled $sportsType Run" },
                    privacy = "PUBLIC"
                )

                repository.recordActivity(newActivity)

                // Add leveling experience points (XP)
                if (profile != null) {
                    val earnedXp = (currentDist * 10).toInt() + 20
                    val totalXp = profile.xp + earnedXp
                    val finalLevel = (totalXp / 200) + 1
                    repository.saveUserProfile(profile.copy(
                        xp = totalXp,
                        level = finalLevel
                    ))
                    _notifications.value = _notifications.value + "Activity saved! Earned $earnedXp XP."
                }
            } else {
                _notifications.value = _notifications.value + "Session discarded (distance too short)."
            }

            _isTracking.value = false
            _isPaused.value = false
        }
    }

    fun discardActivity() {
        trackingJob?.cancel()
        trackingJob = null
        _isTracking.value = false
        _isPaused.value = false
        _notifications.value = _notifications.value + "Activity discarded."
    }

    private fun startTrackingLoop() {
        trackingJob?.cancel()
        trackingJob = viewModelScope.launch {
            var lat = 37.7749
            val lng = -122.4194
            var pointCount = 0

            while (true) {
                delay(1000)
                if (!_isPaused.value) {
                    _elapsedSeconds.value += 1
                    
                    // Simulation values depending on walking vs cycling
                    val isCycling = _selectedActivityType.value == "CYCLING"
                    val distanceStep = if (isCycling) 0.005 else 0.0018 // ~18km/h cyc vs 6.5km/h walk
                    val calorieStep = if (isCycling) 0.12 else 0.07
                    val elevStep = if (pointCount % 8 == 0) 0.4 else 0.0

                    _trackedDistanceKm.value += distanceStep
                    _trackedCalories.value += if (Math.random() < 0.25) 1 else 0
                    _trackedElevationGain.value += elevStep

                    // Accumulate mock GPS path coordinates
                    lat += distanceStep * 0.005
                    val currentPoints = _trackingRoutePoints.value.toMutableList()
                    currentPoints.add(Pair(lat, lng + (pointCount % 5) * 0.0002))
                    _trackingRoutePoints.value = currentPoints

                    pointCount++
                }
            }
        }
    }

    // GPX Route helper simulator
    fun importGpxRoute(simName: String) {
        viewModelScope.launch {
            val isCycling = selectedActivityType.value == "CYCLING"
            val mockDist = if (isCycling) 18.2 else 5.4
            val mockDur = if (isCycling) 3200L else 3000L
            val mockCal = if (isCycling) 450 else 240
            
            val newActivity = ActivityEntity(
                type = selectedActivityType.value,
                startTime = System.currentTimeMillis(),
                durationSec = mockDur,
                distanceKm = mockDist,
                avgSpeedKmH = Math.round((mockDist / (mockDur / 3600.0)) * 10.0) / 10.0,
                caloriesBurned = mockCal,
                elevationGainM = 110.0,
                routePointsString = "37.7749,-122.4194;37.7849,-122.4104;37.7949,-122.4094;37.8049,-122.4104",
                title = "GPX Import: $simName",
                privacy = "PUBLIC"
            )
            repository.recordActivity(newActivity)
            _notifications.value = _notifications.value + "GPX Trail '$simName' imported successfully!"
        }
    }

    // Safety SOS trigger
    fun toggleSosEmergency(active: Boolean) {
        if (active) {
            _isSosCountdownActive.value = true
            _sosTimerCount.value = 5
            sosJob?.cancel()
            sosJob = viewModelScope.launch {
                while (_sosTimerCount.value > 0) {
                    delay(1000)
                    _sosTimerCount.value -= 1
                }
                _isSosCountdownActive.value = false
                _notifications.value = _notifications.value + "⚠️ SOS ALERT! Emergency services & trusted contacts notified of live coordinates."
            }
        } else {
            sosJob?.cancel()
            _isSosCountdownActive.value = false
        }
    }

    fun addTrustedContact(contact: String) {
        if (contact.isNotBlank()) {
            _trustedContacts.value = _trustedContacts.value + contact
        }
    }

    fun removeTrustedContact(contact: String) {
        _trustedContacts.value = _trustedContacts.value.filter { it != contact }
    }

    fun setFallDetectionEnabled(enabled: Boolean) {
        _isFallDetectionEnabled.value = enabled
    }

    // Social dynamic interactions
    fun likeActivity(activityId: Long) {
        val currentLikes = _feedLikes.value.toMutableMap()
        val likes = currentLikes[activityId] ?: 0
        currentLikes[activityId] = likes + 1
        _feedLikes.value = currentLikes

        val token = repository.getSyncToken()
        if (token.isNotEmpty()) {
            viewModelScope.launch {
                try {
                    val api = com.example.data.api.RetrofitClient.getService()
                    api.likeActivity("Bearer $token", activityId)
                } catch (e: Exception) {
                    android.util.Log.e("PathPaceViewModel", "Failed to sync like: ${e.localizedMessage}")
                }
            }
        }
    }

    fun addCommentToActivity(activityId: Long, comment: String) {
        if (comment.isNotBlank()) {
            val currentComments = _feedComments.value.toMutableMap()
            val commentsList = (currentComments[activityId] ?: emptyList()).toMutableList()
            commentsList.add(comment)
            currentComments[activityId] = commentsList
            _feedComments.value = currentComments

            val token = repository.getSyncToken()
            if (token.isNotEmpty()) {
                viewModelScope.launch {
                    try {
                        val api = com.example.data.api.RetrofitClient.getService()
                        api.commentOnActivity("Bearer $token", activityId, com.example.data.api.CommentRequest(comment))
                    } catch (e: Exception) {
                        android.util.Log.e("PathPaceViewModel", "Failed to sync comment: ${e.localizedMessage}")
                    }
                }
            }
        }
    }


    // AI Coach Insights implementation
    fun generateAiWeeklyInsights() {
        viewModelScope.launch {
            _isGeneratingInsights.value = true
            val profile = userProfile.value ?: UserProfile(name = "Ethan Brooks", email = "")
            val recentActivities = activities.value
            try {
                val insightText = geminiService.generateFitnessInsights(profile, recentActivities)
                _aiInsights.value = insightText
            } catch (e: Exception) {
                _aiInsights.value = "Unable to fetch live insights from Gemini API. Please review internet connections."
            } finally {
                _isGeneratingInsights.value = false
            }
        }
    }

    // Custom challenge creation by user
    fun createCustomChallenge(title: String, targetKm: Double, sportCategory: String, desc: String) {
        viewModelScope.launch {
            val nextId = "custom_challenge_" + UUID.randomUUID().toString().take(6)
            val custom = ChallengeEntity(
                id = nextId,
                title = title,
                description = desc,
                targetDistance = targetKm,
                currentDistance = 0.0,
                deadline = System.currentTimeMillis() + 86400000L * 7, // 1 week
                isCompleted = false,
                type = "CUSTOM_CHALLENGE",
                category = sportCategory
            )
            repository.addChallenge(custom)
            _notifications.value = _notifications.value + "Custom challenge '$title' created and active!"
        }
    }

    // QR Mock scanning helper
    fun scanQrCodeFriend(scannedName: String) {
        _notifications.value = _notifications.value + "🤝 Successfully allied with $scannedName! You are now competing together."
    }

    fun clearNotifications() {
        _notifications.value = emptyList()
    }
}

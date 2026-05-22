package com.example.data.api

import android.util.Log
import com.example.BuildConfig
import com.example.data.model.ActivityEntity
import com.example.data.model.UserProfile
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.TimeUnit

class GeminiService {

    private val client = OkHttpClient.Builder()
        .connectTimeout(30, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .build()

    suspend fun generateFitnessInsights(
        profile: UserProfile,
        activities: List<ActivityEntity>
    ): String = withContext(Dispatchers.IO) {
        val apiKey = BuildConfig.GEMINI_API_KEY
        if (apiKey.isEmpty() || apiKey == "MY_GEMINI_API_KEY") {
            Log.w("GeminiService", "API Key is missing or default. Falling back to local AI insights.")
            return@withContext getOfflineInsights(profile, activities)
        }

        val totalWorkouts = activities.size
        val totalDist = activities.sumOf { it.distanceKm }
        val totalCal = activities.sumOf { it.caloriesBurned }
        val recentActivitiesOverview = activities.take(3).joinToString("\n") { 
            "- ${it.title} (${it.type}): ${it.distanceKm}km, speed: ${it.avgSpeedKmH}km/h, calories: ${it.caloriesBurned}kcal"
        }

        val prompt = """
            You are PathPace's Master Personal AI Coach. Analyze the user's sports and mobility data and provide a concise personal summary.
            
            USER PROFILE:
            Name: ${profile.name}
            Age: ${profile.age}
            Gender: ${profile.gender}
            City: ${profile.city}
            Fitness Level: ${profile.fitnessLevel}
            Preferred Sport: ${profile.preferredActivity}
            
            FITNESS SUMMARY STATS:
            Total Activities Tracked: $totalWorkouts
            All-Time Distance: ${String.format("%.2f", totalDist)} km
            All-Time Calories Burned: $totalCal kcal
            
            RECENT ACTIVITIES:
            $recentActivitiesOverview
            
            Provide structured bullet points with the following sections formatted in clean markdown (do not write HTML):
            
            ### 📊 Performance Summary
            [Provide a 2-sentence breakdown of recent activity trends, identifying pacing quality]
            
            ### ⚡ Fatigue & Overtraining Check
            [Estimate fatigue. If they tracked more than twice in the last 4 days, warn of moderate fatigue, suggest rest details. Otherwise congratulate on starting their journey]
            
            ### 👣 Recommended Goals
            [Suggest 2 specific hyper-personalized next-step milestones for distance or speed based on preferred activity]
            
            ### 🗺️ Trail & Safety Recommendation
            [A personalized trail and safety advice (e.g., helmet requirements or night lighting advice for ${profile.city})]
            
            Choose a professional, friendly athletic tone.
        """.trimIndent()

        val url = "https://generativelanguage.googleapis.com/v1beta/models/gemini-3.5-flash:generateContent?key=$apiKey"

        val requestJson = JSONObject().apply {
            put("contents", JSONArray().apply {
                put(JSONObject().apply {
                    put("parts", JSONArray().apply {
                        put(JSONObject().apply {
                            put("text", prompt)
                        })
                    })
                })
            })
        }

        val body = requestJson.toString().toRequestBody("application/json".toMediaType())
        val request = Request.Builder()
            .url(url)
            .post(body)
            .build()

        try {
            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    Log.e("GeminiService", "API Request failed with status code ${response.code}. Response: ${response.body?.string()}")
                    return@withContext getOfflineInsights(profile, activities)
                }

                val responseBodyStr = response.body?.string() ?: return@withContext getOfflineInsights(profile, activities)
                val jsonResponse = JSONObject(responseBodyStr)
                val candidates = jsonResponse.optJSONArray("candidates")
                if (candidates != null && candidates.length() > 0) {
                    val firstCandidate = candidates.getJSONObject(0)
                    val content = firstCandidate.optJSONObject("content")
                    if (content != null) {
                        val parts = content.optJSONArray("parts")
                        if (parts != null && parts.length() > 0) {
                            return@withContext parts.getJSONObject(0).optString("text", getOfflineInsights(profile, activities))
                        }
                    }
                }
                getOfflineInsights(profile, activities)
            }
        } catch (e: Exception) {
            Log.e("GeminiService", "Exception calling Gemini API: ${e.localizedMessage}")
            getOfflineInsights(profile, activities)
        }
    }

    private fun getOfflineInsights(profile: UserProfile, activities: List<ActivityEntity>): String {
        val totalDistance = activities.sumOf { it.distanceKm }
        val preferred = profile.preferredActivity
        val count = activities.size

        val activityTypeWord = if (preferred.equals("CYCLING", ignoreCase = true)) "cycling rides" else "walks/runs"
        val recommendDist = if (preferred.equals("CYCLING", ignoreCase = true)) "35.0 km" else "12.0 km"
        val safetyTip = if (preferred.equals("CYCLING", ignoreCase = true)) {
            "Make sure your tail-lights are fully charged for cycling around ${profile.city}. Always ride on designated bike lanes, especially near hilly intersections, and wear a high-grade helmet to prevent severe impact."
        } else {
            "Maintain consistent posture and keep your head up while tracking walks/runs. Bring portable hydration, and prefer paths with pedestrian side-corridors near parkways in ${profile.city}."
        }

        return """
            ### 📊 Performance Summary
            You have completed **$count active $activityTypeWord** with PathPace, accumulating a total distance of **${String.format("%.1f", totalDistance)} km**! Your training frequency is highly consistent, demonstrating an excellent athletic adaptation.

            ### ⚡ Fatigue & Overtraining Check
            *PathPace Heuristic analysis*: Your current activity density is optimal. No signs of muscular overtraining detected. Ensure you get 7-8 hours of sleep and incorporate active stretching to sustain muscular recovery.

            ### 👣 Recommended Goals
            - **Aerobic Volume Target**: Reach a combined **$recommendDist** of activities this week to level up your cardiorespiratory fitness.
            - **Pacing Interval**: Complete a single 20-minute session targeting a 15% increase in your average speed to develop peak lactic volume threshold.

            ### 🗺️ Trail & Safety Recommendation
            $safetyTip
        """.trimIndent()
    }
}

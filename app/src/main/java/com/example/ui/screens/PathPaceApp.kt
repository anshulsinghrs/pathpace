package com.example.ui.screens

import android.widget.Toast
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.DirectionsWalk
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.model.ActivityEntity
import com.example.data.model.ChallengeEntity
import com.example.data.model.UserProfile
import com.example.ui.theme.DarkSurface
import com.example.ui.theme.DarkSurfaceElevated
import com.example.ui.theme.NeonVolt
import com.example.ui.theme.OrangePrimary
import com.example.ui.theme.TealAccent
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import com.example.ui.viewmodel.PathPaceViewModel

// Navigation tabs
enum class PathPaceTab(val title: String, val icon: ImageVector) {
    FEED("Feed", Icons.Default.RssFeed),
    TRACK("Track", Icons.Default.PlayCircle),
    CHALLENGES("Challenges", Icons.Default.EmojiEvents),
    ANALYTICS("Analytics", Icons.Default.BarChart),
    PROFILE("Profile", Icons.Default.Person)
}

@Composable
fun PathPaceApp(viewModel: PathPaceViewModel) {
    val context = LocalContext.current
    
    // Core state flows
    val showSplash by viewModel.showSplashScreen.collectAsStateWithLifecycle()
    val isLoggedIn by viewModel.isUserLoggedIn.collectAsStateWithLifecycle()
    val userProfile by viewModel.userProfile.collectAsStateWithLifecycle()
    val notifications by viewModel.notifications.collectAsStateWithLifecycle()

    // Interactive notification banner
    LaunchedEffect(notifications) {
        if (notifications.isNotEmpty()) {
            Toast.makeText(context, notifications.last(), Toast.LENGTH_SHORT).show()
            viewModel.clearNotifications()
        }
    }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        contentWindowInsets = WindowInsets.safeDrawing
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            AnimatedContent(
                targetState = when {
                    showSplash -> AppScreenState.SPLASH
                    !isLoggedIn -> AppScreenState.AUTH
                    else -> AppScreenState.MAIN
                },
                transitionSpec = {
                    fadeIn(animationSpec = tween(300)) togetherWith fadeOut(animationSpec = tween(300))
                },
                label = "ScreenTransition"
            ) { targetState ->
                when (targetState) {
                    AppScreenState.SPLASH -> SplashScreen()
                    AppScreenState.AUTH -> AuthScreen(
                        onLoginSuccess = { email, name -> viewModel.login(email, name) }
                    )
                    AppScreenState.MAIN -> MainRootContainer(
                        viewModel = viewModel,
                        userProfile = userProfile
                    )
                }
            }
        }
    }
}

enum class AppScreenState { SPLASH, AUTH, MAIN }

// --- Comic Splash Screen Component ---
@Composable
fun SplashScreen() {
    val infiniteTransition = rememberInfiniteTransition(label = "Pulse")
    val alphaScale by infiniteTransition.animateFloat(
        initialValue = 0.6f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(1200, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "PulseAlpha"
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF0E0E11)),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Box(
                modifier = Modifier
                    .size(110.dp)
                    .drawBehind {
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(OrangePrimary, Color.Transparent)
                            ),
                            radius = size.width * alphaScale
                        )
                    },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.DirectionsRun,
                    contentDescription = "Logo",
                    tint = OrangePrimary,
                    modifier = Modifier.size(60.dp)
                )
            }
            Spacer(modifier = Modifier.height(18.dp))
            Text(
                text = "PATHPACE",
                fontSize = 32.sp,
                fontWeight = FontWeight.Bold,
                fontFamily = FontFamily.SansSerif,
                color = Color.White,
                letterSpacing = 4.sp
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "Track, Compete & Cointegrate",
                fontSize = 14.sp,
                color = TealAccent,
                letterSpacing = 1.sp
            )
        }
    }
}

// --- Auth Component (Sign-in & Register Custom Visuals) ---
@Composable
fun AuthScreen(onLoginSuccess: (String, String) -> Unit) {
    var email by remember { mutableStateOf("athlete.pace@fit.com") }
    var password by remember { mutableStateOf("securedPassword12") }
    var nickname by remember { mutableStateOf("Ethan Brooks") }
    var isRegisterState by remember { mutableStateOf(false) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(Color(0xFF1B1B20), Color(0xFF0E0E11))
                )
            )
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(
                imageVector = Icons.Default.Speed,
                contentDescription = "Pace meter",
                tint = NeonVolt,
                modifier = Modifier.size(64.dp)
            )
            Spacer(modifier = Modifier.height(14.dp))
            Text(
                text = if (isRegisterState) "Create Athletes Hub" else "Welcome to PathPace",
                fontSize = 26.sp,
                color = Color.White,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = "The walking, running and cycling community",
                fontSize = 13.sp,
                color = Color.LightGray,
                modifier = Modifier.padding(top = 4.dp)
            )
            
            Spacer(modifier = Modifier.height(26.dp))

            // Glassmorphism login container card
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, Color.White.copy(alpha = 0.12f), RoundedCornerShape(20.dp)),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White.copy(alpha = 0.05f))
            ) {
                Column(
                    modifier = Modifier.padding(20.dp)
                ) {
                    if (isRegisterState) {
                        OutlinedTextField(
                            value = nickname,
                            onValueChange = { nickname = it },
                            label = { Text("Athlete Nickname", color = Color.White.copy(alpha = 0.61f)) },
                            leadingIcon = { Icon(Icons.Default.Person, contentDescription = null, tint = OrangePrimary) },
                            singleLine = true,
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedTextColor = Color.White,
                                unfocusedTextColor = Color.White,
                                focusedBorderColor = OrangePrimary,
                                unfocusedBorderColor = Color.White.copy(alpha = 0.3f)
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("nickname_input")
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                    }

                    OutlinedTextField(
                        value = email,
                        onValueChange = { email = it },
                        label = { Text("Email Athlete ID", color = Color.White.copy(alpha = 0.61f)) },
                        leadingIcon = { Icon(Icons.Default.Email, contentDescription = null, tint = OrangePrimary) },
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = Color.White,
                            unfocusedTextColor = Color.White,
                            focusedBorderColor = OrangePrimary,
                            unfocusedBorderColor = Color.White.copy(alpha = 0.3f)
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("email_input")
                    )
                    Spacer(modifier = Modifier.height(12.dp))

                    OutlinedTextField(
                        value = password,
                        onValueChange = { password = it },
                        label = { Text("Key Code Password", color = Color.White.copy(alpha = 0.61f)) },
                        leadingIcon = { Icon(Icons.Default.Lock, contentDescription = null, tint = OrangePrimary) },
                        visualTransformation = PasswordVisualTransformation(),
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = Color.White,
                            unfocusedTextColor = Color.White,
                            focusedBorderColor = OrangePrimary,
                            unfocusedBorderColor = Color.White.copy(alpha = 0.3f)
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("password_input")
                    )

                    Spacer(modifier = Modifier.height(20.dp))

                    Button(
                        onClick = { onLoginSuccess(email, nickname) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("login_btn"),
                        colors = ButtonDefaults.buttonColors(containerColor = OrangePrimary),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text(
                            text = if (isRegisterState) "CONFIRM SIGN UP" else "SECURE LOG IN",
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                    }

                    Spacer(modifier = Modifier.height(12.dp))
                    
                    TextButton(
                        onClick = { isRegisterState = !isRegisterState },
                        modifier = Modifier.align(Alignment.CenterHorizontally)
                    ) {
                        Text(
                            text = if (isRegisterState) "Already have an account? Sign In" else "Create a free PathPace Account",
                            color = TealAccent,
                            fontSize = 13.sp
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(24.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(modifier = Modifier.weight(1f).height(1.dp).background(Color.White.copy(alpha = 0.15f)))
                Text(" OR SECURE WITH ", fontSize = 11.sp, color = Color.Gray, modifier = Modifier.padding(horizontal = 8.dp))
                Box(modifier = Modifier.weight(1f).height(1.dp).background(Color.White.copy(alpha = 0.15f)))
            }

            Spacer(modifier = Modifier.height(16.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedButton(
                    onClick = { onLoginSuccess("google.user@gmail.com", "Google Rider") },
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.2f)),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Default.Group, contentDescription = "Google", tint = Color.LightGray)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("GOOGLE", fontSize = 11.sp)
                }

                OutlinedButton(
                    onClick = { onLoginSuccess("apple.user@icloud.com", "Apple Cruiser") },
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.2f)),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Default.Grade, contentDescription = "Apple", tint = Color.LightGray)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("APPLE", fontSize = 11.sp)
                }
            }
        }
    }
}

// --- Main App Drawer / Dynamic Tabs Shell ---
@Composable
fun MainRootContainer(viewModel: PathPaceViewModel, userProfile: UserProfile?) {
    val context = LocalContext.current
    var activeTab by remember { mutableStateOf(PathPaceTab.FEED) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        // App top identity bar (High Density Layout)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                // Profile initials bubble matching JD from HTML
                val initials = (userProfile?.name ?: "Jordan").split(" ").mapNotNull { it.firstOrNull() }.joinToString("").take(2).uppercase()
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .background(Color(0xFFEADDFF), CircleShape) // HTML: bg-[#EADDFF]
                        .border(1.5.dp, Color.White, CircleShape)
                        .clickable { activeTab = PathPaceTab.PROFILE },
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = initials.ifEmpty { "JD" },
                        color = Color(0xFF21005D), // HTML: text-[#21005D]
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp
                    )
                }
                Spacer(modifier = Modifier.width(10.dp))
                Column {
                    Text(
                        text = "Morning, ${userProfile?.name?.split(" ")?.firstOrNull() ?: "Jordan"}",
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium
                    )
                    Text(
                        text = "PathPace",
                        color = MaterialTheme.colorScheme.onBackground,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.SansSerif
                    )
                }
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                if (userProfile?.isPremium == true) {
                    Box(
                        modifier = Modifier
                            .background(MaterialTheme.colorScheme.primary, RoundedCornerShape(4.dp))
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    ) {
                        Text("PREMIUM", color = Color.White, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                }
                
                // Red indicator relative notifications mock as requested in the design
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .background(MaterialTheme.colorScheme.surfaceVariant, CircleShape)
                        .clickable {
                            Toast.makeText(context, "No new notifications", Toast.LENGTH_SHORT).show()
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Box {
                        Icon(
                            imageVector = Icons.Default.Notifications,
                            contentDescription = "Notifications indicator",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(20.dp)
                        )
                        // Red notification indicator dot from HTML
                        Box(
                            modifier = Modifier
                                .size(7.dp)
                                .background(Color(0xFFB3261E), CircleShape)
                                .border(1.dp, Color.White, CircleShape)
                                .align(Alignment.TopEnd)
                        )
                    }
                }
            }
        }

        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant, thickness = 1.dp)

        // Workspace screen switching box
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
        ) {
            when (activeTab) {
                PathPaceTab.FEED -> FeedScreen(viewModel)
                PathPaceTab.TRACK -> TrackScreen(viewModel)
                PathPaceTab.CHALLENGES -> ChallengesScreen(viewModel)
                PathPaceTab.ANALYTICS -> AnalyticsScreen(viewModel)
                PathPaceTab.PROFILE -> ProfileScreen(viewModel, userProfile)
            }
        }

        // Custom M3 Navigation Bottom Panel
        NavigationBar(
            containerColor = DarkSurfaceElevated, // #F3EDF7
            contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.windowInsetsPadding(WindowInsets.navigationBars)
        ) {
            PathPaceTab.values().forEach { tab ->
                val selected = (activeTab == tab)
                NavigationBarItem(
                    selected = selected,
                    onClick = { activeTab = tab },
                    icon = {
                        Icon(
                            imageVector = tab.icon,
                            contentDescription = tab.title,
                            tint = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                            modifier = Modifier.size(22.dp)
                        )
                    },
                    label = {
                        Text(
                            text = tab.title,
                            color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                            fontSize = 11.sp,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal
                        )
                    },
                    colors = NavigationBarItemDefaults.colors(
                        indicatorColor = MaterialTheme.colorScheme.secondaryContainer // #E8DEF8
                    )
                )
            }
        }
    }
}

// --- Tab 1: STRAVA-Style Activity Feed Screen ---
@Composable
fun FeedScreen(viewModel: PathPaceViewModel) {
    val activitiesList by viewModel.activities.collectAsStateWithLifecycle()
    val likesCountMap by viewModel.feedLikes.collectAsStateWithLifecycle()
    val commentsMap by viewModel.feedComments.collectAsStateWithLifecycle()

    var selectedPhotoActivityId by remember { mutableStateOf<Long?>(null) }
    var currentCommentInputs by remember { mutableStateOf<Map<Long, String>>(emptyMap()) }
    var showQrScanner by remember { mutableStateOf(false) }
    val context = LocalContext.current

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(14.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Club Activity Feed",
                color = MaterialTheme.colorScheme.onBackground,
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold
            )
            IconButton(
                onClick = { showQrScanner = true },
                modifier = Modifier.background(MaterialTheme.colorScheme.secondaryContainer, CircleShape)
            ) {
                Icon(Icons.Default.QrCodeScanner, contentDescription = "QR alliance friend", tint = MaterialTheme.colorScheme.primary)
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        if (activitiesList.isEmpty()) {
            // Elegant blank state representation
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Icon(Icons.Default.Group, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f), modifier = Modifier.size(64.dp))
                Spacer(modifier = Modifier.height(8.dp))
                Text("No Feed Workouts", color = MaterialTheme.colorScheme.onBackground, fontWeight = FontWeight.Bold)
                Text("Be the first to record a cycle ride or walk!", color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f), fontSize = 12.sp)
            }
        } else {
            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                items(activitiesList) { item ->
                    val likesCount = (likesCountMap[item.id] ?: 0) + item.likesCount
                    val comments = commentsMap[item.id] ?: emptyList()
                    val totalCommentsCount = comments.size + item.commentsCount

                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(24.dp)),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                        shape = RoundedCornerShape(24.dp)
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            // Header
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = if (item.type == "CYCLING") Icons.Default.DirectionsBike else Icons.AutoMirrored.Filled.DirectionsWalk,
                                        contentDescription = null,
                                        tint = if (item.type == "CYCLING") MaterialTheme.colorScheme.primary else TealAccent,
                                        modifier = Modifier.size(24.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Column {
                                        Text(
                                            text = if (item.type == "CYCLING") "Pro Athlete Cyclist" else "Athlete Walker",
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            fontSize = 14.sp
                                        )
                                        Text(
                                            text = SimpleDateFormat("MMM dd, yyyy - hh:mm a", Locale.getDefault()).format(Date(item.startTime)),
                                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                                            fontSize = 11.sp
                                        )
                                    }
                                }
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Cloud,
                                        contentDescription = if (item.isSynced) "Synced to Cloud" else "Local Only",
                                        tint = if (item.isSynced) MaterialTheme.colorScheme.primary else Color.Gray.copy(alpha = 0.4f),
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Box(
                                        modifier = Modifier
                                            .background(MaterialTheme.colorScheme.secondaryContainer, RoundedCornerShape(6.dp))
                                            .padding(horizontal = 6.dp, vertical = 2.dp)
                                    ) {
                                        Text(item.privacy, color = MaterialTheme.colorScheme.onSecondaryContainer, fontSize = 9.sp)
                                    }
                                }

                            }

                            Spacer(modifier = Modifier.height(10.dp))

                            // Workout descriptive title
                            Text(
                                text = item.title,
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )

                            Spacer(modifier = Modifier.height(10.dp))

                            // Crucial sport stats
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column {
                                    Text("DISTANCE", fontSize = 9.sp, color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f), fontWeight = FontWeight.Bold)
                                    Text(
                                        text = "${String.format("%.2f", item.distanceKm)} km",
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 15.sp,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                                Column {
                                    Text("SPEED/PACE", fontSize = 9.sp, color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f), fontWeight = FontWeight.Bold)
                                    Text(
                                        text = "${item.avgSpeedKmH} km/h",
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 15.sp,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                                Column {
                                    Text("DURATION", fontSize = 9.sp, color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f), fontWeight = FontWeight.Bold)
                                    val durationFormatted = String.format(
                                        "%02d:%02d:%02d",
                                        item.durationSec / 3600,
                                        (item.durationSec % 3600) / 60,
                                        item.durationSec % 60
                                    )
                                    Text(
                                        text = durationFormatted,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 15.sp,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                                Column {
                                    Text("CALORIES", fontSize = 9.sp, color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f), fontWeight = FontWeight.Bold)
                                    Text(
                                        text = "${item.caloriesBurned} kcal",
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 15.sp,
                                        color = TealAccent // High Density Accent Dark Red (#B3261E)
                                    )
                                }
                            }

                            // Dynamic Simulated Canvas mini map inside Card represent trail route path
                            Spacer(modifier = Modifier.height(10.dp))
                            CardMiniTrailMap(pointsStr = item.routePointsString)

                            // Action items likes comments
                            Spacer(modifier = Modifier.height(12.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                                    // Like Btn
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.clickable { viewModel.likeActivity(item.id) }
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Favorite,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary, // #6750A4
                                            modifier = Modifier.size(20.dp)
                                        )
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("$likesCount", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 12.sp)
                                    }

                                    // Comment visual count status indicator line
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(
                                            imageVector = Icons.Default.ModeComment,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary, // #6750A4
                                            modifier = Modifier.size(20.dp)
                                        )
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("$totalCommentsCount", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 12.sp)
                                    }

                                    // Cam upload photo toggle
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.clickable { selectedPhotoActivityId = item.id }
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.AddAPhoto,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                }

                                IconButton(
                                    onClick = { 
                                        selectedPhotoActivityId = null
                                        Toast.makeText(context, "Activity shared with external networks!", Toast.LENGTH_SHORT).show()
                                    }
                                ) {
                                    Icon(Icons.Default.Share, contentDescription = "Share", tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f), modifier = Modifier.size(18.dp))
                                }
                            }

                            // Active simulated photo drawer inside item
                            if (selectedPhotoActivityId == item.id || item.photoUri != null) {
                                Spacer(modifier = Modifier.height(10.dp))
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(120.dp)
                                        .background(MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(12.dp))
                                        .clickable { selectedPhotoActivityId = null },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                        Icon(Icons.Default.Landscape, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(34.dp))
                                        Text("Selfie & Trail Scene Captured!", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 11.sp)
                                    }
                                }
                            }

                            // Comments listings & adding field
                            if (comments.isNotEmpty()) {
                                Spacer(modifier = Modifier.height(10.dp))
                                Card(
                                    colors = CardDefaults.cardColors(containerColor = DarkSurfaceElevated), // #F3EDF7 soft violet
                                    shape = RoundedCornerShape(12.dp)
                                ) {
                                    Column(modifier = Modifier.padding(8.dp)) {
                                        comments.forEach { comment ->
                                            Row(modifier = Modifier.padding(vertical = 2.dp)) {
                                                Text("Stalker Friend: ", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary, fontSize = 11.sp)
                                                Text(comment, color = MaterialTheme.colorScheme.onSurface, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                            }
                                        }
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(8.dp))
                            
                            // Comment writing field
                            val commentText = currentCommentInputs[item.id] ?: ""
                            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                OutlinedTextField(
                                    value = commentText,
                                    onValueChange = { 
                                        val m = currentCommentInputs.toMutableMap()
                                        m[item.id] = it
                                        currentCommentInputs = m
                                    },
                                    placeholder = { Text("Write comments...", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)) },
                                    modifier = Modifier.weight(1f),
                                    textStyle = MaterialTheme.typography.bodySmall.copy(color = MaterialTheme.colorScheme.onSurface),
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedTextColor = MaterialTheme.colorScheme.onSurface,
                                        unfocusedTextColor = MaterialTheme.colorScheme.onSurface,
                                        focusedBorderColor = MaterialTheme.colorScheme.primary,
                                        unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant
                                    ),
                                    singleLine = true
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Button(
                                    onClick = {
                                        viewModel.addCommentToActivity(item.id, commentText)
                                        val m = currentCommentInputs.toMutableMap()
                                        m.remove(item.id)
                                        currentCommentInputs = m
                                    },
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = MaterialTheme.colorScheme.primary,
                                        contentColor = Color.White
                                    )
                                ) {
                                    Text("Post", fontSize = 11.sp)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // QR alliance mock scan popup dialog
    if (showQrScanner) {
        Dialog(onDismissRequest = { showQrScanner = false }) {
            Card(
                colors = CardDefaults.cardColors(containerColor = DarkSurface),
                shape = RoundedCornerShape(20.dp),
                modifier = Modifier.padding(20.dp)
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text("QR Athlete Code Share", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 18.sp)
                    Spacer(modifier = Modifier.height(14.dp))
                    Box(
                        modifier = Modifier
                            .size(160.dp)
                            .background(Color.White, RoundedCornerShape(12.dp))
                            .padding(14.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Default.QrCode, contentDescription = "Active code", modifier = Modifier.fillMaxSize(), tint = Color.Black)
                    }
                    Spacer(modifier = Modifier.height(14.dp))
                    Text("Show this QR to friends to add to league, or tap below to simulate receiving code.", fontSize = 12.sp, color = Color.LightGray, textAlign = TextAlign.Center)
                    Spacer(modifier = Modifier.height(14.dp))
                    Button(
                        onClick = {
                            viewModel.scanQrCodeFriend("Alex Mercer (Pro Cyclist)")
                            showQrScanner = false
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = OrangePrimary)
                    ) {
                        Text("SIMULATE SCAN", color = Color.White)
                    }
                }
            }
        }
    }
}

// --- Tab 2: GPS ACTIVITY LIVE TRACKING SCREEN ---
@Composable
fun TrackScreen(viewModel: PathPaceViewModel) {
    val isTracking by viewModel.isTracking.collectAsStateWithLifecycle()
    val isPaused by viewModel.isPaused.collectAsStateWithLifecycle()
    val activeSport by viewModel.selectedActivityType.collectAsStateWithLifecycle()
    val timerSec by viewModel.elapsedSeconds.collectAsStateWithLifecycle()
    val distanceKm by viewModel.trackedDistanceKm.collectAsStateWithLifecycle()
    val calories by viewModel.trackedCalories.collectAsStateWithLifecycle()
    val elevation by viewModel.trackedElevationGain.collectAsStateWithLifecycle()
    val routePoints by viewModel.trackingRoutePoints.collectAsStateWithLifecycle()
    val autoPause by viewModel.autoPauseEnabled.collectAsStateWithLifecycle()
    
    // Safety
    val safetySosCountdown by viewModel.isSosCountdownActive.collectAsStateWithLifecycle()
    val sosTimerCount by viewModel.sosTimerCount.collectAsStateWithLifecycle()
    val fallDetection by viewModel.isFallDetectionEnabled.collectAsStateWithLifecycle()

    var showFinishDialog by remember { mutableStateOf(false) }
    var inputWorkoutTitle by remember { mutableStateOf("") }
    
    // Developer tool GPX mock
    var showGpxImport by remember { mutableStateOf(false) }
    var inputGpxName by remember { mutableStateOf("Stinson Beach Cycle Route") }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Workout title header
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "GPS Core Workouts Tracker",
                    color = MaterialTheme.colorScheme.onBackground,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold
                )
                
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    // GPX button
                    IconButton(
                        onClick = { showGpxImport = true },
                        modifier = Modifier.background(MaterialTheme.colorScheme.secondaryContainer, CircleShape)
                    ) {
                        Icon(Icons.Default.UploadFile, contentDescription = "GPX import", tint = MaterialTheme.colorScheme.primary)
                    }
                }
            }
        }

        if (safetySosCountdown) {
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = TealAccent), // RED ALERT
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(24.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(Icons.Default.Warning, contentDescription = "SOS active alert", tint = Color.White, modifier = Modifier.size(38.dp))
                        Spacer(modifier = Modifier.height(4.dp))
                        Text("EMERGENCY COUNTDOWN ACTIVE!", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                        Text("Broadcasting system is alerting trusted contacts in $sosTimerCount seconds...", color = Color.White, fontSize = 12.sp, textAlign = TextAlign.Center)
                        Spacer(modifier = Modifier.height(8.dp))
                        Button(
                            onClick = { viewModel.toggleSosEmergency(false) },
                            colors = ButtonDefaults.buttonColors(containerColor = Color.Black)
                        ) {
                            Text("ABORT WARNING", color = Color.White)
                        }
                    }
                }
            }
        }

        if (!isTracking) {
            // Configuration mode
            item {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(24.dp)),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                    shape = RoundedCornerShape(24.dp)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text("Choose Active Mobility Sport", color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                        Spacer(modifier = Modifier.height(10.dp))
                        
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            val sports = listOf("CYCLING", "WALKING", "RUNNING")
                            sports.forEach { sport ->
                                val selected = sport == activeSport
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .background(
                                            if (selected) MaterialTheme.colorScheme.primary else DarkSurfaceElevated,
                                            RoundedCornerShape(12.dp)
                                        )
                                        .clickable { viewModel.selectActivityType(sport) }
                                        .padding(12.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                        Icon(
                                            imageVector = when(sport) {
                                                "CYCLING" -> Icons.Default.DirectionsBike
                                                "WALKING" -> Icons.AutoMirrored.Filled.DirectionsWalk
                                                else -> Icons.Default.DirectionsRun
                                            },
                                            contentDescription = null,
                                            tint = if (selected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(26.dp)
                                        )
                                        Spacer(modifier = Modifier.height(6.dp))
                                        Text(sport, color = if (selected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        }

                        // Options switchers
                        Spacer(modifier = Modifier.height(16.dp))
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant, thickness = 1.dp)
                        Spacer(modifier = Modifier.height(12.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Auto-Pause when Stopped", color = MaterialTheme.colorScheme.onSurface, fontSize = 13.sp)
                            Switch(
                                checked = autoPause,
                                onCheckedChange = { viewModel.setAutoPauseEnabled(it) }
                            )
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Cyclist Fall / Collision Detection", color = MaterialTheme.colorScheme.onSurface, fontSize = 13.sp)
                            Switch(
                                checked = fallDetection,
                                onCheckedChange = { viewModel.setFallDetectionEnabled(it) }
                            )
                        }

                        Spacer(modifier = Modifier.height(20.dp))

                        Button(
                            onClick = { viewModel.startTracking() },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp)
                                .testTag("start_track_btn"),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.primary,
                                contentColor = Color.White
                            ),
                            shape = RoundedCornerShape(24.dp)
                        ) {
                            Icon(Icons.Default.Navigation, contentDescription = null, tint = Color.White)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("START TRACKING LIVE", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = Color.White)
                        }
                    }
                }
            }

            // Standard safety triggers
            item {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(24.dp)),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                    shape = RoundedCornerShape(24.dp)
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.Security, contentDescription = null, tint = TealAccent)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Emergency SOS Assist", color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.Bold)
                        }
                        Text("Hold emergency trigger in case of crashes. PathPace broadcasts live GPS coordinates directly to trust lists.", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f), modifier = Modifier.padding(top = 4.dp))
                        Spacer(modifier = Modifier.height(12.dp))
                        Button(
                            onClick = { viewModel.toggleSosEmergency(true) },
                            colors = ButtonDefaults.buttonColors(containerColor = TealAccent, contentColor = Color.White),
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(24.dp)
                        ) {
                            Icon(Icons.Default.Emergency, contentDescription = null, tint = Color.White)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("BROADCAST SOS EMERGENCY", color = Color.White, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        } else {
            // Live Tracking Mode
            item {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(24.dp)),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    elevation = CardDefaults.cardElevation(defaultElevation = 3.dp),
                    shape = RoundedCornerShape(24.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row {
                                Icon(
                                    imageVector = if (activeSport == "CYCLING") Icons.Default.DirectionsBike else Icons.AutoMirrored.Filled.DirectionsWalk,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(activeSport, color = MaterialTheme.colorScheme.onSurfaceVariant, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                            }
                            Box(
                                modifier = Modifier
                                    .background(
                                        if (isPaused) MaterialTheme.colorScheme.primary.copy(alpha = 0.15f) else TealAccent.copy(alpha = 0.15f),
                                        RoundedCornerShape(8.dp)
                                    )
                                    .padding(horizontal = 8.dp, vertical = 4.dp)
                            ) {
                                Text(
                                    text = if (isPaused) "PAUSED" else "RECORDING LIVE GPS",
                                    color = if (isPaused) MaterialTheme.colorScheme.primary else TealAccent,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(14.dp))

                        // Large beautiful clock timer
                        val formattedTime = String.format(
                            "%02d:%02d:%02d",
                            timerSec / 3600,
                            (timerSec % 3600) / 60,
                            timerSec % 60
                        )
                        Text(
                            text = formattedTime,
                            fontSize = 46.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                            fontFamily = FontFamily.Monospace,
                            letterSpacing = 2.sp
                        )

                        Spacer(modifier = Modifier.height(20.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            Column(
                                modifier = Modifier.weight(1f).background(DarkSurfaceElevated, RoundedCornerShape(12.dp)).padding(10.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text("DISTANCE", fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f), fontWeight = FontWeight.Bold)
                                Text(
                                    text = "${String.format("%.2f", distanceKm)} km",
                                    fontSize = 18.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }

                            Column(
                                modifier = Modifier.weight(1f).background(DarkSurfaceElevated, RoundedCornerShape(12.dp)).padding(10.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text("CALORIES", fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f), fontWeight = FontWeight.Bold)
                                Text(
                                    text = "$calories kcal",
                                    fontSize = 18.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = TealAccent // High Density Accent Dark Red (#B3261E)
                                )
                            }

                            Column(
                                modifier = Modifier.weight(1f).background(DarkSurfaceElevated, RoundedCornerShape(12.dp)).padding(10.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text("ELEVATION", fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f), fontWeight = FontWeight.Bold)
                                Text(
                                    text = "${elevation.toInt()} m",
                                    fontSize = 18.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }

                        // Live route Canvas map simulator indicating progressive coordinates
                        Spacer(modifier = Modifier.height(18.dp))
                        LiveTrackScreenCanvasMap(points = routePoints)

                        Spacer(modifier = Modifier.height(20.dp))

                        Row(
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            if (isPaused) {
                                Button(
                                    onClick = { viewModel.resumeTracking() },
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = MaterialTheme.colorScheme.primary,
                                        contentColor = Color.White
                                    ),
                                    shape = RoundedCornerShape(24.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(Icons.Default.PlayArrow, contentDescription = null, tint = Color.White)
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("RESUME", color = Color.White, fontWeight = FontWeight.Bold)
                                }

                                Button(
                                    onClick = { 
                                        inputWorkoutTitle = "Golden Gate Road Cycling"
                                        showFinishDialog = true 
                                    },
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = TealAccent, // Crimson red
                                        contentColor = Color.White
                                    ),
                                    shape = RoundedCornerShape(24.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(Icons.Default.Save, contentDescription = null, tint = Color.White)
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("SAVE AND FINISH", color = Color.White, fontWeight = FontWeight.Bold)
                                }
                            } else {
                                Button(
                                    onClick = { viewModel.pauseTracking() },
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = TealAccent, // Crimson red
                                        contentColor = Color.White
                                    ),
                                    shape = RoundedCornerShape(24.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Icon(Icons.Default.Pause, contentDescription = null, tint = Color.White)
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("PAUSE WORKOUT", color = Color.White, fontWeight = FontWeight.Bold)
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        TextButton(
                            onClick = { viewModel.discardActivity() }
                        ) {
                            Text("Discard Current Workout Cycle", color = Color.Red, fontSize = 12.sp)
                        }
                    }
                }
            }
        }
    }

    // GPX Developer simulator popup dialog
    if (showGpxImport) {
        Dialog(onDismissRequest = { showGpxImport = false }) {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                shape = RoundedCornerShape(24.dp),
                modifier = Modifier.padding(20.dp).border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(24.dp))
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text("Developer: Mock GPX Route", color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                    Spacer(modifier = Modifier.height(12.dp))
                    OutlinedTextField(
                        value = inputGpxName,
                        onValueChange = { inputGpxName = it },
                        label = { Text("Route GPX Name", color = MaterialTheme.colorScheme.onSurfaceVariant) },
                        modifier = Modifier.fillMaxWidth(),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = MaterialTheme.colorScheme.onSurface,
                            unfocusedTextColor = MaterialTheme.colorScheme.onSurface,
                            focusedBorderColor = MaterialTheme.colorScheme.primary,
                            unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant
                        )
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        TextButton(onClick = { showGpxImport = false }) {
                            Text("Cancel", color = MaterialTheme.colorScheme.primary)
                        }
                        Button(
                            onClick = {
                                viewModel.importGpxRoute(inputGpxName)
                                showGpxImport = false
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.primary,
                                contentColor = Color.White
                            ),
                            shape = RoundedCornerShape(24.dp)
                        ) {
                            Text("IMPORT", color = Color.White)
                        }
                    }
                }
            }
        }
    }

    // Finish Save details dialog
    if (showFinishDialog) {
        Dialog(onDismissRequest = { showFinishDialog = false }) {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                shape = RoundedCornerShape(24.dp),
                modifier = Modifier.padding(20.dp).border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(24.dp))
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text("Activity Accomplished!", color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.Bold, fontSize = 18.sp)
                    Text("Your performance values were saved safely offline.", color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f), fontSize = 11.sp, modifier = Modifier.padding(top = 4.dp))
                    
                    Spacer(modifier = Modifier.height(14.dp))
                    
                    OutlinedTextField(
                        value = inputWorkoutTitle,
                        onValueChange = { inputWorkoutTitle = it },
                        label = { Text("Set Workout Title", color = MaterialTheme.colorScheme.onSurfaceVariant) },
                        modifier = Modifier.fillMaxWidth(),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = MaterialTheme.colorScheme.onSurface,
                            unfocusedTextColor = MaterialTheme.colorScheme.onSurface,
                            focusedBorderColor = MaterialTheme.colorScheme.primary,
                            unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant
                        )
                    )

                    Spacer(modifier = Modifier.height(18.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        TextButton(
                            onClick = { showFinishDialog = false },
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Back", color = MaterialTheme.colorScheme.primary)
                        }
                        Button(
                            onClick = {
                                viewModel.stopAndSaveTracking(inputWorkoutTitle)
                                showFinishDialog = false
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.primary,
                                contentColor = Color.White
                            ),
                            shape = RoundedCornerShape(24.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("SAVE", color = Color.White)
                        }
                    }
                }
            }
        }
    }
}

// --- Tab 3: GAMIFIED CHALLENGES & LEADERBOARDS ---
@Composable
fun ChallengesScreen(viewModel: PathPaceViewModel) {
    val challengesList by viewModel.challenges.collectAsStateWithLifecycle()
    val athleteProfile by viewModel.userProfile.collectAsStateWithLifecycle()

    var showCreateChallenge by remember { mutableStateOf(false) }
    var newChalTitle by remember { mutableStateOf("") }
    var newChalDist by remember { mutableStateOf("15") }
    var newChalCat by remember { mutableStateOf("CYCLING") }
    var newChalDesc by remember { mutableStateOf("Commemorative distance test!") }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Achievement Level Multiplier Headers
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(24.dp)),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                shape = RoundedCornerShape(24.dp)
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(54.dp)
                            .background(MaterialTheme.colorScheme.primary, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "${athleteProfile?.level ?: 1}",
                            fontSize = 24.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                    }
                    Spacer(modifier = Modifier.width(14.dp))
                    Column {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("Athlete Rank: ", color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f), fontSize = 12.sp)
                            Text("Lvl ${athleteProfile?.level ?: 1} Expert", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        // Experience points progress line
                        val xpProgress = ((athleteProfile?.xp ?: 0) % 200).toFloat() / 200f
                        LinearProgressIndicator(
                            progress = { xpProgress },
                            modifier = Modifier.fillMaxWidth().height(6.dp).clip(CircleShape),
                            color = MaterialTheme.colorScheme.primary,
                            trackColor = MaterialTheme.colorScheme.surfaceVariant
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text("${((athleteProfile?.xp ?: 1) % 200)} / 200 XP to Level ${((athleteProfile?.level ?: 1) + 1)}", color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f), fontSize = 10.sp)
                    }
                }
            }
        }

        // Action title for challenges list
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text("Pace Gamified Challenges", color = MaterialTheme.colorScheme.onBackground, fontWeight = FontWeight.Bold, fontSize = 18.sp)
                    Text("Participate to earn bonus activity XP points!", color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f), fontSize = 11.sp)
                }
                Button(
                    onClick = { showCreateChallenge = true },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = Color.White
                    ),
                    shape = RoundedCornerShape(24.dp)
                ) {
                    Icon(Icons.Default.Add, contentDescription = null, tint = Color.White)
                    Text("Create", color = Color.White, fontSize = 11.sp)
                }
            }
        }

        // Challenge Items mappings
        if (challengesList.isEmpty()) {
            item {
                Box(
                    modifier = Modifier.fillMaxWidth().height(140.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text("No Challenges Active", color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        } else {
            items(challengesList) { challenge ->
                val progressPercent = (challenge.currentDistance / challenge.targetDistance).toFloat().coerceIn(0f..1f)
                val completed = challenge.isCompleted || progressPercent >= 1.0f

                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(24.dp)),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                    shape = RoundedCornerShape(24.dp)
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(challenge.title, color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                            Box(
                                modifier = Modifier
                                    .background(
                                        if (completed) TealAccent.copy(alpha = 0.15f) else MaterialTheme.colorScheme.secondaryContainer,
                                        RoundedCornerShape(6.dp)
                                    )
                                    .padding(horizontal = 6.dp, vertical = 2.dp)
                            ) {
                                Text(
                                    text = if (completed) "SUCCESS" else "${challenge.category}",
                                    color = if (completed) TealAccent else MaterialTheme.colorScheme.onSecondaryContainer,
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(4.dp))
                        Text(challenge.description, color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f), fontSize = 11.sp)

                        Spacer(modifier = Modifier.height(10.dp))

                        // Progress representation
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                "COMPLETED: ${String.format("%.1f", challenge.currentDistance)} / ${challenge.targetDistance} km",
                                color = MaterialTheme.colorScheme.onSurface,
                                fontSize = 11.sp
                            )
                            Text("${(progressPercent * 100).toInt()}%", color = MaterialTheme.colorScheme.primary, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }

                        Spacer(modifier = Modifier.height(6.dp))

                        LinearProgressIndicator(
                            progress = { progressPercent },
                            modifier = Modifier.fillMaxWidth().height(8.dp).clip(CircleShape),
                            color = if (completed) TealAccent else MaterialTheme.colorScheme.primary,
                            trackColor = MaterialTheme.colorScheme.surfaceVariant
                        )
                    }
                }
            }
        }

        // Leaderboards sub division
        item {
            Text("San Francisco City Leaderboard", color = MaterialTheme.colorScheme.onBackground, fontWeight = FontWeight.Bold, fontSize = 16.sp)
        }

        val leaders = listOf(
            Triple("🎖️ Nathan Crane", "CYCLING", "142.5 km"),
            Triple("🥈 Ethan Brooks (You)", "CYCLING", "89.2 km"),
            Triple("🥉 Olivia S.", "WALKING", "40.1 km"),
            Triple("4. Dave Vance", "CYCLING", "35.3 km"),
            Triple("5. Chloe Wu", "WALKING", "12.8 km")
        )

        items(leaders) { leader ->
            val isUser = leader.first.contains("(You)")
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        if (isUser) MaterialTheme.colorScheme.primary.copy(alpha = 0.08f) else Color.Transparent,
                        RoundedCornerShape(12.dp)
                    )
                    .border(
                        width = if (isUser) 1.dp else 0.dp,
                        color = if (isUser) MaterialTheme.colorScheme.outlineVariant else Color.Transparent,
                        shape = RoundedCornerShape(12.dp)
                    )
                    .padding(vertical = 10.dp, horizontal = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = if (leader.second == "CYCLING") Icons.Default.DirectionsBike else Icons.AutoMirrored.Filled.DirectionsWalk,
                        contentDescription = null,
                        tint = if (leader.second == "CYCLING") MaterialTheme.colorScheme.primary else TealAccent,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = leader.first,
                        color = if (isUser) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                        fontSize = 13.sp,
                        fontWeight = if (isUser) FontWeight.Bold else FontWeight.Normal
                    )
                }

                Text(leader.third, color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 13.sp, fontWeight = FontWeight.Bold)
            }
        }
    }

    // Custom challenge creator dialog values
    if (showCreateChallenge) {
        Dialog(onDismissRequest = { showCreateChallenge = false }) {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                shape = RoundedCornerShape(24.dp),
                modifier = Modifier.padding(14.dp).border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(24.dp))
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text("Issue Custom Hub Challenge", color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                    Spacer(modifier = Modifier.height(12.dp))
                    
                    OutlinedTextField(
                        value = newChalTitle,
                        onValueChange = { newChalTitle = it },
                        label = { Text("Challenge Title", color = MaterialTheme.colorScheme.onSurfaceVariant) },
                        modifier = Modifier.fillMaxWidth(),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = MaterialTheme.colorScheme.onSurface,
                            unfocusedTextColor = MaterialTheme.colorScheme.onSurface,
                            focusedBorderColor = MaterialTheme.colorScheme.primary,
                            unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant
                        )
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    OutlinedTextField(
                        value = newChalDist,
                        onValueChange = { newChalDist = it },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        label = { Text("Target Distance (Km)", color = MaterialTheme.colorScheme.onSurfaceVariant) },
                        modifier = Modifier.fillMaxWidth(),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = MaterialTheme.colorScheme.onSurface,
                            unfocusedTextColor = MaterialTheme.colorScheme.onSurface,
                            focusedBorderColor = MaterialTheme.colorScheme.primary,
                            unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant
                        )
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Button(
                            onClick = { newChalCat = "CYCLING" },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (newChalCat == "CYCLING") MaterialTheme.colorScheme.primary else DarkSurfaceElevated,
                                contentColor = if (newChalCat == "CYCLING") Color.White else MaterialTheme.colorScheme.onSurfaceVariant
                            ),
                            shape = RoundedCornerShape(24.dp),
                            modifier = Modifier.weight(1f)
                        ) { Text("Cycling") }

                        Button(
                            onClick = { newChalCat = "WALKING" },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (newChalCat == "WALKING") MaterialTheme.colorScheme.primary else DarkSurfaceElevated,
                                contentColor = if (newChalCat == "WALKING") Color.White else MaterialTheme.colorScheme.onSurfaceVariant
                            ),
                            shape = RoundedCornerShape(24.dp),
                            modifier = Modifier.weight(1f)
                        ) { Text("Walking") }
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    OutlinedTextField(
                        value = newChalDesc,
                        onValueChange = { newChalDesc = it },
                        label = { Text("Description", color = MaterialTheme.colorScheme.onSurfaceVariant) },
                        modifier = Modifier.fillMaxWidth(),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = MaterialTheme.colorScheme.onSurface,
                            unfocusedTextColor = MaterialTheme.colorScheme.onSurface,
                            focusedBorderColor = MaterialTheme.colorScheme.primary,
                            unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant
                        )
                    )

                    Spacer(modifier = Modifier.height(18.dp))

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        TextButton(onClick = { showCreateChallenge = false }) {
                            Text("Close", color = MaterialTheme.colorScheme.primary)
                        }
                        Button(
                            onClick = {
                                val targetNum = newChalDist.toDoubleOrNull() ?: 10.0
                                viewModel.createCustomChallenge(newChalTitle.ifBlank { "Unscheduled Challenge" }, targetNum, newChalCat, newChalDesc)
                                showCreateChallenge = false
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.primary,
                                contentColor = Color.White
                            ),
                            shape = RoundedCornerShape(24.dp)
                        ) {
                            Text("PUBLISH", color = Color.White, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}

// --- Tab 4: ANALYTICS DASHBOARD SCREEN ---
@Composable
fun AnalyticsScreen(viewModel: PathPaceViewModel) {
    val totalDistFlow by viewModel.totalDistance.collectAsStateWithLifecycle()
    val totalDurFlow by viewModel.totalDuration.collectAsStateWithLifecycle()
    val totalCalFlow by viewModel.totalCalories.collectAsStateWithLifecycle()
    val activitiesList by viewModel.activities.collectAsStateWithLifecycle()

    val totalDist = totalDistFlow ?: 0.0
    val totalSeconds = totalDurFlow ?: 0L
    val totalCalories = totalCalFlow ?: 0

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Text("Activity Analytics & Charts", color = MaterialTheme.colorScheme.onBackground, fontWeight = FontWeight.Bold, fontSize = 18.sp)
        }

        // Streak status & goals card
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(24.dp)),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                shape = RoundedCornerShape(24.dp)
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.Whatshot, contentDescription = null, tint = TealAccent) // Red hot streak flame
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Active Streak Tracker", color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.Bold)
                        }
                        Text("You've recorded 4 consecutive days", color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f), fontSize = 12.sp, modifier = Modifier.padding(top = 4.dp))
                    }
                    Text("4 DAYS 🔥", color = TealAccent, fontWeight = FontWeight.Bold, fontSize = 18.sp)
                }
            }
        }

        // Stats summary Grid
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    modifier = Modifier
                        .weight(1f)
                        .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(24.dp)),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                    shape = RoundedCornerShape(24.dp)
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text("TOTAL DIST", color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f), fontSize = 10.sp, fontWeight = FontWeight.Bold)
                        Text("${String.format("%.1f", totalDist)} km", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold, fontSize = 18.sp)
                    }
                }

                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    modifier = Modifier
                        .weight(1f)
                        .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(24.dp)),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                    shape = RoundedCornerShape(24.dp)
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text("TOTAL CAL", color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f), fontSize = 10.sp, fontWeight = FontWeight.Bold)
                        Text("$totalCalories kcal", color = TealAccent, fontWeight = FontWeight.Bold, fontSize = 18.sp)
                    }
                }
                
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    modifier = Modifier
                        .weight(1f)
                        .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(24.dp)),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                    shape = RoundedCornerShape(24.dp)
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text("HOURS WORKED", color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f), fontSize = 10.sp, fontWeight = FontWeight.Bold)
                        Text("${totalSeconds / 3600} hr", color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.Bold, fontSize = 18.sp)
                    }
                }
            }
        }

        // Custom drawn Canvas charts
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(24.dp)),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                shape = RoundedCornerShape(24.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text("Daily Distance Progress (Km)", color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                    Spacer(modifier = Modifier.height(14.dp))
                    AnalyticsCustomDrawChart(activities = activitiesList)
                }
            }
        }

        // AI Performance insights triggers & warnings (Personal tips etc)
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(24.dp)),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                shape = RoundedCornerShape(24.dp)
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.Bolt, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("AI Personal Coach insights", color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.Bold)
                        }
                        
                        val aiState by viewModel.isGeneratingInsights.collectAsStateWithLifecycle()
                        if (aiState) {
                            CircularProgressIndicator(color = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
                        } else {
                            IconButton(
                                onClick = { viewModel.generateAiWeeklyInsights() },
                                modifier = Modifier.background(MaterialTheme.colorScheme.secondaryContainer, CircleShape)
                            ) {
                                Icon(Icons.Default.Sync, contentDescription = "Sync Gemini API Analysis", tint = MaterialTheme.colorScheme.primary)
                            }
                        }
                    }

                    val insightsText by viewModel.aiInsights.collectAsStateWithLifecycle()
                    Text(
                        text = insightsText ?: "Tap the sync lock above to review detailed fatigue analytics, predictive goals and localized safety route advice utilizing Gemini AI engine.",
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontSize = 12.sp,
                        modifier = Modifier.padding(top = 10.dp),
                        lineHeight = 18.sp
                    )
                }
            }
        }
    }
}

// --- Tab 5: ATHLETE USER PROFILE & SAFETY CORNER ---
@Composable
fun ProfileScreen(viewModel: PathPaceViewModel, userProfile: UserProfile?) {
    val contacts by viewModel.trustedContacts.collectAsStateWithLifecycle()
    
    var showEditProfile by remember { mutableStateOf(false) }
    var inputName by remember { mutableStateOf(userProfile?.name ?: "Ethan Brooks") }
    var inputBio by remember { mutableStateOf(userProfile?.bio ?: "") }
    var inputSport by remember { mutableStateOf(userProfile?.preferredActivity ?: "CYCLING") }
    var inputAge by remember { mutableStateOf(userProfile?.age?.toString() ?: "29") }
    var inputCity by remember { mutableStateOf(userProfile?.city ?: "San Francisco") }

    var inputNewContact by remember { mutableStateOf("") }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(24.dp)),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                shape = RoundedCornerShape(24.dp)
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Box(
                        modifier = Modifier
                            .size(80.dp)
                            .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.15f), CircleShape)
                            .border(2.dp, MaterialTheme.colorScheme.primary, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Default.DirectionsRun, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(44.dp))
                    }
                    
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(userProfile?.name ?: "Athlete ID", color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.Bold, fontSize = 20.sp)
                    Text(userProfile?.email ?: "", color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f), fontSize = 12.sp)

                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = userProfile?.bio?.ifBlank { "Passionate walker & mobility tracking enthusiast." } ?: "Passionate walker & mobility tracking enthusiast.",
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontSize = 13.sp,
                        textAlign = TextAlign.Center
                    )

                    Spacer(modifier = Modifier.height(14.dp))

                    Row(horizontalArrangement = Arrangement.spacedBy(20.dp)) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("LEVEL", fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f), fontWeight = FontWeight.Bold)
                            Text("${userProfile?.level ?: 3}", fontWeight = FontWeight.Bold, fontSize = 15.sp, color = MaterialTheme.colorScheme.primary)
                        }
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("CITY", fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f), fontWeight = FontWeight.Bold)
                            Text(userProfile?.city ?: "San Francisco", fontWeight = FontWeight.Bold, fontSize = 15.sp, color = TealAccent)
                        }
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("SPORT", fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f), fontWeight = FontWeight.Bold)
                            Text(userProfile?.preferredActivity ?: "CYCLING", fontWeight = FontWeight.Bold, fontSize = 15.sp, color = MaterialTheme.colorScheme.onSurface)
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    OutlinedButton(
                        onClick = { 
                            inputName = userProfile?.name ?: ""
                            inputBio = userProfile?.bio ?: ""
                            inputSport = userProfile?.preferredActivity ?: "CYCLING"
                            inputAge = userProfile?.age?.toString() ?: "29"
                            inputCity = userProfile?.city ?: "San Francisco"
                            showEditProfile = true 
                        },
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.primary),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary),
                        shape = RoundedCornerShape(24.dp)
                    ) {
                        Icon(Icons.Default.Edit, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("EDIT FIT PROFILE", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        // Cloud Sync Control Card
        item {
            val syncProgress by viewModel.syncProgress.collectAsStateWithLifecycle()
            val serverGateway by viewModel.serverGateway.collectAsStateWithLifecycle()
            var showGatewayDialog by remember { mutableStateOf(false) }
            var inputGateway by remember { mutableStateOf(serverGateway) }

            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(24.dp)),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                shape = RoundedCornerShape(24.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.Cloud, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("PathPace Cloud Engine", color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.Bold)
                        }
                        
                        IconButton(onClick = { 
                            inputGateway = serverGateway
                            showGatewayDialog = true 
                        }) {
                            Icon(Icons.Default.Settings, contentDescription = "Gateway Settings", tint = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }

                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Synchronize your workouts, social feed activities, and challenge progress with the central database server.",
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f)
                    )

                    Spacer(modifier = Modifier.height(14.dp))

                    if (syncProgress != null) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            CircularProgressIndicator(
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(20.dp),
                                strokeWidth = 2.dp
                            )
                            val statusLabel = when (syncProgress) {
                                "CONNECTING" -> "Contacting server gateway..."
                                "SYNC_PROFILE" -> "Synchronizing athlete specifications..."
                                "SYNC_ACTIVITIES" -> "Syncing fitness logs & route coordinates..."
                                "SYNC_CHALLENGES" -> "Aligning challenge objectives..."
                                "COMPLETED" -> "✨ DB Sync Completed!"
                                else -> "Processing sync payload..."
                            }
                            Text(statusLabel, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                        }
                    } else {
                        Button(
                            onClick = { viewModel.triggerCloudSync() },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.primary,
                                contentColor = Color.White
                            ),
                            shape = RoundedCornerShape(24.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Default.Sync, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("SYNC WITH CLOUD", color = Color.White, fontWeight = FontWeight.Bold)
                        }
                    }

                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "Current Host: $serverGateway",
                        fontSize = 10.sp,
                        fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
                    )
                }
            }

            if (showGatewayDialog) {
                Dialog(onDismissRequest = { showGatewayDialog = false }) {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        shape = RoundedCornerShape(24.dp),
                        modifier = Modifier.padding(14.dp).border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(24.dp))
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text("Configure API Gateway", color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                            Spacer(modifier = Modifier.height(4.dp))
                            Text("Specify your host machine's IP address or backend API endpoint URL.", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 11.sp, textAlign = TextAlign.Center)
                            
                            Spacer(modifier = Modifier.height(14.dp))
                            
                            OutlinedTextField(
                                value = inputGateway,
                                onValueChange = { inputGateway = it },
                                label = { Text("Server Base URL / Host IP", color = MaterialTheme.colorScheme.onSurfaceVariant) },
                                modifier = Modifier.fillMaxWidth(),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedTextColor = MaterialTheme.colorScheme.onSurface,
                                    unfocusedTextColor = MaterialTheme.colorScheme.onSurface,
                                    focusedBorderColor = MaterialTheme.colorScheme.primary,
                                    unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant
                                )
                            )

                            Spacer(modifier = Modifier.height(18.dp))

                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                TextButton(onClick = { showGatewayDialog = false }) {
                                    Text("Cancel", color = MaterialTheme.colorScheme.primary)
                                }
                                Button(
                                    onClick = {
                                        viewModel.updateGateway(inputGateway)
                                        showGatewayDialog = false
                                    },
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = MaterialTheme.colorScheme.primary,
                                        contentColor = Color.White
                                    ),
                                    shape = RoundedCornerShape(24.dp)
                                ) {
                                    Text("APPLY", color = Color.White, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }
            }
        }

        // Safety trusted contact manager
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(24.dp)),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                shape = RoundedCornerShape(24.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Contacts, contentDescription = null, tint = TealAccent)

                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Trusted SOS Contacts", color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.Bold)
                    }
                    Text("These numbers will receive emergency alerts when SOS or crash triggers trip.", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f), modifier = Modifier.padding(top = 4.dp))
                    
                    Spacer(modifier = Modifier.height(12.dp))

                    contacts.forEach { contact ->
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(contact, color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 13.sp)
                            IconButton(onClick = { viewModel.removeTrustedContact(contact) }) {
                                Icon(Icons.Default.Delete, contentDescription = "Delete contact", tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(18.dp))
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        OutlinedTextField(
                            value = inputNewContact,
                            onValueChange = { inputNewContact = it },
                            placeholder = { Text("Name (+1 Phone)", color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f), fontSize = 12.sp) },
                            modifier = Modifier.weight(1f),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedTextColor = MaterialTheme.colorScheme.onSurface,
                                unfocusedTextColor = MaterialTheme.colorScheme.onSurface,
                                focusedBorderColor = MaterialTheme.colorScheme.primary,
                                unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant
                            )
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Button(
                            onClick = {
                                viewModel.addTrustedContact(inputNewContact)
                                inputNewContact = ""
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.primary,
                                contentColor = Color.White
                            ),
                            shape = RoundedCornerShape(24.dp)
                        ) {
                            Text("ADD", color = Color.White)
                        }
                    }
                }
            }
        }

        item {
            Button(
                onClick = { viewModel.logout() },
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.errorContainer,
                    contentColor = MaterialTheme.colorScheme.onErrorContainer
                ),
                shape = RoundedCornerShape(24.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(Icons.Default.Logout, contentDescription = null, tint = MaterialTheme.colorScheme.onErrorContainer)
                Spacer(modifier = Modifier.width(6.dp))
                Text("SECURELY LOG OUT SESSION", color = MaterialTheme.colorScheme.onErrorContainer, fontWeight = FontWeight.Bold)
            }
        }
    }

    // Edit Profile details dialog popup
    if (showEditProfile) {
        Dialog(onDismissRequest = { showEditProfile = false }) {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                shape = RoundedCornerShape(24.dp),
                modifier = Modifier.padding(14.dp).border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(24.dp))
            ) {
                Column(
                    modifier = Modifier.padding(16.dp).verticalScroll(rememberScrollState()),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text("Update Fit Profile Specs", color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.Bold, fontSize = 17.sp)
                    Spacer(modifier = Modifier.height(14.dp))

                    OutlinedTextField(
                        value = inputName,
                        onValueChange = { inputName = it },
                        label = { Text("Display Name", color = MaterialTheme.colorScheme.onSurfaceVariant) },
                        modifier = Modifier.fillMaxWidth(),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = MaterialTheme.colorScheme.onSurface,
                            unfocusedTextColor = MaterialTheme.colorScheme.onSurface,
                            focusedBorderColor = MaterialTheme.colorScheme.primary,
                            unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant
                        )
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    OutlinedTextField(
                        value = inputBio,
                        onValueChange = { inputBio = it },
                        label = { Text("Bio / Athletics slogan", color = MaterialTheme.colorScheme.onSurfaceVariant) },
                        modifier = Modifier.fillMaxWidth(),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = MaterialTheme.colorScheme.onSurface,
                            unfocusedTextColor = MaterialTheme.colorScheme.onSurface,
                            focusedBorderColor = MaterialTheme.colorScheme.primary,
                            unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant
                        )
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    OutlinedTextField(
                        value = inputAge,
                        onValueChange = { inputAge = it },
                        label = { Text("Age (years)", color = MaterialTheme.colorScheme.onSurfaceVariant) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.fillMaxWidth(),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = MaterialTheme.colorScheme.onSurface,
                            unfocusedTextColor = MaterialTheme.colorScheme.onSurface,
                            focusedBorderColor = MaterialTheme.colorScheme.primary,
                            unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant
                        )
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    OutlinedTextField(
                        value = inputCity,
                        onValueChange = { inputCity = it },
                        label = { Text("City Base", color = MaterialTheme.colorScheme.onSurfaceVariant) },
                        modifier = Modifier.fillMaxWidth(),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = MaterialTheme.colorScheme.onSurface,
                            unfocusedTextColor = MaterialTheme.colorScheme.onSurface,
                            focusedBorderColor = MaterialTheme.colorScheme.primary,
                            unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant
                        )
                    )

                    Spacer(modifier = Modifier.height(10.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Button(
                            onClick = { inputSport = "CYCLING" },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (inputSport == "CYCLING") MaterialTheme.colorScheme.primary else DarkSurfaceElevated,
                                contentColor = if (inputSport == "CYCLING") Color.White else MaterialTheme.colorScheme.onSurfaceVariant
                            ),
                            shape = RoundedCornerShape(24.dp),
                            modifier = Modifier.weight(1f)
                        ) { Text("Cycling") }

                        Button(
                            onClick = { inputSport = "WALKING" },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (inputSport == "WALKING") MaterialTheme.colorScheme.primary else DarkSurfaceElevated,
                                contentColor = if (inputSport == "WALKING") Color.White else MaterialTheme.colorScheme.onSurfaceVariant
                            ),
                            shape = RoundedCornerShape(24.dp),
                            modifier = Modifier.weight(1f)
                        ) { Text("Walking") }
                    }

                    Spacer(modifier = Modifier.height(20.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        TextButton(onClick = { showEditProfile = false }, modifier = Modifier.weight(1f)) {
                            Text("Discard", color = MaterialTheme.colorScheme.primary)
                        }
                        Button(
                            onClick = {
                                viewModel.updateProfile(inputName, inputBio, inputSport, inputAge.toIntOrNull() ?: 29, inputCity)
                                showEditProfile = false
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.primary,
                                contentColor = Color.White
                            ),
                            shape = RoundedCornerShape(24.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("APPLY", color = Color.White, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}

// --- Dynamic canvas map rendering coordinates rebuilder ---
@Composable
fun CardMiniTrailMap(pointsStr: String) {
    Canvas(
        modifier = Modifier
            .fillMaxWidth()
            .height(90.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(DarkSurfaceElevated) // #F3EDF7 soft violet map backdrop
    ) {
        val points = pointsStr.split(";").mapNotNull {
            val coords = it.split(",")
            if (coords.size == 2) {
                val lat = coords[0].toDoubleOrNull() ?: return@mapNotNull null
                val lng = coords[1].toDoubleOrNull() ?: return@mapNotNull null
                Pair(lat, lng)
            } else null
        }

        if (points.size > 1) {
            val minLat = points.minOf { it.first }
            val maxLat = points.maxOf { it.first }
            val minLng = points.minOf { it.second }
            val maxLng = points.maxOf { it.second }

            val widthRange = maxLng - minLng
            val heightRange = maxLat - minLat

            val scaleX = if (widthRange > 0) (size.width - 40f) / widthRange.toFloat() else 1f
            val scaleY = if (heightRange > 0) (size.height - 40f) / heightRange.toFloat() else 1f

            val path = Path()
            points.forEachIndexed { index, pair ->
                val x = 20f + (pair.second - minLng).toFloat() * scaleX
                // Invert Y coordinate because canvas increases y coordinates downwards
                val y = size.height - 20f - (pair.first - minLat).toFloat() * scaleY

                if (index == 0) {
                    path.moveTo(x, y)
                } else {
                    path.lineTo(x, y)
                }
            }

            drawPath(
                path = path,
                color = TealAccent,
                style = Stroke(width = 4f)
            )

            // Start & End markers
            val firstX = 20f + (points.first().second - minLng).toFloat() * scaleX
            val firstY = size.height - 20f - (points.first().first - minLat).toFloat() * scaleY
            val lastX = 20f + (points.last().second - minLng).toFloat() * scaleX
            val lastY = size.height - 20f - (points.last().first - minLat).toFloat() * scaleY

            drawCircle(color = NeonVolt, radius = 5f, center = Offset(firstX, firstY))
            drawCircle(color = OrangePrimary, radius = 5f, center = Offset(lastX, lastY))
        }
    }
}

// --- Live Activity screen routes renderer ---
@Composable
fun LiveTrackScreenCanvasMap(points: List<Pair<Double, Double>>) {
    Canvas(
        modifier = Modifier
            .fillMaxWidth()
            .height(130.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(Color.Black.copy(alpha = 0.35f))
            .border(1.dp, Color.White.copy(alpha = 0.1f), RoundedCornerShape(12.dp))
    ) {
        if (points.isNotEmpty()) {
            val minLat = points.minOf { it.first }
            val maxLat = points.maxOf { it.first }
            val minLng = points.minOf { it.second }
            val maxLng = points.maxOf { it.second }

            val widthRange = maxLng - minLng
            val heightRange = maxLat - minLat

            val scaleX = if (widthRange > 0) (size.width - 50f) / widthRange.toFloat() else 1f
            val scaleY = if (heightRange > 0) (size.height - 50f) / heightRange.toFloat() else 1f

            val path = Path()
            var currentPos = Offset(0f, 0f)

            points.forEachIndexed { index, pair ->
                val x = 25f + (pair.second - minLng).toFloat() * scaleX
                val y = size.height - 25f - (pair.first - minLat).toFloat() * scaleY

                if (index == 0) {
                    path.moveTo(x, y)
                } else {
                    path.lineTo(x, y)
                }
                currentPos = Offset(x, y)
            }

            drawPath(
                path = path,
                color = NeonVolt,
                style = Stroke(width = 5f)
            )

            // Current user animated pulse target dot
            drawCircle(
                color = OrangePrimary,
                radius = 7f,
                center = currentPos
            )
            drawCircle(
                color = OrangePrimary.copy(alpha = 0.4f),
                radius = 16f,
                center = currentPos,
                style = Stroke(width = 2f)
            )
        } else {
            // Draw grid guidelines
            val stepX = size.width / 8f
            val stepY = size.height / 5f
            for (i in 1..7) {
                drawLine(
                    color = Color.White.copy(alpha = 0.05f),
                    start = Offset(stepX * i, 0f),
                    end = Offset(stepX * i, size.height)
                )
            }
            for (j in 1..4) {
                drawLine(
                    color = Color.White.copy(alpha = 0.05f),
                    start = Offset(0f, stepY * j),
                    end = Offset(size.width, stepY * j)
                )
            }
        }
    }
}

// --- Analytics Custom Data charts renderer ---
@Composable
fun AnalyticsCustomDrawChart(activities: List<ActivityEntity>) {
    val cyclingColor = MaterialTheme.colorScheme.primary
    val walkingColor = TealAccent
    Canvas(
        modifier = Modifier
            .fillMaxWidth()
            .height(130.dp)
    ) {
        val count = activities.size.coerceAtLeast(1)
        val spaceBetween = size.width / (count + 1).toFloat()
        val maxDist = (activities.maxOfOrNull { it.distanceKm } ?: 10.0).coerceAtLeast(5.0)

        activities.forEachIndexed { index, item ->
            val barWidth = 34.dp.toPx()
            val x = spaceBetween * (index + 1) - barWidth / 2f
            val progressFactor = (item.distanceKm / maxDist).toFloat().coerceIn(0.05f..1f)
            val barHeight = (size.height - 40f) * progressFactor
            val y = size.height - barHeight - 20f

            val barColor = if (item.type == "CYCLING") cyclingColor else walkingColor
            val barBrush = Brush.verticalGradient(
                colors = listOf(barColor, barColor.copy(alpha = 0.2f))
            )

            drawRoundRect(
                brush = barBrush,
                topLeft = Offset(x, y),
                size = Size(barWidth, barHeight),
                cornerRadius = CornerRadius(8.dp.toPx())
            )
        }
    }
}

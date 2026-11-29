package com.krypticslade.humzacareer

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.os.Build
import androidx.activity.ComponentActivity
import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.setContent
import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.ui.graphics.luminance
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.core.tween
import androidx.compose.animation.scaleIn
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowOutward
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BusinessCenter
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.SmartToy
import androidx.compose.material.icons.outlined.Analytics
import androidx.compose.material.icons.outlined.Assignment
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Chat
import androidx.compose.material.icons.outlined.CloudDownload
import androidx.compose.material.icons.outlined.FileDownload
import androidx.compose.material.icons.outlined.Link
import androidx.compose.material.icons.outlined.OpenInNew
import androidx.compose.material.icons.outlined.Psychology
import androidx.compose.material.icons.outlined.Security
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.krypticslade.humzacareer.ai.AiClient
import com.krypticslade.humzacareer.automation.FeedSync
import com.krypticslade.humzacareer.automation.WorkScheduler
import com.krypticslade.humzacareer.data.ApplicationStatus
import com.krypticslade.humzacareer.data.CareerDatabase
import com.krypticslade.humzacareer.data.ApplicationWorkflow
import com.krypticslade.humzacareer.data.CareerStats
import com.krypticslade.humzacareer.data.Opportunity
import com.krypticslade.humzacareer.data.InterviewEvent
import com.krypticslade.humzacareer.data.HcoAccountRepository
import com.krypticslade.humzacareer.data.Youth4workAccountRepository
import com.krypticslade.humzacareer.data.OpportunityIntelligence
import com.krypticslade.humzacareer.data.WorkspaceManager
import com.krypticslade.humzacareer.security.SecretStore
import com.krypticslade.humzacareer.ui.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.net.URLEncoder
import java.io.File
import java.time.LocalDate
import java.util.Locale

class MainActivity : ComponentActivity() {
    companion object {
        const val EXTRA_OPEN_TAB = "com.krypticslade.humzacareer.EXTRA_OPEN_TAB"
        const val TAB_HOME = "HOME"
        const val TAB_DISCOVER = "DISCOVER"
        const val TAB_PIPELINE = "PIPELINE"
    }

    private var sharedListingText by mutableStateOf("")
    private var youth4workAuthCallback by mutableStateOf("")
    private var notificationOpenTab by mutableStateOf("")

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = android.graphics.Color.rgb(245, 248, 245)
        window.navigationBarColor = android.graphics.Color.rgb(245, 248, 245)
        sharedListingText = incomingText(intent)
        youth4workAuthCallback = incomingYouth4workCallback(intent)
        notificationOpenTab = intent.getStringExtra(EXTRA_OPEN_TAB).orEmpty()
        setContent {
            val themePrefs = remember {
                getSharedPreferences("hco_app_preferences", Context.MODE_PRIVATE)
            }
            val systemDark = isSystemInDarkTheme()
            var appearanceMode by remember {
                mutableStateOf(
                    themePrefs.getString(
                        "theme_mode",
                        if (themePrefs.getBoolean("theme_light", true)) "light" else "dark"
                    ) ?: "light"
                )
            }
            val lightTheme = when (appearanceMode) {
                "dark" -> false
                "system" -> !systemDark
                else -> true
            }
            HumzaTheme(isLight = lightTheme) {
                HumzaCareerApp(
                    appContext = this,
                    sharedText = sharedListingText,
                    isLightTheme = lightTheme,
                    themeMode = appearanceMode,
                    onThemeChanged = { mode ->
                        appearanceMode = mode
                        themePrefs.edit()
                            .putString("theme_mode", mode)
                            .putBoolean("theme_light", mode == "light" || (mode == "system" && !systemDark))
                            .apply()
                    },
                    onShareConsumed = { sharedListingText = "" },
                    youth4workCallback = youth4workAuthCallback,
                    onYouth4workCallbackConsumed = { youth4workAuthCallback = "" },
                    notificationOpenTab = notificationOpenTab,
                    onNotificationTabConsumed = { notificationOpenTab = "" }
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        sharedListingText = incomingText(intent)
        val authReturn = incomingYouth4workCallback(intent)
        if (authReturn.isNotBlank()) youth4workAuthCallback = authReturn
        notificationOpenTab = intent.getStringExtra(EXTRA_OPEN_TAB).orEmpty()
    }

    private fun incomingYouth4workCallback(intent: Intent?): String =
        intent?.data?.takeIf {
            it.scheme == "hco" && it.host == "oauth.youth4work" && it.path == "/callback"
        }?.toString().orEmpty()

    private fun incomingText(intent: Intent?): String {
        if (intent?.action != Intent.ACTION_SEND) return ""
        return intent.getStringExtra(Intent.EXTRA_TEXT).orEmpty()
    }
}

private enum class MainTab(val title: String) {
    HOME("Home"), DISCOVER("Discover"), PIPELINE("Pipeline"), INTERVIEWS("Interviews"), STUDIO("Studio"), SETTINGS("Settings")
}

@Composable
private fun HumzaCareerApp(
    appContext: Context,
    sharedText: String,
    isLightTheme: Boolean,
    themeMode: String,
    onThemeChanged: (String) -> Unit,
    onShareConsumed: () -> Unit,
    youth4workCallback: String,
    onYouth4workCallbackConsumed: () -> Unit,
    notificationOpenTab: String,
    onNotificationTabConsumed: () -> Unit
) {
    val context = appContext
    val workspaceManager = remember { WorkspaceManager(context) }
    var activeWorkspaceId by remember { mutableStateOf(workspaceManager.activeId()) }
    var authorizedWorkspaceId by remember {
        mutableStateOf(if (workspaceManager.requiresPin(workspaceManager.activeId())) "" else workspaceManager.activeId())
    }
    val workspaceName = remember(activeWorkspaceId) {
        workspaceManager.list().firstOrNull { it.id == activeWorkspaceId }?.name ?: "Private workspace"
    }
    val workspaceLocked = workspaceManager.requiresPin(activeWorkspaceId) && authorizedWorkspaceId != activeWorkspaceId
    val prefs = remember(activeWorkspaceId) {
        context.getSharedPreferences(workspaceManager.preferencesName(activeWorkspaceId), Context.MODE_PRIVATE)
    }
    val database = remember(activeWorkspaceId) { CareerDatabase(context, activeWorkspaceId) }
    val secretStore = remember(activeWorkspaceId) { SecretStore(context, activeWorkspaceId) }
    val accountRepository = remember(activeWorkspaceId) { HcoAccountRepository(context, activeWorkspaceId) }
    val youth4workRepository = remember(activeWorkspaceId) { Youth4workAccountRepository(context, activeWorkspaceId) }
    val scope = rememberCoroutineScope()
    val hapticView = (context as? ComponentActivity)?.window?.decorView

    var selectedTab by remember(activeWorkspaceId) { mutableStateOf(MainTab.HOME.name) }

    LaunchedEffect(notificationOpenTab) {
        if (notificationOpenTab.isNotBlank()) {
            selectedTab = when (notificationOpenTab) {
                MainActivity.TAB_DISCOVER -> MainTab.DISCOVER.name
                MainActivity.TAB_PIPELINE -> MainTab.PIPELINE.name
                else -> MainTab.HOME.name
            }
            onNotificationTabConsumed()
        }
    }
    var opportunities by remember(activeWorkspaceId) { mutableStateOf(emptyList<Opportunity>()) }
    var stats by remember(activeWorkspaceId) { mutableStateOf(CareerStats()) }
    var recentActivity by remember(activeWorkspaceId) { mutableStateOf(emptyList<String>()) }
    var interviewEvents by remember(activeWorkspaceId) { mutableStateOf(emptyList<InterviewEvent>()) }
    var profileName by remember(activeWorkspaceId) {
        mutableStateOf(prefs.getString("profile_name", "") ?: "")
    }
    var refreshTick by remember { mutableIntStateOf(0) }
    var showWelcome by remember(activeWorkspaceId) {
        mutableStateOf(!prefs.getBoolean("intro_seen", false))
    }
    var onboardingDone by remember(activeWorkspaceId) {
        mutableStateOf(prefs.getBoolean("onboarding_complete", false))
    }
    var showAutoApplyPrompt by remember(activeWorkspaceId) {
        mutableStateOf(
            prefs.getBoolean("auto_apply_prompt_pending", false) &&
                !prefs.getBoolean("auto_apply_prompt_seen", false)
        )
    }

    // Start scheduled work only after this workspace has a real candidate profile.
    // Asking for notifications during the cold-start splash interrupted first launch.
    LaunchedEffect(activeWorkspaceId, onboardingDone, workspaceLocked, showAutoApplyPrompt) {
        if (onboardingDone && !workspaceLocked) {
            WorkScheduler.schedule(context)
            val canAskNotifications = !showAutoApplyPrompt &&
                Build.VERSION.SDK_INT >= 33 &&
                ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED &&
                !prefs.getBoolean("notification_permission_prompted", false)
            if (canAskNotifications) {
                prefs.edit().putBoolean("notification_permission_prompted", true).apply()
                (context as? ComponentActivity)?.requestPermissions(
                    arrayOf(Manifest.permission.POST_NOTIFICATIONS),
                    4102
                )
            }
        }
    }

    SideEffect {
        val window = (context as? ComponentActivity)?.window
        if (window != null) {
            val lightBar = android.graphics.Color.rgb(245, 248, 245)
            val darkBar = android.graphics.Color.rgb(8, 11, 10)
            window.statusBarColor = if (isLightTheme) lightBar else darkBar
            window.navigationBarColor = if (isLightTheme) lightBar else darkBar
            window.decorView.systemUiVisibility = if (isLightTheme) {
                android.view.View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR or android.view.View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR
            } else 0
        }
    }

    fun reload() {
        scope.launch {
            val result = withContext(Dispatchers.IO) {
                // Pull the shared catalogue only when this workspace has a signed-in HCO account.
                // Failure is non-fatal: locally discovered jobs remain available offline.
                runCatching { accountRepository.importApprovedPublicListings(database) }
                val rows = database.getAll()
                Triple(rows, database.stats(rows), database.recentActivity(20)) to database.getInterviews()
            }
            opportunities = result.first.first
            stats = result.first.second
            recentActivity = result.first.third
            interviewEvents = result.second
        }
    }

    LaunchedEffect(activeWorkspaceId, refreshTick, workspaceLocked) { if (!workspaceLocked) reload() }

    LaunchedEffect(youth4workCallback, activeWorkspaceId, workspaceLocked) {
        if (youth4workCallback.isNotBlank() && !workspaceLocked) {
            val result = runCatching {
                withContext(Dispatchers.IO) {
                    youth4workRepository.completeAuthorizationCallback(youth4workCallback)
                }
            }
            android.widget.Toast.makeText(
                context,
                result.getOrElse { it.message ?: "Youth4work sign-in could not be completed." },
                android.widget.Toast.LENGTH_LONG
            ).show()
            refreshTick++
            onYouth4workCallbackConsumed()
        }
    }

    val runAi: (String, (String) -> Unit) -> Unit = { prompt, callback ->
        scope.launch {
            val result = runCatching {
                val endpoint = prefs.getString("ai_endpoint", "https://api.openai.com/v1") ?: "https://api.openai.com/v1"
                val model = prefs.getString("ai_model", "gpt-4.1-mini") ?: "gpt-4.1-mini"
                val key = secretStore.readApiKey().orEmpty()
                AiClient(endpoint, model, key).complete(prompt)
            }.getOrElse { "AI ERROR: ${it.message ?: "Unable to complete request."}" }
            callback(result)
        }
    }

    Box(Modifier.fillMaxSize()) {
    Scaffold(
        containerColor = Ink,
        bottomBar = {
            NavigationBar(
                containerColor = NavSurface,
                contentColor = TextPrimary,
                tonalElevation = 0.dp
            ) {
                MainTab.values().forEach { tab ->
                    val icon = when (tab) {
                        MainTab.HOME -> Icons.Filled.Home
                        MainTab.DISCOVER -> Icons.Filled.Search
                        MainTab.PIPELINE -> Icons.Filled.BusinessCenter
                        MainTab.INTERVIEWS -> Icons.Outlined.CalendarMonth
                        MainTab.STUDIO -> Icons.Filled.AutoAwesome
                        MainTab.SETTINGS -> Icons.Filled.Settings
                    }
                    NavigationBarItem(
                        selected = selectedTab == tab.name,
                        onClick = {
                            hapticView?.performHapticFeedback(android.view.HapticFeedbackConstants.VIRTUAL_KEY)
                            selectedTab = tab.name
                        },
                        icon = { Icon(icon, contentDescription = tab.title) },
                        label = { Text(tab.title, fontSize = 11.sp, maxLines = 1) },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = Emerald,
                            selectedTextColor = Emerald,
                            indicatorColor = AccentSurface,
                            unselectedIconColor = TextMuted,
                            unselectedTextColor = TextMuted
                        )
                    )
                }
            }
        }
    ) { padding ->
        AnimatedContent(
            targetState = selectedTab,
            transitionSpec = { fadeIn(tween(170)) + scaleIn(initialScale = 0.985f, animationSpec = tween(180)) togetherWith fadeOut(tween(110)) },
            label = "tab_transition",
            modifier = Modifier.padding(padding)
        ) { tab ->
            when (MainTab.valueOf(tab)) {
                MainTab.HOME -> HomeScreen(
                    name = profileName,
                    stats = stats,
                    opportunities = opportunities,
                    onNavigate = { selectedTab = it.name },
                    onRefresh = { refreshTick++ }
                )
                MainTab.DISCOVER -> DiscoverScreen(
                    prefs = prefs,
                    youth4workRepository = youth4workRepository,
                    opportunities = opportunities,
                    sharedText = sharedText,
                    onShareConsumed = onShareConsumed,
                    onAdd = { opportunity ->
                        scope.launch(Dispatchers.IO) { database.insert(opportunity); withContext(Dispatchers.Main) { refreshTick++ } }
                    },
                    onImportBoardJobs = { jobs ->
                        scope.launch {
                            val added = withContext(Dispatchers.IO) {
                                var count = 0
                                jobs.forEach { job ->
                                    if (!database.existsUrl(job.url) && database.insert(job) > 0) count++
                                }
                                count
                            }
                            refreshTick++
                            android.widget.Toast.makeText(context, "$added new public-board job(s) imported", android.widget.Toast.LENGTH_LONG).show()
                        }
                    },
                    onUpdate = { opportunity ->
                        scope.launch(Dispatchers.IO) { database.update(opportunity); withContext(Dispatchers.Main) { refreshTick++ } }
                    },
                    onOpenUrl = { openUrl(context, it) },
                    onAi = runAi
                )
                MainTab.PIPELINE -> PipelineScreen(
                    opportunities = opportunities,
                    activityLog = recentActivity,
                    onStatus = { id, status -> scope.launch(Dispatchers.IO) { database.updateStatus(id, status); withContext(Dispatchers.Main) { refreshTick++ } } },
                    onUpdate = { opportunity -> scope.launch(Dispatchers.IO) { database.update(opportunity); withContext(Dispatchers.Main) { refreshTick++ } } },
                    onDelete = { id -> scope.launch(Dispatchers.IO) { database.delete(id); withContext(Dispatchers.Main) { refreshTick++ } } },
                    onOpenUrl = { openUrl(context, it) },
                    onAi = runAi
                )
                MainTab.INTERVIEWS -> InterviewTrackerScreen(
                    interviews = interviewEvents,
                    opportunities = opportunities,
                    onSave = { event ->
                        scope.launch(Dispatchers.IO) {
                            database.insertInterview(event)
                            withContext(Dispatchers.Main) { refreshTick++ }
                        }
                    },
                    onUpdate = { event ->
                        scope.launch(Dispatchers.IO) {
                            database.updateInterview(event)
                            withContext(Dispatchers.Main) { refreshTick++ }
                        }
                    },
                    onDelete = { id ->
                        scope.launch(Dispatchers.IO) {
                            database.deleteInterview(id)
                            withContext(Dispatchers.Main) { refreshTick++ }
                        }
                    }
                )
                MainTab.STUDIO -> StudioScreen(
                    prefs = prefs,
                    opportunities = opportunities,
                    onUpdate = { opportunity ->
                        scope.launch(Dispatchers.IO) {
                            database.update(opportunity)
                            withContext(Dispatchers.Main) { refreshTick++ }
                        }
                    },
                    onAi = runAi,
                    onSave = { key, value -> prefs.edit().putString(key, value).apply() },
                    onResumeReady = {
                        prefs.edit()
                            .putBoolean("resume_ready", true)
                            .putBoolean("auto_apply_prompt_pending", true)
                            .apply()
                        showAutoApplyPrompt = true
                    }
                )
                MainTab.SETTINGS -> SettingsScreen(
                    prefs = prefs,
                    opportunities = opportunities,
                    secretStore = secretStore,
                    accountRepository = accountRepository,
                    youth4workRepository = youth4workRepository,
                    youth4workConnectionVersion = refreshTick,
                    onOpenYouth4workAuthorization = { url -> openUrl(context, url) },
                    onSyncYouth4workApplications = { providerApplications ->
                        scope.launch {
                            val synced = withContext(Dispatchers.IO) {
                                providerApplications.count {
                                    database.recordConfirmedProviderApplication(it) > 0
                                }
                            }
                            refreshTick++
                            android.widget.Toast.makeText(
                                context,
                                "$synced verified Youth4work application(s) reconciled to your pipeline.",
                                android.widget.Toast.LENGTH_LONG
                            ).show()
                        }
                    },
                    onCloudSync = {
                        scope.launch {
                            val result = runCatching {
                                withContext(Dispatchers.IO) { accountRepository.sync(database) }
                            }
                            result.onSuccess { report ->
                                refreshTick++
                                android.widget.Toast.makeText(
                                    context, report.summary(), android.widget.Toast.LENGTH_LONG
                                ).show()
                            }.onFailure { error ->
                                android.widget.Toast.makeText(
                                    context, error.message ?: "Cloud sync failed.",
                                    android.widget.Toast.LENGTH_LONG
                                ).show()
                            }
                        }
                    },
                    themeMode = themeMode,
                    onThemeChange = onThemeChanged,
                    workspaceManager = workspaceManager,
                    currentWorkspaceId = activeWorkspaceId,
                    onWorkspaceSwitch = { id ->
                        workspaceManager.setActive(id)
                        context.getSharedPreferences(workspaceManager.preferencesName(id), Context.MODE_PRIVATE)
                            .edit()
                            .putLong("hco_autofill_unlocked_until", System.currentTimeMillis() + 10 * 60 * 1000L)
                            .apply()
                        authorizedWorkspaceId = id
                        activeWorkspaceId = id
                    },
                    onProfileSaved = { profileName = it },
                    onAi = runAi,
                    onManualSync = {
                        scope.launch {
                            val count = withContext(Dispatchers.IO) { FeedSync.sync(context, activeWorkspaceId) }
                            refreshTick++
                            if (count > 0) android.widget.Toast.makeText(context, "$count new feed item(s) imported", android.widget.Toast.LENGTH_LONG).show()
                            else android.widget.Toast.makeText(context, "No new RSS items found. Check your feed URLs.", android.widget.Toast.LENGTH_LONG).show()
                        }
                    },
                    onSchedule = { WorkScheduler.schedule(context) },
                    onClearData = {
                        scope.launch(Dispatchers.IO) {
                            database.writableDatabase.execSQL("DELETE FROM opportunities")
                            withContext(Dispatchers.Main) { refreshTick++ }
                        }
                    }
                )
            }
        }
    }

    if (workspaceLocked) {
        HcoWorkspaceUnlockScreen(workspaceName = workspaceName) { pin ->
            val unlocked = workspaceManager.verifyPin(activeWorkspaceId, pin)
            if (unlocked) {
                authorizedWorkspaceId = activeWorkspaceId
                prefs.edit().putLong(
                    "hco_autofill_unlocked_until",
                    System.currentTimeMillis() + 10 * 60 * 1000L
                ).apply()
            }
            unlocked
        }
    } else if (showWelcome) {
        HcoWelcomeScreen {
            prefs.edit().putBoolean("intro_seen", true).apply()
            showWelcome = false
        }
    } else if (!onboardingDone) {
        HcoOnboardingScreen(initialName = profileName) { answers ->
            val candidateName = answers["name"].orEmpty()
            val rawResume = answers["resume_text"].orEmpty()
            val resumePath = answers["resume_file_path"].orEmpty()
            val resumeReady = resumePath.isNotBlank() || rawResume.isNotBlank() ||
                answers["education"].orEmpty().isNotBlank() || answers["skills"].orEmpty().isNotBlank()
            val edit = prefs.edit()
                .putString("profile_name", candidateName)
                .putString("profile_email", answers["email"].orEmpty())
                .putString("profile_phone", answers["phone"].orEmpty())
                .putString("profile_location", answers["preferred_location"].orEmpty().ifBlank { answers["location"].orEmpty() })
                .putString("profile_roles", answers["roles"].orEmpty())
                .putString("profile_work_mode", answers["work_mode"].orEmpty())
                .putString("profile_education", answers["education"].orEmpty())
                .putString("profile_experience", answers["experience"].orEmpty())
                .putString("profile_skills", answers["skills"].orEmpty())
                .putString("profile_summary", answers["summary"].orEmpty())
                .putString("resume_choice", answers["resume_choice"].orEmpty())
                .putString("resume_source_text", rawResume)
                .putString("resume_attachment_path", resumePath)
                .putString("resume_attachment_name", answers["resume_file_name"].orEmpty())
                .putString("resume_attachment_mime", answers["resume_file_mime"].orEmpty())
                .putBoolean("onboarding_complete", true)
                .putBoolean("resume_ready", resumeReady)
            val resumeFields = listOf(
                "name" to candidateName,
                "email" to answers["email"].orEmpty(),
                "phone" to answers["phone"].orEmpty(),
                "location" to answers["location"].orEmpty(),
                "education" to answers["education"].orEmpty(),
                "summary" to answers["summary"].orEmpty(),
                "skills" to answers["skills"].orEmpty(),
                "projects" to answers["projects"].orEmpty(),
                "certifications" to answers["certifications"].orEmpty(),
                "source_text" to rawResume
            )
            listOf("resume_analytics_", "resume_qa_").forEach { prefix ->
                resumeFields.forEach { (key, value) -> edit.putString(prefix + key, value) }
            }
            edit.apply()
            prefs.edit().putBoolean("auto_apply_prompt_pending", resumeReady).apply()
            showAutoApplyPrompt = resumeReady
            profileName = candidateName
            onboardingDone = true
            selectedTab = MainTab.STUDIO.name
        }
    } else if (showAutoApplyPrompt) {
        HcoAutoApplyPrompt(
            initialEnabled = prefs.getBoolean("auto_apply_enabled", false),
            initialPlatforms = prefs.getStringSet("auto_apply_platforms", emptySet()) ?: emptySet()
        ) { enabled, platforms ->
            prefs.edit()
                .putBoolean("auto_apply_enabled", enabled)
                .putStringSet("auto_apply_platforms", platforms)
                .putBoolean("auto_apply_prompt_seen", true)
                .putBoolean("auto_apply_prompt_pending", false)
                .apply()
            showAutoApplyPrompt = false
            if (enabled) selectedTab = MainTab.DISCOVER.name
        }
    }
    }
}

private fun openUrl(context: Context, value: String) {
    runCatching {
        val uri = Uri.parse(value)
        context.startActivity(Intent(Intent.ACTION_VIEW, uri).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    }.onFailure {
        android.widget.Toast.makeText(context, "Couldn't open this link.", android.widget.Toast.LENGTH_SHORT).show()
    }
}

private fun portalSearchUrl(portal: String, query: String): String {
    val q = URLEncoder.encode(query, "UTF-8")
    return when (portal) {
        "LinkedIn" -> "https://www.linkedin.com/jobs/search/?keywords=$q&location=India"
        "Internshala" -> "https://internshala.com/internships/"
        "Indeed" -> "https://in.indeed.com/jobs?q=$q&l=India"
        "Naukri" -> "https://www.naukri.com/$q-jobs"
        "Wellfound" -> "https://wellfound.com/role/r/$q"
        "Unstop" -> "https://unstop.com/internships"
        "Cutshort" -> "https://cutshort.io/jobs"
        else -> "https://www.google.com/search?q=$q+internship+India"
    }
}

@Composable
private fun ScreenHeader(title: String, subtitle: String, trailing: (@Composable () -> Unit)? = null) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(title, fontSize = 25.sp, fontWeight = FontWeight.Bold, color = TextPrimary)
            Text(subtitle, fontSize = 14.sp, color = TextMuted)
        }
        trailing?.invoke()
    }
}

@Composable
private fun BrandMark(size: Int = 42) {
    Box(
        Modifier.size(size.dp).clip(RoundedCornerShape(14.dp)).background(
            Brush.linearGradient(listOf(LogoStart, LogoEnd))
        ), contentAlignment = Alignment.Center
    ) {
        Text("H", color = Emerald, fontSize = (size * .56f).sp, fontWeight = FontWeight.Black)
    }
}

@Composable
private fun HomeScreen(
    name: String,
    stats: CareerStats,
    opportunities: List<Opportunity>,
    onNavigate: (MainTab) -> Unit,
    onRefresh: () -> Unit
) {
    val today = LocalDate.now().toString()
    val followUps = opportunities.filter { it.nextFollowUp.isNotBlank() && it.nextFollowUp <= today && it.status !in listOf("Offer", "Rejected", "Withdrawn") }
    Column(Modifier.fillMaxSize().background(Ink)) {
        LazyColumn(
            contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 18.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(11.dp)) {
                    BrandMark(46)
                    Column(Modifier.weight(1f)) {
                        Text("HUMZA CAREER OS", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = Emerald, letterSpacing = 1.4.sp)
                        Text("PERSONAL CAREER COMMAND", fontSize = 13.sp, color = TextMuted, letterSpacing = 1.2.sp)
                    }
                    IconButton(onClick = onRefresh) { Icon(Icons.Outlined.Analytics, null, tint = TextMuted) }
                }
            }
            item {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(if (name.isBlank()) "Good day." else "Good day, $name.", fontSize = 25.sp, fontWeight = FontWeight.Bold, color = TextPrimary)
                    Text("Your next opportunity starts with one smart move.", color = TextMuted, fontSize = 15.sp)
                }
            }
            item {
                Box(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp)).background(
                        Brush.linearGradient(listOf(AccentSurface, Panel, Panel))
                    ).padding(18.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Surface(color = AccentBorder, shape = RoundedCornerShape(99.dp)) {
                                Text("CAREER CONTROL", Modifier.padding(horizontal = 10.dp, vertical = 5.dp), color = Emerald, fontSize = 13.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
                            }
                            Spacer(Modifier.weight(1f))
                            Icon(Icons.Filled.AutoAwesome, null, tint = Emerald, modifier = Modifier.size(22.dp))
                        }
                        Text("Find better.\nApply smarter.", fontSize = 29.sp, lineHeight = 34.sp, fontWeight = FontWeight.ExtraBold, color = TextPrimary)
                        Text("Discover, evaluate and manage every opportunity from one private workspace.", fontSize = 14.sp, color = TextMuted)
                        Button(onClick = { onNavigate(MainTab.DISCOVER) }, colors = ButtonDefaults.buttonColors(containerColor = Emerald, contentColor = OnAccent), shape = RoundedCornerShape(13.dp)) {
                            Text("Explore opportunities", fontWeight = FontWeight.Bold)
                            Spacer(Modifier.width(7.dp)); Icon(Icons.Filled.ArrowOutward, null, modifier = Modifier.size(16.dp))
                        }
                    }
                }
            }
            item { SectionHeading("YOUR PIPELINE", "Live totals from your on-device tracker") }
            item {
                Column(verticalArrangement = Arrangement.spacedBy(9.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                        MetricCard("Tracked", stats.total.toString(), Icons.Filled.Bookmark, Modifier.weight(1f))
                        MetricCard("Submitted", stats.submitted.toString(), Icons.Filled.CheckCircle, Modifier.weight(1f))
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                        MetricCard("Interviews", stats.interviews.toString(), Icons.Outlined.Chat, Modifier.weight(1f))
                        MetricCard("Offers", stats.offers.toString(), Icons.Filled.AutoAwesome, Modifier.weight(1f), highlight = true)
                    }
                }
            }
            item { SectionHeading("QUICK ACTIONS", "Keep your search moving") }
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                    QuickAction("Discover", "Search portals", Icons.Filled.Search, Modifier.weight(1f)) { onNavigate(MainTab.DISCOVER) }
                    QuickAction("Pipeline", "Track progress", Icons.Filled.BusinessCenter, Modifier.weight(1f)) { onNavigate(MainTab.PIPELINE) }
                    QuickAction("Career Studio", "Resume + coach", Icons.Filled.AutoAwesome, Modifier.weight(1f)) { onNavigate(MainTab.STUDIO) }
                }
            }
            item {
                SectionHeading("NEXT MOVES", if (followUps.isNotEmpty()) "${followUps.size} follow-up(s) due" else "A simple daily rhythm")
            }
            item {
                Surface(color = Panel, shape = RoundedCornerShape(18.dp), border = BorderStroke(1.dp, Line)) {
                    Column(Modifier.fillMaxWidth().padding(15.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        if (followUps.isNotEmpty()) {
                            followUps.take(3).forEach { item ->
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Outlined.CalendarMonth, null, tint = Amber, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(8.dp))
                                    Column(Modifier.weight(1f)) {
                                        Text(item.role, color = TextPrimary, fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
                                        Text("${item.company} · Due ${item.nextFollowUp}", color = TextMuted, fontSize = 13.sp)
                                    }
                                }
                            }
                        } else {
                            DailyStep("01", "Find 3 relevant openings", "Focus on role fit, not application volume.")
                            Divider(color = Line)
                            DailyStep("02", "Prepare 1 strong application", "Use the correct resume and verify every answer.")
                            Divider(color = Line)
                            DailyStep("03", "Update your tracker", "Record the real outcome and next action.")
                        }
                    }
                }
            }
            item {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text("LOCAL-FIRST · PRIVATE BY DESIGN", fontSize = 13.sp, letterSpacing = 1.sp, color = TextMuted)
                    Spacer(Modifier.weight(1f))
                    Text("v1.0.0", fontSize = 12.sp, color = TextMuted)
                }
            }
        }
    }
}

@Composable
private fun SectionHeading(title: String, subtitle: String) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(title, fontSize = 12.sp, letterSpacing = 1.3.sp, color = Emerald, fontWeight = FontWeight.Bold)
        Text(subtitle, fontSize = 14.sp, color = TextMuted)
    }
}

@Composable
private fun MetricCard(label: String, value: String, icon: androidx.compose.ui.graphics.vector.ImageVector, modifier: Modifier = Modifier, highlight: Boolean = false) {
    Surface(
        modifier = modifier,
        color = if (highlight) AccentSurface else Panel,
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(1.dp, if (highlight) AccentBorder else Line)
    ) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(9.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(icon, null, tint = if (highlight) Emerald else TextMuted, modifier = Modifier.size(17.dp))
                Spacer(Modifier.weight(1f))
                Box(Modifier.size(6.dp).clip(CircleShape).background(if (highlight) Emerald else Line))
            }
            Text(value, fontSize = 26.sp, color = TextPrimary, fontWeight = FontWeight.Bold)
            Text(label, fontSize = 13.sp, color = TextMuted)
        }
    }
}

@Composable
private fun QuickAction(title: String, subtitle: String, icon: androidx.compose.ui.graphics.vector.ImageVector, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Surface(modifier = modifier.clickable(onClick = onClick), color = Panel, shape = RoundedCornerShape(16.dp), border = BorderStroke(1.dp, Line)) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Icon(icon, null, tint = Emerald, modifier = Modifier.size(20.dp))
            Text(title, color = TextPrimary, fontWeight = FontWeight.SemiBold, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(subtitle, color = TextMuted, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
private fun DailyStep(number: String, title: String, description: String) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        Box(Modifier.size(30.dp).clip(RoundedCornerShape(10.dp)).background(PanelSoft), contentAlignment = Alignment.Center) {
            Text(number, color = Emerald, fontSize = 13.sp, fontWeight = FontWeight.Bold)
        }
        Column(Modifier.weight(1f)) {
            Text(title, color = TextPrimary, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
            Text(description, color = TextMuted, fontSize = 12.sp)
        }
    }
}

@Composable
private fun DiscoverScreen(
    prefs: android.content.SharedPreferences,
    youth4workRepository: Youth4workAccountRepository,
    opportunities: List<Opportunity>,
    sharedText: String,
    onShareConsumed: () -> Unit,
    onAdd: (Opportunity) -> Unit,
    onImportBoardJobs: (List<Opportunity>) -> Unit,
    onUpdate: (Opportunity) -> Unit,
    onOpenUrl: (String) -> Unit,
    onAi: (String, (String) -> Unit) -> Unit
) {
    CareerBoardHub(
        prefs = prefs,
        youth4workRepository = youth4workRepository,
        opportunities = opportunities,
        sharedText = sharedText,
        onShareConsumed = onShareConsumed,
        onAdd = onAdd,
        onImportBoardJobs = onImportBoardJobs,
        onUpdate = onUpdate,
        onOpenUrl = onOpenUrl,
        onAi = onAi
    )
}

@Composable
private fun OpportunityCard(opportunity: Opportunity, onClick: () -> Unit) {
    Surface(
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick),
        shape = RoundedCornerShape(18.dp),
        color = Panel,
        border = BorderStroke(1.dp, Line)
    ) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(9.dp)) {
            Row(verticalAlignment = Alignment.Top) {
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text(opportunity.role, color = TextPrimary, fontWeight = FontWeight.Bold, fontSize = 16.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
                    Text(opportunity.company, color = TextMuted, fontSize = 14.sp)
                }
                if (opportunity.matchScore > 0) {
                    Surface(color = AccentSurface, shape = RoundedCornerShape(9.dp)) {
                        Text("${opportunity.matchScore}% fit", Modifier.padding(horizontal = 9.dp, vertical = 6.dp), color = Emerald, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                SmallMeta(Icons.Outlined.Link, opportunity.location)
                SmallMeta(Icons.Outlined.Analytics, opportunity.stipend)
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                StatusPill(opportunity.status)
                Spacer(Modifier.weight(1f))
                Text(opportunity.source, color = TextMuted, fontSize = 12.sp)
                Spacer(Modifier.width(7.dp))
                Icon(Icons.Filled.ArrowOutward, null, tint = TextMuted, modifier = Modifier.size(14.dp))
            }
        }
    }
}

@Composable
private fun SmallMeta(icon: androidx.compose.ui.graphics.vector.ImageVector, text: String) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp), modifier = Modifier.widthIn(max = 150.dp)) {
        Icon(icon, null, tint = TextMuted, modifier = Modifier.size(13.dp))
        Text(text, color = TextMuted, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
private fun StatusPill(status: String) {
    val tint = when (status) {
        "Offer" -> Emerald
        "Interview", "Assessment" -> BlueSoft
        "Rejected", "Withdrawn" -> RedSoft
        "Submitted" -> BlueSoft
        "Awaiting Approval", "Follow-up Required" -> Amber
        else -> TextMuted
    }
    Surface(color = tint.copy(alpha = .12f), shape = RoundedCornerShape(8.dp)) {
        Text(status.uppercase(Locale.ROOT), Modifier.padding(horizontal = 8.dp, vertical = 4.dp), color = tint, fontSize = 12.sp, fontWeight = FontWeight.Bold, letterSpacing = .5.sp)
    }
}

@Composable
private fun AddOpportunityDialog(initialSharedText: String, onDismiss: () -> Unit, onSave: (Opportunity) -> Unit) {
    val sharedUrl = remember(initialSharedText) { Regex("https?://\\S+").find(initialSharedText)?.value?.trimEnd('.', ',', ')', ']') ?: "" }
    var company by remember { mutableStateOf("") }
    var role by remember { mutableStateOf("") }
    var location by remember { mutableStateOf("Mumbai / Remote India") }
    var stipend by remember { mutableStateOf("") }
    var duration by remember { mutableStateOf("6 months") }
    var source by remember { mutableStateOf(if (initialSharedText.isNotBlank()) "Android Share" else "Manual") }
    var url by remember(initialSharedText) { mutableStateOf(sharedUrl) }
    var deadline by remember { mutableStateOf("") }
    var description by remember(initialSharedText) { mutableStateOf(initialSharedText) }
    var error by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Panel,
        title = { Text("Add opportunity", color = TextPrimary, fontWeight = FontWeight.Bold) },
        text = {
            Column(Modifier.fillMaxWidth().heightIn(max = 560.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(9.dp)) {
                Text("Save a real listing from a portal or company career page.", color = TextMuted, fontSize = 13.sp)
                DarkField(company, { company = it }, "Company name")
                DarkField(role, { role = it }, "Internship role")
                DarkField(location, { location = it }, "Location")
                DarkField(stipend, { stipend = it }, "Stipend (as listed)")
                DarkField(duration, { duration = it }, "Duration")
                DarkField(source, { source = it }, "Source portal")
                DarkField(url, { url = it }, "Application URL", keyboard = KeyboardType.Uri)
                DarkField(deadline, { deadline = it }, "Deadline (YYYY-MM-DD)")
                DarkField(description, { description = it }, "Job description / eligibility notes", minLines = 3)
                if (error.isNotBlank()) Text(error, color = RedSoft, fontSize = 13.sp)
            }
        },
        confirmButton = {
            Button(onClick = {
                if (company.isBlank() || role.isBlank()) error = "Company and role are required."
                else if (url.isNotBlank() && !url.startsWith("https://") && !url.startsWith("http://")) error = "Enter a valid http(s) URL."
                else {
                    val risk = OpportunityIntelligence.assessRisk(description, stipend)
                    onSave(
                        Opportunity(
                            company = company.trim(), role = role.trim(), location = location.ifBlank { "Not specified" },
                            stipend = stipend.ifBlank { "Not disclosed" }, duration = duration.ifBlank { "Not specified" },
                            source = source.ifBlank { "Manual" }, url = url.trim(), description = description.trim(), deadline = deadline.trim(),
                            matchScore = OpportunityIntelligence.estimateMatch(role, description, location), riskLevel = risk.first, riskNotes = risk.second
                        )
                    )
                }
            }, colors = ButtonDefaults.buttonColors(containerColor = Emerald, contentColor = OnAccent)) { Text("Save listing") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel", color = TextMuted) } }
    )
}

@Composable
private fun OpportunityDetailDialog(
    opportunity: Opportunity,
    onDismiss: () -> Unit,
    onUpdate: (Opportunity) -> Unit,
    onStatus: (Long, String) -> Unit,
    onDelete: () -> Unit,
    onOpenUrl: (String) -> Unit,
    onAi: (String, (String) -> Unit) -> Unit
) {
    var statusExpanded by remember { mutableStateOf(false) }
    var editing by remember(opportunity.id) { mutableStateOf(false) }
    var editCompany by remember(opportunity.id) { mutableStateOf(opportunity.company) }
    var editRole by remember(opportunity.id) { mutableStateOf(opportunity.role) }
    var editLocation by remember(opportunity.id) { mutableStateOf(opportunity.location) }
    var editStipend by remember(opportunity.id) { mutableStateOf(opportunity.stipend) }
    var editDuration by remember(opportunity.id) { mutableStateOf(opportunity.duration) }
    var editUrl by remember(opportunity.id) { mutableStateOf(opportunity.url) }
    var editDeadline by remember(opportunity.id) { mutableStateOf(opportunity.deadline) }
    var editDescription by remember(opportunity.id) { mutableStateOf(opportunity.description) }
    var followUp by remember(opportunity.id) { mutableStateOf(opportunity.nextFollowUp) }
    var notes by remember(opportunity.id) { mutableStateOf(opportunity.notes) }
    var confirmation by remember(opportunity.id) { mutableStateOf(opportunity.confirmation) }
    var aiResult by remember { mutableStateOf("") }
    var loadingAi by remember { mutableStateOf(false) }
    var confirmSubmit by remember { mutableStateOf(false) }
    var submitAcknowledged by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Panel,
        title = {
            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(opportunity.role, color = TextPrimary, fontWeight = FontWeight.Bold, fontSize = 17.sp)
                Text(opportunity.company, color = TextMuted, fontSize = 14.sp)
            }
        },
        text = {
            Column(Modifier.fillMaxWidth().heightIn(max = 570.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(11.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    StatusPill(opportunity.status)
                    Spacer(Modifier.weight(1f))
                    if (opportunity.matchScore > 0) Text("${opportunity.matchScore}% rule-based fit estimate", color = Emerald, fontSize = 12.sp)
                }
                TextButton(onClick = { editing = !editing }) { Text(if (editing) "Close listing editor" else "Edit listing details", color = Emerald, fontSize = 12.sp) }
                if (editing) {
                    DarkField(editCompany, { editCompany = it }, "Company")
                    DarkField(editRole, { editRole = it }, "Role")
                    DarkField(editLocation, { editLocation = it }, "Location")
                    DarkField(editStipend, { editStipend = it }, "Stipend")
                    DarkField(editDuration, { editDuration = it }, "Duration")
                    DarkField(editUrl, { editUrl = it }, "Application URL", keyboard = KeyboardType.Uri)
                    DarkField(editDeadline, { editDeadline = it }, "Deadline (YYYY-MM-DD)")
                    DarkField(editDescription, { editDescription = it }, "Description", minLines = 3)
                    Button(onClick = {
                        val risk = OpportunityIntelligence.assessRisk(editDescription, editStipend)
                        onUpdate(opportunity.copy(company = editCompany.trim(), role = editRole.trim(), location = editLocation.trim(), stipend = editStipend.trim(), duration = editDuration.trim(), url = editUrl.trim(), deadline = editDeadline.trim(), description = editDescription.trim(), matchScore = OpportunityIntelligence.estimateMatch(editRole, editDescription, editLocation), riskLevel = risk.first, riskNotes = risk.second))
                        editing = false
                        onDismiss()
                    }, modifier = Modifier.fillMaxWidth(), colors = ButtonDefaults.buttonColors(containerColor = PanelSoft, contentColor = Emerald), shape = RoundedCornerShape(10.dp)) { Text("Save listing changes", fontSize = 13.sp) }
                }
                DetailLine("Location", editLocation)
                DetailLine("Stipend", editStipend)
                DetailLine("Duration", editDuration)
                DetailLine("Deadline", editDeadline.ifBlank { "Not specified" })
                DetailLine("Source", opportunity.source)
                if (editDescription.isNotBlank() && !editing) {
                    Text("LISTING DETAILS", color = Emerald, fontSize = 13.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
                    Text(editDescription, color = TextMuted, fontSize = 13.sp, lineHeight = 16.sp)
                }
                Surface(color = if (opportunity.riskLevel == "High risk") WarningSurface else PanelSoft, shape = RoundedCornerShape(12.dp)) {
                    Column(Modifier.padding(11.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Outlined.Security, null, tint = if (opportunity.riskLevel == "High risk") RedSoft else Amber, modifier = Modifier.size(15.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("EMPLOYER CHECK: ${opportunity.riskLevel.uppercase(Locale.ROOT)}", color = if (opportunity.riskLevel == "High risk") RedSoft else Amber, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                        }
                        Text(opportunity.riskNotes.ifBlank { "Verify employer and listing independently." }, color = TextMuted, fontSize = 12.sp)
                    }
                }
                OutlinedButton(
                    onClick = { onOpenUrl("https://www.google.com/search?q=" + URLEncoder.encode("${opportunity.company} official website internship reviews", "UTF-8")) },
                    modifier = Modifier.fillMaxWidth(), border = BorderStroke(1.dp, Line), shape = RoundedCornerShape(10.dp)
                ) { Icon(Icons.Outlined.Security, null, tint = Emerald, modifier = Modifier.size(14.dp)); Spacer(Modifier.width(6.dp)); Text("Research employer externally", color = TextPrimary, fontSize = 12.sp) }
                Text("APPLICATION STATUS", color = Emerald, fontSize = 13.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
                Box {
                    OutlinedButton(onClick = { statusExpanded = true }, border = BorderStroke(1.dp, Line), shape = RoundedCornerShape(10.dp)) {
                        Text(opportunity.status, color = TextPrimary); Spacer(Modifier.width(6.dp)); Icon(Icons.Filled.ArrowOutward, null, tint = TextMuted, modifier = Modifier.size(14.dp))
                    }
                    DropdownMenu(expanded = statusExpanded, onDismissRequest = { statusExpanded = false }, modifier = Modifier.heightIn(max = 350.dp).background(Panel)) {
                        ApplicationStatus.all.forEach { state ->
                            DropdownMenuItem(text = { Text(state, color = TextPrimary, fontSize = 14.sp) }, enabled = ApplicationWorkflow.canMove(opportunity.status, state), onClick = { if (state == "Submitted") { submitAcknowledged = false; confirmSubmit = true } else onStatus(opportunity.id, state); statusExpanded = false })
                        }
                    }
                }
                DarkField(followUp, { followUp = it }, "Next follow-up (YYYY-MM-DD)")
                DarkField(notes, { notes = it }, "Private application notes", minLines = 2)
                DarkField(confirmation, { confirmation = it }, "Submission confirmation / reference", minLines = 2)
                if (aiResult.isNotBlank()) {
                    Surface(color = PanelSoft, shape = RoundedCornerShape(12.dp)) {
                        Text(aiResult, Modifier.padding(11.dp), color = if (aiResult.startsWith("AI ERROR:")) RedSoft else TextPrimary, fontSize = 13.sp, lineHeight = 16.sp)
                    }
                }
            }
        },
        confirmButton = {
            Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                    TextButton(onClick = {
                        loadingAi = true; aiResult = "Analyzing listing and fit…"
                        onAi("Evaluate this internship conservatively using only the candidate profile and preferences the user has actually saved. If profile details are missing, state that fit and eligibility cannot yet be determined; do not assume education, location, salary expectations, experience or availability. Never assume eligibility. Listing: role=${opportunity.role}; company=${opportunity.company}; location=${opportunity.location}; stipend=${opportunity.stipend}; duration=${opportunity.duration}; deadline=${opportunity.deadline}; description=${opportunity.description}. Return: fit strengths, missing requirements, stipend/duration assessment, eligibility unknowns, employer verification steps, red flags and recommendation.") { aiResult = it; loadingAi = false }
                    }) { if (loadingAi) CircularProgressIndicator(Modifier.size(14.dp), color = Emerald, strokeWidth = 2.dp) else Icon(Icons.Filled.AutoAwesome, null, modifier = Modifier.size(15.dp)); Text("AI review", color = Emerald, fontSize = 13.sp) }
                    TextButton(onClick = { onUpdate(opportunity.copy(nextFollowUp = followUp.trim(), notes = notes.trim(), confirmation = confirmation.trim())); onDismiss() }) { Text("Save notes", color = TextPrimary, fontSize = 13.sp) }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                    TextButton(onClick = onDelete) { Text("Delete", color = RedSoft, fontSize = 13.sp) }
                    if (opportunity.url.isNotBlank()) {
                        OutlinedButton(onClick = { onUpdate(opportunity.copy(status = if (opportunity.status == "Discovered") "Preparing" else opportunity.status, nextFollowUp = followUp.trim(), notes = notes.trim())); onOpenUrl(opportunity.url) }, border = BorderStroke(1.dp, Line), shape = RoundedCornerShape(10.dp)) {
                            Text("Open listing", color = TextPrimary, fontSize = 13.sp); Spacer(Modifier.width(3.dp)); Icon(Icons.Outlined.OpenInNew, null, tint = TextMuted, modifier = Modifier.size(13.dp))
                        }
                    }
                    Button(onClick = { submitAcknowledged = false; confirmSubmit = true }, colors = ButtonDefaults.buttonColors(containerColor = Emerald, contentColor = OnAccent), shape = RoundedCornerShape(10.dp)) { Text("Mark submitted", fontSize = 13.sp, fontWeight = FontWeight.Bold) }
                }
            }
        }
    )
    if (confirmSubmit) {
        AlertDialog(
            onDismissRequest = { confirmSubmit = false }, containerColor = Panel,
            title = { Text("Confirm submission", color = TextPrimary) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Only confirm this after you have completed the external application and seen a submission confirmation. The app cannot verify a portal submission automatically.", color = TextMuted, fontSize = 14.sp)
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(checked = submitAcknowledged, onCheckedChange = { submitAcknowledged = it }, colors = CheckboxDefaults.colors(checkedColor = Emerald, uncheckedColor = TextMuted))
                        Text("I personally verified the submission confirmation. Add its reference or a short evidence note above.", color = TextPrimary, fontSize = 13.sp)
                    }
                }
            },
            confirmButton = { Button(onClick = { onUpdate(opportunity.copy(status = "Submitted", nextFollowUp = followUp.trim(), notes = notes.trim(), confirmation = confirmation.trim())); confirmSubmit = false; onDismiss() }, enabled = ApplicationWorkflow.canConfirmSubmission(opportunity.status, submitAcknowledged, confirmation), colors = ButtonDefaults.buttonColors(containerColor = Emerald, contentColor = OnAccent, disabledContainerColor = PanelSoft, disabledContentColor = TextMuted)) { Text("Yes, submitted") } },
            dismissButton = { TextButton(onClick = { confirmSubmit = false }) { Text("Not yet", color = TextMuted) } }
        )
    }
}

@Composable
private fun DetailLine(label: String, value: String) {
    Row(verticalAlignment = Alignment.Top) {
        Text(label, color = TextMuted, fontSize = 13.sp, modifier = Modifier.width(82.dp))
        Text(value.ifBlank { "Not specified" }, color = TextPrimary, fontSize = 13.sp, modifier = Modifier.weight(1f))
    }
}

@Composable
private fun PipelineScreen(
    opportunities: List<Opportunity>,
    activityLog: List<String>,
    onStatus: (Long, String) -> Unit,
    onUpdate: (Opportunity) -> Unit,
    onDelete: (Long) -> Unit,
    onOpenUrl: (String) -> Unit,
    onAi: (String, (String) -> Unit) -> Unit
) {
    var filter by rememberSaveable { mutableStateOf("All") }
    var selected by remember { mutableStateOf<Opportunity?>(null) }
    val filters = listOf("All", "Shortlisted", "Preparing", "Submitted", "Interview", "Offer", "Rejected")
    val pipelineItems = opportunities.filter { filter == "All" || it.status == filter || (filter == "Submitted" && it.status in listOf("Submitted", "Assessment")) }
    Column(Modifier.fillMaxSize().background(Ink).padding(horizontal = 18.dp)) {
        Spacer(Modifier.height(18.dp))
        ScreenHeader("Application pipeline", "One record for every real application")
        Spacer(Modifier.height(13.dp))
        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(7.dp)) {
            filters.forEach { value ->
                FilterChip(
                    selected = filter == value,
                    onClick = { filter = value },
                    label = { Text(value, fontSize = 12.sp) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = AccentSurface,
                        selectedLabelColor = Emerald,
                        labelColor = TextMuted
                    ),
                    border = FilterChipDefaults.filterChipBorder(enabled = true, selected = filter == value, borderColor = Line, selectedBorderColor = AccentBorder)
                )
            }
        }
        Spacer(Modifier.height(13.dp))
        if (activityLog.isNotEmpty()) {
            Surface(color = Panel, shape = RoundedCornerShape(16.dp), border = BorderStroke(1.dp, Line)) {
                Column(Modifier.fillMaxWidth().padding(13.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("RECENT ACTIVITY", color = Emerald, fontSize = 14.sp, fontWeight = FontWeight.Bold, letterSpacing = .8.sp)
                    activityLog.take(4).forEach { entry ->
                        Text(entry, color = TextMuted, fontSize = 14.sp, lineHeight = 18.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
            Spacer(Modifier.height(9.dp))
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("${pipelineItems.size} RECORD(S)", color = Emerald, fontSize = 12.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
            Spacer(Modifier.weight(1f))
            Text("Sorted by recent activity", color = TextMuted, fontSize = 12.sp)
        }
        Spacer(Modifier.height(7.dp))
        if (pipelineItems.isEmpty()) {
            EmptyState(Icons.Outlined.Assignment, "No applications in this view", "Shortlist a discovery or add an opportunity, then move it through your application stages.")
        } else {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp), contentPadding = PaddingValues(bottom = 20.dp)) {
                items(pipelineItems, key = { it.id }) { opportunity ->
                    Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
                        OpportunityCard(opportunity) { selected = opportunity }
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End, verticalAlignment = Alignment.CenterVertically) {
                            TextButton(onClick = { onStatus(opportunity.id, nextStatus(opportunity.status)) }) {
                                Text("Move to ${nextStatus(opportunity.status)}", color = Emerald, fontSize = 12.sp)
                            }
                            TextButton(onClick = { selected = opportunity }) { Text("Manage", color = TextMuted, fontSize = 12.sp) }
                        }
                    }
                }
            }
        }
    }
    selected?.let { opportunity ->
        OpportunityDetailDialog(opportunity, { selected = null }, onUpdate, onStatus, { onDelete(opportunity.id); selected = null }, onOpenUrl, onAi)
    }
}

private fun nextStatus(current: String): String = when (current) {
    "Discovered" -> "Shortlisted"
    "Shortlisted" -> "Preparing"
    "Preparing" -> "Awaiting Approval"
    "Awaiting Approval" -> "Follow-up Required"
    "Submitted" -> "Assessment"
    "Assessment" -> "Interview"
    "Interview" -> "Offer"
    else -> "Follow-up Required"
}

@Composable
private fun EmptyState(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    message: String,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null
) {
    Column(
        Modifier.fillMaxWidth().padding(vertical = 34.dp, horizontal = 22.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Box(Modifier.size(60.dp).clip(CircleShape).background(PanelSoft), contentAlignment = Alignment.Center) {
            Icon(icon, null, tint = Emerald, modifier = Modifier.size(27.dp))
        }
        Text(title, color = TextPrimary, fontSize = 16.sp, fontWeight = FontWeight.Bold)
        Text(message, color = TextMuted, fontSize = 13.sp, lineHeight = 16.sp, textAlign = androidx.compose.ui.text.style.TextAlign.Center)
        if (actionLabel != null && onAction != null) {
            OutlinedButton(onClick = onAction, border = BorderStroke(1.dp, Emerald), shape = RoundedCornerShape(12.dp)) { Text(actionLabel, color = Emerald, fontSize = 13.sp) }
        }
    }
}

@Composable
private fun StudioScreen(
    prefs: android.content.SharedPreferences,
    opportunities: List<Opportunity>,
    onUpdate: (Opportunity) -> Unit,
    onAi: (String, (String) -> Unit) -> Unit,
    onSave: (String, String) -> Unit,
    onResumeReady: () -> Unit
) {
    var section by rememberSaveable { mutableStateOf("Resumes") }
    Column(Modifier.fillMaxSize().background(Ink).padding(horizontal = 18.dp)) {
        Spacer(Modifier.height(18.dp))
        ScreenHeader("Career studio", "Build your profile, practice and close skill gaps")
        Spacer(Modifier.height(13.dp))
        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf("Resumes", "Interview lab", "Skills", "Insights").forEach { item ->
                FilterChip(
                    selected = section == item, onClick = { section = item }, label = { Text(item, fontSize = 13.sp) },
                    colors = FilterChipDefaults.filterChipColors(selectedContainerColor = AccentSurface, selectedLabelColor = Emerald, labelColor = TextMuted),
                    border = FilterChipDefaults.filterChipBorder(enabled = true, selected = section == item, borderColor = Line, selectedBorderColor = AccentBorder)
                )
            }
        }
        Spacer(Modifier.height(4.dp))
        when (section) {
            "Resumes" -> ResumeStudio(prefs, onAi, onSave, onResumeReady)
            "Interview lab" -> InterviewStudio(onAi)
            "Insights" -> CareerInsightsStudio(prefs, opportunities, onUpdate)
            else -> SkillsStudio(prefs, onSave, onAi)
        }
    }
}

@Composable
private fun ResumeStudio(
    prefs: android.content.SharedPreferences,
    onAi: (String, (String) -> Unit) -> Unit,
    onSave: (String, String) -> Unit,
    onResumeReady: () -> Unit
) {
    var profile by rememberSaveable { mutableStateOf("Data Analytics / BI") }
    val prefix = if (profile.startsWith("Data")) "resume_analytics_" else "resume_qa_"
    var name by remember(prefix) { mutableStateOf(prefs.getString(prefix + "name", prefs.getString("profile_name", "")) ?: "") }
    var email by remember(prefix) { mutableStateOf(prefs.getString(prefix + "email", "") ?: "") }
    var phone by remember(prefix) { mutableStateOf(prefs.getString(prefix + "phone", "") ?: "") }
    var location by remember(prefix) { mutableStateOf(prefs.getString(prefix + "location", prefs.getString("profile_location", "")) ?: "") }
    var education by remember(prefix) { mutableStateOf(prefs.getString(prefix + "education", prefs.getString("profile_education", "")) ?: "") }
    var summary by remember(prefix) { mutableStateOf(prefs.getString(prefix + "summary", prefs.getString("profile_experience", "")) ?: "") }
    var skills by remember(prefix) { mutableStateOf(prefs.getString(prefix + "skills", prefs.getString("profile_skills", "")) ?: "") }
    var projects by remember(prefix) { mutableStateOf(prefs.getString(prefix + "projects", "") ?: "") }
    var certifications by remember(prefix) { mutableStateOf(prefs.getString(prefix + "certifications", "") ?: "") }
    var resumeSourceText by remember(prefix) { mutableStateOf(prefs.getString(prefix + "source_text", prefs.getString("resume_source_text", "")) ?: "") }
    var attachmentPath by remember { mutableStateOf(prefs.getString("resume_attachment_path", "") ?: "") }
    var attachmentName by remember { mutableStateOf(prefs.getString("resume_attachment_name", "") ?: "") }
    var targetCompany by remember { mutableStateOf("") }
    var targetRole by remember { mutableStateOf("") }
    var jobDescription by remember { mutableStateOf("") }
    var coverLetter by remember { mutableStateOf("") }
    var tailoredResume by remember(prefix) { mutableStateOf(prefs.getString(prefix + "tailored_resume_draft", "") ?: "") }
    var aiLoading by remember { mutableStateOf(false) }
    var tailoringResume by remember { mutableStateOf(false) }
    var statusMessage by remember { mutableStateOf("") }
    val context = LocalContext.current
    val exporter = androidx.activity.compose.rememberLauncherForActivityResult(
        contract = androidx.activity.result.contract.ActivityResultContracts.CreateDocument("application/pdf")
    ) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.openOutputStream(uri)?.use { output ->
                    PdfExporter.write(
                        output,
                        name,
                        profile,
                        listOf(
                            "CONTACT", email, phone, location,
                            "PROFESSIONAL SUMMARY", summary,
                            "EDUCATION", education,
                            "SKILLS", skills,
                            "PROJECTS", projects,
                            "CERTIFICATIONS", certifications
                        ).filter { it.isNotBlank() }
                    )
                } ?: error("Unable to open the selected file.")
                statusMessage = "Resume PDF exported. Review it before applying."
                onResumeReady()
            }.onFailure { statusMessage = "PDF export failed: ${it.message}" }
        }
    }

    val tailoredExporter = androidx.activity.compose.rememberLauncherForActivityResult(
        contract = androidx.activity.result.contract.ActivityResultContracts.CreateDocument("application/pdf")
    ) { uri ->
        if (uri != null) {
            runCatching {
                val lines = tailoredResume.lines().filter { it.isNotBlank() }
                require(lines.isNotEmpty()) { "Generate and review the tailored resume first." }
                context.contentResolver.openOutputStream(uri)?.use { output ->
                    PdfExporter.write(
                        output,
                        name,
                        profile + " · tailored for " + targetRole + " at " + targetCompany,
                        lines
                    )
                } ?: error("Unable to open the selected file.")
                statusMessage = "Tailored resume PDF exported. Review it before applying."
                onResumeReady()
            }.onFailure { statusMessage = "Tailored resume export failed: ${it.message}" }
        }
    }

    Column(Modifier.fillMaxSize()) {
        Spacer(Modifier.height(9.dp))
        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(7.dp)) {
            listOf("Data Analytics / BI", "Software QA / AI Operations").forEach { item ->
                FilterChip(selected = profile == item, onClick = { profile = item }, label = { Text(item, fontSize = 13.sp) },
                    colors = FilterChipDefaults.filterChipColors(selectedContainerColor = AccentSurface, selectedLabelColor = Emerald, labelColor = TextMuted),
                    border = FilterChipDefaults.filterChipBorder(enabled = true, selected = profile == item, borderColor = Line, selectedBorderColor = AccentBorder))
            }
        }
        Spacer(Modifier.height(8.dp))
        LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp), contentPadding = PaddingValues(bottom = 24.dp)) {
            item {
                Surface(color = Panel, shape = RoundedCornerShape(16.dp), border = BorderStroke(1.dp, Line)) {
                    Column(Modifier.padding(13.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                        Text("TWO TARGETED RESUME TRACKS", color = Emerald, fontSize = 13.sp, letterSpacing = 1.sp, fontWeight = FontWeight.Bold)
                        Text("Keep each version accurate. Only include skills and projects you can explain in an interview.", color = TextMuted, fontSize = 12.sp, lineHeight = 15.sp)
                    }
                }
            }
            item { DarkField(name, { name = it }, "Full name") }
            item { DarkField(email, { email = it }, "Email", keyboard = KeyboardType.Email) }
            item { DarkField(phone, { phone = it }, "Phone", keyboard = KeyboardType.Phone) }
            item { DarkField(location, { location = it }, "Location") }
            item { DarkField(education, { education = it }, "Education", minLines = 2) }
            item { DarkField(summary, { summary = it }, "Professional summary", minLines = 3) }
            item { DarkField(skills, { skills = it }, "Skills (only verified skills)", minLines = 3) }
            item { DarkField(projects, { projects = it }, "Projects and practical work", minLines = 3) }
            item { DarkField(certifications, { certifications = it }, "Certifications (if any)", minLines = 2) }
            if (attachmentPath.isNotBlank() && File(attachmentPath).isFile) {
                item {
                    Surface(color = Panel, shape = RoundedCornerShape(14.dp), border = BorderStroke(1.dp, Line)) {
                        Column(Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                            Text("EXISTING RESUME ATTACHED", color = Emerald, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                            Text(attachmentName.ifBlank { "Resume document" }, color = TextPrimary, fontSize = 13.sp)
                            Text("Private app-storage copy · not uploaded", color = TextMuted, fontSize = 13.sp)
                            TextButton(onClick = {
                                File(attachmentPath).delete()
                                attachmentPath = ""
                                attachmentName = ""
                                prefs.edit().remove("resume_attachment_path").remove("resume_attachment_name").remove("resume_attachment_mime").apply()
                                statusMessage = "Resume attachment removed from this device."
                            }) { Text("Remove attachment", color = RedSoft, fontSize = 12.sp) }
                        }
                    }
                }
            }
            item { DarkField(resumeSourceText, { resumeSourceText = it }, "Existing resume text / notes (optional)", minLines = 4) }
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(onClick = {
                        listOf("name" to name, "email" to email, "phone" to phone, "location" to location, "education" to education, "summary" to summary, "skills" to skills, "projects" to projects, "certifications" to certifications, "source_text" to resumeSourceText).forEach { (key, value) -> onSave(prefix + key, value) }
                        statusMessage = "${profile} profile saved on this device."
                        onResumeReady()
                    }, modifier = Modifier.weight(1f), colors = ButtonDefaults.buttonColors(containerColor = Emerald, contentColor = OnAccent), shape = RoundedCornerShape(12.dp)) {
                        Icon(Icons.Filled.CheckCircle, null, modifier = Modifier.size(15.dp)); Spacer(Modifier.width(5.dp)); Text("Save profile", fontSize = 13.sp, fontWeight = FontWeight.Bold)
                    }
                    OutlinedButton(onClick = { exporter.launch("Career-${if (profile.startsWith("Data")) "Analytics" else "QA"}-Resume.pdf") }, modifier = Modifier.weight(1f), border = BorderStroke(1.dp, Emerald), shape = RoundedCornerShape(12.dp)) {
                        Icon(Icons.Outlined.FileDownload, null, modifier = Modifier.size(15.dp), tint = Emerald); Spacer(Modifier.width(5.dp)); Text("Export PDF", fontSize = 13.sp, color = Emerald)
                    }
                }
            }
            item { Divider(color = Line) }
            item { Text("TAILORED COVER LETTER", color = Emerald, fontWeight = FontWeight.Bold, fontSize = 12.sp, letterSpacing = 1.sp) }
            item { DarkField(targetCompany, { targetCompany = it }, "Target company") }
            item { DarkField(targetRole, { targetRole = it }, "Target role") }
            item { DarkField(jobDescription, { jobDescription = it }, "Paste the job description", minLines = 4) }
            item {
                Button(
                    onClick = {
                        tailoringResume = true
                        statusMessage = "Preparing a truthful resume tailored to this role…"
                        val candidateFacts = "Name: $name\nEmail: $email\nPhone: $phone\nLocation: $location\nEducation: $education\nSummary: $summary\nSkills: $skills\nProjects: $projects\nCertifications: $certifications\nExisting resume text: $resumeSourceText"
                        val prompt = "Create a truthful, ATS-readable resume draft for the candidate applying for " + targetRole + " at " + targetCompany +
                            ". Candidate-provided facts:\n" + candidateFacts +
                            "\nJob description:\n" + jobDescription +
                            "\nReturn only a clean resume in plain text, using these exact section headings on separate lines when content exists: CONTACT, PROFESSIONAL SUMMARY, EDUCATION, SKILLS, PROJECTS, CERTIFICATIONS. Reorder and clarify only real candidate facts that are present. Emphasize relevant evidence from the job description without adding unsupported skills, certifications, employers, achievements, metrics, dates or responsibilities. Do not infer seniority or eligibility. Keep contact information exactly as supplied. Omit a section if no supported information exists. Use concise bullet-style lines, no markdown tables, and no fabricated placeholders."
                        onAi(prompt) { result ->
                            tailoringResume = false
                            if (result.startsWith("AI ERROR:")) {
                                statusMessage = "Tailored resume unavailable. Check the AI connection in Settings."
                            } else {
                                tailoredResume = result
                                onSave(prefix + "tailored_resume_draft", result)
                                statusMessage = "Tailored resume draft ready. Review every detail before exporting."
                            }
                        }
                    },
                    enabled = !tailoringResume && targetCompany.isNotBlank() && targetRole.isNotBlank() &&
                        jobDescription.isNotBlank() && (name.isNotBlank() || resumeSourceText.isNotBlank()),
                    modifier = Modifier.fillMaxWidth().heightIn(min = 54.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = PanelSoft, contentColor = Emerald),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    if (tailoringResume) CircularProgressIndicator(Modifier.size(18.dp), color = Emerald, strokeWidth = 2.dp)
                    else Icon(Icons.Filled.AutoAwesome, null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(7.dp))
                    Text(if (tailoringResume) "Tailoring resume…" else "Generate tailored resume", fontSize = 15.sp, fontWeight = FontWeight.Bold)
                }
            }
            if (tailoredResume.isNotBlank()) {
                item {
                    Text("TAILORED RESUME PREVIEW", color = Emerald, fontWeight = FontWeight.Bold, fontSize = 14.sp, letterSpacing = 1.sp)
                    DarkField(
                        tailoredResume,
                        { tailoredResume = it; onSave(prefix + "tailored_resume_draft", it) },
                        "Review and edit the tailored resume",
                        minLines = 7
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = {
                                val clip = android.content.ClipData.newPlainText("HCO tailored resume", tailoredResume)
                                (context.getSystemService(Context.CLIPBOARD_SERVICE) as android.content.ClipboardManager).setPrimaryClip(clip)
                                statusMessage = "Tailored resume copied."
                            },
                            modifier = Modifier.weight(1f),
                            border = BorderStroke(1.dp, Line),
                            shape = RoundedCornerShape(12.dp)
                        ) { Text("Copy draft", color = TextPrimary, fontSize = 14.sp) }
                        Button(
                            onClick = {
                                val safeCompany = targetCompany.replace(Regex("[^A-Za-z0-9_-]"), "-").take(24)
                                val safeRole = targetRole.replace(Regex("[^A-Za-z0-9_-]"), "-").take(24)
                                tailoredExporter.launch("HCO-Tailored-$safeRole-$safeCompany.pdf")
                            },
                            modifier = Modifier.weight(1f),
                            colors = ButtonDefaults.buttonColors(containerColor = Emerald, contentColor = OnAccent),
                            shape = RoundedCornerShape(12.dp)
                        ) { Text("Export tailored PDF", fontSize = 14.sp, fontWeight = FontWeight.Bold) }
                    }
                    Text("Review names, dates, skills and every claim. AI-generated material is a draft, not verified candidate history.", color = TextMuted, fontSize = 13.sp, lineHeight = 17.sp)
                }
            }
            item {
                Button(
                    onClick = {
                        aiLoading = true; coverLetter = "Generating…"
                        onAi("Write a truthful, concise internship cover letter for $targetRole at $targetCompany. Candidate profile: name=$name; education=$education; summary=$summary; skills=$skills; projects=$projects. Job description: $jobDescription. Do not invent experience, achievements, metrics, or skills. If profile details are missing, avoid claiming them. Produce a polished letter with a professional greeting and sign-off.") { result ->
                            aiLoading = false
                            coverLetter = result
                        }
                    }, enabled = targetCompany.isNotBlank() && targetRole.isNotBlank() && !aiLoading, modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(containerColor = PanelSoft, contentColor = Emerald), shape = RoundedCornerShape(12.dp)
                ) { Icon(Icons.Filled.AutoAwesome, null, modifier = Modifier.size(16.dp)); Spacer(Modifier.width(7.dp)); Text(if (aiLoading) "Generating…" else "Generate tailored cover letter", fontSize = 15.sp) }
            }
            if (coverLetter.isNotBlank()) item {
                Surface(color = Panel, shape = RoundedCornerShape(14.dp), border = BorderStroke(1.dp, Line)) {
                    Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(coverLetter, color = if (coverLetter.startsWith("AI ERROR:")) RedSoft else TextPrimary, fontSize = 13.sp, lineHeight = 16.sp)
                        TextButton(onClick = { val clip = android.content.ClipData.newPlainText("Cover letter", coverLetter); (context.getSystemService(Context.CLIPBOARD_SERVICE) as android.content.ClipboardManager).setPrimaryClip(clip); statusMessage = "Cover letter copied." }) { Text("Copy cover letter", color = Emerald, fontSize = 12.sp) }
                    }
                }
            }
            if (statusMessage.isNotBlank()) item { Text(statusMessage, color = Emerald, fontSize = 12.sp) }
        }
    }
}

@Composable
private fun InterviewStudio(onAi: (String, (String) -> Unit) -> Unit) {
    var role by rememberSaveable { mutableStateOf("Data Analyst Intern") }
    var company by rememberSaveable { mutableStateOf("") }
    var answer by rememberSaveable { mutableStateOf("") }
    var result by remember { mutableStateOf("") }
    var loading by remember { mutableStateOf(false) }
    val questions = remember(role) { interviewQuestions(role) }
    Column(Modifier.fillMaxSize()) {
        LazyColumn(verticalArrangement = Arrangement.spacedBy(11.dp), contentPadding = PaddingValues(top = 10.dp, bottom = 24.dp)) {
            item {
                Surface(color = AccentSurface, shape = RoundedCornerShape(18.dp), border = BorderStroke(1.dp, AccentBorder)) {
                    Column(Modifier.padding(15.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                        Icon(Icons.Outlined.Psychology, null, tint = Emerald, modifier = Modifier.size(22.dp))
                        Text("INTERVIEW LAB", color = TextPrimary, fontSize = 19.sp, fontWeight = FontWeight.Bold)
                        Text("Practice role-specific questions. Your answer stays on this device unless you send it to your configured AI provider.", color = TextMuted, fontSize = 12.sp, lineHeight = 15.sp)
                    }
                }
            }
            item { DarkField(role, { role = it }, "Target role") }
            item { DarkField(company, { company = it }, "Company (optional)") }
            item { Text("PRACTICE QUESTIONS", color = Emerald, fontSize = 12.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp) }
            items(questions) { question ->
                Surface(color = Panel, shape = RoundedCornerShape(14.dp), border = BorderStroke(1.dp, Line)) {
                    Row(Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.Top) {
                        Text("Q", color = Emerald, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                        Spacer(Modifier.width(10.dp))
                        Text(question, color = TextPrimary, fontSize = 13.sp, lineHeight = 16.sp)
                    }
                }
            }
            item { DarkField(answer, { answer = it }, "Write your answer for feedback", minLines = 4) }
            item {
                Button(onClick = {
                    loading = true; result = "Reviewing your answer…"
                    onAi("Act as an interviewer for $role at ${company.ifBlank { "a relevant company" }}. Evaluate this candidate answer: $answer. Score clarity, correctness, structure, evidence and concision from 1-5; identify missing points; give a stronger sample answer without inventing personal experience. Be constructive.") { result = it; loading = false }
                }, enabled = answer.isNotBlank(), modifier = Modifier.fillMaxWidth(), colors = ButtonDefaults.buttonColors(containerColor = Emerald, contentColor = OnAccent), shape = RoundedCornerShape(12.dp)) {
                    Icon(Icons.Filled.AutoAwesome, null, modifier = Modifier.size(15.dp)); Spacer(Modifier.width(6.dp)); Text(if (loading) "Reviewing…" else "Get AI answer feedback", fontSize = 13.sp, fontWeight = FontWeight.Bold)
                }
            }
            if (result.isNotBlank()) item {
                Surface(color = PanelSoft, shape = RoundedCornerShape(13.dp)) { Text(result, Modifier.padding(12.dp), color = if (result.startsWith("AI ERROR:")) RedSoft else TextPrimary, fontSize = 13.sp, lineHeight = 16.sp) }
            }
        }
    }
}

private fun interviewQuestions(role: String): List<String> {
    val base = listOf(
        "Walk me through your background and explain why this internship fits your next step.",
        "Describe one project or practical task you completed. What was your contribution?",
        "Tell me about a time you had to learn a tool or concept quickly.",
        "How do you handle unclear requirements or incomplete information?",
        "What would you do if you discovered an error shortly before a deadline?"
    )
    val technical = when {
        role.contains("QA", true) || role.contains("test", true) -> listOf(
            "Explain the difference between severity and priority.",
            "How would you write test cases for a login form?",
            "What is the difference between smoke, sanity and regression testing?",
            "How would you report a reproducible bug with clear evidence?"
        )
        role.contains("BI", true) || role.contains("Power BI", true) -> listOf(
            "Explain the difference between a calculated column and a measure in Power BI.",
            "What is a star schema and why is it useful?",
            "How would you validate a dashboard against its source data?",
            "Explain filter context in DAX at a high level."
        )
        else -> listOf(
            "How would you use SQL to find duplicate records in a table?",
            "Explain the difference between INNER JOIN and LEFT JOIN.",
            "How would you handle missing values in a dataset?",
            "What is the difference between correlation and causation?"
        )
    }
    return base + technical
}

@Composable
private fun SkillsStudio(
    prefs: android.content.SharedPreferences,
    onSave: (String, String) -> Unit,
    onAi: (String, (String) -> Unit) -> Unit
) {
    val skillList = listOf("Excel", "SQL", "Power BI", "DAX", "Python", "Pandas", "Data analysis", "Statistics", "Software testing", "API testing", "Git / GitHub", "AI evaluation")
    var selected by remember { mutableStateOf(prefs.getString("verified_skills", "").orEmpty().split("|").filter { it.isNotBlank() }.toSet()) }
    var status by remember { mutableStateOf("") }
    var targetRole by rememberSaveable { mutableStateOf("Data Analyst Intern") }
    var aiPlan by remember { mutableStateOf("") }
    var aiLoading by remember { mutableStateOf(false) }
    val count = selected.size
    Column(Modifier.fillMaxSize()) {
        LazyColumn(verticalArrangement = Arrangement.spacedBy(9.dp), contentPadding = PaddingValues(top = 10.dp, bottom = 24.dp)) {
            item {
                Surface(color = Panel, shape = RoundedCornerShape(18.dp), border = BorderStroke(1.dp, Line)) {
                    Column(Modifier.padding(15.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("SKILL INVENTORY", color = Emerald, fontSize = 12.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
                        Text("$count / ${skillList.size} skills marked as demonstrable", color = TextPrimary, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                        LinearProgressIndicator(progress = { count.toFloat() / skillList.size }, modifier = Modifier.fillMaxWidth().height(7.dp).clip(CircleShape), color = Emerald, trackColor = Line)
                        Text("Only select a skill if you can demonstrate it in a task or interview. This list is used to tailor your resume and match suggestions.", color = TextMuted, fontSize = 12.sp, lineHeight = 15.sp)
                    }
                }
            }
            items(skillList) { skill ->
                Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(13.dp)).background(Panel).clickable {
                    selected = if (skill in selected) selected - skill else selected + skill
                }.padding(horizontal = 13.dp, vertical = 11.dp), verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = skill in selected, onCheckedChange = { selected = if (it) selected + skill else selected - skill }, colors = CheckboxDefaults.colors(checkedColor = Emerald, uncheckedColor = TextMuted))
                    Text(skill, color = TextPrimary, fontSize = 14.sp, modifier = Modifier.weight(1f))
                    if (skill in selected) Text("VERIFIED", color = Emerald, fontSize = 12.sp, fontWeight = FontWeight.Bold, letterSpacing = .7.sp)
                }
            }
            item {
                Button(onClick = { onSave("verified_skills", selected.joinToString("|")); status = "Skill inventory saved." }, modifier = Modifier.fillMaxWidth(), colors = ButtonDefaults.buttonColors(containerColor = Emerald, contentColor = OnAccent), shape = RoundedCornerShape(12.dp)) { Text("Save skill inventory", fontWeight = FontWeight.Bold, fontSize = 13.sp) }
            }
            item { Divider(color = Line) }
            item { Text("CAREER STRATEGIST", color = Emerald, fontSize = 12.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp) }
            item { DarkField(targetRole, { targetRole = it }, "Target internship role") }
            item {
                Button(onClick = {
                    aiLoading = true; aiPlan = "Building your skill-gap plan…"
                    onAi("Act as a practical career strategist for an Indian diploma IT student targeting $targetRole. The student's self-confirmed demonstrable skills are: ${selected.joinToString()}. Do not assume unselected skills are mastered. Suggest the 5 highest-priority skills to strengthen for this role, 3 portfolio tasks, a 14-day realistic plan, and interview proof the student should prepare. Separate must-have from nice-to-have. Avoid guarantees of employment.") { aiPlan = it; aiLoading = false }
                }, modifier = Modifier.fillMaxWidth(), colors = ButtonDefaults.buttonColors(containerColor = PanelSoft, contentColor = Emerald), shape = RoundedCornerShape(12.dp)) {
                    Icon(Icons.Filled.AutoAwesome, null, modifier = Modifier.size(15.dp)); Spacer(Modifier.width(6.dp)); Text(if (aiLoading) "Analyzing…" else "Analyze my skill gaps with AI", fontSize = 13.sp)
                }
            }
            if (aiPlan.isNotBlank()) item {
                Surface(color = Panel, shape = RoundedCornerShape(14.dp), border = BorderStroke(1.dp, Line)) {
                    Text(aiPlan, Modifier.padding(12.dp), color = if (aiPlan.startsWith("AI ERROR:")) RedSoft else TextPrimary, fontSize = 13.sp, lineHeight = 16.sp)
                }
            }
            if (status.isNotBlank()) item { Text(status, color = Emerald, fontSize = 12.sp) }
        }
    }
}

@Composable
private fun SettingsScreen(
    prefs: android.content.SharedPreferences,
    opportunities: List<Opportunity>,
    secretStore: SecretStore,
    accountRepository: HcoAccountRepository,
    youth4workRepository: Youth4workAccountRepository,
    youth4workConnectionVersion: Int,
    onOpenYouth4workAuthorization: (String) -> Unit,
    onSyncYouth4workApplications: (List<Opportunity>) -> Unit,
    onCloudSync: () -> Unit,
    themeMode: String,
    onThemeChange: (String) -> Unit,
    workspaceManager: WorkspaceManager,
    currentWorkspaceId: String,
    onWorkspaceSwitch: (String) -> Unit,
    onProfileSaved: (String) -> Unit,
    onAi: (String, (String) -> Unit) -> Unit,
    onManualSync: () -> Unit,
    onSchedule: () -> Unit,
    onClearData: () -> Unit
) {
    var name by remember { mutableStateOf(prefs.getString("profile_name", "") ?: "") }
    var education by remember { mutableStateOf(prefs.getString("profile_education", "") ?: "") }
    var graduation by remember { mutableStateOf(prefs.getString("profile_graduation", "") ?: "") }
    var age by remember { mutableStateOf(prefs.getString("profile_age", "") ?: "") }
    var experience by remember { mutableStateOf(prefs.getString("profile_experience", "") ?: "") }
    var coreSkills by remember { mutableStateOf(prefs.getString("profile_skills", "") ?: "") }
    var location by remember { mutableStateOf(prefs.getString("profile_location", "") ?: "") }
    var roles by remember { mutableStateOf(prefs.getString("profile_roles", "") ?: "") }
    var stipend by remember { mutableStateOf(prefs.getString("profile_stipend", "") ?: "") }
    var targetDuration by remember { mutableStateOf(prefs.getString("profile_duration", "") ?: "") }
    var newWorkspaceName by remember { mutableStateOf("") }
    var newWorkspacePin by remember { mutableStateOf("") }
    var switchPin by remember { mutableStateOf("") }
    var switchTargetId by remember { mutableStateOf<String?>(null) }
    var workspaceMessage by remember { mutableStateOf("") }
    var workspaceList by remember { mutableStateOf(workspaceManager.list()) }
    var autoApplyEnabled by remember { mutableStateOf(prefs.getBoolean("auto_apply_enabled", false)) }
    var globalDiscoveryEnabled by remember { mutableStateOf(prefs.getBoolean("global_job_discovery_enabled", true)) }
    val autoApplyPlatforms = prefs.getStringSet("auto_apply_platforms", emptySet()) ?: emptySet()

    var endpoint by remember { mutableStateOf(prefs.getString("ai_endpoint", "https://api.openai.com/v1") ?: "https://api.openai.com/v1") }
    var model by remember { mutableStateOf(prefs.getString("ai_model", "gpt-4.1-mini") ?: "gpt-4.1-mini") }
    var apiKey by remember { mutableStateOf("") }
    var rssFeeds by remember { mutableStateOf(prefs.getString("rss_feeds", "") ?: "") }
    var message by remember { mutableStateOf("") }
    var aiResult by remember { mutableStateOf("") }
    var aiLoading by remember { mutableStateOf(false) }
    var showClearConfirm by remember { mutableStateOf(false) }
    val context = LocalContext.current
    val exportLauncher = androidx.activity.compose.rememberLauncherForActivityResult(
        contract = androidx.activity.result.contract.ActivityResultContracts.CreateDocument("text/csv")
    ) { uri ->
        if (uri != null) {
            runCatching {
                val csv = buildString {
                    appendLine("Company,Role,Location,Stipend,Duration,Source,URL,Status,Match Score,Deadline,Follow Up,Risk Level")
                    opportunities.forEach { o ->
                        appendLine(listOf(o.company, o.role, o.location, o.stipend, o.duration, o.source, o.url, o.status, o.matchScore.toString(), o.deadline, o.nextFollowUp, o.riskLevel).joinToString(",") { csvEscape(it) })
                    }
                }
                context.contentResolver.openOutputStream(uri)?.bufferedWriter()?.use { it.write(csv) }
                message = "${opportunities.size} record(s) exported to CSV."
            }.onFailure { message = "Export failed: ${it.message}" }
        }
    }

    Column(Modifier.fillMaxSize().background(Ink).padding(horizontal = 18.dp)) {
        Spacer(Modifier.height(18.dp))
        ScreenHeader("Settings", "Your profile, AI connection, feeds and local data")
        Spacer(Modifier.height(9.dp))
        LazyColumn(verticalArrangement = Arrangement.spacedBy(14.dp), contentPadding = PaddingValues(bottom = 24.dp)) {
            item {
                SettingsSection("APPEARANCE", "White and emerald by default, or follow your device", Icons.Filled.AutoAwesome) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(
                            selected = themeMode == "light",
                            onClick = { onThemeChange("light") },
                            label = { Text("Light", fontSize = 15.sp, fontWeight = FontWeight.SemiBold) },
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                        )
                        FilterChip(
                            selected = themeMode == "dark",
                            onClick = { onThemeChange("dark") },
                            label = { Text("Dark", fontSize = 15.sp, fontWeight = FontWeight.SemiBold) },
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                        )
                        FilterChip(
                            selected = themeMode == "system",
                            onClick = { onThemeChange("system") },
                            label = { Text("System", fontSize = 15.sp, fontWeight = FontWeight.SemiBold) },
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                        )
                    }
                    Text(
                        when (themeMode) {
                            "dark" -> "Dark appearance is active."
                            "system" -> "HCO follows your Android appearance setting."
                            else -> "Light appearance is active."
                        },
                        color = TextMuted, fontSize = 14.sp
                    )
                }
            }
            item {
                AccountCloudCard(repository = accountRepository, onSync = onCloudSync)
            }
            item {
                Youth4workAccountCard(
                    repository = youth4workRepository,
                    connectionVersion = youth4workConnectionVersion,
                    onOpenAuthorization = onOpenYouth4workAuthorization,
                    onSyncApplications = onSyncYouth4workApplications
                )
            }
            item {
                PlatformConnectionsCard()
            }
            item {
                SettingsSection("APPLICATION ASSISTANT", "Guided automation and user-approved handoff", Icons.Filled.AutoAwesome) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text("Application preparation assistant", color = TextPrimary, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                            Text(if (autoApplyEnabled) "Enabled · tailored prep and approval-gated provider actions" else "Paused", color = TextMuted, fontSize = 14.sp)
                        }
                        Switch(
                            checked = autoApplyEnabled,
                            onCheckedChange = {
                                autoApplyEnabled = it
                                prefs.edit().putBoolean("auto_apply_enabled", it).apply()
                            }
                        )
                    }
                    Text(
                        "Selected sources: " + if (autoApplyPlatforms.isEmpty()) "None" else autoApplyPlatforms.sorted().joinToString(", "),
                        color = TextMuted,
                        fontSize = 12.sp,
                        lineHeight = 15.sp
                    )
                    Text(
                        "Saved platform choices are preferences, not connected accounts. For most portals, HCO prepares a tailored resume and application material, offers Android Autofill for supported fields and opens the official page for you to submit. Youth4work is a separate OAuth connection and supports a single direct application only after your approval; HCO records it as Submitted only after provider confirmation. Its native auto-apply option is separate and must be enabled or disabled in the Youth4work card after a second confirmation.",
                        color = TextMuted,
                        fontSize = 13.sp,
                        lineHeight = 14.sp
                    )
                    Divider(color = Line)
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text("Automatic public-job discovery", color = TextPrimary, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                            Text("Checks supported public feeds on a scheduled basis", color = TextMuted, fontSize = 12.sp)
                        }
                        Switch(
                            checked = globalDiscoveryEnabled,
                            onCheckedChange = {
                                globalDiscoveryEnabled = it
                                prefs.edit().putBoolean("global_job_discovery_enabled", it).apply()
                            }
                        )
                    }
                    Text(
                        "Sources include Youth4work, Jobicy, Remotive, Remote OK, configured RSS feeds and saved Greenhouse / Lever / Ashby boards. Coverage depends on each source's public feed, terms and availability.",
                        color = TextMuted, fontSize = 12.sp, lineHeight = 15.sp
                    )
                }
            }
            item {
                SettingsSection("PRIVATE WORKSPACES", "Separate career data for different people on this device", Icons.Filled.Person) {
                    val activeName = workspaceList.firstOrNull { it.id == currentWorkspaceId }?.name ?: "Workspace"
                    Text("Active: $activeName", color = Emerald, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                    workspaceList.filter { it.id != currentWorkspaceId }.forEach { workspace ->
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text(workspace.name, color = TextPrimary, fontSize = 13.sp)
                                Text(if (workspace.pinProtected) "PIN protected" else "Device protected", color = TextMuted, fontSize = 13.sp)
                            }
                            TextButton(onClick = {
                                if (!workspace.pinProtected) {
                                    workspaceManager.setActive(workspace.id)
                                    onWorkspaceSwitch(workspace.id)
                                } else {
                                    switchTargetId = workspace.id
                                    switchPin = ""
                                }
                            }) { Text("Switch", color = Emerald, fontSize = 12.sp) }
                        }
                    }
                    Divider(color = Line)
                    DarkField(newWorkspaceName, { newWorkspaceName = it }, "New workspace name")
                    OutlinedTextField(
                        value = newWorkspacePin,
                        onValueChange = { newWorkspacePin = it.filter(Char::isDigit).take(12) },
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text("New workspace PIN (6–12 digits)") },
                        singleLine = true,
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                        shape = RoundedCornerShape(12.dp),
                        colors = fieldColors()
                    )
                    Button(
                        onClick = {
                            runCatching {
                                val created = workspaceManager.create(newWorkspaceName, newWorkspacePin)
                                workspaceManager.setActive(created.id)
                                workspaceList = workspaceManager.list()
                                newWorkspaceName = ""
                                newWorkspacePin = ""
                                onWorkspaceSwitch(created.id)
                                workspaceMessage = "Created and opened a private workspace."
                            }.onFailure { workspaceMessage = it.message ?: "Could not create workspace." }
                        },
                        enabled = newWorkspaceName.trim().length >= 2 && newWorkspacePin.length >= 6,
                        modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.buttonColors(containerColor = Emerald, contentColor = OnAccent)
                    ) { Text("Create separate workspace", fontSize = 13.sp, fontWeight = FontWeight.Bold) }
                    Text(
                        "Each workspace uses a separate app-private database, preferences and encrypted AI-key namespace. A PIN protects switching inside this installation; it is not a cloud account or full-disk encryption.",
                        color = TextMuted, fontSize = 13.sp, lineHeight = 14.sp
                    )
                    if (workspaceMessage.isNotBlank()) Text(workspaceMessage, color = Emerald, fontSize = 12.sp)
                }
            }
            item {
                SettingsSection("CAREER PROFILE", "Used for matching and resume defaults", Icons.Filled.Person) {
                    DarkField(name, { name = it }, "Display name")
                    DarkField(age, { age = it }, "Age", keyboard = KeyboardType.Number)
                    DarkField(education, { education = it }, "Education")
                    DarkField(graduation, { graduation = it }, "Expected graduation")
                    DarkField(experience, { experience = it }, "Experience / practical work", minLines = 2)
                    DarkField(coreSkills, { coreSkills = it }, "Skills you can demonstrate", minLines = 2)
                    DarkField(location, { location = it }, "Preferred location")
                    DarkField(roles, { roles = it }, "Target roles", minLines = 2)
                    DarkField(stipend, { stipend = it }, "Stipend preference")
                    DarkField(targetDuration, { targetDuration = it }, "Preferred duration")
                    Button(onClick = {
                        prefs.edit().putString("profile_name", name).putString("profile_education", education)
                            .putString("profile_graduation", graduation).putString("profile_age", age).putString("profile_location", location)
                            .putString("profile_experience", experience).putString("profile_skills", coreSkills)
                            .putString("profile_roles", roles).putString("profile_stipend", stipend)
                            .putString("profile_duration", targetDuration).apply()
                        onProfileSaved(name)
                        message = "Career profile saved on this device."
                    }, modifier = Modifier.fillMaxWidth(), colors = ButtonDefaults.buttonColors(containerColor = Emerald, contentColor = OnAccent), shape = RoundedCornerShape(12.dp)) {
                        Text("Save career profile", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                    }
                }
            }
            item {
                SettingsSection("AI CONNECTION", "Optional BYO API key · no key is bundled", Icons.Filled.SmartToy) {
                    DarkField(endpoint, { endpoint = it }, "HTTPS API base URL", keyboard = KeyboardType.Uri)
                    DarkField(model, { model = it }, "Chat completions model")
                    OutlinedTextField(
                        value = apiKey, onValueChange = { apiKey = it }, modifier = Modifier.fillMaxWidth(),
                        label = { Text(if (secretStore.readApiKey() != null) "New API key (blank keeps saved key)" else "API key") },
                        singleLine = true, visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                        shape = RoundedCornerShape(12.dp), colors = fieldColors()
                    )
                    Text("The key is encrypted with Android Keystore and stored only on this device. AI requests send only the prompt and context you choose to your configured provider.", color = TextMuted, fontSize = 12.sp, lineHeight = 15.sp)
                    Button(onClick = {
                        if (!endpoint.startsWith("https://")) message = "The AI endpoint must use HTTPS."
                        else {
                            prefs.edit().putString("ai_endpoint", endpoint.trim()).putString("ai_model", model.trim()).apply()
                            if (apiKey.isNotBlank()) secretStore.saveApiKey(apiKey.trim())
                            apiKey = ""
                            message = "AI settings saved."
                        }
                    }, modifier = Modifier.fillMaxWidth(), colors = ButtonDefaults.buttonColors(containerColor = PanelSoft, contentColor = Emerald), shape = RoundedCornerShape(12.dp)) { Text("Save AI settings", fontSize = 13.sp) }
                    OutlinedButton(onClick = {
                        aiLoading = true; aiResult = "Testing connection…"
                        onAi("Reply with exactly: HUMZA CAREER OS connection successful.") { aiResult = it; aiLoading = false }
                    }, modifier = Modifier.fillMaxWidth(), border = BorderStroke(1.dp, Line), shape = RoundedCornerShape(12.dp)) {
                        if (aiLoading) CircularProgressIndicator(Modifier.size(14.dp), strokeWidth = 2.dp, color = Emerald) else Icon(Icons.Filled.CheckCircle, null, modifier = Modifier.size(15.dp), tint = Emerald)
                        Spacer(Modifier.width(7.dp)); Text("Test AI connection", fontSize = 13.sp, color = TextPrimary)
                    }
                    TextButton(onClick = { secretStore.clearApiKey(); apiKey = ""; message = "Saved AI key removed from this device." }, modifier = Modifier.align(Alignment.End)) { Text("Remove saved API key", color = RedSoft, fontSize = 12.sp) }
                    if (aiResult.isNotBlank()) Text(aiResult, color = if (aiResult.startsWith("AI ERROR:")) RedSoft else Emerald, fontSize = 12.sp)
                }
            }
            item {
                SettingsSection("PUBLIC RSS FEEDS", "Optional local background discovery", Icons.Outlined.CloudDownload) {
                    DarkField(rssFeeds, { rssFeeds = it }, "One HTTPS RSS feed URL per line", minLines = 4, keyboard = KeyboardType.Uri)
                    Text("Only public RSS/Atom feeds you are permitted to access are supported. Imported entries are marked as unverified; RSS import is not a universal job-board scraper.", color = TextMuted, fontSize = 12.sp, lineHeight = 15.sp)
                    Button(onClick = {
                        val clean = rssFeeds.lines().map { it.trim() }.filter { it.isNotBlank() && it.startsWith("https://") }.distinct().joinToString("\n")
                        prefs.edit().putString("rss_feeds", clean).apply()
                        rssFeeds = clean
                        onSchedule()
                        message = "RSS feeds saved. Background sync is scheduled every 12 hours."
                    }, modifier = Modifier.fillMaxWidth(), colors = ButtonDefaults.buttonColors(containerColor = PanelSoft, contentColor = Emerald), shape = RoundedCornerShape(12.dp)) { Text("Save feeds and schedule sync", fontSize = 13.sp) }
                    OutlinedButton(onClick = onManualSync, modifier = Modifier.fillMaxWidth(), border = BorderStroke(1.dp, Line), shape = RoundedCornerShape(12.dp)) { Text("Sync feeds now", color = TextPrimary, fontSize = 13.sp) }
                }
            }
            item {
                SettingsSection("LOCAL DATA & PRIVACY", "Your tracker does not require an account or hosted database", Icons.Outlined.Security) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text("On-device records", color = TextPrimary, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                            Text("${opportunities.size} opportunity/application records", color = TextMuted, fontSize = 12.sp)
                        }
                        Text("LOCAL", color = Emerald, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                    }
                    OutlinedButton(onClick = { exportLauncher.launch("humza-career-export.csv") }, modifier = Modifier.fillMaxWidth(), border = BorderStroke(1.dp, Line), shape = RoundedCornerShape(12.dp)) {
                        Icon(Icons.Outlined.FileDownload, null, modifier = Modifier.size(15.dp), tint = Emerald); Spacer(Modifier.width(6.dp)); Text("Export tracker as CSV", color = TextPrimary, fontSize = 13.sp)
                    }
                    OutlinedButton(onClick = { showClearConfirm = true }, modifier = Modifier.fillMaxWidth(), border = BorderStroke(1.dp, RedSoft), shape = RoundedCornerShape(12.dp), colors = ButtonDefaults.outlinedButtonColors(contentColor = RedSoft)) { Text("Delete all tracker records", fontSize = 13.sp) }
                    Text("No sign-in, server-side database, cloud sync or hosted dashboard is included. Uninstalling the app removes its private local data unless you export it first.", color = TextMuted, fontSize = 12.sp, lineHeight = 15.sp)
                }
            }
            item {
                SettingsSection("ABOUT", "Personal career command center", Icons.Filled.AutoAwesome) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        BrandMark(42)
                        Column {
                            Text("HUMZA CAREER OS", color = TextPrimary, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                            Text("Find opportunities. Apply smarter. Track every step.", color = TextMuted, fontSize = 12.sp)
                        }
                    }
                    Text("Made by Humza Warsi (Kryptic Slade) ✨✨", color = Emerald, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                    Text("Version 2.0.0 · Launch Edition · Android", color = TextMuted, fontSize = 14.sp)
                }
            }
            if (message.isNotBlank()) item { Text(message, color = Emerald, fontSize = 12.sp) }
        }
    }

    if (switchTargetId != null) {
        val target = workspaceList.firstOrNull { it.id == switchTargetId }
        AlertDialog(
            onDismissRequest = { switchTargetId = null; switchPin = "" },
            containerColor = Panel,
            title = { Text("Unlock workspace", color = TextPrimary) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Enter the PIN for ${target?.name ?: "this workspace"}.", color = TextMuted, fontSize = 14.sp)
                    OutlinedTextField(
                        value = switchPin,
                        onValueChange = { switchPin = it.filter(Char::isDigit).take(12) },
                        label = { Text("Workspace PIN") },
                        singleLine = true,
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                        colors = fieldColors()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val id = switchTargetId
                        if (id != null && workspaceManager.verifyPin(id, switchPin)) {
                            workspaceManager.setActive(id)
                            onWorkspaceSwitch(id)
                            switchTargetId = null
                            switchPin = ""
                        } else {
                            workspaceMessage = "Incorrect workspace PIN."
                        }
                    },
                    enabled = switchPin.length >= 6,
                    colors = ButtonDefaults.buttonColors(containerColor = Emerald, contentColor = OnAccent)
                ) { Text("Unlock") }
            },
            dismissButton = {
                TextButton(onClick = { switchTargetId = null; switchPin = "" }) { Text("Cancel", color = TextMuted) }
            }
        )
    }

    if (showClearConfirm) {
        AlertDialog(
            onDismissRequest = { showClearConfirm = false }, containerColor = Panel,
            title = { Text("Delete all tracker records?", color = TextPrimary) },
            text = { Text("This permanently deletes all saved opportunities and application history from this device. Export your CSV first if you need a copy.", color = TextMuted, fontSize = 14.sp) },
            confirmButton = { Button(onClick = { onClearData(); showClearConfirm = false; message = "Tracker records deleted." }, colors = ButtonDefaults.buttonColors(containerColor = RedSoft, contentColor = OnAccent)) { Text("Delete records") } },
            dismissButton = { TextButton(onClick = { showClearConfirm = false }) { Text("Cancel", color = TextMuted) } }
        )
    }
}

@Composable
private fun SettingsSection(
    title: String,
    subtitle: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    content: @Composable ColumnScope.() -> Unit
) {
    Surface(color = Panel, shape = RoundedCornerShape(18.dp), border = BorderStroke(1.dp, Line)) {
        Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(9.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                Box(Modifier.size(34.dp).clip(RoundedCornerShape(11.dp)).background(PanelSoft), contentAlignment = Alignment.Center) { Icon(icon, null, tint = Emerald, modifier = Modifier.size(18.dp)) }
                Column {
                    Text(title, color = TextPrimary, fontSize = 13.sp, fontWeight = FontWeight.Bold, letterSpacing = .7.sp)
                    Text(subtitle, color = TextMuted, fontSize = 13.sp)
                }
            }
            Divider(color = Line)
            content()
        }
    }
}

@Composable
private fun DarkField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    minLines: Int = 1,
    keyboard: KeyboardType = KeyboardType.Text
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        modifier = Modifier.fillMaxWidth(),
        label = { Text(label, fontSize = 13.sp) },
        minLines = minLines,
        maxLines = if (minLines == 1) 1 else 6,
        singleLine = minLines == 1,
        keyboardOptions = KeyboardOptions(keyboardType = keyboard),
        shape = RoundedCornerShape(12.dp),
        colors = fieldColors(),
        textStyle = androidx.compose.ui.text.TextStyle(fontSize = 14.sp, color = TextPrimary)
    )
}

@Composable
private fun fieldColors() = OutlinedTextFieldDefaults.colors(
    focusedBorderColor = Emerald,
    unfocusedBorderColor = Line,
    focusedLabelColor = Emerald,
    unfocusedLabelColor = TextMuted,
    focusedTextColor = TextPrimary,
    unfocusedTextColor = TextPrimary,
    cursorColor = Emerald,
    focusedContainerColor = Panel,
    unfocusedContainerColor = Panel
)

private fun csvEscape(value: String): String = "\"${value.replace("\"", "\"\"").replace("\n", " ").replace("\r", " ")}\""

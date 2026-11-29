package com.krypticslade.humzacareer.ui

import android.content.SharedPreferences
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowOutward
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.outlined.CloudDownload
import androidx.compose.material.icons.outlined.Security
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.krypticslade.humzacareer.data.CareerBoardStore
import com.krypticslade.humzacareer.data.CompanyCareerBoard
import com.krypticslade.humzacareer.data.Opportunity
import com.krypticslade.humzacareer.data.OpportunityIntelligence
import com.krypticslade.humzacareer.data.PublicCareerBoardClient
import com.krypticslade.humzacareer.data.GlobalJobSourceClient
import com.krypticslade.humzacareer.data.Youth4workAccountRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun CareerBoardHub(
    prefs: SharedPreferences,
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
    var search by rememberSaveable { mutableStateOf("") }
    var showBoardDialog by remember { mutableStateOf(false) }
    var showAddDialog by remember { mutableStateOf(false) }
    var showQueue by remember { mutableStateOf(false) }
    var boardName by remember { mutableStateOf("") }
    var boardUrl by remember { mutableStateOf("") }
    var boardError by remember { mutableStateOf("") }
    var statusMessage by remember { mutableStateOf("") }
    var loading by remember { mutableStateOf(false) }
    var boards by remember {
        mutableStateOf(CareerBoardStore.decode(prefs.getString(CareerBoardStore.PREF_KEY, null)))
    }
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    val roles = prefs.getString("profile_roles", "").orEmpty()
        .split(',', ';').map { it.trim() }.filter { it.isNotBlank() }
    val skills = prefs.getString("profile_skills", "").orEmpty()
        .split(',', ';', '\n').map { it.trim() }.filter { it.isNotBlank() }
    val location = prefs.getString("profile_location", "").orEmpty()
    val resumeReady = prefs.getBoolean("resume_ready", false)
    val autoEnabled = prefs.getBoolean("auto_apply_enabled", false)
    val selectedPlatforms = prefs.getStringSet("auto_apply_platforms", emptySet()) ?: emptySet()
    val queue = opportunities.filter {
        it.url.startsWith("https://") &&
            it.status in setOf("Discovered", "Shortlisted", "Preparing", "Awaiting Approval")
    }.sortedByDescending { it.matchScore }
    val filtered = opportunities.filter {
        search.isBlank() || listOf(it.company, it.role, it.location, it.description, it.source)
            .any { value -> value.contains(search, true) }
    }
    val suggestedQuery = roles.firstOrNull() ?: "internship"

    Column(Modifier.fillMaxSize().background(Ink).padding(horizontal = 18.dp)) {
        Spacer(Modifier.height(14.dp))
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("Discover", color = TextPrimary, fontSize = 32.sp, fontWeight = FontWeight.Bold)
                Text("Real opportunities. Smarter applications.", color = TextMuted, fontSize = 17.sp)
            }
            FilledIconButton(
                onClick = { showAddDialog = true },
                colors = IconButtonDefaults.filledIconButtonColors(containerColor = Emerald, contentColor = OnAccent)
            ) {
                Icon(Icons.Filled.Add, contentDescription = "Add opportunity")
            }
        }
        Spacer(Modifier.height(13.dp))
        OutlinedTextField(
            value = search,
            onValueChange = { search = it },
            modifier = Modifier.fillMaxWidth(),
            placeholder = { Text("Search saved jobs", color = TextMuted, fontSize = 17.sp) },
            leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null, tint = TextMuted) },
            singleLine = true,
            shape = RoundedCornerShape(15.dp),
            colors = careerHubFieldColors()
        )
        Spacer(Modifier.height(12.dp))
        LazyColumn(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            contentPadding = androidx.compose.foundation.layout.PaddingValues(bottom = 22.dp)
        ) {
            item {
                Surface(color = Panel, shape = RoundedCornerShape(18.dp), border = BorderStroke(1.dp, Line)) {
                    Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("PUBLIC CAREER-BOARD CONNECTORS", color = Emerald, fontSize = 17.sp, fontWeight = FontWeight.Bold)
                        Text(
                            "Import published jobs from supported company career pages. Add the official board once, then sync its current openings.",
                            color = TextMuted, fontSize = 16.sp, lineHeight = 18.sp
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(
                                onClick = { showBoardDialog = true },
                                modifier = Modifier.weight(1f).heightIn(min = 58.dp),
                                border = BorderStroke(1.dp, Emerald),
                                shape = RoundedCornerShape(13.dp)
                            ) { Text("Add career board", color = Emerald, fontSize = 16.sp) }
                            Button(
                                onClick = {
                                    scope.launch {
                                        loading = true
                                        statusMessage = "Syncing public job listings…"
                                        val outcome = withContext(Dispatchers.IO) {
                                            val imported = mutableListOf<Opportunity>()
                                            val errors = mutableListOf<String>()
                                            boards.forEach { board ->
                                                runCatching {
                                                    PublicCareerBoardClient.fetch(board, roles, skills, location)
                                                }.onSuccess { imported.addAll(it) }
                                                    .onFailure { errors += board.company + ": " + (it.message ?: "sync failed") }
                                            }
                                            imported.distinctBy { it.url } to errors
                                        }
                                        onImportBoardJobs(outcome.first)
                                        statusMessage = outcome.first.size.toString() + " public job(s) found. " +
                                            outcome.second.take(2).joinToString(" · ")
                                        loading = false
                                    }
                                },
                                enabled = !loading && boards.isNotEmpty(),
                                modifier = Modifier.weight(1f).heightIn(min = 58.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = Emerald, contentColor = OnAccent),
                                shape = RoundedCornerShape(13.dp)
                            ) {
                                if (loading) CircularProgressIndicator(Modifier.size(18.dp), color = OnAccent, strokeWidth = 2.dp)
                                else Text("Sync jobs", fontSize = 16.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                        Button(
                            onClick = {
                                scope.launch {
                                    loading = true
                                    statusMessage = "Checking public job networks…"
                                    val result = withContext(Dispatchers.IO) {
                                        GlobalJobSourceClient.discover(context, roles, skills, location)
                                    }
                                    onImportBoardJobs(result.jobs)
                                    val sourceSummary = result.sourceCounts.entries.joinToString(" · ") {
                                        it.key + ": " + it.value
                                    }
                                    val failures = result.errors.take(3).joinToString(" · ")
                                    statusMessage = result.jobs.size.toString() + " listing(s) discovered" +
                                        (if (sourceSummary.isBlank()) "" else " · " + sourceSummary) +
                                        (if (failures.isBlank()) "" else " · " + failures)
                                    loading = false
                                }
                            },
                            enabled = !loading,
                            modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = Emerald, contentColor = OnAccent),
                            shape = RoundedCornerShape(13.dp)
                        ) {
                            if (loading) CircularProgressIndicator(
                                Modifier.size(18.dp), color = OnAccent, strokeWidth = 2.dp
                            ) else Text(
                                "Discover across public job networks",
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        if (boards.isNotEmpty()) {
                            Text(
                                boards.joinToString("   •   ") { it.company + " (" + it.provider + ")" },
                                color = TextPrimary, fontSize = 17.sp, lineHeight = 17.sp
                            )
                        } else {
                            Text("Supported: Jobicy · Remotive · Remote OK · Greenhouse · Lever · Ashby", color = TextMuted, fontSize = 17.sp)
                        }
                        if (statusMessage.isNotBlank()) Text(statusMessage, color = Emerald, fontSize = 17.sp)
                    }
                }
            }
            item {
                Surface(
                    color = if (autoEnabled) AccentSurface else Panel,
                    shape = RoundedCornerShape(18.dp),
                    border = BorderStroke(1.dp, if (autoEnabled) AccentBorder else Line)
                ) {
                    Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(9.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text("APPLICATION QUEUE", color = Emerald, fontSize = 17.sp, fontWeight = FontWeight.Bold)
                                Text(
                                    if (autoEnabled) "Assisted workflow enabled · " + selectedPlatforms.size + " saved platform preference(s)"
                                    else "Guided application preparation",
                                    color = TextMuted, fontSize = 17.sp
                                )
                            }
                            Text(queue.size.toString(), color = TextPrimary, fontSize = 23.sp, fontWeight = FontWeight.Bold)
                        }
                        Button(
                            onClick = { showQueue = true },
                            enabled = queue.isNotEmpty() && resumeReady,
                            modifier = Modifier.fillMaxWidth().heightIn(min = 60.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = Emerald, contentColor = OnAccent),
                            shape = RoundedCornerShape(13.dp)
                        ) { Text("Review & start applications", fontSize = 17.sp, fontWeight = FontWeight.Bold) }
                        Text(
                            if (!resumeReady) "Save a resume in Career Studio to prepare applications."
                            else "HCO prepares each application and opens the employer's official form. You confirm the real submission.",
                            color = TextMuted, fontSize = 17.sp, lineHeight = 17.sp
                        )
                    }
                }
            }
            item {
                Surface(color = Panel, shape = RoundedCornerShape(16.dp), border = BorderStroke(1.dp, Line)) {
                    Column(Modifier.fillMaxWidth().padding(13.dp), verticalArrangement = Arrangement.spacedBy(9.dp)) {
                        Text("SEARCH OTHER PLATFORMS", color = Emerald, fontSize = 17.sp, fontWeight = FontWeight.Bold)
                        val platforms = listOf("LinkedIn", "Internshala", "Indeed", "Naukri", "Wellfound", "Unstop", "Cutshort")
                        platforms.chunked(2).forEach { group ->
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                group.forEach { platform ->
                                    OutlinedButton(
                                        onClick = { onOpenUrl(careerPortalSearchUrl(platform, suggestedQuery + " internship")) },
                                        modifier = Modifier.weight(1f).heightIn(min = 60.dp),
                                        border = BorderStroke(1.dp, Line),
                                        shape = RoundedCornerShape(11.dp)
                                    ) { Text(platform, color = TextPrimary, fontSize = 17.sp) }
                                }
                            }
                        }
                        Button(
                            onClick = {
                                prefs.edit().putLong("hco_autofill_requested_at", System.currentTimeMillis()).apply()
                                val intent = Intent(
                                    Settings.ACTION_REQUEST_SET_AUTOFILL_SERVICE,
                                    Uri.parse("package:${context.packageName}")
                                )
                                runCatching { context.startActivity(intent) }
                                    .onFailure {
                                        android.widget.Toast.makeText(
                                            context,
                                            "Open Android Settings → Passwords & Autofill to choose HCO.",
                                            android.widget.Toast.LENGTH_LONG
                                        ).show()
                                    }
                            },
                            modifier = Modifier.fillMaxWidth().heightIn(min = 58.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = Emerald, contentColor = OnAccent),
                            shape = RoundedCornerShape(12.dp)
                        ) { Text("Set up HCO Autofill", fontSize = 17.sp, fontWeight = FontWeight.Bold) }
                        Text(
                            "After enabling HCO in Android settings, compatible application forms can offer your saved name, email and phone. You choose the fill suggestion; final submission stays yours.",
                            color = TextMuted,
                            fontSize = 17.sp,
                            lineHeight = 17.sp
                        )
                    }
                }
            }
            item {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("YOUR OPPORTUNITIES", color = Emerald, fontSize = 17.sp, fontWeight = FontWeight.Bold)
                        Text(filtered.size.toString() + " saved listing(s)", color = TextMuted, fontSize = 16.sp)
                    }
                    TextButton(onClick = { showAddDialog = true }) { Text("Add listing", color = Emerald, fontSize = 16.sp) }
                }
            }
            if (filtered.isEmpty()) {
                item {
                    Surface(color = Panel, shape = RoundedCornerShape(16.dp), border = BorderStroke(1.dp, Line)) {
                        Column(Modifier.fillMaxWidth().padding(18.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Icon(Icons.Outlined.CloudDownload, contentDescription = null, tint = Emerald, modifier = Modifier.size(32.dp))
                            Text("No saved listings yet", color = TextPrimary, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                            Text("Sync a supported career board, share a listing from your browser, or add one below.",
                                color = TextMuted, fontSize = 16.sp, lineHeight = 18.sp)
                            Button(onClick = { showAddDialog = true }, modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = Emerald, contentColor = OnAccent)) {
                                Text("Add an opportunity")
                            }
                        }
                    }
                }
            } else {
                items(filtered, key = { it.id }) { item ->
                    CareerOpportunityCard(item, onOpen = { onOpenUrl(item.url) }, onPrepare = {
                        val detail = "Prepared by HCO. Complete the employer's official form and personally verify the submission."
                        onUpdate(item.copy(status = "Awaiting Approval", notes = (item.notes + "\n" + detail).trim().take(4000)))
                        onOpenUrl(item.url)
                    })
                }
            }
            item {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                    Icon(Icons.Outlined.Security, contentDescription = null, tint = Amber, modifier = Modifier.size(17.dp))
                    Text("Public board sync is read-only. Other platforms open externally. No sign-in, CAPTCHA or bot-check bypass.",
                        color = TextMuted, fontSize = 16.sp, lineHeight = 15.sp)
                }
            }
        }
    }

    if (showBoardDialog) {
        AlertDialog(
            onDismissRequest = { showBoardDialog = false; boardError = "" },
            containerColor = Panel,
            title = { Text("Add public career board", color = TextPrimary, fontSize = 18.sp, fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Paste the company's official hosted job-board URL. HCO detects the provider automatically.",
                        color = TextMuted, fontSize = 16.sp)
                    OutlinedTextField(boardName, { boardName = it }, modifier = Modifier.fillMaxWidth(),
                        label = { Text("Company name") }, singleLine = true, colors = careerHubFieldColors())
                    OutlinedTextField(boardUrl, { boardUrl = it }, modifier = Modifier.fillMaxWidth(),
                        label = { Text("Official career-board URL") }, singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri), colors = careerHubFieldColors())
                    Text("Greenhouse · Lever · Ashby", color = TextMuted, fontSize = 17.sp)
                    if (boardError.isNotBlank()) Text(boardError, color = RedSoft, fontSize = 17.sp)
                }
            },
            confirmButton = {
                Button(onClick = {
                    runCatching { PublicCareerBoardClient.parseBoardUrl(boardName, boardUrl) }
                        .onSuccess { board ->
                            boards = (boards + board).distinctBy { it.provider + ":" + it.slug.lowercase() }
                            prefs.edit().putString(CareerBoardStore.PREF_KEY, CareerBoardStore.encode(boards)).apply()
                            boardName = ""
                            boardUrl = ""
                            boardError = ""
                            showBoardDialog = false
                        }
                        .onFailure { boardError = it.message ?: "Unsupported board URL." }
                }, colors = ButtonDefaults.buttonColors(containerColor = Emerald, contentColor = OnAccent)) {
                    Text("Connect public board")
                }
            },
            dismissButton = { TextButton(onClick = { showBoardDialog = false }) { Text("Cancel", color = TextMuted) } }
        )
    }

    if (showQueue) {
        val profileSummary = listOf(
            prefs.getString("profile_name", "").orEmpty(),
            prefs.getString("profile_education", "").orEmpty(),
            prefs.getString("profile_experience", "").orEmpty(),
            prefs.getString("profile_skills", "").orEmpty(),
            prefs.getString("profile_summary", "").orEmpty(),
            prefs.getString("resume_source_text", "").orEmpty()
        ).joinToString("\n").take(12000)
        AutoApplyQueueDialog(
            items = queue,
            resumeReady = resumeReady,
            profileSummary = profileSummary,
            onDismiss = { showQueue = false },
            onOpenUrl = onOpenUrl,
            onUpdate = onUpdate,
            onAi = onAi,
            youth4workRepository = youth4workRepository
        )
    }
    if (showAddDialog) {
        AddCareerOpportunityDialog(
            initialText = sharedText,
            onDismiss = { showAddDialog = false; onShareConsumed() },
            onSave = { opportunity -> onAdd(opportunity); showAddDialog = false; onShareConsumed() }
        )
    }
}

@Composable
private fun CareerOpportunityCard(
    item: Opportunity,
    onOpen: () -> Unit,
    onPrepare: () -> Unit
) {
    Surface(color = Panel, shape = RoundedCornerShape(17.dp), border = BorderStroke(1.dp, Line)) {
        Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.Top) {
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(item.role, color = TextPrimary, fontSize = 17.sp, fontWeight = FontWeight.Bold)
                    Text(item.company, color = TextMuted, fontSize = 16.sp)
                }
                if (item.matchScore > 0) {
                    Surface(color = AccentSurface, shape = RoundedCornerShape(9.dp)) {
                        Text(item.matchScore.toString() + "% fit", Modifier.padding(horizontal = 9.dp, vertical = 6.dp),
                            color = Emerald, fontSize = 17.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
            Text(item.location + " · " + item.stipend, color = TextMuted, fontSize = 17.sp)
            Row(verticalAlignment = Alignment.CenterVertically) {
                Surface(color = PanelSoft, shape = RoundedCornerShape(8.dp)) {
                    Text(item.status.uppercase(), Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
                        color = Emerald, fontSize = 17.sp, fontWeight = FontWeight.Bold)
                }
                Spacer(Modifier.width(8.dp))
                Text(item.source, color = TextMuted, fontSize = 16.sp)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = onOpen, modifier = Modifier.weight(1f).heightIn(min = 54.dp),
                    border = BorderStroke(1.dp, Line), shape = RoundedCornerShape(11.dp)) {
                    Text("View listing", color = TextPrimary, fontSize = 17.sp)
                    Spacer(Modifier.width(4.dp))
                    Icon(Icons.Filled.ArrowOutward, contentDescription = null, tint = Emerald, modifier = Modifier.size(15.dp))
                }
                Button(onClick = onPrepare, modifier = Modifier.weight(1f).heightIn(min = 54.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Emerald, contentColor = OnAccent),
                    shape = RoundedCornerShape(11.dp)) {
                    Text("Prepare", fontSize = 17.sp, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.width(4.dp))
                    Icon(Icons.Filled.AutoAwesome, contentDescription = null, modifier = Modifier.size(15.dp))
                }
            }
        }
    }
}

@Composable
private fun AutoApplyQueueDialog(
    items: List<Opportunity>,
    resumeReady: Boolean,
    profileSummary: String,
    youth4workRepository: Youth4workAccountRepository,
    onDismiss: () -> Unit,
    onOpenUrl: (String) -> Unit,
    onUpdate: (Opportunity) -> Unit,
    onAi: (String, (String) -> Unit) -> Unit
) {
    var activeJob by remember { mutableStateOf<Opportunity?>(null) }
    val selected = activeJob
    if (selected != null) {
        JobPreparationDialog(
            item = selected,
            profileSummary = profileSummary,
            onDismiss = { activeJob = null },
            onOpenUrl = onOpenUrl,
            onUpdate = onUpdate,
            onAi = onAi,
            youth4workRepository = youth4workRepository
        )
    } else {
        AlertDialog(
            onDismissRequest = onDismiss,
            containerColor = Panel,
            title = { Text("Application queue", color = TextPrimary, fontSize = 22.sp, fontWeight = FontWeight.Bold) },
            text = {
                Column(
                    Modifier.fillMaxWidth().heightIn(max = 570.dp).verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        "HCO prepares a tailored application pack. For connected Youth4work accounts, HCO can submit one selected Youth4work application after you approve it; other portals still open their official form for your review and submission.",
                        color = TextMuted, fontSize = 17.sp, lineHeight = 21.sp
                    )
                    if (!resumeReady) Text("Save a resume in Career Studio first.", color = Amber, fontSize = 17.sp)
                    if (items.isEmpty()) Text("No listings are ready yet.", color = TextMuted, fontSize = 17.sp)
                    items.forEach { item ->
                        Surface(color = PanelSoft, shape = RoundedCornerShape(14.dp), border = BorderStroke(1.dp, Line)) {
                            Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(item.role, color = TextPrimary, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                                Text(item.company + " · " + item.source, color = TextMuted, fontSize = 16.sp)
                                Text(if (item.matchScore > 0) item.matchScore.toString() + "% profile match" else "No match score available",
                                    color = Emerald, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                                Text(
                                    if (item.riskLevel == "High risk") item.riskNotes
                                    else "Employer, eligibility, compensation and terms still require your review.",
                                    color = if (item.riskLevel == "High risk") RedSoft else TextMuted, fontSize = 15.sp
                                )
                                Button(
                                    onClick = { activeJob = item },
                                    enabled = resumeReady && item.url.startsWith("https://"),
                                    modifier = Modifier.fillMaxWidth().heightIn(min = 54.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = Emerald, contentColor = OnAccent),
                                    shape = RoundedCornerShape(13.dp)
                                ) { Text("Prepare application pack", fontSize = 17.sp, fontWeight = FontWeight.Bold) }
                            }
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = onDismiss) { Text("Close", color = Emerald, fontSize = 16.sp) } }
        )
    }
}

@Composable
private fun JobPreparationDialog(
    item: Opportunity,
    profileSummary: String,
    youth4workRepository: Youth4workAccountRepository,
    onDismiss: () -> Unit,
    onOpenUrl: (String) -> Unit,
    onUpdate: (Opportunity) -> Unit,
    onAi: (String, (String) -> Unit) -> Unit
) {
    val context = LocalContext.current
    var draft by remember(item.id) { mutableStateOf(item.coverLetter) }
    var answersDraft by remember(item.id) { mutableStateOf("") }
    var loading by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf("") }
    var showYouth4workApplyConfirm by remember(item.id) { mutableStateOf(false) }
    var applyingYouth4work by remember(item.id) { mutableStateOf(false) }
    var youth4workApplyMessage by remember(item.id) { mutableStateOf("") }
    var readyForYouth4work by remember(item.id) {
        mutableStateOf(item.status in setOf("Preparing", "Awaiting Approval"))
    }
    val youth4workJobId = if (item.source.equals("Youth4work", ignoreCase = true)) {
        Regex("/jobs?/([0-9]+)").find(item.url)?.groupValues?.getOrNull(1)?.toIntOrNull()
            ?: Regex("Youth4work job ID:\\s*([0-9]+)", RegexOption.IGNORE_CASE)
                .find(item.description)?.groupValues?.getOrNull(1)?.toIntOrNull()
    } else null
    val coroutineScope = rememberCoroutineScope()

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Panel,
        title = {
            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text("Prepare application", color = TextPrimary, fontSize = 21.sp, fontWeight = FontWeight.Bold)
                Text(item.role + " · " + item.company, color = TextMuted, fontSize = 15.sp)
            }
        },
        text = {
            Column(
                Modifier.fillMaxWidth().heightIn(max = 590.dp).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(color = PanelSoft, shape = RoundedCornerShape(13.dp), border = BorderStroke(1.dp, Line)) {
                    Column(Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                        Text("PROFILE MATCH: " + item.matchScore + "%", color = Emerald, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                        Text("Source: " + item.source + " · " + item.location, color = TextMuted, fontSize = 14.sp)
                        Text("Stipend: " + item.stipend + " · Duration: " + item.duration, color = TextMuted, fontSize = 14.sp)
                        Text("Review warning: " + item.riskLevel, color = if (item.riskLevel == "High risk") RedSoft else Amber, fontSize = 14.sp)
                    }
                }
                Text(
                    "HCO uses only the profile information you have saved. It will not invent qualifications, projects, experience or achievements.",
                    color = TextMuted, fontSize = 15.sp, lineHeight = 19.sp
                )
                Button(
                    onClick = {
                        loading = true
                        message = "Generating a truthful draft with your configured AI provider…"
                        val prompt = "Write a concise, job-specific cover letter for " + item.role + " at " + item.company +
                            ". Candidate profile (user-provided): " + profileSummary +
                            ". Job description: " + item.description.take(12000) +
                            ". Do not invent experience, metrics, certifications, skills, eligibility or achievements. Use only evidence in the profile. If a detail is missing, omit it. Return only the letter."
                        onAi(prompt) { result ->
                            loading = false
                            if (result.startsWith("AI ERROR:")) {
                                message = "Draft unavailable. Check the AI connection in Settings."
                            } else {
                                draft = result
                                message = "Draft generated. Review and edit it before use."
                                onUpdate(item.copy(coverLetter = result, status = if (item.status == "Discovered" || item.status == "Shortlisted") "Preparing" else item.status))
                            }
                        }
                    },
                    enabled = !loading && profileSummary.isNotBlank(),
                    modifier = Modifier.fillMaxWidth().heightIn(min = 60.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = PanelSoft, contentColor = Emerald),
                    shape = RoundedCornerShape(13.dp)
                ) {
                    if (loading) CircularProgressIndicator(Modifier.size(18.dp), color = Emerald, strokeWidth = 2.dp)
                    else Icon(Icons.Filled.AutoAwesome, contentDescription = null, tint = Emerald)
                    Spacer(Modifier.width(8.dp))
                    Text(if (loading) "Preparing draft…" else "Generate tailored cover letter", fontSize = 16.sp, fontWeight = FontWeight.Bold)
                }
                if (draft.isNotBlank()) {
                    OutlinedTextField(
                        value = draft,
                        onValueChange = { draft = it },
                        modifier = Modifier.fillMaxWidth(),
                        minLines = 5,
                        maxLines = 10,
                        label = { Text("Review and edit cover letter") },
                        textStyle = androidx.compose.ui.text.TextStyle(color = TextPrimary, fontSize = 16.sp),
                        colors = careerHubFieldColors()
                    )
                    OutlinedButton(
                        onClick = {
                            val clipboard = context.getSystemService(android.content.Context.CLIPBOARD_SERVICE) as android.content.ClipboardManager
                            clipboard.setPrimaryClip(android.content.ClipData.newPlainText("HCO cover letter", draft))
                            message = "Cover letter copied."
                        },
                        modifier = Modifier.fillMaxWidth(),
                        border = BorderStroke(1.dp, Line),
                        shape = RoundedCornerShape(12.dp)
                    ) { Text("Copy cover letter", color = TextPrimary, fontSize = 16.sp) }
                }
                Button(
                    onClick = {
                        loading = true
                        message = "Preparing truthful application answers…"
                        val prompt = "Prepare concise draft answers for these common application questions: Why are you interested in this role? Which real project or experience is most relevant? What can you contribute in the first month? Candidate profile (user-provided): " +
                            profileSummary + ". Job: " + item.role + " at " + item.company + ". Description: " + item.description.take(12000) +
                            ". Do not invent experience, results, qualifications, skills or availability. Use only evidence provided. Label unknown details and provide editable draft answers."
                        onAi(prompt) { result ->
                            loading = false
                            if (result.startsWith("AI ERROR:")) {
                                message = "Answer pack unavailable. Check the AI connection in Settings."
                            } else {
                                answersDraft = result
                                message = "Answer pack generated. Review every answer before using it."
                            }
                        }
                    },
                    enabled = !loading && profileSummary.isNotBlank(),
                    modifier = Modifier.fillMaxWidth().heightIn(min = 60.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = PanelSoft, contentColor = Emerald),
                    shape = RoundedCornerShape(13.dp)
                ) { Text("Generate application answer pack", fontSize = 16.sp, fontWeight = FontWeight.Bold) }
                if (answersDraft.isNotBlank()) {
                    OutlinedTextField(
                        value = answersDraft,
                        onValueChange = { answersDraft = it },
                        modifier = Modifier.fillMaxWidth(),
                        minLines = 4,
                        maxLines = 10,
                        label = { Text("Review and edit application answers") },
                        textStyle = androidx.compose.ui.text.TextStyle(color = TextPrimary, fontSize = 16.sp),
                        colors = careerHubFieldColors()
                    )
                    OutlinedButton(
                        onClick = {
                            val clipboard = context.getSystemService(android.content.Context.CLIPBOARD_SERVICE) as android.content.ClipboardManager
                            clipboard.setPrimaryClip(android.content.ClipData.newPlainText("HCO application answers", answersDraft))
                            message = "Application answers copied."
                        },
                        modifier = Modifier.fillMaxWidth(),
                        border = BorderStroke(1.dp, Line),
                        shape = RoundedCornerShape(12.dp)
                    ) { Text("Copy application answers", color = TextPrimary, fontSize = 16.sp) }
                }
                if (youth4workJobId != null) {
                    Surface(
                        color = PanelSoft,
                        shape = RoundedCornerShape(13.dp),
                        border = BorderStroke(1.dp, Line)
                    ) {
                        Column(
                            Modifier.fillMaxWidth().padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(7.dp)
                        ) {
                            Text("YOUTH4WORK DIRECT APPLY", color = Emerald, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                            if (!youth4workRepository.isConnected) {
                                Text(
                                    "Connect your Youth4work account in Settings first. HCO will send you to Youth4work's own OAuth consent page and will not collect your password.",
                                    color = TextMuted, fontSize = 13.sp
                                )
                            } else {
                                Text(
                                    "This provider supports a real single-job application action. It uses the CV stored on your Youth4work profile. Upload your current HCO resume from Settings → Youth4work first, then review the job and profile before approving.",
                                    color = TextMuted, fontSize = 13.sp
                                )
                            }
                            if (item.status !in setOf("Preparing", "Awaiting Approval")) {
                                OutlinedButton(
                                    onClick = {
                                        onUpdate(item.copy(
                                            status = "Awaiting Approval",
                                            updatedAt = System.currentTimeMillis()
                                        ))
                                        readyForYouth4work = true
                                        youth4workApplyMessage = "Marked ready for your approval. You can now review and submit this one job."
                                    },
                                    modifier = Modifier.fillMaxWidth(),
                                    border = BorderStroke(1.dp, Line)
                                ) { Text("Mark ready for individual approval", color = TextPrimary) }
                            }
                            Button(
                                onClick = { showYouth4workApplyConfirm = true },
                                enabled = youth4workRepository.isConnected && !applyingYouth4work && readyForYouth4work,
                                modifier = Modifier.fillMaxWidth().heightIn(min = 54.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = Emerald, contentColor = OnAccent),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                if (applyingYouth4work) {
                                    CircularProgressIndicator(Modifier.size(18.dp), color = OnAccent, strokeWidth = 2.dp)
                                    Spacer(Modifier.width(8.dp))
                                }
                                Text(
                                    if (applyingYouth4work) "Submitting one application…" else "Apply to this job via Youth4work",
                                    fontSize = 15.sp, fontWeight = FontWeight.Bold
                                )
                            }
                            if (youth4workApplyMessage.isNotBlank()) {
                                Text(youth4workApplyMessage, color = Emerald, fontSize = 13.sp)
                            }
                        }
                    }
                }
                if (message.isNotBlank()) Text(message, color = if (message.contains("unavailable")) Amber else Emerald, fontSize = 15.sp)
                Text(
                    "For non-connected portals, the next step opens the saved HTTPS application URL. HCO does not bypass logins, CAPTCHAs or platform controls.",
                    color = TextMuted, fontSize = 14.sp, lineHeight = 18.sp
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val note = "HCO preparation completed. Review the official form and personally verify any submission."
                    val answerNote = if (answersDraft.isNotBlank()) "\nApplication answer pack prepared for review:\n" + answersDraft else ""
                    onUpdate(item.copy(
                        status = "Awaiting Approval",
                        coverLetter = draft,
                        notes = (item.notes + "\n" + note + answerNote).trim().take(4000)
                    ))
                    onOpenUrl(item.url)
                    onDismiss()
                },
                enabled = item.url.startsWith("https://"),
                colors = ButtonDefaults.buttonColors(containerColor = Emerald, contentColor = OnAccent)
            ) { Text("Open official application", fontWeight = FontWeight.Bold) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Back to queue", color = TextMuted) } }
    )

    if (showYouth4workApplyConfirm && youth4workJobId != null) {
        AlertDialog(
            onDismissRequest = { showYouth4workApplyConfirm = false },
            containerColor = Panel,
            title = {
                Text("Approve one Youth4work application?", color = TextPrimary, fontWeight = FontWeight.Bold)
            },
            text = {
                Text(
                    "This will send one application for " + item.role + " at " + item.company +
                        " using your connected Youth4work profile and CV. The provider documents a limit of 25 applications per rolling 24 hours. HCO will update this tracker only if Youth4work confirms that the application was applied.",
                    color = TextMuted, fontSize = 15.sp, lineHeight = 20.sp
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showYouth4workApplyConfirm = false
                        applyingYouth4work = true
                        youth4workApplyMessage = "Sending your approved application to Youth4work…"
                        coroutineScope.launch {
                            val result = runCatching {
                                withContext(Dispatchers.IO) {
                                    youth4workRepository.applyToJob(youth4workJobId)
                                }
                            }
                            result.onSuccess { outcome ->
                                if (outcome.applied) {
                                    val proof = "Youth4work API confirmed application: " + outcome.message +
                                        if (outcome.applicationsUrl.isBlank()) "" else " · " + outcome.applicationsUrl
                                    onUpdate(item.copy(
                                        status = "Submitted",
                                        confirmation = proof,
                                        updatedAt = System.currentTimeMillis()
                                    ))
                                    youth4workApplyMessage = "Application confirmed by Youth4work. HCO marked this job Submitted."
                                } else {
                                    youth4workApplyMessage = "No submission confirmation received: " + outcome.message
                                }
                            }.onFailure {
                                youth4workApplyMessage = it.message ?: "Youth4work application request failed."
                            }
                            applyingYouth4work = false
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Emerald, contentColor = OnAccent)
                ) { Text("Confirm and apply") }
            },
            dismissButton = {
                TextButton(onClick = { showYouth4workApplyConfirm = false }) {
                    Text("Cancel", color = TextMuted)
                }
            }
        )
    }
}

@Composable
private fun AddCareerOpportunityDialog(
    initialText: String,
    onDismiss: () -> Unit,
    onSave: (Opportunity) -> Unit
) {
    val urlPattern = Regex("https?://\\S+")
    var company by remember { mutableStateOf("") }
    var role by remember { mutableStateOf("") }
    var location by remember { mutableStateOf("") }
    var stipend by remember { mutableStateOf("") }
    var url by remember { mutableStateOf(urlPattern.find(initialText)?.value?.trimEnd('.', ',', ')', ']') ?: "") }
    var description by remember { mutableStateOf(initialText) }
    var error by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Panel,
        title = { Text("Add an opportunity", color = TextPrimary, fontWeight = FontWeight.Bold) },
        text = {
            Column(Modifier.fillMaxWidth().heightIn(max = 540.dp).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(company, { company = it }, modifier = Modifier.fillMaxWidth(), label = { Text("Company") }, colors = careerHubFieldColors())
                OutlinedTextField(role, { role = it }, modifier = Modifier.fillMaxWidth(), label = { Text("Role") }, colors = careerHubFieldColors())
                OutlinedTextField(location, { location = it }, modifier = Modifier.fillMaxWidth(), label = { Text("Location") }, colors = careerHubFieldColors())
                OutlinedTextField(stipend, { stipend = it }, modifier = Modifier.fillMaxWidth(), label = { Text("Stipend (optional)") }, colors = careerHubFieldColors())
                OutlinedTextField(url, { url = it }, modifier = Modifier.fillMaxWidth(), label = { Text("Official apply URL") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri), colors = careerHubFieldColors())
                OutlinedTextField(description, { description = it }, modifier = Modifier.fillMaxWidth(), label = { Text("Job description / notes") }, minLines = 3, colors = careerHubFieldColors())
                if (error.isNotBlank()) Text(error, color = RedSoft, fontSize = 17.sp)
            }
        },
        confirmButton = {
            Button(onClick = {
                if (company.isBlank() || role.isBlank()) error = "Enter company and role."
                else if (url.isNotBlank() && !url.startsWith("https://")) error = "Use the official HTTPS application URL."
                else {
                    val risk = OpportunityIntelligence.assessRisk(description, stipend)
                    val fit = OpportunityIntelligence.estimateMatch(role, description, location)
                    onSave(Opportunity(
                        company = company.trim(), role = role.trim(), location = location.ifBlank { "Not specified" },
                        stipend = stipend.ifBlank { "Not disclosed" }, source = "Manual / shared listing",
                        url = url.trim(), description = description.take(18_000), matchScore = fit,
                        riskLevel = risk.first, riskNotes = risk.second
                    ))
                }
            }, colors = ButtonDefaults.buttonColors(containerColor = Emerald, contentColor = OnAccent)) { Text("Save listing") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel", color = TextMuted) } }
    )
}

@Composable
private fun careerHubFieldColors() = OutlinedTextFieldDefaults.colors(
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

private fun careerPortalSearchUrl(portal: String, query: String): String {
    val q = java.net.URLEncoder.encode(query, "UTF-8")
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

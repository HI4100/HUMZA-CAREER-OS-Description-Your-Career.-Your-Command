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
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun CareerBoardHub(
    prefs: SharedPreferences,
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
                Text("Discover", color = TextPrimary, fontSize = 28.sp, fontWeight = FontWeight.Bold)
                Text("Real opportunities. Smarter applications.", color = TextMuted, fontSize = 16.sp)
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
            placeholder = { Text("Search saved jobs", color = TextMuted, fontSize = 16.sp) },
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
                        Text("PUBLIC CAREER-BOARD CONNECTORS", color = Emerald, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                        Text(
                            "Import published jobs from supported company career pages. Add the official board once, then sync its current openings.",
                            color = TextMuted, fontSize = 15.sp, lineHeight = 18.sp
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(
                                onClick = { showBoardDialog = true },
                                modifier = Modifier.weight(1f).heightIn(min = 50.dp),
                                border = BorderStroke(1.dp, Emerald),
                                shape = RoundedCornerShape(13.dp)
                            ) { Text("Add career board", color = Emerald, fontSize = 15.sp) }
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
                                modifier = Modifier.weight(1f).heightIn(min = 50.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = Emerald, contentColor = OnAccent),
                                shape = RoundedCornerShape(13.dp)
                            ) {
                                if (loading) CircularProgressIndicator(Modifier.size(18.dp), color = OnAccent, strokeWidth = 2.dp)
                                else Text("Sync jobs", fontSize = 15.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                        if (boards.isNotEmpty()) {
                            Text(
                                boards.joinToString("   •   ") { it.company + " (" + it.provider + ")" },
                                color = TextPrimary, fontSize = 16.sp, lineHeight = 17.sp
                            )
                        } else {
                            Text("Supported: Greenhouse · Lever · Ashby", color = TextMuted, fontSize = 16.sp)
                        }
                        if (statusMessage.isNotBlank()) Text(statusMessage, color = Emerald, fontSize = 16.sp)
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
                                Text("APPLICATION QUEUE", color = Emerald, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                                Text(
                                    if (autoEnabled) "Workflow enabled · " + selectedPlatforms.size + " preferred platform(s)"
                                    else "Guided application preparation",
                                    color = TextMuted, fontSize = 16.sp
                                )
                            }
                            Text(queue.size.toString(), color = TextPrimary, fontSize = 23.sp, fontWeight = FontWeight.Bold)
                        }
                        Button(
                            onClick = { showQueue = true },
                            enabled = queue.isNotEmpty() && resumeReady,
                            modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = Emerald, contentColor = OnAccent),
                            shape = RoundedCornerShape(13.dp)
                        ) { Text("Review & start applications", fontSize = 16.sp, fontWeight = FontWeight.Bold) }
                        Text(
                            if (!resumeReady) "Save a resume in Career Studio to prepare applications."
                            else "HCO prepares each application and opens the employer's official form. You confirm the real submission.",
                            color = TextMuted, fontSize = 16.sp, lineHeight = 17.sp
                        )
                    }
                }
            }
            item {
                Surface(color = Panel, shape = RoundedCornerShape(16.dp), border = BorderStroke(1.dp, Line)) {
                    Column(Modifier.fillMaxWidth().padding(13.dp), verticalArrangement = Arrangement.spacedBy(9.dp)) {
                        Text("SEARCH OTHER PLATFORMS", color = Emerald, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                        val platforms = listOf("LinkedIn", "Internshala", "Indeed", "Naukri", "Wellfound", "Unstop", "Cutshort")
                        platforms.chunked(2).forEach { group ->
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                group.forEach { platform ->
                                    OutlinedButton(
                                        onClick = { onOpenUrl(careerPortalSearchUrl(platform, suggestedQuery + " internship")) },
                                        modifier = Modifier.weight(1f).heightIn(min = 44.dp),
                                        border = BorderStroke(1.dp, Line),
                                        shape = RoundedCornerShape(11.dp)
                                    ) { Text(platform, color = TextPrimary, fontSize = 16.sp) }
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
                            modifier = Modifier.fillMaxWidth().heightIn(min = 50.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = Emerald, contentColor = OnAccent),
                            shape = RoundedCornerShape(12.dp)
                        ) { Text("Set up HCO Autofill", fontSize = 16.sp, fontWeight = FontWeight.Bold) }
                        Text(
                            "After enabling HCO in Android settings, compatible application forms can offer your saved name, email and phone. You choose the fill suggestion; final submission stays yours.",
                            color = TextMuted,
                            fontSize = 16.sp,
                            lineHeight = 17.sp
                        )
                    }
                }
            }
            item {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("YOUR OPPORTUNITIES", color = Emerald, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                        Text(filtered.size.toString() + " saved listing(s)", color = TextMuted, fontSize = 15.sp)
                    }
                    TextButton(onClick = { showAddDialog = true }) { Text("Add listing", color = Emerald, fontSize = 15.sp) }
                }
            }
            if (filtered.isEmpty()) {
                item {
                    Surface(color = Panel, shape = RoundedCornerShape(16.dp), border = BorderStroke(1.dp, Line)) {
                        Column(Modifier.fillMaxWidth().padding(18.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Icon(Icons.Outlined.CloudDownload, contentDescription = null, tint = Emerald, modifier = Modifier.size(32.dp))
                            Text("No saved listings yet", color = TextPrimary, fontSize = 17.sp, fontWeight = FontWeight.Bold)
                            Text("Sync a supported career board, share a listing from your browser, or add one below.",
                                color = TextMuted, fontSize = 15.sp, lineHeight = 18.sp)
                            Button(onClick = { showAddDialog = true }, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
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
                        color = TextMuted, fontSize = 15.sp, lineHeight = 15.sp)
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
                        color = TextMuted, fontSize = 15.sp)
                    OutlinedTextField(boardName, { boardName = it }, modifier = Modifier.fillMaxWidth(),
                        label = { Text("Company name") }, singleLine = true, colors = careerHubFieldColors())
                    OutlinedTextField(boardUrl, { boardUrl = it }, modifier = Modifier.fillMaxWidth(),
                        label = { Text("Official career-board URL") }, singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri), colors = careerHubFieldColors())
                    Text("Greenhouse · Lever · Ashby", color = TextMuted, fontSize = 16.sp)
                    if (boardError.isNotBlank()) Text(boardError, color = RedSoft, fontSize = 16.sp)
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
        AutoApplyQueueDialog(queue, resumeReady, onDismiss = { showQueue = false }, onOpenUrl = onOpenUrl, onUpdate = onUpdate)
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
                    Text(item.role, color = TextPrimary, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                    Text(item.company, color = TextMuted, fontSize = 15.sp)
                }
                if (item.matchScore > 0) {
                    Surface(color = AccentSurface, shape = RoundedCornerShape(9.dp)) {
                        Text(item.matchScore.toString() + "% fit", Modifier.padding(horizontal = 9.dp, vertical = 6.dp),
                            color = Emerald, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
            Text(item.location + " · " + item.stipend, color = TextMuted, fontSize = 16.sp)
            Row(verticalAlignment = Alignment.CenterVertically) {
                Surface(color = PanelSoft, shape = RoundedCornerShape(8.dp)) {
                    Text(item.status.uppercase(), Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
                        color = Emerald, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                }
                Spacer(Modifier.width(8.dp))
                Text(item.source, color = TextMuted, fontSize = 15.sp)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = onOpen, modifier = Modifier.weight(1f).heightIn(min = 46.dp),
                    border = BorderStroke(1.dp, Line), shape = RoundedCornerShape(11.dp)) {
                    Text("View listing", color = TextPrimary, fontSize = 16.sp)
                    Spacer(Modifier.width(4.dp))
                    Icon(Icons.Filled.ArrowOutward, contentDescription = null, tint = Emerald, modifier = Modifier.size(15.dp))
                }
                Button(onClick = onPrepare, modifier = Modifier.weight(1f).heightIn(min = 46.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Emerald, contentColor = OnAccent),
                    shape = RoundedCornerShape(11.dp)) {
                    Text("Prepare", fontSize = 16.sp, fontWeight = FontWeight.Bold)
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
    onDismiss: () -> Unit,
    onOpenUrl: (String) -> Unit,
    onUpdate: (Opportunity) -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Panel,
        title = { Text("Application queue", color = TextPrimary, fontSize = 20.sp, fontWeight = FontWeight.Bold) },
        text = {
            Column(Modifier.fillMaxWidth().heightIn(max = 550.dp).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Choose a listing. HCO records preparation and opens its official application form. You review the answers and submit on the employer's site.",
                    color = TextMuted, fontSize = 15.sp, lineHeight = 18.sp)
                if (!resumeReady) Text("Save a resume in Career Studio first.", color = Amber, fontSize = 15.sp)
                if (items.isEmpty()) Text("No listings are ready yet.", color = TextMuted, fontSize = 15.sp)
                items.forEach { item ->
                    Surface(color = PanelSoft, shape = RoundedCornerShape(12.dp), border = BorderStroke(1.dp, Line)) {
                        Column(Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                            Text(item.role, color = TextPrimary, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                            Text(item.company + " · " + item.source, color = TextMuted, fontSize = 16.sp)
                            Text(if (item.matchScore > 0) item.matchScore.toString() + "% profile match" else "No match score available",
                                color = Emerald, fontSize = 16.sp)
                            Text(if (item.riskLevel == "High risk") item.riskNotes else "Verify employer, eligibility, pay and terms before applying.",
                                color = if (item.riskLevel == "High risk") RedSoft else TextMuted, fontSize = 15.sp)
                            Button(
                                onClick = {
                                    onUpdate(item.copy(
                                        status = "Awaiting Approval",
                                        notes = (item.notes + "\nPrepared in HCO. External submission must be completed and confirmed by the candidate.").trim().take(4000)
                                    ))
                                    onOpenUrl(item.url)
                                },
                                enabled = resumeReady && item.url.startsWith("https://"),
                                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = Emerald, contentColor = OnAccent)
                            ) { Text("Prepare & open official application", fontSize = 15.sp, fontWeight = FontWeight.Bold) }
                        }
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Close", color = Emerald) } }
    )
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
                if (error.isNotBlank()) Text(error, color = RedSoft, fontSize = 16.sp)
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

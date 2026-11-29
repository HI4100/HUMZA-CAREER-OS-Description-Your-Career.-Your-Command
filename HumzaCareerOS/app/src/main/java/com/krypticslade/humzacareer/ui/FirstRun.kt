package com.krypticslade.humzacareer.ui
import androidx.compose.foundation.ScrollState
import androidx.compose.ui.res.painterResource
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.Image
import com.krypticslade.humzacareer.R

import com.krypticslade.humzacareer.data.ResumeDocumentImporter
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.material3.CircularProgressIndicator

import android.content.Intent
import android.provider.OpenableColumns
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.TextButton
import androidx.compose.ui.platform.LocalContext
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.rememberScrollState

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.animation.core.tween
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.scaleIn
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import java.io.File
import java.util.UUID

@Composable
fun HcoWelcomeScreen(onFinished: () -> Unit) {
    var showGlyph by remember { mutableStateOf(false) }
    var showName by remember { mutableStateOf(false) }
    var showTagline by remember { mutableStateOf(false) }
    var showCredit by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        showGlyph = true
        delay(550)
        showName = true
        delay(420)
        showTagline = true
        delay(420)
        showCredit = true
        delay(950)
        onFinished()
    }
    Box(
        Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing).background(Ink).padding(26.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            AnimatedVisibility(visible = showGlyph, enter = fadeIn() + scaleIn()) {
                BrandGlyph()
            }
            AnimatedVisibility(visible = showName, enter = fadeIn() + scaleIn()) {
                Text(
                    "HUMZA CAREER OS",
                    color = TextPrimary,
                    fontSize = 24.sp,
                    fontWeight = FontWeight.Black,
                    letterSpacing = 1.1.sp
                )
            }
            AnimatedVisibility(visible = showTagline, enter = fadeIn()) {
                Text("Your Career. Your Command.", color = Emerald, fontSize = 14.sp)
            }
            AnimatedVisibility(visible = showCredit, enter = fadeIn()) {
                Text(
                    "Made by Humza Warsi (Kryptic Slade) ✨✨",
                    color = TextMuted,
                    fontSize = 12.sp
                )
            }
        }
    }
}

@Composable
private fun BrandGlyph() {
    Surface(
        modifier = Modifier.size(76.dp),
        color = AccentSurface,
        shape = RoundedCornerShape(24.dp),
        border = androidx.compose.foundation.BorderStroke(1.dp, AccentBorder)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Image(
                painter = painterResource(R.drawable.hco_brand_mark),
                contentDescription = "HCO logo",
                modifier = Modifier.size(58.dp)
            )
        }
    }
}

@Composable
fun HcoOnboardingScreen(
    initialName: String,
    onComplete: (Map<String, String>) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var page by remember { mutableIntStateOf(0) }
    val onboardingScrollState = remember(page) { ScrollState(0) }
    var resumeMode by remember { mutableStateOf("choose") }
    var importing by remember { mutableStateOf(false) }
    var importError by remember { mutableStateOf("") }
    var importNotice by remember { mutableStateOf("") }
    var filePath by remember { mutableStateOf("") }
    var fileName by remember { mutableStateOf("") }
    var fileMime by remember { mutableStateOf("") }
    var rawResumeText by remember { mutableStateOf("") }
    var extractedCharacters by remember { mutableIntStateOf(0) }
    var scanWarnings by remember { mutableStateOf(emptyList<String>()) }

    var name by remember { mutableStateOf(initialName) }
    var email by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("") }
    var location by remember { mutableStateOf("") }
    var education by remember { mutableStateOf("") }
    var summary by remember { mutableStateOf("") }
    var experience by remember { mutableStateOf("") }
    var skills by remember { mutableStateOf("") }
    var projects by remember { mutableStateOf("") }
    var certifications by remember { mutableStateOf("") }
    var roles by remember { mutableStateOf(emptySet<String>()) }
    var workMode by remember { mutableStateOf("Remote") }
    var preferredLocation by remember { mutableStateOf("") }

    val roleOptions = listOf("Software QA", "Data Analyst", "BI / Power BI", "Business Analyst",
        "AI Operations", "Android / Kotlin Developer", "Data Quality", "Other")
    val resumePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                importing = true
                importError = ""
                importNotice = "Scanning your resume locally…"
                val result = withContext(Dispatchers.IO) {
                    runCatching { ResumeDocumentImporter.importFromUri(context, uri) }
                }
                result.onSuccess { imported ->
                    val profile = imported.profile
                    resumeMode = "upload"
                    filePath = imported.filePath
                    fileName = imported.fileName
                    fileMime = imported.mimeType
                    rawResumeText = profile.rawText
                    extractedCharacters = imported.extractedCharacters
                    scanWarnings = profile.warnings
                    name = profile.name.ifBlank { name }
                    email = profile.email
                    phone = profile.phone
                    location = profile.location
                    preferredLocation = profile.location
                    education = profile.education
                    summary = profile.summary
                    experience = profile.experience
                    skills = profile.skills
                    projects = profile.projects
                    certifications = profile.certifications
                    importNotice = "Scanned locally · ${imported.extractedCharacters} characters extracted. Review every field before saving."
                    page = 1
                }.onFailure {
                    importError = it.message ?: "Could not scan this resume."
                    importNotice = ""
                }
                importing = false
            }
        }
    }

    Column(
        Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing).imePadding().background(Ink).padding(horizontal = 20.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text("BUILD YOUR CAREER PROFILE", color = Emerald, fontWeight = FontWeight.Bold, fontSize = 13.sp, letterSpacing = 1.2.sp)
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text("Step ${page + 1} of 4", color = TextMuted, fontSize = 14.sp)
            Text(listOf("Start with resume", "Review your details", "Choose your direction", "Ready to launch")[page],
                color = TextPrimary, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
        }
        LinearProgressIndicator(
            progress = { (page + 1) / 4f },
            modifier = Modifier.fillMaxWidth().height(6.dp),
            color = Emerald,
            trackColor = PanelSoft
        )
        Column(
            Modifier.weight(1f).verticalScroll(onboardingScrollState),
            verticalArrangement = Arrangement.spacedBy(15.dp)
        ) {
            AnimatedContent(
                targetState = page,
                transitionSpec = {
                    (fadeIn(tween(220)) + slideInHorizontally(tween(220)) { width -> width / 14 }) togetherWith
                        (fadeOut(tween(150)) + slideOutHorizontally(tween(150)) { width -> -width / 14 })
                },
                label = "onboarding_step"
            ) { currentPage ->
                when (currentPage) {
                0 -> {
                    Text("Start with your resume", color = TextPrimary, fontSize = 30.sp, fontWeight = FontWeight.Bold)
                    Text("Upload it once. HCO scans it on this device and fills in your profile for you. Nothing is sent to an AI or job site during scanning.",
                        color = TextMuted, fontSize = 16.sp, lineHeight = 21.sp)
                    if (importError.isNotBlank()) {
                        Surface(color = WarningSurface, shape = RoundedCornerShape(13.dp)) {
                            Text(importError, Modifier.padding(13.dp), color = RedSoft, fontSize = 14.sp)
                        }
                    }
                    if (importNotice.isNotBlank()) Text(importNotice, color = TextMuted, fontSize = 13.sp)
                    Surface(color = Panel, shape = RoundedCornerShape(15.dp), border = androidx.compose.foundation.BorderStroke(1.dp, Line)) {
                        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                            Text("SUPPORTED FORMATS", color = Emerald, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            Text("PDF · DOCX · TXT  |  Up to 10 MB  |  Text extraction stays on your phone",
                                color = TextPrimary, fontSize = 15.sp)
                            Text("Scanned image-only PDFs may need a text-selectable copy. HCO will tell you when it cannot read the file.",
                                color = TextMuted, fontSize = 13.sp, lineHeight = 17.sp)
                        }
                    }
                }
                1 -> {
                    Text(if (resumeMode == "upload") "Review your scanned details" else "Let's create your resume",
                        color = TextPrimary, fontSize = 29.sp, fontWeight = FontWeight.Bold)
                    Text(if (resumeMode == "upload") "We filled what we could detect. Correct mistakes and complete missing sections before continuing."
                        else "Add the essentials. You can improve each section in Career Studio later.",
                        color = TextMuted, fontSize = 15.sp, lineHeight = 20.sp)
                    if (fileName.isNotBlank()) {
                        Surface(color = AccentSurface, shape = RoundedCornerShape(14.dp), border = androidx.compose.foundation.BorderStroke(1.dp, AccentBorder)) {
                            Column(Modifier.fillMaxWidth().padding(13.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text("RESUME SCANNED", color = Emerald, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                                Text(fileName, color = TextPrimary, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                                Text("$extractedCharacters characters extracted · original kept in private app storage",
                                    color = TextMuted, fontSize = 12.sp)
                            }
                        }
                    }
                    if (scanWarnings.isNotEmpty()) Text(scanWarnings.joinToString("  •  "), color = Amber, fontSize = 13.sp, lineHeight = 17.sp)
                    HcoInput(name, { name = it }, "Full name")
                    HcoInput(email, { email = it }, "Email address")
                    HcoInput(phone, { phone = it }, "Phone number", keyboard = KeyboardType.Phone)
                    HcoInput(location, { location = it }, "Current / resume location")
                    HcoInput(education, { education = it }, "Education", minLines = 2)
                    HcoInput(summary, { summary = it }, "Professional summary", minLines = 3)
                    HcoInput(experience, { experience = it }, "Experience / internships", minLines = 3)
                    HcoInput(skills, { skills = it }, "Skills", minLines = 3)
                    HcoInput(projects, { projects = it }, "Projects", minLines = 2)
                    HcoInput(certifications, { certifications = it }, "Certifications", minLines = 2)
                    if (rawResumeText.isNotBlank()) Text("Original extracted text is preserved in Career Studio for reference.", color = TextMuted, fontSize = 12.sp)
                    TextButton(onClick = { page = 0 }) { Text("Choose a different resume", color = Emerald, fontSize = 14.sp) }
                }
                2 -> {
                    Text("What roles should HCO find?", color = TextPrimary, fontSize = 29.sp, fontWeight = FontWeight.Bold)
                    Text("Tap all roles you're genuinely interested in. These choices drive job matching.", color = TextMuted, fontSize = 15.sp)
                    roleOptions.chunked(2).forEach { group ->
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            group.forEach { role ->
                                FilterChip(
                                    selected = role in roles,
                                    onClick = { roles = if (role in roles) roles - role else roles + role },
                                    label = { Text(role, fontSize = 14.sp, fontWeight = FontWeight.SemiBold) },
                                    modifier = Modifier.weight(1f).heightIn(min = 54.dp),
                                    colors = FilterChipDefaults.filterChipColors(selectedContainerColor = AccentSurface, selectedLabelColor = Emerald, labelColor = TextMuted),
                                    border = FilterChipDefaults.filterChipBorder(enabled = true, selected = role in roles, borderColor = Line, selectedBorderColor = AccentBorder)
                                )
                            }
                        }
                    }
                    Text("Preferred work style", color = TextPrimary, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
                    listOf("Remote", "Hybrid", "On-site", "Any").forEach { mode ->
                        FilterChip(selected = workMode == mode, onClick = { workMode = mode },
                            label = { Text(mode, fontSize = 14.sp) }, modifier = Modifier.fillMaxWidth().heightIn(min = 54.dp))
                    }
                    HcoInput(preferredLocation, { preferredLocation = it }, "Preferred city / region (optional)")
                }
                else -> {
                    Text("Your career workspace is ready", color = TextPrimary, fontSize = 29.sp, fontWeight = FontWeight.Bold)
                    Surface(color = Panel, shape = RoundedCornerShape(16.dp), border = androidx.compose.foundation.BorderStroke(1.dp, Line)) {
                        Column(Modifier.fillMaxWidth().padding(15.dp), verticalArrangement = Arrangement.spacedBy(9.dp)) {
                            Text(name.ifBlank { "Your profile" }, color = TextPrimary, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                            if (email.isNotBlank()) Text(email, color = TextMuted, fontSize = 15.sp)
                            Text("Roles: ${if (roles.isEmpty()) "Choose later" else roles.joinToString(", ")}", color = TextPrimary, fontSize = 15.sp)
                            Text("Work style: $workMode", color = TextPrimary, fontSize = 15.sp)
                            Text("Resume: ${if (fileName.isNotBlank()) fileName else if (resumeMode == "create") "New resume profile" else "Not attached"}",
                                color = TextMuted, fontSize = 14.sp)
                        }
                    }
                    Text("You can edit everything later. HCO will never invent qualifications or submit an application without your approval.",
                        color = TextMuted, fontSize = 14.sp, lineHeight = 19.sp)
                    OutlinedButton(onClick = { page = 1 }, modifier = Modifier.fillMaxWidth().heightIn(min = 64.dp)) {
                        Text("Review resume details", color = Emerald, fontSize = 15.sp)
                    }
                }
            }
            }
        }
        if (page == 0) {
            Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(9.dp)) {
                Button(
                    onClick = { resumePicker.launch(arrayOf("application/pdf", "application/vnd.openxmlformats-officedocument.wordprocessingml.document", "text/plain")) },
                    enabled = !importing,
                    modifier = Modifier.fillMaxWidth().heightIn(min = 58.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Emerald, contentColor = OnAccent),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    if (importing) CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp, color = OnAccent)
                    else Text("Upload & scan resume", fontSize = 16.sp, fontWeight = FontWeight.Bold)
                }
                OutlinedButton(
                    onClick = { resumeMode = "create"; page = 1; importError = ""; importNotice = "Create your resume by completing the sections below." },
                    enabled = !importing,
                    modifier = Modifier.fillMaxWidth().heightIn(min = 54.dp),
                    border = androidx.compose.foundation.BorderStroke(1.dp, Emerald),
                    shape = RoundedCornerShape(16.dp)
                ) { Text("I don't have a resume — create one", color = Emerald, fontSize = 15.sp, fontWeight = FontWeight.SemiBold) }
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            if (page > 0) OutlinedButton(
                onClick = { page-- }, modifier = Modifier.weight(1f).heightIn(min = 60.dp),
                border = androidx.compose.foundation.BorderStroke(1.dp, Line)
            ) { Text("Back", fontSize = 15.sp, color = TextPrimary) }
            if (page > 0) Button(
                onClick = {
                    if (page < 3) page++ else onComplete(
                        mapOf(
                            "name" to name.trim(), "email" to email.trim(), "phone" to phone.trim(),
                            "location" to location.trim(), "preferred_location" to preferredLocation.trim(),
                            "roles" to roles.joinToString(", "), "work_mode" to workMode,
                            "education" to education.trim(), "summary" to summary.trim(),
                            "experience" to experience.trim(), "skills" to skills.trim(),
                            "projects" to projects.trim(), "certifications" to certifications.trim(),
                            "resume_choice" to resumeMode, "resume_text" to rawResumeText,
                            "resume_file_path" to filePath, "resume_file_name" to fileName, "resume_file_mime" to fileMime
                        )
                    )
                },
                enabled = when (page) { 1 -> name.isNotBlank(); 2 -> roles.isNotEmpty(); else -> true },
                modifier = Modifier.weight(1f).heightIn(min = 60.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Emerald, contentColor = OnAccent),
                shape = RoundedCornerShape(14.dp)
            ) { Text(if (page == 3) "Finish setup" else "Continue", fontSize = 16.sp, fontWeight = FontWeight.Bold) }
        }
    }
}

@Composable
private fun HcoInput(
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
        label = { Text(label) },
        minLines = minLines,
        shape = RoundedCornerShape(13.dp),
        keyboardOptions = KeyboardOptions(keyboardType = keyboard),
        colors = OutlinedTextFieldDefaults.colors(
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
    )
}


@Composable
fun HcoWorkspaceUnlockScreen(
    workspaceName: String,
    onUnlock: (String) -> Boolean
) {
    var pin by remember { mutableStateOf("") }
    var message by remember { mutableStateOf("") }
    Box(
        Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing).imePadding().background(Ink).padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(13.dp)
        ) {
            BrandGlyph()
            Text("WORKSPACE LOCKED", color = Emerald, fontWeight = FontWeight.Bold, fontSize = 10.sp, letterSpacing = 1.2.sp)
            Text(workspaceName, color = TextPrimary, fontSize = 22.sp, fontWeight = FontWeight.Bold)
            Text("Enter this workspace's PIN to view its private career records.", color = TextMuted, fontSize = 13.sp)
            HcoInput(pin, { pin = it.filter(Char::isDigit).take(12) }, "6–12 digit PIN", keyboard = KeyboardType.NumberPassword)
            if (message.isNotBlank()) Text(message, color = RedSoft, fontSize = 12.sp)
            Button(
                onClick = {
                    if (onUnlock(pin)) message = "" else message = "Incorrect PIN. Try again."
                },
                enabled = pin.length >= 6,
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.buttonColors(containerColor = Emerald, contentColor = OnAccent)
            ) { Text("Unlock workspace", fontWeight = FontWeight.Bold) }
        }
    }
}


@Composable
fun HcoAutoApplyPrompt(
    initialEnabled: Boolean,
    initialPlatforms: Set<String>,
    onSave: (Boolean, Set<String>) -> Unit
) {
    val platforms = listOf("LinkedIn", "Internshala", "Indeed", "Naukri", "Wellfound", "Unstop", "Cutshort")
    var enabled by remember { mutableStateOf(initialEnabled) }
    var selected by remember {
        mutableStateOf(
            initialPlatforms.ifEmpty { setOf("LinkedIn", "Internshala", "Indeed", "Naukri") }
        )
    }

    AlertDialog(
        onDismissRequest = { onSave(false, emptySet()) },
        containerColor = Panel,
        title = {
            Text("Application assistant setup", color = TextPrimary, fontWeight = FontWeight.Bold)
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    "Your resume workspace is ready. Choose the job platforms you want HCO to help you research and prepare applications for.",
                    color = TextMuted,
                    fontSize = 13.sp
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("Enable application assistant", color = TextPrimary, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                        Text("You approve every external submission.", color = TextMuted, fontSize = 13.sp)
                    }
                    androidx.compose.material3.Switch(
                        checked = enabled,
                        onCheckedChange = { enabled = it }
                    )
                }
                platforms.chunked(2).forEach { group ->
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        group.forEach { platform ->
                            FilterChip(
                                selected = platform in selected,
                                onClick = {
                                    selected = if (platform in selected) selected - platform else selected + platform
                                },
                                label = { Text(platform, fontSize = 10.sp) }
                            )
                        }
                    }
                }
                Surface(color = PanelSoft, shape = RoundedCornerShape(12.dp)) {
                    Text(
                        "Selecting a platform saves a preference; it does not connect your account. HCO can discover supported public listings, compare them with your resume, prepare tailored cover letters and answers, use Android Autofill where a form supports it, and open the official application page. Direct submission is available only when an authorized integration exists. No CAPTCHA, bot-check or platform restriction bypass.",
                        Modifier.padding(11.dp),
                        color = TextMuted,
                        fontSize = 10.sp,
                        lineHeight = 15.sp
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(enabled, selected) },
                enabled = !enabled || selected.isNotEmpty(),
                colors = ButtonDefaults.buttonColors(containerColor = Emerald, contentColor = OnAccent)
            ) { Text("Save application assistant") }
        },
        dismissButton = {
            TextButton(onClick = { onSave(false, emptySet()) }) {
                Text("Not now", color = TextMuted)
            }
        }
    )
}

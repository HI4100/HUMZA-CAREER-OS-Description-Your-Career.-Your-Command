package com.krypticslade.humzacareer.ui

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
        Modifier.fillMaxSize().background(Ink).padding(26.dp),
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
                Text("Your Career. Your Command.", color = Emerald, fontSize = 13.sp)
            }
            AnimatedVisibility(visible = showCredit, enter = fadeIn()) {
                Text(
                    "Made by Humza Warsi (Kryptic Slade) ✨✨",
                    color = TextMuted,
                    fontSize = 11.sp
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
            Text("H", color = Emerald, fontSize = 42.sp, fontWeight = FontWeight.Black)
        }
    }
}

@Composable
fun HcoOnboardingScreen(
    initialName: String,
    onComplete: (Map<String, String>) -> Unit
) {
    var page by remember { mutableIntStateOf(0) }
    var name by remember { mutableStateOf(initialName) }
    var age by remember { mutableStateOf("") }
    var location by remember { mutableStateOf("") }
    var roles by remember { mutableStateOf(setOf("Data Analyst", "Software QA")) }
    var workMode by remember { mutableStateOf("Hybrid / Remote / On-site") }
    var education by remember { mutableStateOf("") }
    var experience by remember { mutableStateOf("") }
    var skills by remember { mutableStateOf("") }
    var resumeChoice by remember { mutableStateOf("Create a new resume") }
    var resumeText by remember { mutableStateOf("") }
    val roleOptions = listOf("Data Analyst", "Business Analyst", "Power BI / BI", "Software QA", "AI Operations", "Developer", "Other")

    val context = LocalContext.current
    var resumeFilePath by remember { mutableStateOf("") }
    var resumeFileName by remember { mutableStateOf("") }
    var resumeFileMime by remember { mutableStateOf("") }
    var resumeFileMessage by remember { mutableStateOf("") }
    val resumeFilePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            var localCopy: File? = null
            runCatching {
                val cursor = context.contentResolver.query(
                    uri,
                    arrayOf(OpenableColumns.DISPLAY_NAME),
                    null,
                    null,
                    null
                )
                val displayName = cursor?.use {
                    if (it.moveToFirst()) it.getString(0) else null
                } ?: "Resume document"
                val mime = context.contentResolver.getType(uri).orEmpty()
                val extension = displayName.substringAfterLast('.', "").lowercase()
                    .filter { it.isLetterOrDigit() }.take(8)
                val resumeDirectory = File(context.filesDir, "resumes")
                if (!resumeDirectory.exists() && !resumeDirectory.mkdirs()) {
                    error("Could not create the private resume folder.")
                }
                val destination = File(
                    resumeDirectory,
                    "resume_${UUID.randomUUID()}" + if (extension.isBlank()) "" else ".$extension"
                )
                localCopy = destination
                val source = context.contentResolver.openInputStream(uri)
                    ?: error("The selected document could not be opened.")
                var totalBytes = 0L
                source.use { input ->
                    destination.outputStream().use { output ->
                        val buffer = ByteArray(8192)
                        while (true) {
                            val count = input.read(buffer)
                            if (count < 0) break
                            totalBytes += count
                            require(totalBytes <= 10L * 1024L * 1024L) {
                                "Resume files must be 10 MB or smaller."
                            }
                            output.write(buffer, 0, count)
                        }
                    }
                }
                val importedText = if (mime == "text/plain" || extension == "txt") {
                    destination.reader().use { it.readText().take(100_000) }
                } else ""
                resumeFilePath = destination.absolutePath
                resumeFileName = displayName
                resumeFileMime = mime
                if (importedText.isNotBlank()) resumeText = importedText
                resumeFileMessage = if (importedText.isNotBlank()) {
                    "Text imported locally. Review it before using it."
                } else {
                    "A private copy is saved in HCO. PDF/DOCX text extraction is not active yet; complete the resume fields manually for now."
                }
            }.onFailure {
                localCopy?.delete()
                resumeFileMessage = "Could not import this file: ${it.message ?: "unsupported document"}"
            }
        }
    }

    Column(
        Modifier.fillMaxSize().background(Ink).padding(horizontal = 20.dp, vertical = 18.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Text("LET'S SET UP YOUR CAREER SPACE", color = Emerald, fontWeight = FontWeight.Bold, fontSize = 10.sp, letterSpacing = 1.1.sp)
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text("Step ${page + 1} of 4", color = TextMuted, fontSize = 11.sp)
            Text(listOf("About you", "Your direction", "Your background", "Resume setup")[page], color = TextPrimary, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
        }
        LinearProgressIndicator(
            progress = { (page + 1) / 4f },
            modifier = Modifier.fillMaxWidth().height(5.dp),
            color = Emerald,
            trackColor = PanelSoft
        )
        Column(
            Modifier.weight(1f).verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            when (page) {
                0 -> {
                    Text("First, what should we call you?", color = TextPrimary, fontSize = 21.sp, fontWeight = FontWeight.Bold)
                    Text("These details stay in this workspace and help personalize your career dashboard.", color = TextMuted, fontSize = 12.sp)
                    HcoInput(name, { name = it }, "Full name")
                    HcoInput(age, { age = it }, "Age", keyboard = KeyboardType.Number)
                    HcoInput(location, { location = it }, "Current city / preferred location")
                }
                1 -> {
                    Text("What are you looking for?", color = TextPrimary, fontSize = 21.sp, fontWeight = FontWeight.Bold)
                    Text("Choose every role that genuinely interests you. You can edit this later.", color = TextMuted, fontSize = 12.sp)
                    roleOptions.chunked(2).forEach { group ->
                        Row(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                            group.forEach { role ->
                                FilterChip(
                                    selected = role in roles,
                                    onClick = { roles = if (role in roles) roles - role else roles + role },
                                    label = { Text(role, fontSize = 10.sp) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = AccentSurface,
                                        selectedLabelColor = Emerald,
                                        labelColor = TextMuted
                                    ),
                                    border = FilterChipDefaults.filterChipBorder(
                                        enabled = true,
                                        selected = role in roles,
                                        borderColor = Line,
                                        selectedBorderColor = AccentBorder
                                    )
                                )
                            }
                        }
                    }
                    Text("Preferred work mode", color = TextPrimary, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                    listOf("Remote", "Hybrid", "On-site", "Hybrid / Remote / On-site").forEach { mode ->
                        FilterChip(
                            selected = workMode == mode,
                            onClick = { workMode = mode },
                            label = { Text(mode, fontSize = 10.sp) }
                        )
                    }
                }
                2 -> {
                    Text("Tell us about your background", color = TextPrimary, fontSize = 21.sp, fontWeight = FontWeight.Bold)
                    Text("Keep it truthful. You can leave anything blank and complete it in Career Studio.", color = TextMuted, fontSize = 12.sp)
                    HcoInput(education, { education = it }, "Education / qualification", minLines = 2)
                    HcoInput(experience, { experience = it }, "Experience, internship or practical work", minLines = 3)
                    HcoInput(skills, { skills = it }, "Skills you can demonstrate", minLines = 3)
                }
                else -> {
                    Text("Let's prepare your resume", color = TextPrimary, fontSize = 21.sp, fontWeight = FontWeight.Bold)
                    Text("Have a resume already? We can store its text as a reference. Otherwise, Career Studio will open a structured resume builder.", color = TextMuted, fontSize = 12.sp)
                    listOf("I already have a resume", "Create a new resume").forEach { choice ->
                        FilterChip(
                            selected = resumeChoice == choice,
                            onClick = { resumeChoice = choice },
                            label = { Text(choice, fontSize = 11.sp) }
                        )
                    }
                    if (resumeChoice == "I already have a resume") {
                        OutlinedButton(
                            onClick = {
                                resumeFilePicker.launch(
                                    arrayOf(
                                        "application/pdf",
                                        "application/vnd.openxmlformats-officedocument.wordprocessingml.document",
                                        "application/msword",
                                        "text/plain"
                                    )
                                )
                            },
                            modifier = Modifier.fillMaxWidth(),
                            border = androidx.compose.foundation.BorderStroke(1.dp, Emerald)
                        ) { Text(if (resumeFileName.isBlank()) "Choose PDF / DOCX / TXT resume" else "Replace resume file", color = Emerald) }
                        if (resumeFileName.isNotBlank()) {
                            Text("Attached: $resumeFileName", color = TextPrimary, fontSize = 11.sp)
                        }
                        if (resumeFileMessage.isNotBlank()) Text(resumeFileMessage, color = TextMuted, fontSize = 10.sp)
                        HcoInput(resumeText, { resumeText = it }, "Paste / edit resume text (optional)", minLines = 5)
                        Text("HCO copies the selected document into private app storage. Text files are imported directly; PDF/DOCX files remain attached for manual review.", color = TextMuted, fontSize = 10.sp)
                    } else {
                        Surface(color = Panel, shape = RoundedCornerShape(14.dp)) {
                            Text(
                                "We'll prefill your name, education, location and skills in a new editable resume. You can add projects, experience and contact details before exporting.",
                                Modifier.padding(13.dp),
                                color = TextMuted,
                                fontSize = 11.sp
                            )
                        }
                    }
                }
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            if (page > 0) {
                Button(
                    onClick = { page-- },
                    modifier = Modifier.weight(1f),
                    colors = ButtonDefaults.buttonColors(containerColor = PanelSoft, contentColor = TextPrimary)
                ) { Text("Back") }
            }
            Button(
                onClick = {
                    if (page < 3) page++ else onComplete(
                        mapOf(
                            "name" to name.trim(),
                            "age" to age.trim(),
                            "location" to location.trim(),
                            "roles" to roles.joinToString(", "),
                            "work_mode" to workMode,
                            "education" to education.trim(),
                            "experience" to experience.trim(),
                            "skills" to skills.trim(),
                            "resume_choice" to resumeChoice,
                            "resume_text" to resumeText.trim(),
                            "resume_file_path" to resumeFilePath,
                            "resume_file_name" to resumeFileName,
                            "resume_file_mime" to resumeFileMime
                        )
                    )
                },
                enabled = if (page == 0) name.isNotBlank() && (age.isBlank() || age.toIntOrNull() in 13..100) else if (page == 1) roles.isNotEmpty() else true,
                modifier = Modifier.weight(1f),
                colors = ButtonDefaults.buttonColors(containerColor = Emerald, contentColor = OnAccent)
            ) { Text(if (page == 3) "Finish setup" else "Continue", fontWeight = FontWeight.Bold) }
        }
        Text(
            "You can change these details, appearance and preferences in Settings.",
            color = TextMuted,
            fontSize = 9.sp
        )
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
        Modifier.fillMaxSize().background(Ink).padding(24.dp),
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
            Text("Enter this workspace's PIN to view its private career records.", color = TextMuted, fontSize = 12.sp)
            HcoInput(pin, { pin = it.filter(Char::isDigit).take(12) }, "6–12 digit PIN", keyboard = KeyboardType.NumberPassword)
            if (message.isNotBlank()) Text(message, color = RedSoft, fontSize = 11.sp)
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
            Text("Auto-Apply setup", color = TextPrimary, fontWeight = FontWeight.Bold)
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    "Your resume workspace is ready. Choose the job platforms you want HCO to include in your application workflow.",
                    color = TextMuted,
                    fontSize = 12.sp
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("Enable Auto-Apply workflow", color = TextPrimary, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                        Text("You remain in control of every final submission.", color = TextMuted, fontSize = 10.sp)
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
                        "Connection status will be shown honestly. Selecting a platform does not sign in or connect an account. HCO will use supported, authorized connections where available; otherwise it will prepare your application, open the official apply page, and track the result after you confirm it. No CAPTCHA, bot-check or platform restriction bypass.",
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
            ) { Text("Save Auto-Apply setup") }
        },
        dismissButton = {
            TextButton(onClick = { onSave(false, emptySet()) }) {
                Text("Not now", color = TextMuted)
            }
        }
    )
}

package com.krypticslade.humzacareer.ui
import java.util.Locale
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.material3.Icon

import android.net.Uri
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.ui.text.style.TextOverflow
import com.krypticslade.humzacareer.resume.ResumeScanner
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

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
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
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
        Modifier.fillMaxSize().background(Ink).systemBarsPadding().padding(26.dp),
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
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var page by remember { mutableIntStateOf(0) }
    var name by remember { mutableStateOf(initialName) }
    var age by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("") }
    var location by remember { mutableStateOf("") }
    var summary by remember { mutableStateOf("") }
    var education by remember { mutableStateOf("") }
    var experience by remember { mutableStateOf("") }
    var skills by remember { mutableStateOf("") }
    var roles by remember { mutableStateOf(emptySet<String>()) }
    var workMode by remember { mutableStateOf("Any work mode") }
    var employmentType by remember { mutableStateOf("Internship") }
    var salaryRange by remember { mutableStateOf("Flexible") }
    var resumeChoice by remember { mutableStateOf("Create a new resume") }
    var resumeText by remember { mutableStateOf("") }
    var resumeFilePath by remember { mutableStateOf("") }
    var resumeFileName by remember { mutableStateOf("") }
    var resumeFileMime by remember { mutableStateOf("") }
    var scanMessage by remember { mutableStateOf("") }
    var scanWarnings by remember { mutableStateOf(emptyList<String>()) }
    var scanBusy by remember { mutableStateOf(false) }
    var editDetails by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf("") }
    val roleOptions = listOf("Data Analyst", "Business Analyst", "Power BI / BI", "Software QA", "AI Operations", "Developer", "Other")
    val pageTitles = listOf("Your resume", "Review details", "Target roles", "Work preferences")

    val resumePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            scope.launch {
                scanBusy = true
                scanMessage = "Reading your resume on this device…"
                errorMessage = ""
                var importedFile: File? = null
                try {
                    val copied = withContext(Dispatchers.IO) {
                        val cursor = context.contentResolver.query(
                            uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null
                        )
                        val displayName = cursor?.use {
                            if (it.moveToFirst()) it.getString(0) else null
                        } ?: "Resume"
                        val extension = displayName.substringAfterLast('.', "").lowercase()
                            .filter { it.isLetterOrDigit() }.take(8)
                        val directory = File(context.filesDir, "resumes")
                        if (!directory.exists() && !directory.mkdirs()) {
                            error("HCO could not create private resume storage.")
                        }
                        val destination = File(
                            directory,
                            "resume_${UUID.randomUUID()}" + if (extension.isBlank()) "" else ".$extension"
                        )
                        importedFile = destination
                        var copiedBytes = 0L
                        val input = context.contentResolver.openInputStream(uri)
                            ?: error("The selected document could not be opened.")
                        try {
                            input.use { inputStream ->
                                destination.outputStream().use { output ->
                                    val buffer = ByteArray(8192)
                                    while (true) {
                                        val count = inputStream.read(buffer)
                                        if (count < 0) break
                                        copiedBytes += count
                                        require(copiedBytes <= 10L * 1024L * 1024L) {
                                            "Resume files must be 10 MB or smaller."
                                        }
                                        output.write(buffer, 0, count)
                                    }
                                }
                            }
                        } catch (failure: Exception) {
                            destination.delete()
                            throw failure
                        }
                        Triple(destination, displayName, context.contentResolver.getType(uri).orEmpty())
                    }
                    val parsed = ResumeScanner.scan(copied.first)
                    resumeFilePath = copied.first.absolutePath
                    resumeFileName = copied.second
                    resumeFileMime = copied.third
                    resumeChoice = "I already have a resume"
                    resumeText = parsed.rawText
                    if (parsed.fullName.isNotBlank()) name = parsed.fullName
                    if (parsed.email.isNotBlank()) email = parsed.email
                    if (parsed.phone.isNotBlank()) phone = parsed.phone
                    if (parsed.location.isNotBlank()) location = parsed.location
                    if (parsed.summary.isNotBlank()) summary = parsed.summary
                    if (parsed.education.isNotBlank()) education = parsed.education
                    if (parsed.experience.isNotBlank()) experience = parsed.experience
                    if (parsed.skills.isNotBlank()) skills = parsed.skills
                    scanWarnings = parsed.warnings
                    scanMessage = "Resume scanned. We found ${parsed.detectedSkills.size} recognizable skills. Review the details before continuing."
                    editDetails = false
                    page = 1
                } catch (failure: Exception) {
                    importedFile?.delete()
                    errorMessage = failure.message ?: "HCO could not read this resume."
                    scanMessage = ""
                } finally {
                    scanBusy = false
                }
            }
        }
    }

    Column(
        Modifier.fillMaxSize().background(Ink).systemBarsPadding().padding(horizontal = 20.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text("LET'S SET UP YOUR CAREER SPACE", color = Emerald, fontWeight = FontWeight.Bold, fontSize = 12.sp, letterSpacing = 1.1.sp)
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text("Step ${page + 1} of 4", color = TextMuted, fontSize = 13.sp)
            Text(pageTitles[page], color = TextPrimary, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
        }
        LinearProgressIndicator(
            progress = { (page + 1) / 4f },
            modifier = Modifier.fillMaxWidth().height(6.dp),
            color = Emerald,
            trackColor = PanelSoft
        )
        Column(
            Modifier.weight(1f).verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            when (page) {
                0 -> {
                    Text("Start with your resume.", color = TextPrimary, fontSize = 26.sp, lineHeight = 31.sp, fontWeight = FontWeight.Bold)
                    Text("HCO scans it on your device and fills your career profile. You review everything before saving.", color = TextMuted, fontSize = 15.sp, lineHeight = 21.sp)
                    Surface(color = Panel, shape = RoundedCornerShape(22.dp), border = androidx.compose.foundation.BorderStroke(1.dp, AccentBorder)) {
                        Column(
                            Modifier.fillMaxWidth().padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            BrandGlyph()
                            Text("UPLOAD & SCAN", color = Emerald, fontSize = 12.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
                            Text("PDF · DOCX · TXT · JPG · PNG · WEBP", color = TextMuted, fontSize = 12.sp)
                            Button(
                                onClick = {
                                    resumePicker.launch(arrayOf(
                                        "application/pdf",
                                        "application/vnd.openxmlformats-officedocument.wordprocessingml.document",
                                        "text/plain", "image/jpeg", "image/png", "image/webp"
                                    ))
                                },
                                enabled = !scanBusy,
                                modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = Emerald, contentColor = OnAccent),
                                shape = RoundedCornerShape(16.dp)
                            ) {
                                if (scanBusy) {
                                    CircularProgressIndicator(Modifier.size(20.dp), color = OnAccent, strokeWidth = 2.dp)
                                    Spacer(Modifier.size(10.dp))
                                }
                                Text(if (scanBusy) "Scanning resume…" else "Upload my resume", fontSize = 16.sp, fontWeight = FontWeight.Bold)
                            }
                            if (scanBusy) LinearProgressIndicator(Modifier.fillMaxWidth(), color = Emerald, trackColor = PanelSoft)
                            if (scanMessage.isNotBlank()) Text(scanMessage, color = Emerald, fontSize = 13.sp, lineHeight = 18.sp)
                            if (errorMessage.isNotBlank()) Text(errorMessage, color = RedSoft, fontSize = 13.sp, lineHeight = 18.sp)
                        }
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Spacer(Modifier.weight(1f))
                        Text("Don't have a resume?", color = TextMuted, fontSize = 13.sp)
                        OutlinedButton(
                            onClick = {
                                resumeChoice = "Create a new resume"
                                editDetails = true
                                page = 1
                            },
                            enabled = !scanBusy,
                            modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp),
                            border = androidx.compose.foundation.BorderStroke(1.dp, Emerald),
                            shape = RoundedCornerShape(14.dp)
                        ) { Text("Create a resume without uploading", color = Emerald, fontSize = 14.sp, fontWeight = FontWeight.Bold) }
                    }
                    Text("Your file is copied to HCO's private app storage. Resume text is processed locally by the scanner.", color = TextMuted, fontSize = 12.sp, lineHeight = 17.sp)
                }
                1 -> {
                    Text(
                        if (resumeChoice == "I already have a resume") "Here's what HCO found." else "Let's build your profile.",
                        color = TextPrimary, fontSize = 25.sp, lineHeight = 30.sp, fontWeight = FontWeight.Bold
                    )
                    Text(
                        if (resumeChoice == "I already have a resume") "Check the extracted details. Scanning can miss or misread text, so correct anything that needs fixing." else "Add only the details you want included. You can complete the rest later.",
                        color = TextMuted, fontSize = 14.sp, lineHeight = 20.sp
                    )
                    if (resumeFileName.isNotBlank()) {
                        Surface(color = AccentSurface, shape = RoundedCornerShape(14.dp)) {
                            Row(Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                                Icon(androidx.compose.material.icons.Icons.Filled.CheckCircle, null, tint = Emerald)
                                Spacer(Modifier.width(9.dp))
                                Column(Modifier.weight(1f)) {
                                    Text(resumeFileName, color = TextPrimary, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text("Scanned locally · saved privately", color = Emerald, fontSize = 11.sp)
                                }
                            }
                        }
                    }
                    Button(
                        onClick = { editDetails = !editDetails },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (editDetails) PanelSoft else Emerald,
                            contentColor = if (editDetails) TextPrimary else OnAccent
                        ),
                        shape = RoundedCornerShape(13.dp)
                    ) { Text(if (editDetails) "Hide editing" else "Edit extracted details", fontSize = 13.sp) }
                    if (editDetails) {
                        HcoInput(name, { name = it }, "Full name")
                        HcoInput(email, { email = it }, "Email address", keyboard = KeyboardType.Email)
                        HcoInput(phone, { phone = it }, "Phone number", keyboard = KeyboardType.Phone)
                        HcoInput(age, { age = it }, "Age (optional)", keyboard = KeyboardType.Number)
                        HcoInput(location, { location = it }, "Preferred location")
                        HcoInput(education, { education = it }, "Education", minLines = 2)
                        HcoInput(experience, { experience = it }, "Experience and projects", minLines = 3)
                        HcoInput(skills, { skills = it }, "Skills", minLines = 3)
                        HcoInput(summary, { summary = it }, "Professional summary", minLines = 3)
                    } else {
                        listOf(
                            "Name" to name, "Email" to email, "Phone" to phone,
                            "Location" to location, "Education" to education,
                            "Experience" to experience, "Skills" to skills
                        ).forEach { (label, value) ->
                            Surface(color = Panel, shape = RoundedCornerShape(13.dp), border = androidx.compose.foundation.BorderStroke(1.dp, Line)) {
                                Column(Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                    Text(label.uppercase(Locale.ROOT), color = Emerald, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                                    Text(value.ifBlank { "Not detected — tap Edit extracted details" }, color = TextPrimary, fontSize = 14.sp, lineHeight = 19.sp)
                                }
                            }
                        }
                    }
                    if (scanWarnings.isNotEmpty()) {
                        Surface(color = WarningSurface, shape = RoundedCornerShape(13.dp)) {
                            Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text("PLEASE REVIEW", color = Amber, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                scanWarnings.forEach { warning ->
                                    Text("• $warning", color = TextMuted, fontSize = 12.sp, lineHeight = 17.sp)
                                }
                            }
                        }
                    }
                }
                2 -> {
                    Text("What kind of role do you want?", color = TextPrimary, fontSize = 25.sp, lineHeight = 30.sp, fontWeight = FontWeight.Bold)
                    Text("Tap the roles that fit your goals. You can select more than one.", color = TextMuted, fontSize = 14.sp, lineHeight = 20.sp)
                    roleOptions.forEach { role ->
                        val selected = role in roles
                        OutlinedButton(
                            onClick = { roles = if (selected) roles - role else roles + role },
                            modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp),
                            border = androidx.compose.foundation.BorderStroke(1.dp, if (selected) Emerald else Line),
                            colors = ButtonDefaults.outlinedButtonColors(
                                containerColor = if (selected) AccentSurface else Panel,
                                contentColor = if (selected) Emerald else TextPrimary
                            ),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                Text(role, Modifier.weight(1f), fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                                if (selected) Icon(androidx.compose.material.icons.Icons.Filled.CheckCircle, null, tint = Emerald)
                            }
                        }
                    }
                    if (roles.isEmpty()) Text("You can skip this and choose roles later in Settings.", color = TextMuted, fontSize = 12.sp)
                }
                else -> {
                    Text("Set your search preferences.", color = TextPrimary, fontSize = 25.sp, lineHeight = 30.sp, fontWeight = FontWeight.Bold)
                    Text("Use quick choices to shape your job feed. You can adjust them anytime.", color = TextMuted, fontSize = 14.sp, lineHeight = 20.sp)
                    Text("WORK MODE", color = Emerald, fontSize = 12.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
                    listOf("Any work mode", "Remote", "Hybrid", "On-site").forEach { option ->
                        OutlinedButton(
                            onClick = { workMode = option },
                            modifier = Modifier.fillMaxWidth().heightIn(min = 50.dp),
                            border = androidx.compose.foundation.BorderStroke(1.dp, if (workMode == option) Emerald else Line),
                            colors = ButtonDefaults.outlinedButtonColors(
                                containerColor = if (workMode == option) AccentSurface else Panel,
                                contentColor = TextPrimary
                            ),
                            shape = RoundedCornerShape(13.dp)
                        ) { Text(option, fontSize = 14.sp, fontWeight = FontWeight.SemiBold) }
                    }
                    Text("EMPLOYMENT TYPE", color = Emerald, fontSize = 12.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
                    listOf("Internship", "Entry-level", "Part-time", "Full-time").forEach { option ->
                        FilterChip(selected = employmentType == option, onClick = { employmentType = option }, label = { Text(option, fontSize = 13.sp) })
                    }
                    Text("STIPEND / SALARY", color = Emerald, fontSize = 12.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
                    listOf("Flexible", "Unpaid / for credit", "₹5k–₹10k", "₹10k–₹20k", "₹20k+").forEach { option ->
                        FilterChip(selected = salaryRange == option, onClick = { salaryRange = option }, label = { Text(option, fontSize = 13.sp) })
                    }
                    Text("Your selected roles: ${roles.ifEmpty { setOf("Not selected") }.sorted().joinToString(", ")}", color = TextMuted, fontSize = 12.sp, lineHeight = 17.sp)
                }
            }
        }

        if (page > 0) {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedButton(
                    onClick = { page-- },
                    modifier = Modifier.weight(1f).heightIn(min = 54.dp),
                    border = androidx.compose.foundation.BorderStroke(1.dp, Line),
                    shape = RoundedCornerShape(14.dp)
                ) { Text("Back", fontSize = 14.sp) }
                Button(
                    onClick = {
                        if (page < 3) page++ else onComplete(
                            mapOf(
                                "name" to name.trim(),
                                "age" to age.trim(),
                                "email" to email.trim(),
                                "phone" to phone.trim(),
                                "location" to location.trim(),
                                "roles" to roles.sorted().joinToString(", "),
                                "work_mode" to workMode,
                                "employment_type" to employmentType,
                                "salary_range" to salaryRange,
                                "education" to education.trim(),
                                "experience" to experience.trim(),
                                "skills" to skills.trim(),
                                "summary" to summary.trim(),
                                "resume_choice" to resumeChoice,
                                "resume_text" to resumeText.trim(),
                                "resume_file_path" to resumeFilePath,
                                "resume_file_name" to resumeFileName,
                                "resume_file_mime" to resumeFileMime
                            )
                        )
                    },
                    enabled = !scanBusy,
                    modifier = Modifier.weight(1f).heightIn(min = 54.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Emerald, contentColor = OnAccent),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Text(if (page == 3) "Finish setup" else "Continue", fontSize = 15.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
        Text("No resume? Choose Build one instead. You can edit your profile and resume later.", color = TextMuted, fontSize = 11.sp)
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
        textStyle = MaterialTheme.typography.bodyLarge,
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
        Modifier.fillMaxSize().background(Ink).systemBarsPadding().padding(24.dp),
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
            Text("Apply Assistant setup", color = TextPrimary, fontWeight = FontWeight.Bold)
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    "Your resume is ready. Choose the job platforms you want quick access to from Discover.",
                    color = TextMuted,
                    fontSize = 12.sp
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("Enable Apply Assistant", color = TextPrimary, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                        Text("Prepare applications and track real submissions.", color = TextMuted, fontSize = 12.sp)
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
                        "Selecting a platform does not connect or sign in to your account. HCO opens that job source, helps prepare your resume and details, then records a submission only after you confirm it on the official site. Direct automated submission needs an authorized platform integration; HCO will not bypass site protections.",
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
            ) { Text("Save Apply Assistant setup") }
        },
        dismissButton = {
            TextButton(onClick = { onSave(false, emptySet()) }) {
                Text("Not now", color = TextMuted)
            }
        }
    )
}

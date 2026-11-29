package com.krypticslade.humzacareer.ui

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

@Composable
fun HcoWelcomeScreen(onFinished: () -> Unit) {
    var showCredit by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        delay(850)
        showCredit = true
        delay(1450)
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
            BrandGlyph()
            AnimatedVisibility(visible = true, enter = fadeIn() + scaleIn()) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        "HUMZA CAREER OS",
                        color = TextPrimary,
                        fontSize = 24.sp,
                        fontWeight = FontWeight.Black,
                        letterSpacing = 1.1.sp
                    )
                    Text("Your Career. Your Command.", color = Emerald, fontSize = 13.sp)
                }
            }
            AnimatedVisibility(visible = showCredit, enter = fadeIn() + scaleIn()) {
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text("Made by Humza Warsi (Kryptic Slade) ✨✨", color = TextMuted, fontSize = 11.sp)
                }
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
            Modifier.weight(1f),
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
                        HcoInput(resumeText, { resumeText = it }, "Paste resume text (optional)", minLines = 5)
                        Text("You can still edit each section and export a fresh PDF in Career Studio.", color = TextMuted, fontSize = 10.sp)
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
                            "resume_text" to resumeText.trim()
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

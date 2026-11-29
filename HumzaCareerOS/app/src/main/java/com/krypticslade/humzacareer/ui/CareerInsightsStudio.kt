package com.krypticslade.humzacareer.ui

import android.content.SharedPreferences
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.krypticslade.humzacareer.data.*

@Composable
fun CareerInsightsStudio(
    prefs: SharedPreferences,
    opportunities: List<Opportunity>,
    onUpdate: (Opportunity) -> Unit
) {
    var emailText by rememberSaveable { mutableStateOf("") }
    var emailResult by remember { mutableStateOf<CareerEmailInsight?>(null) }
    var selectedId by rememberSaveable { mutableStateOf(0L) }
    var pickerOpen by remember { mutableStateOf(false) }
    var showReview by remember { mutableStateOf(false) }
    var acknowledged by remember { mutableStateOf(false) }
    val selected = opportunities.firstOrNull { it.id == selectedId } ?: opportunities.firstOrNull()
    val resumeText = listOf(
        prefs.getString("profile_summary", "").orEmpty(),
        prefs.getString("profile_education", "").orEmpty(),
        prefs.getString("profile_experience", "").orEmpty(),
        prefs.getString("profile_skills", "").orEmpty(),
        prefs.getString("resume_source_text", "").orEmpty()
    ).joinToString("\n")
    val matches = remember(opportunities, resumeText) {
        opportunities.filter { it.description.isNotBlank() && resumeText.isNotBlank() }
            .map { it to ResumeJobIntelligence.analyze(it.description, resumeText) }
            .sortedByDescending { it.second.coveragePercent }.take(5)
    }
    val submitted = opportunities.count { it.status in setOf("Submitted", "Assessment", "Interview", "Offer", "Rejected", "Withdrawn") }
    val responses = opportunities.count { it.status in setOf("Assessment", "Interview", "Offer", "Rejected") }
    val averageFit = opportunities.map { it.matchScore }.filter { it > 0 }.takeIf { it.isNotEmpty() }?.average()?.toInt() ?: 0

    Column(Modifier.fillMaxSize().background(Ink)) {
        LazyColumn(
            verticalArrangement = Arrangement.spacedBy(14.dp),
            contentPadding = PaddingValues(bottom = 28.dp)
        ) {
            item {
                InsightCard("CAREER PERFORMANCE", "Your real CRM data, not estimated promises") {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        InsightMetric("Tracked", opportunities.size.toString(), Modifier.weight(1f))
                        InsightMetric("Submitted", submitted.toString(), Modifier.weight(1f))
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        InsightMetric("Responses", responses.toString(), Modifier.weight(1f))
                        InsightMetric("Average job fit", if (averageFit == 0) "—" else averageFit.toString() + "%", Modifier.weight(1f))
                    }
                    Text(
                        if (submitted > 0) "Response milestones: " + responses + " of " + submitted + " submitted applications have an assessment, interview, offer or rejection recorded."
                        else "As you record real applications, HCO will calculate response milestones here.",
                        color = TextMuted, fontSize = 15.sp, lineHeight = 20.sp
                    )
                    Text("Fit values are matching estimates, not an ATS score or guarantee of eligibility.", color = TextMuted, fontSize = 13.sp)
                }
            }
            item {
                InsightCard("RESUME ↔ JOB MATCH", "Explainable keyword coverage against the saved profile") {
                    if (matches.isEmpty()) {
                        Text("Save resume details and import or add job descriptions to see skill coverage.", color = TextMuted, fontSize = 15.sp)
                    } else {
                        matches.forEach { pair ->
                            val job = pair.first
                            val match = pair.second
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(job.role + " · " + job.company, color = TextPrimary, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
                                Text(
                                    match.coveragePercent.toString() + "% keyword coverage · " +
                                        match.matchedKeywords.size + " present · " + match.missingKeywords.size + " to review",
                                    color = Emerald, fontSize = 14.sp, fontWeight = FontWeight.Bold
                                )
                                Text("Present: " + match.matchedKeywords.take(8).joinToString(", ").ifBlank { "None detected" }, color = TextMuted, fontSize = 14.sp)
                                Text("Potential gaps: " + match.missingKeywords.take(8).joinToString(", ").ifBlank { "No gaps detected in sampled keywords" },
                                    color = if (match.missingKeywords.isEmpty()) Emerald else Amber, fontSize = 14.sp)
                            }
                        }
                    }
                }
            }
            item {
                InsightCard("SALARY & STIPEND INTELLIGENCE", "Normalize only clearly INR-denominated monthly amounts") {
                    val salaryRows = opportunities.mapNotNull { item ->
                        CareerSalaryIntelligence.parseMonthlyInr(item.stipend)?.let { item to it }
                    }
                    if (salaryRows.isEmpty()) {
                        Text("No saved listing has a recognizable INR amount and pay period. HCO will not guess currency or foreign exchange.", color = TextMuted, fontSize = 15.sp)
                    } else salaryRows.take(8).forEach { pair ->
                        val job = pair.first
                        val salary = pair.second
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text(job.role, color = TextPrimary, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                                Text(job.company + " · source period: " + salary.sourcePeriod, color = TextMuted, fontSize = 13.sp)
                            }
                            val amount = if (salary.minimumMonthly == salary.maximumMonthly)
                                "₹" + salary.minimumMonthly + "/mo"
                            else "₹" + salary.minimumMonthly + "–₹" + salary.maximumMonthly + "/mo"
                            Text(amount, color = Emerald, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                    Text("Monthly equivalents use daily × 26, weekly × 52/12 or annual ÷ 12. Check the written terms.", color = TextMuted, fontSize = 13.sp)
                }
            }
            item {
                InsightCard("COMPANY & LISTING INTELLIGENCE", "Evidence signals and warnings, never a fake verification badge") {
                    if (opportunities.isEmpty()) {
                        Text("Add or discover an opportunity to inspect its source and verification warnings.", color = TextMuted, fontSize = 15.sp)
                    } else opportunities.take(6).forEach { item ->
                        val signals = CompanyIntelligence.assess(item)
                        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Text(item.company + " · " + item.role, color = TextPrimary, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                            Text("Domain: " + signals.domain + " · " + signals.sourceSignal, color = Emerald, fontSize = 13.sp)
                            Text(signals.warnings.take(2).joinToString("  •  "), color = if (item.riskLevel == "High risk") RedSoft else TextMuted, fontSize = 13.sp)
                        }
                    }
                }
            }
            item {
                InsightCard("EMAIL INTELLIGENCE", "Paste an application email. Classification stays on this device.") {
                    OutlinedTextField(
                        value = emailText,
                        onValueChange = { emailText = it; emailResult = null },
                        modifier = Modifier.fillMaxWidth(),
                        minLines = 4,
                        maxLines = 8,
                        label = { Text("Application email or message") },
                        textStyle = androidx.compose.ui.text.TextStyle(color = TextPrimary, fontSize = 16.sp),
                        shape = RoundedCornerShape(14.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = Emerald, unfocusedBorderColor = Line,
                            focusedLabelColor = Emerald, unfocusedLabelColor = TextMuted,
                            focusedTextColor = TextPrimary, unfocusedTextColor = TextPrimary,
                            cursorColor = Emerald, focusedContainerColor = Panel, unfocusedContainerColor = Panel
                        )
                    )
                    Button(
                        onClick = { emailResult = CareerEmailIntelligence.analyze(emailText) },
                        enabled = emailText.trim().length >= 20,
                        modifier = Modifier.fillMaxWidth().heightIn(min = 54.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Emerald, contentColor = OnAccent),
                        shape = RoundedCornerShape(14.dp)
                    ) { Text("Analyze email update", fontSize = 16.sp, fontWeight = FontWeight.Bold) }
                    emailResult?.let { result ->
                        Surface(color = PanelSoft, shape = RoundedCornerShape(14.dp), border = BorderStroke(1.dp, Line)) {
                            Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                                Text(result.category, color = TextPrimary, fontSize = 19.sp, fontWeight = FontWeight.Bold)
                                Text("Heuristic confidence: " + result.confidence + "% · review before saving", color = Emerald, fontSize = 14.sp)
                                if (result.matchedSignals.isNotEmpty()) Text("Signals: " + result.matchedSignals.joinToString(", "), color = TextMuted, fontSize = 14.sp)
                                if (result.reference.isNotBlank()) Text("Possible reference: " + result.reference, color = TextPrimary, fontSize = 14.sp)
                                Text(result.nextStep, color = TextMuted, fontSize = 15.sp, lineHeight = 20.sp)
                                if (result.suggestedStatus != null && selected != null) {
                                    OutlinedButton(
                                        onClick = { pickerOpen = true },
                                        modifier = Modifier.fillMaxWidth(),
                                        border = BorderStroke(1.dp, Line),
                                        shape = RoundedCornerShape(12.dp)
                                    ) { Text("CRM record: " + selected.company + " · " + selected.role, color = TextPrimary, fontSize = 14.sp) }
                                    DropdownMenu(expanded = pickerOpen, onDismissRequest = { pickerOpen = false }) {
                                        opportunities.forEach { item ->
                                            DropdownMenuItem(
                                                text = { Text(item.company + " · " + item.role, color = TextPrimary) },
                                                onClick = { selectedId = item.id; pickerOpen = false }
                                            )
                                        }
                                    }
                                    Button(
                                        onClick = { acknowledged = false; showReview = true },
                                        modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp),
                                        colors = ButtonDefaults.buttonColors(containerColor = Emerald, contentColor = OnAccent)
                                    ) { Text("Review CRM update", fontWeight = FontWeight.Bold) }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showReview && emailResult != null && selected != null) {
        val result = emailResult!!
        val target = result.suggestedStatus
        val evidence = "Email confirmation reviewed: " + result.matchedSignals.joinToString().ifBlank { result.category }
        val canApply = when (target) {
            "Submitted" -> ApplicationWorkflow.canConfirmSubmission(selected.status, acknowledged, evidence)
            null -> false
            else -> ApplicationWorkflow.canMove(selected.status, target)
        }
        AlertDialog(
            onDismissRequest = { showReview = false },
            containerColor = Panel,
            title = { Text("Approve CRM update?", color = TextPrimary, fontSize = 20.sp, fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(9.dp)) {
                    Text(selected.company + " · " + selected.role, color = TextPrimary, fontSize = 16.sp)
                    Text("Email classification: " + result.category, color = Emerald, fontSize = 15.sp)
                    Text("Proposed stage: " + (target ?: "No change"), color = TextPrimary, fontSize = 15.sp)
                    if (target == "Submitted") {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Checkbox(checked = acknowledged, onCheckedChange = { acknowledged = it })
                            Text("I reviewed the email and it confirms the application was received.", color = TextPrimary, fontSize = 14.sp)
                        }
                    }
                    Text("HCO saves this only after your approval. It will not send, delete or reply to the email.", color = TextMuted, fontSize = 14.sp)
                    if (!canApply) Text(
                        if (target == "Submitted") "Confirm the email evidence and ensure this record is at a pre-submission stage."
                        else "The selected record cannot move directly to this stage. Update its pipeline stage first.",
                        color = Amber, fontSize = 13.sp
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val note = "Email intelligence · " + result.category +
                            (if (result.reference.isNotBlank()) " · reference " + result.reference else "")
                        onUpdate(selected.copy(
                            status = target ?: selected.status,
                            confirmation = if (target == "Submitted") evidence else selected.confirmation,
                            notes = (selected.notes + "\n" + note).trim().take(4000)
                        ))
                        showReview = false
                        emailText = ""
                        emailResult = null
                    },
                    enabled = canApply,
                    colors = ButtonDefaults.buttonColors(containerColor = Emerald, contentColor = OnAccent)
                ) { Text("Approve and save") }
            },
            dismissButton = { TextButton(onClick = { showReview = false }) { Text("Cancel", color = TextMuted) } }
        )
    }
}

@Composable
private fun InsightCard(
    heading: String,
    subtitle: String,
    content: @Composable ColumnScope.() -> Unit
) {
    Surface(color = Panel, shape = RoundedCornerShape(18.dp), border = BorderStroke(1.dp, Line)) {
        Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(heading, color = Emerald, fontSize = 14.sp, fontWeight = FontWeight.Bold, letterSpacing = .8.sp)
                Text(subtitle, color = TextMuted, fontSize = 14.sp, lineHeight = 18.sp)
            }
            content()
        }
    }
}

@Composable
private fun InsightMetric(label: String, value: String, modifier: Modifier = Modifier) {
    Surface(modifier, color = PanelSoft, shape = RoundedCornerShape(13.dp)) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(value, color = TextPrimary, fontSize = 22.sp, fontWeight = FontWeight.Bold)
            Text(label, color = TextMuted, fontSize = 13.sp)
        }
    }
}

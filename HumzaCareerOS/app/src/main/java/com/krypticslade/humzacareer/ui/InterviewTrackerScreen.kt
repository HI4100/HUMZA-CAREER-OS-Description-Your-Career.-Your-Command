package com.krypticslade.humzacareer.ui

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Link
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.krypticslade.humzacareer.data.InterviewEvent
import com.krypticslade.humzacareer.data.InterviewRules
import com.krypticslade.humzacareer.data.Opportunity
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter

@Composable
fun InterviewTrackerScreen(
    interviews: List<InterviewEvent>,
    opportunities: List<Opportunity>,
    onSave: (InterviewEvent) -> Unit,
    onUpdate: (InterviewEvent) -> Unit,
    onDelete: (Long) -> Unit
) {
    var filter by rememberSaveable { mutableStateOf("Upcoming") }
    var editing by remember { mutableStateOf<InterviewEvent?>(null) }
    var adding by remember { mutableStateOf(false) }
    val now = System.currentTimeMillis()
    val visible = interviews.filter { event ->
        when (filter) {
            "Upcoming" -> InterviewRules.isUpcoming(event, now)
            "Past" -> event.deletedAt == 0L && event.scheduledAt < now
            else -> event.deletedAt == 0L
        }
    }.sortedBy { if (filter == "Past") -it.scheduledAt else it.scheduledAt }

    Column(Modifier.fillMaxSize().padding(horizontal = 18.dp)) {
        Spacer(Modifier.height(18.dp))
        Text("Interview tracker", color = MaterialTheme.colorScheme.onBackground, fontSize = 29.sp, fontWeight = FontWeight.Bold)
        Text("Schedule, prepare, record outcomes and never lose a follow-up.", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 14.sp)
        Spacer(Modifier.height(14.dp))
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            shape = RoundedCornerShape(18.dp)
        ) {
            Row(Modifier.fillMaxWidth().padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(interviews.count { InterviewRules.isUpcoming(it, now) }.toString() + " upcoming", fontSize = 20.sp, fontWeight = FontWeight.Bold)
                    Text("Keep meeting details and feedback in one place.", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 12.sp)
                }
                Button(onClick = { editing = null; adding = true }, colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)) {
                    Text("Add interview")
                }
            }
        }
        Spacer(Modifier.height(10.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf("Upcoming", "Past", "All").forEach { value ->
                FilterChip(selected = filter == value, onClick = { filter = value }, label = { Text(value) })
            }
        }
        Spacer(Modifier.height(9.dp))
        if (visible.isEmpty()) {
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), shape = RoundedCornerShape(16.dp)) {
                Column(Modifier.fillMaxWidth().padding(22.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    androidx.compose.material3.Icon(
                        Icons.Outlined.CalendarMonth, null,
                        modifier = Modifier.size(34.dp),
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Spacer(Modifier.height(8.dp))
                    Text("No interviews in this view", fontWeight = FontWeight.SemiBold)
                    Text(
                        "Add the date, meeting link and interviewer after you receive an invitation.",
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontSize = 13.sp
                    )
                }
            }
        } else {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(9.dp), contentPadding = PaddingValues(bottom = 26.dp)) {
                items(visible, key = { it.id }) { event ->
                    InterviewCard(
                        event = event,
                        onEdit = { editing = event },
                        onComplete = { onUpdate(event.copy(status = "Completed", updatedAt = System.currentTimeMillis())) },
                        onDelete = { onDelete(event.id) }
                    )
                }
            }
        }
    }

    if (adding || editing != null) {
        InterviewEditorDialog(
            initial = editing,
            opportunities = opportunities,
            onDismiss = { adding = false; editing = null },
            onSave = { event ->
                if (editing == null) onSave(event) else onUpdate(event)
                adding = false
                editing = null
            }
        )
    }
}

@Composable
private fun InterviewCard(
    event: InterviewEvent,
    onEdit: () -> Unit,
    onComplete: () -> Unit,
    onDelete: () -> Unit
) {
    val context = LocalContext.current
    val format = DateTimeFormatter.ofPattern("EEE, dd MMM yyyy · hh:mm a")
    val time = runCatching {
        Instant.ofEpochMilli(event.scheduledAt)
            .atZone(ZoneId.systemDefault())
            .toLocalDateTime()
            .format(format)
    }.getOrDefault("Time not set")

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        shape = RoundedCornerShape(17.dp)
    ) {
        Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(event.role, fontWeight = FontWeight.Bold, fontSize = 17.sp)
                    Text(event.company, color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 13.sp)
                }
                Text(event.status.uppercase(), color = MaterialTheme.colorScheme.primary, fontSize = 11.sp, fontWeight = FontWeight.Bold)
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                androidx.compose.material3.Icon(
                    Icons.Outlined.CalendarMonth, null,
                    modifier = Modifier.size(16.dp),
                    tint = MaterialTheme.colorScheme.primary
                )
                Spacer(Modifier.width(7.dp))
                Text(time + " · " + event.durationMinutes + " min", fontSize = 13.sp)
            }
            Text(event.mode + (if (event.interviewer.isBlank()) "" else " · " + event.interviewer), color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 13.sp)
            if (event.notes.isNotBlank()) Text(event.notes, fontSize = 13.sp)
            if (event.outcome.isNotBlank()) Text("Outcome: " + event.outcome, color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 13.sp)
            Row(horizontalArrangement = Arrangement.spacedBy(5.dp), verticalAlignment = Alignment.CenterVertically) {
                if (event.meetingLink.startsWith("https://")) {
                    OutlinedButton(onClick = {
                        runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(event.meetingLink))) }
                    }) {
                        androidx.compose.material3.Icon(Icons.Outlined.Link, null, modifier = Modifier.size(15.dp))
                        Spacer(Modifier.width(5.dp))
                        Text("Open meeting")
                    }
                }
                TextButton(onClick = onEdit) { Text("Edit") }
                if (event.status == "Scheduled" || event.status == "Rescheduled") {
                    TextButton(onClick = onComplete) { Text("Completed") }
                }
                TextButton(onClick = onDelete) { Text("Delete") }
            }
        }
    }
}

@Composable
private fun InterviewEditorDialog(
    initial: InterviewEvent?,
    opportunities: List<Opportunity>,
    onDismiss: () -> Unit,
    onSave: (InterviewEvent) -> Unit
) {
    var company by remember(initial) { mutableStateOf(initial?.company.orEmpty()) }
    var role by remember(initial) { mutableStateOf(initial?.role.orEmpty()) }
    var linkedOpportunityId by remember(initial) { mutableStateOf(initial?.opportunitySyncId.orEmpty()) }
    var date by remember(initial) {
        mutableStateOf(
            initial?.let {
                Instant.ofEpochMilli(it.scheduledAt).atZone(ZoneId.systemDefault()).toLocalDate().toString()
            } ?: LocalDate.now().plusDays(1).toString()
        )
    }
    var time by remember(initial) {
        mutableStateOf(
            initial?.let {
                Instant.ofEpochMilli(it.scheduledAt).atZone(ZoneId.systemDefault())
                    .toLocalTime().format(DateTimeFormatter.ofPattern("HH:mm"))
            } ?: "10:00"
        )
    }
    var duration by remember(initial) { mutableStateOf((initial?.durationMinutes ?: 45).toString()) }
    var mode by remember(initial) { mutableStateOf(initial?.mode ?: "Online") }
    var link by remember(initial) { mutableStateOf(initial?.meetingLink.orEmpty()) }
    var interviewer by remember(initial) { mutableStateOf(initial?.interviewer.orEmpty()) }
    var notes by remember(initial) { mutableStateOf(initial?.notes.orEmpty()) }
    var outcome by remember(initial) { mutableStateOf(initial?.outcome.orEmpty()) }
    var status by remember(initial) { mutableStateOf(initial?.status ?: "Scheduled") }
    var error by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial == null) "Schedule interview" else "Update interview") },
        text = {
            Column(
                Modifier.fillMaxWidth().heightIn(max = 560.dp).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(7.dp)
            ) {
                if (opportunities.isNotEmpty()) {
                    Text("LINK TO APPLICATION", color = MaterialTheme.colorScheme.primary, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    opportunities.filter { it.status in setOf("Submitted", "Assessment", "Interview") }.take(5).forEach { opportunity ->
                        FilterChip(
                            selected = linkedOpportunityId == opportunity.syncId,
                            onClick = {
                                linkedOpportunityId = opportunity.syncId
                                company = opportunity.company
                                role = opportunity.role
                            },
                            label = { Text(opportunity.company + " · " + opportunity.role.take(22)) }
                        )
                    }
                }
                OutlinedTextField(company, { company = it }, label = { Text("Company") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                OutlinedTextField(role, { role = it }, label = { Text("Role / interview round") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                Row(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                    OutlinedTextField(date, { date = it }, label = { Text("Date · YYYY-MM-DD") }, modifier = Modifier.weight(1.3f), singleLine = true)
                    OutlinedTextField(time, { time = it }, label = { Text("Time · HH:MM") }, modifier = Modifier.weight(1f), singleLine = true)
                }
                OutlinedTextField(duration, { duration = it.filter(Char::isDigit).take(3) }, label = { Text("Duration in minutes") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("Online", "Phone", "In-person").forEach { value ->
                        FilterChip(selected = mode == value, onClick = { mode = value }, label = { Text(value) })
                    }
                }
                OutlinedTextField(link, { link = it }, label = { Text("Meeting link / venue") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                OutlinedTextField(interviewer, { interviewer = it }, label = { Text("Interviewer / contact") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                OutlinedTextField(notes, { notes = it }, label = { Text("Preparation notes") }, modifier = Modifier.fillMaxWidth(), minLines = 2)
                OutlinedTextField(outcome, { outcome = it }, label = { Text("Feedback / outcome") }, modifier = Modifier.fillMaxWidth(), minLines = 2)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    InterviewRules.statuses.forEach { value ->
                        FilterChip(selected = status == value, onClick = { status = value }, label = { Text(value) })
                    }
                }
                if (error.isNotBlank()) Text(error, color = MaterialTheme.colorScheme.error, fontSize = 12.sp)
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    runCatching {
                        require(company.isNotBlank() && role.isNotBlank()) { "Add the company and role." }
                        val parsed = LocalDateTime.of(LocalDate.parse(date.trim()), LocalTime.parse(time.trim()))
                        val minutes = duration.toIntOrNull() ?: 45
                        require(InterviewRules.isValidDuration(minutes)) { "Duration must be between 5 and 240 minutes." }
                        require(InterviewRules.canMove(initial?.status ?: "Scheduled", status)) { "That interview status change is not valid." }
                        if (link.isNotBlank()) require(link.startsWith("https://") || mode == "In-person") {
                            "Use a secure HTTPS meeting link, or choose In-person for a venue."
                        }
                        val meetingTime = parsed.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
                        val base = initial ?: InterviewEvent(company = company.trim(), role = role.trim(), scheduledAt = meetingTime)
                        onSave(
                            base.copy(
                                company = company.trim(),
                                role = role.trim(),
                                opportunitySyncId = linkedOpportunityId,
                                scheduledAt = meetingTime,
                                durationMinutes = minutes,
                                mode = mode,
                                meetingLink = link.trim(),
                                interviewer = interviewer.trim(),
                                notes = notes.trim(),
                                outcome = outcome.trim(),
                                status = status,
                                updatedAt = System.currentTimeMillis()
                            )
                        )
                    }.onFailure { error = it.message ?: "Check the interview details." }
                },
                enabled = company.isNotBlank() && role.isNotBlank()
            ) { Text("Save interview") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

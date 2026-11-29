package com.krypticslade.humzacareer.ui

import android.content.Context

import android.content.ClipData
import android.content.ClipboardManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Security
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.krypticslade.humzacareer.data.ApplicationWorkflow
import com.krypticslade.humzacareer.data.Opportunity
import java.io.File
import java.io.FileInputStream

@Composable
fun HcoAssistedApplicationDialog(
    opportunity: Opportunity,
    resumeAvailable: Boolean,
    resumeFilePath: String,
    candidateName: String,
    resumeProfileLines: List<String>,
    onUpdate: (Opportunity) -> Unit,
    onOpenUrl: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val attachedFile = remember(resumeFilePath) {
        resumeFilePath.takeIf { it.isNotBlank() }?.let(::File)?.takeIf { it.isFile }
    }
    val mimeType = remember(attachedFile) {
        when (attachedFile?.extension?.lowercase()) {
            "pdf" -> "application/pdf"
            "docx" -> "application/vnd.openxmlformats-officedocument.wordprocessingml.document"
            "txt" -> "text/plain"
            "png" -> "image/png"
            "jpg", "jpeg" -> "image/jpeg"
            "webp" -> "image/webp"
            else -> "application/pdf"
        }
    }
    val exportName = remember(attachedFile, candidateName) {
        attachedFile?.name ?: candidateName.ifBlank { "Career" } + "-Resume.pdf"
    }
    var status by remember(opportunity.id) { mutableStateOf(opportunity.status) }
    var openedOfficialPage by remember(opportunity.id) { mutableStateOf(false) }
    var exportMessage by remember { mutableStateOf("") }
    var showSubmissionConfirm by remember { mutableStateOf(false) }
    var acknowledged by remember { mutableStateOf(false) }
    var evidence by remember { mutableStateOf("") }

    val exportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument(mimeType)
    ) { uri ->
        if (uri != null) {
            runCatching {
                val output = context.contentResolver.openOutputStream(uri)
                    ?: error("The selected destination could not be opened.")
                output.use { stream ->
                    if (attachedFile != null) {
                        FileInputStream(attachedFile).use { input -> input.copyTo(stream) }
                    } else {
                        PdfExporter.write(
                            stream,
                            candidateName,
                            "HCO Career Resume",
                            resumeProfileLines
                        )
                    }
                }
                exportMessage = "Resume exported. Attach this file on the official application page."
            }.onFailure {
                exportMessage = "Resume export failed: ${it.message ?: "unknown error"}"
            }
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Panel,
        title = {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("Application assistant", color = TextPrimary, fontSize = 21.sp, fontWeight = FontWeight.Bold)
                Text("${opportunity.role} · ${opportunity.company}", color = TextMuted, fontSize = 13.sp)
            }
        },
        text = {
            Column(
                Modifier.fillMaxWidth().heightIn(max = 560.dp).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Surface(color = AccentSurface, shape = RoundedCornerShape(14.dp), border = BorderStroke(1.dp, AccentBorder)) {
                    Row(Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Outlined.Security, null, tint = Emerald, modifier = Modifier.size(20.dp))
                        Spacer(Modifier.size(9.dp))
                        Column(Modifier.weight(1f)) {
                            Text("ASSISTED APPLY MODE", color = Emerald, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            Text("Prepare, open the official form and track the actual outcome.", color = TextMuted, fontSize = 12.sp)
                        }
                    }
                }
                Text("YOUR CHECKLIST", color = Emerald, fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
                val copyProfile = remember(candidateName, resumeProfileLines) {
                    buildString {
                        if (candidateName.isNotBlank()) appendLine("Name: " + candidateName)
                        resumeProfileLines.forEach { appendLine(it) }
                    }.trim()
                }
                OutlinedButton(
                    onClick = {
                        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                        clipboard.setPrimaryClip(ClipData.newPlainText("HCO application profile", copyProfile))
                        exportMessage = "Profile details copied. Paste them into the official application form and review each field."
                    },
                    enabled = copyProfile.isNotBlank(),
                    modifier = Modifier.fillMaxWidth().heightIn(min = 50.dp),
                    border = BorderStroke(1.dp, Line),
                    shape = RoundedCornerShape(13.dp)
                ) {
                    Icon(Icons.Outlined.ContentCopy, null, tint = Emerald, modifier = Modifier.size(17.dp))
                    Spacer(Modifier.size(7.dp))
                    Text("Copy my application details", color = TextPrimary, fontSize = 13.sp)
                }
                ApplyChecklistLine("Resume available", resumeAvailable)
                ApplyChecklistLine("Job details saved", opportunity.company.isNotBlank() && opportunity.role.isNotBlank())
                ApplyChecklistLine("Official apply URL added", ApplicationWorkflow.canOpenOfficialApplyPage(opportunity.url))
                if (!resumeAvailable) {
                    Text("Create or upload a resume in Career Studio before preparing this application.", color = Amber, fontSize = 12.sp)
                }
                OutlinedButton(
                    onClick = {
                        if (resumeAvailable) exportLauncher.launch(exportName)
                    },
                    enabled = resumeAvailable,
                    modifier = Modifier.fillMaxWidth().heightIn(min = 50.dp),
                    border = BorderStroke(1.dp, Emerald),
                    shape = RoundedCornerShape(13.dp)
                ) {
                    Icon(Icons.Outlined.Description, null, tint = Emerald, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.size(8.dp))
                    Text(if (attachedFile == null) "Export resume PDF" else "Copy resume to Downloads", color = Emerald, fontSize = 14.sp)
                }
                if (exportMessage.isNotBlank()) Text(exportMessage, color = Emerald, fontSize = 12.sp)
                Button(
                    onClick = {
                        val next = if (status in setOf("Discovered", "Shortlisted", "Follow-up Required")) "Preparing" else status
                        onUpdate(opportunity.copy(status = next))
                        status = next
                    },
                    enabled = resumeAvailable && ApplicationWorkflow.canPrepare(status) && status !in setOf("Preparing", "Awaiting Approval"),
                    modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Emerald, contentColor = OnAccent),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Icon(Icons.Filled.CheckCircle, null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.size(7.dp))
                    Text("Prepare this application", fontSize = 14.sp, fontWeight = FontWeight.Bold)
                }
                if (status == "Preparing") {
                    Button(
                        onClick = {
                            onUpdate(opportunity.copy(status = "Awaiting Approval"))
                            status = "Awaiting Approval"
                        },
                        modifier = Modifier.fillMaxWidth().heightIn(min = 50.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = PanelSoft, contentColor = Emerald),
                        shape = RoundedCornerShape(13.dp)
                    ) { Text("Mark ready to apply", fontSize = 14.sp, fontWeight = FontWeight.Bold) }
                }
                Surface(color = Panel, shape = RoundedCornerShape(13.dp), border = BorderStroke(1.dp, Line)) {
                    Column(Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                        Text("OFFICIAL APPLICATION PAGE", color = TextPrimary, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        Text(
                            if (ApplicationWorkflow.canOpenOfficialApplyPage(opportunity.url)) {
                                "HCO will open the exact URL saved with this listing. Complete the form on the employer or job platform's website."
                            } else {
                                "Add the employer's official application URL to this job listing to continue."
                            },
                            color = TextMuted,
                            fontSize = 12.sp,
                            lineHeight = 17.sp
                        )
                        OutlinedButton(
                            onClick = {
                                if (status == "Preparing") {
                                    onUpdate(opportunity.copy(status = "Awaiting Approval"))
                                    status = "Awaiting Approval"
                                }
                                onOpenUrl(opportunity.url)
                                openedOfficialPage = true
                            },
                            enabled = ApplicationWorkflow.canOpenOfficialApplyPage(opportunity.url) &&
                                status in setOf("Preparing", "Awaiting Approval", "Follow-up Required"),
                            modifier = Modifier.fillMaxWidth().heightIn(min = 50.dp),
                            border = BorderStroke(1.dp, Line),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text("Open official application page", color = TextPrimary, fontSize = 13.sp)
                            Spacer(Modifier.size(7.dp))
                            Icon(Icons.Filled.OpenInNew, null, tint = Emerald, modifier = Modifier.size(16.dp))
                        }
                    }
                }
                Text("CURRENT STATUS: ${status.uppercase()}", color = Emerald, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                Text(
                    "Portal connection: assisted mode. HCO does not have candidate-side submission access to these selected portals. You complete the official form yourself; HCO never claims it submitted on your behalf.",
                    color = TextMuted,
                    fontSize = 11.sp,
                    lineHeight = 16.sp
                )
                Button(
                    onClick = { showSubmissionConfirm = true },
                    enabled = openedOfficialPage && status in setOf("Preparing", "Awaiting Approval", "Follow-up Required"),
                    modifier = Modifier.fillMaxWidth().heightIn(min = 50.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = PanelSoft, contentColor = Emerald),
                    shape = RoundedCornerShape(13.dp)
                ) { Text("I submitted this application", fontSize = 14.sp, fontWeight = FontWeight.Bold) }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Done", color = Emerald, fontSize = 14.sp) }
        }
    )

    if (showSubmissionConfirm) {
        AlertDialog(
            onDismissRequest = { showSubmissionConfirm = false },
            containerColor = Panel,
            title = { Text("Confirm real submission", color = TextPrimary, fontSize = 20.sp) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        "Only continue after you have pressed Submit on the official site and seen its confirmation.",
                        color = TextMuted,
                        fontSize = 13.sp,
                        lineHeight = 18.sp
                    )
                    OutlinedTextField(
                        value = evidence,
                        onValueChange = { evidence = it.take(500) },
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text("Confirmation ID or evidence note") },
                        minLines = 2
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(
                            checked = acknowledged,
                            onCheckedChange = { acknowledged = it },
                            colors = CheckboxDefaults.colors(checkedColor = Emerald)
                        )
                        Text("I personally verified this submission.", color = TextPrimary, fontSize = 12.sp)
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onUpdate(opportunity.copy(status = "Submitted", confirmation = evidence.trim()))
                        status = "Submitted"
                        showSubmissionConfirm = false
                        onDismiss()
                    },
                    enabled = ApplicationWorkflow.canConfirmSubmission(status, acknowledged, evidence),
                    colors = ButtonDefaults.buttonColors(containerColor = Emerald, contentColor = OnAccent)
                ) { Text("Record submission") }
            },
            dismissButton = {
                TextButton(onClick = { showSubmissionConfirm = false }) { Text("Not yet", color = TextMuted) }
            }
        )
    }
}

@Composable
private fun ApplyChecklistLine(label: String, complete: Boolean) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(
            if (complete) Icons.Filled.CheckCircle else Icons.Outlined.Description,
            contentDescription = null,
            tint = if (complete) Emerald else TextMuted,
            modifier = Modifier.size(18.dp)
        )
        Spacer(Modifier.size(8.dp))
        Text(label, color = if (complete) TextPrimary else TextMuted, fontSize = 13.sp)
    }
}

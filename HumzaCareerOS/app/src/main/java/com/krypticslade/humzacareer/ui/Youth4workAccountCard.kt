package com.krypticslade.humzacareer.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.krypticslade.humzacareer.data.Youth4workAccountRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun Youth4workAccountCard(
    repository: Youth4workAccountRepository,
    connectionVersion: Int,
    onOpenAuthorization: (String) -> Unit,
    onSyncApplications: (List<com.krypticslade.humzacareer.data.Opportunity>) -> Unit
) {
    var connected by remember(repository, connectionVersion) {
        mutableStateOf(repository.isConnected)
    }
    var busy by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf("") }
    var selectedResume by remember { mutableStateOf<Uri?>(null) }
    var selectedResumeName by remember { mutableStateOf("") }
    var confirmResumeUpload by remember { mutableStateOf(false) }
    var nativeAutoApplyChoice by remember { mutableStateOf<Boolean?>(null) }
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val resumePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            selectedResume = uri
            selectedResumeName = readDisplayName(context, uri)
            confirmResumeUpload = true
        }
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        shape = RoundedCornerShape(18.dp)
    ) {
        Column(
            Modifier.fillMaxWidth().padding(15.dp),
            verticalArrangement = Arrangement.spacedBy(9.dp)
        ) {
            Text(
                "YOUTH4WORK · JOB SEARCH & APPLY",
                color = MaterialTheme.colorScheme.primary,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold
            )
            Text(
                "Search Indian jobs and internships from Youth4work's public feed. Connect your own account to apply to one selected Youth4work job after an explicit confirmation.",
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontSize = 13.sp
            )
            if (connected) {
                Text(
                    repository.connectionLabel(),
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    "Granted access: " + repository.connectionPermissions(),
                    color = MaterialTheme.colorScheme.primary,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    "HCO uses the provider's OAuth permission. Your password is entered only on Youth4work's sign-in page. Each application is a separate action; this does not enable bulk applications.",
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontSize = 12.sp
                )
                OutlinedButton(
                    onClick = {
                        message = ""
                        resumePicker.launch(
                            arrayOf(
                                "application/pdf",
                                "application/msword",
                                "application/vnd.openxmlformats-officedocument.wordprocessingml.document",
                                "text/plain"
                            )
                        )
                    },
                    enabled = !busy,
                    modifier = Modifier.fillMaxWidth()
                ) { Text("Choose resume to upload to Youth4work") }
                Text(
                    "Your selected file is uploaded to your Youth4work job-seeker profile only after you confirm below. The provider allows PDF, DOC, DOCX or TXT files under 5 MB.",
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontSize = 12.sp
                )
                Text(
                    "YOUTH4WORK NATIVE AUTO-APPLY",
                    color = MaterialTheme.colorScheme.primary,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    "This is the provider's own matching/auto-apply feature, not HCO's per-job approval queue. Enabling it may let Youth4work apply based on its own settings without asking you for each individual job.",
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontSize = 12.sp
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = { nativeAutoApplyChoice = true },
                        enabled = !busy,
                        modifier = Modifier.weight(1f)
                    ) { Text("Review enable") }
                    OutlinedButton(
                        onClick = { nativeAutoApplyChoice = false },
                        enabled = !busy,
                        modifier = Modifier.weight(1f)
                    ) { Text("Review disable") }
                }
                Button(
                    onClick = {
                        busy = true
                        message = "Reading applications from Youth4work…"
                        scope.launch {
                            val result = runCatching {
                                withContext(Dispatchers.IO) { repository.listMyApplications() }
                            }
                            busy = false
                            result.onSuccess { applications ->
                                onSyncApplications(applications)
                                message = applications.size.toString() + " application record(s) received from Youth4work."
                            }.onFailure {
                                message = it.message ?: "Could not read your Youth4work applications."
                            }
                        }
                    },
                    enabled = !busy,
                    modifier = Modifier.fillMaxWidth()
                ) { Text("Sync my Youth4work applications") }
                OutlinedButton(
                    onClick = {
                        repository.disconnectOnThisDevice()
                        connected = false
                        message = "Disconnected on this device. Manage or revoke provider access from your Youth4work account."
                    },
                    enabled = !busy,
                    modifier = Modifier.fillMaxWidth()
                ) { Text("Disconnect on this device") }
            } else {
                Button(
                    onClick = {
                        busy = true
                        message = "Preparing secure sign-in…"
                        scope.launch {
                            val result = runCatching {
                                withContext(Dispatchers.IO) { repository.createAuthorizationUrl() }
                            }
                            busy = false
                            result.onSuccess { url ->
                                message = "Opening Youth4work's official authorization page."
                                onOpenAuthorization(url)
                            }.onFailure {
                                message = it.message ?: "Could not start Youth4work sign-in."
                            }
                        }
                    },
                    enabled = !busy,
                    modifier = Modifier.fillMaxWidth()
                ) { Text(if (busy) "Connecting…" else "Connect Youth4work account") }
                Text(
                    "You review the app name and permissions on Youth4work before approving. HCO never asks for your Youth4work password.",
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontSize = 12.sp
                )
            }
            if (message.isNotBlank()) {
                Text(message, color = MaterialTheme.colorScheme.primary, fontSize = 12.sp)
            }
        }
    }

    if (nativeAutoApplyChoice != null) {
        val enabled = nativeAutoApplyChoice == true
        AlertDialog(
            onDismissRequest = { nativeAutoApplyChoice = null },
            title = {
                Text(if (enabled) "Enable Youth4work's own auto-apply?" else "Disable Youth4work's own auto-apply?")
            },
            text = {
                Text(
                    if (enabled) {
                        "You are asking Youth4work to enable its own auto-apply setting for your account. The provider may apply to matching jobs according to the filters/settings on your profile. This is separate from HCO, does not extend to other platforms, and is not a per-job HCO approval. Youth4work's daily application limit and account rules still apply. Continue only if you understand that the provider may submit applications without another HCO prompt."
                    } else {
                        "You are asking Youth4work to turn off its native auto-apply setting. HCO's separate single-job flow will still require your approval for each application."
                    }
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        nativeAutoApplyChoice = null
                        busy = true
                        message = if (enabled) "Requesting Youth4work auto-apply enable…" else "Requesting Youth4work auto-apply disable…"
                        scope.launch {
                            val result = runCatching {
                                withContext(Dispatchers.IO) { repository.setNativeAutoApply(enabled) }
                            }
                            message = result.getOrElse { it.message ?: "Could not update the provider setting." }
                            busy = false
                        }
                    },
                    enabled = !busy
                ) { Text(if (enabled) "Confirm enable" else "Confirm disable") }
            },
            dismissButton = {
                TextButton(onClick = { nativeAutoApplyChoice = null }) { Text("Cancel") }
            }
        )
    }

    if (confirmResumeUpload && selectedResume != null) {
        AlertDialog(
            onDismissRequest = {
                confirmResumeUpload = false
                selectedResume = null
            },
            title = { Text("Upload resume to Youth4work?") },
            text = {
                Text(
                    "HCO will send the selected file (" + selectedResumeName +
                        ") to your connected Youth4work profile. The file must be under 5 MB. The resume may be visible to employers according to your Youth4work profile and application settings."
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        val uri = selectedResume
                        val fileName = selectedResumeName
                        confirmResumeUpload = false
                        if (uri != null) {
                            busy = true
                            message = "Uploading your selected resume…"
                            scope.launch {
                                val result = runCatching {
                                    withContext(Dispatchers.IO) {
                                        val bytes = readSelectedFile(context, uri)
                                        repository.uploadResume(fileName, bytes)
                                    }
                                }
                                message = result.getOrElse { it.message ?: "Resume upload failed." }
                                busy = false
                                selectedResume = null
                            }
                        }
                    },
                    enabled = !busy
                ) { Text("Upload resume") }
            },
            dismissButton = {
                TextButton(onClick = {
                    confirmResumeUpload = false
                    selectedResume = null
                }) { Text("Cancel") }
            }
        )
    }
}

private fun readDisplayName(context: Context, uri: Uri): String {
    val name = runCatching {
        context.contentResolver.query(
            uri,
            arrayOf(OpenableColumns.DISPLAY_NAME),
            null,
            null,
            null
        )?.use { cursor ->
            if (cursor.moveToFirst()) cursor.getString(0) else null
        }
    }.getOrNull()
    return name?.takeIf { it.isNotBlank() } ?: "resume.pdf"
}

private fun readSelectedFile(context: Context, uri: Uri): ByteArray {
    val output = java.io.ByteArrayOutputStream()
    val input = context.contentResolver.openInputStream(uri)
        ?: error("The selected file could not be read.")
    input.use { stream ->
        val buffer = ByteArray(8 * 1024)
        var total = 0
        while (true) {
            val count = stream.read(buffer)
            if (count < 0) break
            total += count
            require(total <= 5 * 1024 * 1024) { "Choose a resume file smaller than 5 MB." }
            output.write(buffer, 0, count)
        }
    }
    return output.toByteArray()
}

package com.krypticslade.humzacareer.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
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
    val scope = rememberCoroutineScope()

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
                    "HCO uses the provider's OAuth permission. Your password is entered only on Youth4work's sign-in page. Each application is a separate action; this does not enable bulk applications.",
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontSize = 12.sp
                )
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
}

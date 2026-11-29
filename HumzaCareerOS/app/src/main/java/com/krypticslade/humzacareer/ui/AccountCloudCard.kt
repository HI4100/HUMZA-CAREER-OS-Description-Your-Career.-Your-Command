package com.krypticslade.humzacareer.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CloudDownload
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.krypticslade.humzacareer.data.HcoAccountRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun AccountCloudCard(
    repository: HcoAccountRepository,
    onSync: () -> Unit
) {
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var account by remember(repository) { mutableStateOf(repository.accountEmail().orEmpty()) }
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
                "HCO ACCOUNT & CLOUD SYNC",
                color = MaterialTheme.colorScheme.primary,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold
            )
            if (!repository.isConfigured) {
                Text(
                    "Cloud sign-in is included in the source but is not activated in this build. Add the Supabase project URL and public anon key to local Gradle properties, apply the Phase 3 SQL migration, then rebuild.",
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontSize = 13.sp
                )
            } else if (account.isNotBlank()) {
                Text("Signed in as " + account, fontWeight = FontWeight.SemiBold)
                Text(
                    "This workspace syncs its application and interview records to this account. Resume files and extracted resume text remain on this phone.",
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontSize = 13.sp
                )
                Button(
                    onClick = onSync,
                    enabled = !busy,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    androidx.compose.material3.Icon(Icons.Outlined.CloudDownload, null)
                    Spacer(Modifier.width(6.dp))
                    Text("Sync this workspace")
                }
                OutlinedButton(
                    onClick = {
                        busy = true
                        scope.launch {
                            val result = runCatching {
                                withContext(Dispatchers.IO) { repository.signOut() }
                            }
                            account = ""
                            password = ""
                            message = result.exceptionOrNull()?.message ?: "Signed out on this device."
                            busy = false
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                    enabled = !busy
                ) { Text("Sign out") }
            } else {
                Text(
                    "Create a secure account or sign in to sync this workspace across your own devices.",
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontSize = 13.sp
                )
                OutlinedTextField(
                    value = email,
                    onValueChange = { email = it },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("Email address") },
                    singleLine = true
                )
                OutlinedTextField(
                    value = password,
                    onValueChange = { password = it },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("Password · at least 8 characters") },
                    visualTransformation = PasswordVisualTransformation(),
                    singleLine = true
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = {
                            busy = true
                            scope.launch {
                                val result = runCatching {
                                    withContext(Dispatchers.IO) { repository.signIn(email, password) }
                                }
                                account = repository.accountEmail().orEmpty()
                                message = result.exceptionOrNull()?.message ?: "Signed in successfully."
                                password = ""
                                busy = false
                            }
                        },
                        enabled = !busy && email.contains("@") && password.isNotEmpty(),
                        modifier = Modifier.weight(1f)
                    ) { Text("Sign in") }
                    OutlinedButton(
                        onClick = {
                            busy = true
                            scope.launch {
                                val result = runCatching {
                                    withContext(Dispatchers.IO) { repository.signUp(email, password) }
                                }
                                message = result.getOrElse { it.message ?: "Could not create account." }
                                account = repository.accountEmail().orEmpty()
                                password = ""
                                busy = false
                            }
                        },
                        enabled = !busy && email.contains("@") && password.length >= 8,
                        modifier = Modifier.weight(1f)
                    ) { Text("Create account") }
                }
                TextButton(
                    onClick = {
                        busy = true
                        scope.launch {
                            val result = runCatching {
                                withContext(Dispatchers.IO) { repository.requestPasswordReset(email) }
                            }
                            message = result.fold(
                                { "Password reset email requested. Check your inbox." },
                                { it.message ?: "Reset request failed." }
                            )
                            busy = false
                        }
                    },
                    enabled = !busy && email.contains("@")
                ) { Text("Forgot password?") }
            }
            if (message.isNotBlank()) {
                Text(message, color = MaterialTheme.colorScheme.primary, fontSize = 12.sp)
            }
            if (busy) {
                Text("Working securely…", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 12.sp)
            }
        }
    }
}

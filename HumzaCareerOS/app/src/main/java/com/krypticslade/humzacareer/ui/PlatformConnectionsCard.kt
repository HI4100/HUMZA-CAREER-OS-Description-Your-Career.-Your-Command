package com.krypticslade.humzacareer.ui

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.OpenInNew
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
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private data class CareerPlatformGuide(
    val name: String,
    val url: String,
    val category: String,
    val accountSteps: String,
    val hcoAccess: String,
    val integration: String
)

private val careerPlatformGuides = listOf(
    CareerPlatformGuide(
        name = "LinkedIn",
        url = "https://www.linkedin.com/jobs/",
        category = "Job portal",
        accountSteps = "Open LinkedIn, choose Join now if you do not have an account, verify your email or phone, complete your profile, and add your current resume where LinkedIn supports it.",
        hcoAccess = "HCO can prepare a tailored resume and open the official listing. A normal LinkedIn member login does not grant HCO a job-application API permission.",
        integration = "Official partner access only; guided handoff in HCO"
    ),
    CareerPlatformGuide(
        name = "Indeed India",
        url = "https://in.indeed.com/",
        category = "Job portal",
        accountSteps = "Create or sign in to an Indeed account on Indeed India, verify the account, complete your profile and add a resume to your Indeed profile.",
        hcoAccess = "HCO opens the official application route and can offer Android Autofill for supported fields. Indeed Apply is a partner/employer integration, not a universal candidate OAuth permission.",
        integration = "Guided handoff; no general candidate auto-apply API"
    ),
    CareerPlatformGuide(
        name = "Naukri",
        url = "https://www.naukri.com/",
        category = "Indian job portal",
        accountSteps = "Register or sign in on Naukri, verify your contact details, complete your profile and upload your latest resume to your Naukri account.",
        hcoAccess = "HCO can prepare the job-specific resume and open Naukri's official job page. Signing in to Naukri does not authorize HCO to control the account.",
        integration = "Guided handoff; no approved HCO submission connector"
    ),
    CareerPlatformGuide(
        name = "Internshala",
        url = "https://internshala.com/",
        category = "Internships",
        accountSteps = "Create a student account on Internshala, verify your email, complete education and skills, then upload your resume in your profile.",
        hcoAccess = "HCO can prepare your internship resume and open the official application page. The application must be reviewed and submitted on Internshala.",
        integration = "Guided handoff; no approved HCO submission connector"
    ),
    CareerPlatformGuide(
        name = "Foundit",
        url = "https://www.foundit.in/",
        category = "Job portal",
        accountSteps = "Register or sign in on Foundit, verify your account, complete the profile and upload the resume you want employers to see.",
        hcoAccess = "HCO can open the official listing and assist with common form fields when Android Autofill is supported.",
        integration = "Guided handoff; no approved HCO submission connector"
    ),
    CareerPlatformGuide(
        name = "Wellfound",
        url = "https://wellfound.com/jobs",
        category = "Startup jobs",
        accountSteps = "Create or sign in to a Wellfound account, complete your candidate profile and add the resume or work samples requested by the platform.",
        hcoAccess = "HCO can prepare a tailored application pack and open the official application page. Your Wellfound login is never collected by HCO.",
        integration = "Guided handoff; no approved HCO submission connector"
    )
)

@Composable
fun PlatformConnectionsCard() {
    val context = LocalContext.current
    var selected by remember { mutableStateOf<CareerPlatformGuide?>(null) }
    var showAll by remember { mutableStateOf(false) }

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        shape = RoundedCornerShape(18.dp)
    ) {
        Column(
            Modifier.fillMaxWidth().padding(15.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                "PLATFORM CONNECTIONS & PERMISSIONS",
                color = MaterialTheme.colorScheme.primary,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold
            )
            Text(
                "One platform, one permission decision. HCO never asks you to type a platform password into HCO. A website login is not the same as an OAuth/API grant.",
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontSize = 13.sp
            )
            Text(
                "DIRECT AUTHORIZED CONNECTION",
                color = MaterialTheme.colorScheme.primary,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold
            )
            Text(
                "Youth4work: connect separately using its official OAuth consent page in the Youth4work card above. It supports public job search, your own profile/CV, application history and one approved application at a time.",
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontSize = 13.sp
            )
            Text(
                "PUBLIC JOB SOURCES",
                color = MaterialTheme.colorScheme.primary,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold
            )
            Text(
                "Jobicy, Remotive, Remote OK and configured Greenhouse, Lever, Ashby and RSS boards can supply public listings. Public job discovery does not grant a user account or submit the application.",
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontSize = 13.sp
            )
            Text(
                "ACCOUNT SETUP & OFFICIAL HANDOFF",
                color = MaterialTheme.colorScheme.primary,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold
            )
            val shown = if (showAll) careerPlatformGuides else careerPlatformGuides.take(4)
            shown.forEach { platform ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(platform.name, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                        Text(
                            platform.integration,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontSize = 11.sp
                        )
                    }
                    OutlinedButton(onClick = { selected = platform }) {
                        Text("Setup")
                    }
                }
            }
            TextButton(onClick = { showAll = !showAll }) {
                Text(if (showAll) "Show fewer platforms" else "Show all platforms")
            }
            Text(
                "When you tap Open official site, Android opens the installed app when it handles that link; otherwise it opens your browser. Creating an account is done on that platform. You can return to HCO afterwards.",
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontSize = 12.sp
            )
        }
    }

    selected?.let { platform ->
        AlertDialog(
            onDismissRequest = { selected = null },
            title = { Text(platform.name + " · account setup") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(9.dp)) {
                    Text(platform.category, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.SemiBold)
                    Text(platform.accountSteps, fontSize = 14.sp)
                    Text(platform.hcoAccess, color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 13.sp)
                    Text(
                        "HCO connection status: " + platform.integration,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 12.sp
                    )
                }
            },
            confirmButton = {
                Button(onClick = {
                    runCatching {
                        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(platform.url)))
                    }
                    selected = null
                }) {
                    androidx.compose.material3.Icon(Icons.Outlined.OpenInNew, contentDescription = null)
                    Spacer(Modifier.width(6.dp))
                    Text("Open official site")
                }
            },
            dismissButton = {
                TextButton(onClick = { selected = null }) { Text("Close") }
            }
        )
    }
}

package com.krypticslade.humzacareer.data

data class Opportunity(
    val id: Long = 0,
    val company: String,
    val role: String,
    val location: String = "Not specified",
    val stipend: String = "Not disclosed",
    val duration: String = "Not specified",
    val source: String = "Manual",
    val url: String = "",
    val description: String = "",
    val deadline: String = "",
    val status: String = "Discovered",
    val matchScore: Int = 0,
    val riskLevel: String = "Not checked",
    val riskNotes: String = "",
    val resumeProfile: String = "Data Analytics / BI",
    val coverLetter: String = "",
    val notes: String = "",
    val nextFollowUp: String = "",
    val confirmation: String = "",
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

data class CareerStats(
    val total: Int = 0,
    val discovered: Int = 0,
    val shortlisted: Int = 0,
    val prepared: Int = 0,
    val submitted: Int = 0,
    val interviews: Int = 0,
    val offers: Int = 0,
    val rejected: Int = 0,
    val averageMatch: Int = 0
)

object ApplicationStatus {
    val all = listOf(
        "Discovered", "Shortlisted", "Preparing", "Awaiting Approval",
        "Submitted", "Assessment", "Interview", "Offer", "Rejected",
        "Withdrawn", "Follow-up Required"
    )

    fun isSubmitted(status: String) = status in listOf("Submitted", "Assessment", "Interview", "Offer", "Rejected", "Withdrawn")
}

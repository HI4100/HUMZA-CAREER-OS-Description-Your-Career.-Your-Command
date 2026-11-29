package com.krypticslade.humzacareer.data

import java.util.Locale

/**
 * Transparent, rule-based opportunity heuristics. These signals help the user
 * prioritize manual review; they do not verify employers or guarantee fit.
 */
object OpportunityIntelligence {
    private val targetTerms = listOf(
        "data analyst", "business intelligence", "power bi", "sql", "excel",
        "qa", "quality assurance", "software testing", "data quality",
        "python", "ai operations", "business analyst"
    )

    private val paymentRedFlags = listOf(
        "registration fee", "pay to apply", "upfront payment", "training fee",
        "security deposit", "refundable deposit", "joining fee"
    )

    /** Returns a heuristic percentage in the documented 10..95 display range. */
    fun estimateMatch(role: String, description: String, location: String): Int {
        val text = "$role $description".lowercase(Locale.ROOT)
        val rolePoints = targetTerms.count { term -> text.contains(term) }.coerceAtMost(6) * 9
        val locationPoints = if (
            location.contains("mumbai", ignoreCase = true) ||
            location.contains("remote", ignoreCase = true) ||
            location.contains("india", ignoreCase = true)
        ) 20 else 8
        val internshipPoints = if (text.contains("intern")) 18 else 5
        return (rolePoints + locationPoints + internshipPoints + 8).coerceIn(10, 95)
    }

    /**
     * Candidate-specific heuristic estimate. It uses only preferences and
     * skills the user has chosen to save. It is not a verified fit score.
     */
    fun estimateMatch(
        role: String,
        description: String,
        location: String,
        targetRoles: Set<String>,
        verifiedSkills: Set<String>,
        preferredLocation: String
    ): Int {
        val listing = "$role $description".lowercase(Locale.ROOT)
        val normalizedRoles = targetRoles.map { it.trim().lowercase(Locale.ROOT) }.filter { it.isNotBlank() }
        val roleHits = normalizedRoles.count { preference ->
            preference.length >= 3 && (
                listing.contains(preference) ||
                    preference.split(Regex("\\s+")).filter { it.length > 2 }.any { token -> listing.contains(token) }
                )
        }.coerceAtMost(4)
        val skillHits = verifiedSkills.count { skill ->
            skill.trim().length >= 2 && listing.contains(skill.trim(), ignoreCase = true)
        }.coerceAtMost(5)
        val preferred = preferredLocation.trim()
        val locationPoints = when {
            preferred.isBlank() -> 10
            location.contains(preferred, ignoreCase = true) -> 20
            location.contains("remote", ignoreCase = true) &&
                (preferred.contains("India", ignoreCase = true) || preferred.contains("Remote", ignoreCase = true)) -> 18
            else -> 5
        }
        val typePoints = if (
            normalizedRoles.any { it.contains("intern") } && listing.contains("intern")
        ) 12 else if (listing.contains("intern")) 6 else 4
        return (8 + roleHits * 10 + skillHits * 5 + locationPoints + typePoints).coerceIn(10, 95)
    }

    /**
     * Returns a label and explanation. A clean result is explicitly NOT a
     * verification result; the user must independently research the employer.
     */
    fun assessRisk(description: String, stipend: String): Pair<String, String> {
        val text = "$description $stipend".lowercase(Locale.ROOT)
        val hits = paymentRedFlags.filter { flag -> text.contains(flag) }
        return if (hits.isNotEmpty()) {
            "High risk" to "Possible payment-related warning language: ${hits.joinToString()}. Do not pay before independently verifying the employer and terms."
        } else {
            "Not verified" to "No automated check can prove this opportunity is genuine. Verify the company, recruiter, domain, terms and stipend independently."
        }
    }
}

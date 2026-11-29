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

    /** Returns a transparent profile-aware heuristic, not a promise of eligibility. */
    fun estimateMatch(
        role: String,
        description: String,
        location: String,
        targetRoles: List<String> = emptyList(),
        skills: List<String> = emptyList(),
        preferredLocation: String = ""
    ): Int {
        val listing = "$role $description".lowercase(Locale.ROOT)
        val targets = targetRoles.map { it.trim().lowercase(Locale.ROOT) }.filter { it.isNotBlank() }
        val skillTerms = skills.flatMap { it.split(',', ';', '\n') }
            .map { it.trim().lowercase(Locale.ROOT) }.filter { it.length >= 2 }
        val roleMatches = targets.count { target ->
            listing.contains(target) || target.split(Regex("\\s+")).filter { it.length > 2 }.any(listing::contains)
        }.coerceAtMost(5)
        val skillMatches = skillTerms.count(listing::contains).coerceAtMost(5)
        val fallbackMatches = if (targets.isEmpty() && skillTerms.isEmpty()) {
            targetTerms.count(listing::contains).coerceAtMost(4)
        } else 0
        val fitPoints = roleMatches * 10 + skillMatches * 5 + fallbackMatches * 7
        val locationPoints = when {
            preferredLocation.isBlank() -> if (location.contains("remote", true)) 15 else 8
            location.contains("remote", true) -> 18
            preferredLocation.split(',', '/', ';').map { it.trim() }.filter { it.length > 2 }
                .any { location.contains(it, true) } -> 20
            else -> 4
        }
        val internshipPoints = if (listing.contains("intern")) 12 else 4
        return (18 + fitPoints + locationPoints + internshipPoints).coerceIn(10, 95)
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

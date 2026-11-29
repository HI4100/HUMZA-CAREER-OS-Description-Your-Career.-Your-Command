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

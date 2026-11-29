package com.krypticslade.humzacareer.data

import java.net.URI
import java.util.Locale

data class SalaryInsight(
    val currency: String,
    val minimumMonthly: Long,
    val maximumMonthly: Long,
    val sourcePeriod: String
)

object CareerSalaryIntelligence {
    private val compensation = Regex(
        """(?:₹|\bINR\b|\bRs\.?)\s*([\d,]+(?:\.\d+)?)(?:\s*(?:-|–|—|to)\s*(?:₹|\bINR\b|\bRs\.?)?\s*([\d,]+(?:\.\d+)?))?""",
        RegexOption.IGNORE_CASE
    )

    /** Converts explicitly INR-denominated compensation to an approximate monthly range. */
    fun parseMonthlyInr(value: String): SalaryInsight? {
        val match = compensation.find(value) ?: return null
        val first = match.groupValues[1].replace(",", "").toDoubleOrNull() ?: return null
        val second = match.groupValues.getOrNull(2)?.takeIf { it.isNotBlank() }
            ?.replace(",", "")?.toDoubleOrNull() ?: first
        val lower = value.lowercase(Locale.ROOT)
        val period = when {
            Regex("""\b(per\s*day|daily|/day)\b""").containsMatchIn(lower) -> "daily"
            Regex("""\b(per\s*week|weekly|/week)\b""").containsMatchIn(lower) -> "weekly"
            Regex("""\b(per\s*year|yearly|annually|annual|/year)\b""").containsMatchIn(lower) -> "annual"
            Regex("""\b(per\s*month|monthly|/month|a month)\b""").containsMatchIn(lower) -> "monthly"
            else -> return null
        }
        val factor = when (period) {
            "daily" -> 26.0
            "weekly" -> 52.0 / 12.0
            "annual" -> 1.0 / 12.0
            else -> 1.0
        }
        val low = (minOf(first, second) * factor).toLong().coerceAtLeast(0)
        val high = (maxOf(first, second) * factor).toLong().coerceAtLeast(low)
        return SalaryInsight("INR", low, high, period)
    }
}

data class ResumeJobMatch(
    val matchedKeywords: List<String>,
    val missingKeywords: List<String>,
    val coveragePercent: Int
)

object ResumeJobIntelligence {
    private val stopWords = setOf(
        "about", "above", "across", "after", "again", "also", "among", "and", "any",
        "apply", "are", "assistant", "being", "best", "both", "career", "company",
        "candidate", "could", "degree", "description", "each", "email", "employees",
        "ensure", "every", "experience", "from", "good", "have", "here", "into",
        "intern", "internship", "join", "jobs", "looking", "must", "other", "our",
        "please", "position", "role", "should", "skills", "team", "that", "their",
        "them", "then", "there", "these", "they", "this", "through", "under",
        "using", "work", "will", "with", "within", "year", "years", "your"
    )

    fun analyze(jobDescription: String, resumeText: String): ResumeJobMatch {
        val tokens = Regex("""[a-z][a-z0-9+#.]{2,}""")
            .findAll(jobDescription.lowercase(Locale.ROOT))
            .map { it.value.trim('.', '#', '+') }
            .filter { it.length >= 3 && it !in stopWords }
            .toList()
        val keywords = tokens.groupingBy { it }.eachCount()
            .entries.sortedWith(compareByDescending<Map.Entry<String, Int>> { it.value }.thenBy { it.key })
            .take(24).map { it.key }.distinct()
        if (keywords.isEmpty()) return ResumeJobMatch(emptyList(), emptyList(), 0)
        val resume = resumeText.lowercase(Locale.ROOT)
        val matched = keywords.filter { resume.contains(it) }
        val missing = keywords.filterNot { resume.contains(it) }
        return ResumeJobMatch(matched, missing, (matched.size * 100 / keywords.size).coerceIn(0, 100))
    }
}

data class CareerEmailInsight(
    val category: String,
    val suggestedStatus: String?,
    val confidence: Int,
    val matchedSignals: List<String>,
    val reference: String,
    val nextStep: String
)

object CareerEmailIntelligence {
    private val patterns = linkedMapOf(
        "Offer" to listOf("offer letter", "pleased to offer", "employment offer", "offer details"),
        "Rejected" to listOf("not selected", "regret to inform", "unable to move forward", "other candidates", "application was unsuccessful"),
        "Interview invitation" to listOf("interview", "schedule a call", "meeting invitation", "technical round", "interview availability"),
        "Assessment request" to listOf("assessment", "coding test", "technical test", "complete the assignment", "test link"),
        "Application received" to listOf("application received", "thank you for applying", "successfully submitted", "we have received your application", "application confirmation")
    )
    private val referencePattern = Regex(
        """(?i)\b(?:reference|application|candidate|requisition|job)\s*(?:id|number|no\.?|#)?\s*[:#-]?\s*([A-Z0-9][A-Z0-9-]{3,})\b"""
    )

    /** Local heuristic only. The result is a suggestion and never changes a CRM record by itself. */
    fun analyze(message: String): CareerEmailInsight {
        val normalized = message.lowercase(Locale.ROOT)
        val scored = patterns.mapValues { (_, terms) -> terms.filter(normalized::contains) }
            .filterValues { it.isNotEmpty() }
        val winner = scored.maxByOrNull { it.value.size }
        val category = winner?.key ?: "Unclassified update"
        val suggestedStatus = when (category) {
            "Offer" -> "Offer"
            "Rejected" -> "Rejected"
            "Interview invitation" -> "Interview"
            "Assessment request" -> "Assessment"
            "Application received" -> "Submitted"
            else -> null
        }
        val allHits = scored.values.sumOf { it.size }
        val confidence = if (winner == null) 0 else
            ((winner.value.size.toDouble() / allHits.coerceAtLeast(1)) * 65 + 25).toInt().coerceIn(25, 90)
        val nextStep = when (category) {
            "Offer" -> "Review the written terms, stipend, duration and conditions before deciding."
            "Rejected" -> "Record the outcome and retain any useful feedback."
            "Interview invitation" -> "Check the date, time zone, format and preparation requirements."
            "Assessment request" -> "Verify the sender and deadline, then plan enough time for the assessment."
            "Application received" -> "Review the confirmation and save its reference before marking the application submitted."
            else -> "No clear application event was detected. Check the message manually."
        }
        return CareerEmailInsight(
            category = category,
            suggestedStatus = suggestedStatus,
            confidence = confidence,
            matchedSignals = winner?.value.orEmpty(),
            reference = referencePattern.find(message)?.groupValues?.getOrNull(1).orEmpty(),
            nextStep = nextStep
        )
    }
}

data class CompanyVerificationSignals(
    val domain: String,
    val sourceSignal: String,
    val warnings: List<String>
)

object CompanyIntelligence {
    fun assess(opportunity: Opportunity): CompanyVerificationSignals {
        val host = runCatching { URI(opportunity.url).host.orEmpty().lowercase(Locale.ROOT) }.getOrDefault("")
            .removePrefix("www.")
        val officialBoard = opportunity.source.contains("public board", ignoreCase = true)
        val warnings = buildList {
            if (opportunity.url.isBlank()) add("No application URL is saved.")
            else if (!opportunity.url.startsWith("https://", true)) add("The saved application URL is not HTTPS.")
            if (opportunity.riskLevel == "High risk") add("Payment-related warning language was detected.")
            if (opportunity.stipend.equals("Not disclosed", true)) add("Compensation is not disclosed in the saved listing.")
            if (!officialBoard) add("The listing source is not identified as a supported public company board.")
            add("HCO has not independently verified the legal entity, recruiter or job offer.")
        }
        return CompanyVerificationSignals(
            domain = host.ifBlank { "Not available" },
            sourceSignal = if (officialBoard) "Imported from a supported public company board" else "User-provided or external listing source",
            warnings = warnings
        )
    }
}

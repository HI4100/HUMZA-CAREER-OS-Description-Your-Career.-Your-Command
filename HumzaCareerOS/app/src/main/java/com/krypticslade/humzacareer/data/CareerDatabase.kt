package com.krypticslade.humzacareer.data

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper

class CareerDatabase(context: Context) : SQLiteOpenHelper(context, "humza_career_os.db", null, 1) {
    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL(
            """CREATE TABLE opportunities (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                company TEXT NOT NULL,
                role TEXT NOT NULL,
                location TEXT NOT NULL DEFAULT 'Not specified',
                stipend TEXT NOT NULL DEFAULT 'Not disclosed',
                duration TEXT NOT NULL DEFAULT 'Not specified',
                source TEXT NOT NULL DEFAULT 'Manual',
                url TEXT NOT NULL DEFAULT '',
                description TEXT NOT NULL DEFAULT '',
                deadline TEXT NOT NULL DEFAULT '',
                status TEXT NOT NULL DEFAULT 'Discovered',
                matchScore INTEGER NOT NULL DEFAULT 0,
                riskLevel TEXT NOT NULL DEFAULT 'Not checked',
                riskNotes TEXT NOT NULL DEFAULT '',
                resumeProfile TEXT NOT NULL DEFAULT 'Data Analytics / BI',
                coverLetter TEXT NOT NULL DEFAULT '',
                notes TEXT NOT NULL DEFAULT '',
                nextFollowUp TEXT NOT NULL DEFAULT '',
                confirmation TEXT NOT NULL DEFAULT '',
                createdAt INTEGER NOT NULL,
                updatedAt INTEGER NOT NULL
            )""".trimIndent()
        )
        db.execSQL("CREATE INDEX idx_opportunities_status ON opportunities(status)")
        db.execSQL("CREATE INDEX idx_opportunities_company_role ON opportunities(company, role)")
        db.execSQL("CREATE UNIQUE INDEX idx_opportunities_url ON opportunities(url) WHERE url <> ''")
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        // Future schema changes should use explicit ALTER TABLE migrations.
    }

    @Synchronized
    fun insert(opportunity: Opportunity): Long {
        val now = System.currentTimeMillis()
        return writableDatabase.insertWithOnConflict(
            "opportunities", null, opportunity.toValues(now), SQLiteDatabase.CONFLICT_IGNORE
        )
    }

    @Synchronized
    fun update(opportunity: Opportunity): Int {
        val values = opportunity.toValues(System.currentTimeMillis()).apply { remove("createdAt") }
        return writableDatabase.update("opportunities", values, "id = ?", arrayOf(opportunity.id.toString()))
    }

    @Synchronized
    fun updateStatus(id: Long, status: String): Int {
        val values = ContentValues().apply {
            put("status", status)
            put("updatedAt", System.currentTimeMillis())
        }
        return writableDatabase.update("opportunities", values, "id = ?", arrayOf(id.toString()))
    }

    @Synchronized
    fun updateCoverLetter(id: Long, profile: String, letter: String): Int {
        val values = ContentValues().apply {
            put("resumeProfile", profile)
            put("coverLetter", letter)
            put("updatedAt", System.currentTimeMillis())
        }
        return writableDatabase.update("opportunities", values, "id = ?", arrayOf(id.toString()))
    }

    @Synchronized
    fun delete(id: Long): Int = writableDatabase.delete("opportunities", "id = ?", arrayOf(id.toString()))

    @Synchronized
    fun existsUrl(url: String): Boolean {
        if (url.isBlank()) return false
        readableDatabase.rawQuery("SELECT id FROM opportunities WHERE url = ? LIMIT 1", arrayOf(url)).use {
            return it.moveToFirst()
        }
    }

    @Synchronized
    fun getById(id: Long): Opportunity? {
        readableDatabase.query("opportunities", null, "id = ?", arrayOf(id.toString()), null, null, null).use { c ->
            return if (c.moveToFirst()) c.toOpportunity() else null
        }
    }

    @Synchronized
    fun getAll(search: String = "", status: String? = null): List<Opportunity> {
        val clauses = mutableListOf<String>()
        val args = mutableListOf<String>()
        if (search.isNotBlank()) {
            clauses += "(company LIKE ? OR role LIKE ? OR location LIKE ? OR description LIKE ?)"
            repeat(4) { args += "%$search%" }
        }
        if (!status.isNullOrBlank() && status != "All") {
            clauses += "status = ?"
            args += status
        }
        val where = if (clauses.isEmpty()) null else clauses.joinToString(" AND ")
        readableDatabase.query("opportunities", null, where, args.toTypedArray().takeIf { args.isNotEmpty() }, null, null, "updatedAt DESC").use { c ->
            val rows = mutableListOf<Opportunity>()
            while (c.moveToNext()) rows += c.toOpportunity()
            return rows
        }
    }

    @Synchronized
    fun stats(): CareerStats {
        val rows = getAll()
        fun count(status: String) = rows.count { it.status == status }
        val scores = rows.map { it.matchScore }.filter { it > 0 }
        return CareerStats(
            total = rows.size,
            discovered = count("Discovered"),
            shortlisted = count("Shortlisted"),
            prepared = rows.count { it.status in listOf("Preparing", "Awaiting Approval") },
            submitted = rows.count { ApplicationStatus.isSubmitted(it.status) },
            interviews = count("Interview"),
            offers = count("Offer"),
            rejected = count("Rejected"),
            averageMatch = if (scores.isEmpty()) 0 else scores.average().toInt()
        )
    }

    @Synchronized
    fun dueFollowUps(todayIso: String): List<Opportunity> = getAll().filter {
        it.nextFollowUp.isNotBlank() && it.nextFollowUp <= todayIso && it.status !in listOf("Offer", "Rejected", "Withdrawn")
    }

    private fun Opportunity.toValues(updated: Long) = ContentValues().apply {
        put("company", company.trim())
        put("role", role.trim())
        put("location", location)
        put("stipend", stipend)
        put("duration", duration)
        put("source", source)
        put("url", url)
        put("description", description)
        put("deadline", deadline)
        put("status", status)
        put("matchScore", matchScore)
        put("riskLevel", riskLevel)
        put("riskNotes", riskNotes)
        put("resumeProfile", resumeProfile)
        put("coverLetter", coverLetter)
        put("notes", notes)
        put("nextFollowUp", nextFollowUp)
        put("confirmation", confirmation)
        put("createdAt", createdAt)
        put("updatedAt", updated)
    }

    private fun android.database.Cursor.toOpportunity() = Opportunity(
        id = getLong(getColumnIndexOrThrow("id")),
        company = getString(getColumnIndexOrThrow("company")),
        role = getString(getColumnIndexOrThrow("role")),
        location = getString(getColumnIndexOrThrow("location")),
        stipend = getString(getColumnIndexOrThrow("stipend")),
        duration = getString(getColumnIndexOrThrow("duration")),
        source = getString(getColumnIndexOrThrow("source")),
        url = getString(getColumnIndexOrThrow("url")),
        description = getString(getColumnIndexOrThrow("description")),
        deadline = getString(getColumnIndexOrThrow("deadline")),
        status = getString(getColumnIndexOrThrow("status")),
        matchScore = getInt(getColumnIndexOrThrow("matchScore")),
        riskLevel = getString(getColumnIndexOrThrow("riskLevel")),
        riskNotes = getString(getColumnIndexOrThrow("riskNotes")),
        resumeProfile = getString(getColumnIndexOrThrow("resumeProfile")),
        coverLetter = getString(getColumnIndexOrThrow("coverLetter")),
        notes = getString(getColumnIndexOrThrow("notes")),
        nextFollowUp = getString(getColumnIndexOrThrow("nextFollowUp")),
        confirmation = getString(getColumnIndexOrThrow("confirmation")),
        createdAt = getLong(getColumnIndexOrThrow("createdAt")),
        updatedAt = getLong(getColumnIndexOrThrow("updatedAt"))
    )
}

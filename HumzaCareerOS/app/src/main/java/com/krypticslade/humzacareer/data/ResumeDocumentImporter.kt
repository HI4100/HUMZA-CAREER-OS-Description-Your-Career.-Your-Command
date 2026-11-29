package com.krypticslade.humzacareer.data

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import android.util.Xml
import com.tom_roush.pdfbox.android.PDFBoxResourceLoader
import com.tom_roush.pdfbox.pdmodel.PDDocument
import com.tom_roush.pdfbox.text.PDFTextStripper
import org.xmlpull.v1.XmlPullParser
import java.io.File
import java.util.UUID
import java.util.zip.ZipFile

data class ResumeProfile(
    val name: String = "", val email: String = "", val phone: String = "",
    val location: String = "", val summary: String = "", val education: String = "",
    val experience: String = "", val skills: String = "", val projects: String = "",
    val certifications: String = "", val rawText: String = "", val warnings: List<String> = emptyList()
)

data class ResumeImportResult(
    val filePath: String, val fileName: String, val mimeType: String,
    val profile: ResumeProfile, val extractedCharacters: Int
)

/** Imports PDF, DOCX and TXT resumes into private app storage and extracts text locally. */
object ResumeDocumentImporter {
    private const val MAX_FILE_BYTES = 10L * 1024L * 1024L
    private const val MAX_TEXT_CHARS = 180_000
    private const val MAX_DOCX_XML_BYTES = 5L * 1024L * 1024L
    private const val MAX_PDF_PAGES = 40

    fun importFromUri(context: Context, uri: Uri): ResumeImportResult {
        val resolver = context.contentResolver
        val cursor = resolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
        val name = cursor?.use { if (it.moveToFirst()) it.getString(0) else null } ?: "Resume document"
        val mime = resolver.getType(uri).orEmpty()
        val extension = name.substringAfterLast('.', "").lowercase()
        require(extension in setOf("pdf", "docx", "txt") || mime in setOf(
            "application/pdf", "application/vnd.openxmlformats-officedocument.wordprocessingml.document", "text/plain"
        )) { "Choose a PDF, DOCX or TXT resume." }

        val directory = File(context.filesDir, "resumes")
        if (!directory.exists() && !directory.mkdirs()) error("Could not create private resume storage.")
        val safeExtension = extension.takeIf { it in setOf("pdf", "docx", "txt") } ?: when (mime) {
            "application/pdf" -> "pdf"
            "application/vnd.openxmlformats-officedocument.wordprocessingml.document" -> "docx"
            else -> "txt"
        }
        val destination = File(directory, "resume_\${UUID.randomUUID()}.$safeExtension")
        try {
            val input = resolver.openInputStream(uri) ?: error("Could not open the selected document.")
            var copied = 0L
            input.use { source ->
                destination.outputStream().use { output ->
                    val buffer = ByteArray(8192)
                    while (true) {
                        val count = source.read(buffer)
                        if (count < 0) break
                        copied += count
                        require(copied <= MAX_FILE_BYTES) { "Resume files must be 10 MB or smaller." }
                        output.write(buffer, 0, count)
                    }
                }
            }
            require(copied > 0) { "The selected document is empty." }
            val text = when (safeExtension) {
                "pdf" -> readPdf(context, destination)
                "docx" -> readDocx(destination)
                else -> destination.reader(Charsets.UTF_8).use { it.readText().take(MAX_TEXT_CHARS) }
            }.trim()
            if (text.length < 20) {
                error(if (safeExtension == "pdf") {
                    "This PDF has little or no selectable text. It may be a scanned image; use a text-based PDF or DOCX."
                } else "No readable resume text was found in this document.")
            }
            return ResumeImportResult(
                destination.absolutePath, name, mime.ifBlank { "application/$safeExtension" },
                ResumeProfileExtractor.extract(text), text.length
            )
        } catch (error: Exception) {
            destination.delete()
            throw error
        }
    }

    private fun readPdf(context: Context, file: File): String {
        PDFBoxResourceLoader.init(context.applicationContext)
        PDDocument.load(file).use { document ->
            require(document.numberOfPages in 1..MAX_PDF_PAGES) {
                "PDF must contain between 1 and $MAX_PDF_PAGES pages."
            }
            return PDFTextStripper().apply {
                sortByPosition = true
                startPage = 1
                endPage = document.numberOfPages
            }.getText(document).take(MAX_TEXT_CHARS)
        }
    }

    private fun readDocx(file: File): String {
        ZipFile(file).use { zip ->
            val entry = zip.getEntry("word/document.xml")
                ?: error("This DOCX does not contain a readable document body.")
            require(entry.size in 0..MAX_DOCX_XML_BYTES) { "DOCX document body is too large to scan safely." }
            val parser = Xml.newPullParser()
            zip.getInputStream(entry).use { stream ->
                parser.setInput(stream, "UTF-8")
                val result = StringBuilder()
                var insideText = false
                var event = parser.eventType
                while (event != XmlPullParser.END_DOCUMENT && result.length < MAX_TEXT_CHARS) {
                    when (event) {
                        XmlPullParser.START_TAG -> {
                            val tag = parser.name.orEmpty().substringAfter(':').lowercase()
                            if (tag == "t") insideText = true
                        }
                        XmlPullParser.TEXT -> if (insideText) result.append(parser.text)
                        XmlPullParser.END_TAG -> {
                            val tag = parser.name.orEmpty().substringAfter(':').lowercase()
                            if (tag == "t") insideText = false
                            if (tag == "p") result.append('\n')
                        }
                    }
                    event = parser.next()
                }
                return result.toString().take(MAX_TEXT_CHARS)
            }
        }
    }
}

/** Conservative heading-based extraction. Unknown content remains in rawText. */
object ResumeProfileExtractor {
    private val emailPattern = Regex("[A-Z0-9._%+-]+@[A-Z0-9.-]+\\.[A-Z]{2,}", RegexOption.IGNORE_CASE)
    private val phonePattern = Regex("(?<!\\w)(?:\\+?\\d[\\d ()-]{7,}\\d)(?!\\w)")
    private val headingAliases = mapOf(
        "SUMMARY" to setOf("summary", "professional summary", "profile", "career objective", "objective", "about me"),
        "EDUCATION" to setOf("education", "academic background", "qualification", "qualifications"),
        "EXPERIENCE" to setOf("experience", "work experience", "professional experience", "employment", "internship", "internships"),
        "SKILLS" to setOf("skills", "technical skills", "key skills", "core competencies", "technology stack"),
        "PROJECTS" to setOf("projects", "academic projects", "personal projects", "practical work"),
        "CERTIFICATIONS" to setOf("certifications", "certificates", "licenses", "courses")
    )

    fun extract(input: String): ResumeProfile {
        val raw = input.replace('\u0000', ' ').take(180_000)
        val lines = raw.lines().map { it.trim().removePrefix("•").removePrefix("▪").trim() }.filter { it.isNotBlank() }
        val sections = linkedMapOf<String, MutableList<String>>()
        headingAliases.keys.forEach { sections[it] = mutableListOf() }
        var current: String? = null
        val loose = mutableListOf<String>()
        lines.forEach { line ->
            val heading = normalizeHeading(line)
            val section = headingAliases.entries.firstOrNull { heading in it.value }?.key
            if (section != null) current = section
            else {
                val destination = current
                if (destination == null) loose += line else sections.getValue(destination).add(line)
            }
        }
        val email = emailPattern.find(raw)?.value.orEmpty()
        val phone = phonePattern.find(raw)?.value?.trim().orEmpty()
        val name = lines.firstOrNull { line ->
            line.length in 2..64 && !line.contains('@') &&
                !phonePattern.containsMatchIn(line) &&
                normalizeHeading(line) !in headingAliases.values.flatten() &&
                !line.contains("resume", true) && !line.contains("curriculum vitae", true)
        }.orEmpty()
        val location = lines.firstOrNull {
            it.startsWith("location:", true) || it.startsWith("address:", true) || it.startsWith("based in:", true)
        }?.substringAfter(':')?.trim().orEmpty()
        fun joined(key: String, max: Int = 6000) = sections[key].orEmpty().joinToString("\n").take(max).trim()
        val summary = joined("SUMMARY", 3000).ifBlank {
            loose.drop(1).filterNot { it.contains(email) || (phone.isNotBlank() && it.contains(phone)) }
                .take(3).joinToString(" ").take(900)
        }
        val warnings = buildList {
            if (name.isBlank()) add("Name was not detected; review it.")
            if (email.isBlank()) add("Email was not detected; add it if the application requires it.")
            if (sections.values.all { it.isEmpty() }) add("Section headings were not recognized; the complete text is preserved below.")
            if (sections["EDUCATION"].isNullOrEmpty()) add("Education was not detected.")
            if (sections["SKILLS"].isNullOrEmpty()) add("Skills were not detected.")
        }
        return ResumeProfile(
            name = name, email = email, phone = phone, location = location,
            summary = summary, education = joined("EDUCATION"), experience = joined("EXPERIENCE"),
            skills = joined("SKILLS"), projects = joined("PROJECTS"), certifications = joined("CERTIFICATIONS"),
            rawText = raw, warnings = warnings
        )
    }

    private fun normalizeHeading(value: String): String =
        value.trim().trimEnd(':').lowercase().replace(Regex("[^a-z ]"), "").replace(Regex("\\s+"), " ")
}

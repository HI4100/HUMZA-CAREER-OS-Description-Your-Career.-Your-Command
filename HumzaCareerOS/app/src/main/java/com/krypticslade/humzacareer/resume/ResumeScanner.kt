package com.krypticslade.humzacareer.resume

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.pdf.PdfRenderer
import android.os.ParcelFileDescriptor
import android.util.Xml
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.Text
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.TextRecognizer
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import java.io.File
import java.util.Locale
import java.util.zip.ZipFile
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import org.xmlpull.v1.XmlPullParser

data class ResumeDraft(
    val rawText: String,
    val fullName: String = "",
    val email: String = "",
    val phone: String = "",
    val location: String = "",
    val summary: String = "",
    val education: String = "",
    val experience: String = "",
    val skills: String = "",
    val detectedSkills: List<String> = emptyList(),
    val warnings: List<String> = emptyList(),
    val pagesScanned: Int = 0
)

/**
 * On-device resume reader. Files never leave the app through this scanner.
 * PDF pages and image resumes are OCR'd locally; DOCX and TXT are parsed locally.
 */
object ResumeScanner {
    private const val MAX_TEXT_CHARS = 100_000
    private const val MAX_DOCX_XML_BYTES = 2 * 1024 * 1024
    private const val MAX_PDF_PAGES = 6
    private const val MAX_IMAGE_EDGE = 1800

    suspend fun scan(file: File): ResumeDraft {
        require(file.isFile) { "The selected resume file is missing." }
        require(file.length() in 1..(10L * 1024L * 1024L)) {
            "Resume files must be between 1 byte and 10 MB."
        }

        val extension = file.extension.lowercase(Locale.ROOT)
        val raw = when (extension) {
            "txt" -> withContext(Dispatchers.IO) {
                file.inputStream().bufferedReader(Charsets.UTF_8).use {
                    it.readText().take(MAX_TEXT_CHARS)
                }
            }
            "docx" -> withContext(Dispatchers.IO) { readDocx(file) }
            "pdf" -> scanPdf(file)
            "png", "jpg", "jpeg", "webp" -> scanImage(file)
            else -> throw IllegalArgumentException(
                "Supported formats: PDF, DOCX, TXT, PNG, JPG and WEBP. Save older DOC files as DOCX first."
            )
        }

        val limited = raw.trim().take(MAX_TEXT_CHARS)
        require(limited.length >= 20) {
            "HCO could not read enough text. Try a clearer PDF/image or paste the resume text."
        }
        return extract(limited)
    }

    private fun readDocx(file: File): String {
        ZipFile(file).use { archive ->
            val entry = archive.getEntry("word/document.xml")
                ?: error("This DOCX file does not contain a readable document body.")
            require(entry.size <= MAX_DOCX_XML_BYTES || entry.size == -1L) {
                "The DOCX document body is unusually large."
            }
            val parser = Xml.newPullParser()
            archive.getInputStream(entry).use { input ->
                parser.setInput(input, "UTF-8")
                runCatching {
                    parser.setFeature(XmlPullParser.FEATURE_PROCESS_DOCDECL, false)
                }
                val output = StringBuilder()
                var event = parser.eventType
                while (event != XmlPullParser.END_DOCUMENT && output.length < MAX_TEXT_CHARS) {
                    when (event) {
                        XmlPullParser.TEXT, XmlPullParser.CDSECT -> output.append(parser.text)
                        XmlPullParser.START_TAG -> when (parser.name.substringAfter(':')) {
                            "tab" -> output.append('\t')
                            "br", "cr" -> output.append('\n')
                        }
                        XmlPullParser.END_TAG -> if (parser.name.substringAfter(':') == "p") {
                            output.append('\n')
                        }
                    }
                    event = parser.next()
                }
                return output.toString().take(MAX_TEXT_CHARS)
            }
        }
    }

    private suspend fun scanPdf(file: File): String = withContext(Dispatchers.IO) {
        val descriptor = ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY)
        descriptor.use { pfd ->
            PdfRenderer(pfd).use { renderer ->
                val recognizer = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
                try {
                    val output = StringBuilder()
                    val count = renderer.pageCount.coerceAtMost(MAX_PDF_PAGES)
                    for (index in 0 until count) {
                        renderer.openPage(index).use { page ->
                            val scale = (1500f / page.width.toFloat()).coerceIn(1.4f, 2.3f)
                            val width = (page.width * scale).toInt().coerceAtLeast(1)
                            val height = (page.height * scale).toInt().coerceAtLeast(1)
                            val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
                            try {
                                page.render(bitmap, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                                output.append(recognizer.recognize(bitmap)).append('\n')
                            } finally {
                                bitmap.recycle()
                            }
                        }
                        if (output.length >= MAX_TEXT_CHARS) break
                    }
                    output.toString().take(MAX_TEXT_CHARS)
                } finally {
                    recognizer.close()
                }
            }
        }
    }

    private suspend fun scanImage(file: File): String = withContext(Dispatchers.IO) {
        val options = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(file.absolutePath, options)
        require(options.outWidth > 0 && options.outHeight > 0) { "The selected image could not be decoded." }
        var sample = 1
        while (options.outWidth / sample > MAX_IMAGE_EDGE || options.outHeight / sample > MAX_IMAGE_EDGE) {
            sample *= 2
        }
        val bitmap = BitmapFactory.decodeFile(
            file.absolutePath,
            BitmapFactory.Options().apply { inSampleSize = sample; inPreferredConfig = Bitmap.Config.ARGB_8888 }
        ) ?: error("The selected image could not be decoded.")
        val recognizer = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
        try {
            recognizer.recognize(bitmap)
        } finally {
            recognizer.close()
            bitmap.recycle()
        }
    }

    private suspend fun TextRecognizer.recognize(bitmap: Bitmap): String =
        process(InputImage.fromBitmap(bitmap, 0)).awaitText().text

    private suspend fun com.google.android.gms.tasks.Task<Text>.awaitText(): Text =
        suspendCancellableCoroutine { continuation ->
            addOnSuccessListener { result ->
                if (continuation.isActive) continuation.resume(result)
            }
            addOnFailureListener { error ->
                if (continuation.isActive) continuation.resumeWithException(error)
            }
            addOnCanceledListener {
                continuation.cancel()
            }
        }

    private fun extract(raw: String): ResumeDraft {
        val lines = raw.lines().map { it.trim().replace(Regex("\\s{2,}"), " ") }.filter { it.isNotBlank() }
        val email = Regex("[A-Z0-9._%+-]+@[A-Z0-9.-]+\\.[A-Z]{2,}", RegexOption.IGNORE_CASE)
            .find(raw)?.value.orEmpty()
        val phone = Regex("(?<!\\d)(?:\\+?91[\\s-]?)?[6-9]\\d{9}(?!\\d)")
            .find(raw.replace(Regex("[()]" ), ""))?.value.orEmpty()
        val headings = setOf(
            "resume", "curriculum vitae", "cv", "profile", "professional summary", "summary",
            "objective", "career objective", "education", "educational qualification",
            "academic qualification", "work experience", "experience", "internship",
            "projects", "project experience", "skills", "technical skills", "certifications",
            "certificates", "achievements", "personal details", "contact"
        )
        val name = lines.take(8).firstOrNull { line ->
            line.length in 3..58 &&
                line.none { it == '@' || it.isDigit() } &&
                line.count { it.isLetter() } >= 3 &&
                line.lowercase(Locale.ROOT) !in headings &&
                !line.contains("phone", true) &&
                !line.contains("email", true)
        }.orEmpty()

        fun section(vararg aliases: String): String {
            val start = lines.indexOfFirst { line ->
                val normalized = line.trim().trim(':').lowercase(Locale.ROOT)
                normalized in aliases.map { it.lowercase(Locale.ROOT) }
            }
            if (start < 0) return ""
            val sectionHeadings = headings
            val end = (start + 1 until lines.size).firstOrNull { index ->
                lines[index].trim().trim(':').lowercase(Locale.ROOT) in sectionHeadings
            } ?: lines.size
            return lines.subList(start + 1, end).joinToString("\n").take(5000)
        }

        val summary = section("professional summary", "summary", "objective", "career objective", "profile")
        val education = section("education", "educational qualification", "academic qualification")
        val experience = section("work experience", "experience", "internship", "projects", "project experience")
        val skillSection = section("skills", "technical skills", "core skills")
        val allSkills = listOf(
            "Excel", "Advanced Excel", "SQL", "MySQL", "PostgreSQL", "Power BI", "DAX",
            "Tableau", "Python", "Pandas", "NumPy", "Java", "Kotlin", "C++", "C",
            "HTML", "CSS", "JavaScript", "React", "Android", "Git", "GitHub",
            "Software Testing", "Manual Testing", "API Testing", "Selenium",
            "Postman", "JIRA", "Agile", "Data Analysis", "Statistics",
            "Machine Learning", "AI Evaluation", "Data Quality", "Communication"
        )
        val detected = allSkills.filter { raw.contains(it, ignoreCase = true) }.distinct()
        val skills = skillSection.ifBlank { detected.joinToString(", ") }
        val location = lines.firstOrNull { line ->
            line.contains("Mumbai", true) || line.contains("Delhi", true) ||
                line.contains("Bengaluru", true) || line.contains("Bangalore", true) ||
                line.contains("Pune", true) || line.contains("Hyderabad", true) ||
                line.contains("Chennai", true) || line.contains("India", true) ||
                line.contains("Remote", true)
        }.orEmpty()
        val warnings = buildList {
            if (name.isBlank()) add("Name was not confidently identified. Please review it.")
            if (email.isBlank()) add("No email address was detected.")
            if (phone.isBlank()) add("No phone number was detected.")
            if (education.isBlank()) add("Education section was not detected.")
            if (skills.isBlank()) add("Skills section was not detected.")
        }
        return ResumeDraft(
            rawText = raw.take(MAX_TEXT_CHARS),
            fullName = name,
            email = email,
            phone = phone,
            location = location,
            summary = summary,
            education = education,
            experience = experience,
            skills = skills,
            detectedSkills = detected,
            warnings = warnings
        )
    }
}

package com.example.data

import android.util.Log
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeout

private const val TAG = "AiVaultRepo"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L

private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
    "unavailable",
    "overloaded",
    "high demand",
    "resource exhausted",
    "resource_exhausted",
    "quota",
    "rate limit",
    "too many requests",
    "deadline exceeded",
)

class AiVaultRepository {
    private fun createModel(modelName: String, level: ThinkingLevel): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            generationConfig = generationConfig {
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
            }
        )

    private val primaryModel by lazy {
        // gemini-4-hydrogen defaults to HIGH and rejects MINIMAL with HTTP 400; LOW keeps latency snappy.
        createModel(modelName = "gemini-4-hydrogen", level = ThinkingLevel.LOW)
    }

    private val fallbackModel by lazy {
        createModel(modelName = "gemini-3.5-flash-lite", level = ThinkingLevel.MINIMAL)
    }

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) {
            return true
        }
        if (e is ServerException) {
            val message = e.message.orEmpty().lowercase()
            if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { phrase -> phrase in message }
        }
        return false
    }

    private suspend fun <T> runWithFallback(block: suspend (GenerativeModel) -> T): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primaryModel) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out; failing over to flash-lite", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) {
                throw e
            }
            Log.w(TAG, "Primary model hit transient error; failing over to flash-lite", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallbackModel) }
    }

    suspend fun streamMotivationLetter(
        university: University,
        profile: StudentProfile?,
        language: AppLanguage,
        onChunk: (String) -> Unit
    ): String {
        val langInstruction = when (language) {
            AppLanguage.FR -> "Write the entire motivation letter in polished formal academic French."
            AppLanguage.AR -> "Write the entire motivation letter in polished formal Modern Standard Arabic."
            AppLanguage.EN -> "Write the entire motivation letter in polished formal academic English."
        }
        val studentSummary = buildStudentSummary(profile)
        val prompt = """
            You are an expert international university admissions advisor.
            $langInstruction
            Draft a tailored, authentic, well-structured motivation letter (around 320-420 words) directly ready to paste into the university portal.
            Do NOT include markdown bolding or code fences — return clean plain text with crisp paragraph breaks.

            Target University: ${university.name}
            Location: ${university.city}, ${university.country}
            Program: ${university.program}
            Degree Level: ${university.degree}
            Scholarship / Funding: ${university.scholarshipType}
            Program Highlights: ${university.highlights}

            Student Profile:
            $studentSummary

            Include: a formal salutation, clear motivation for this specific university and program, alignment with the student's academic background and language readiness, career impact goals, and a polite closing signed with the student's name (or a clean placeholder like [Your Name] if missing).
        """.trimIndent()

        return runWithFallback { model ->
            val buffer = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    buffer.append(delta)
                    onChunk(buffer.toString())
                }
            }
            buffer.toString()
        }
    }

    suspend fun streamAcademicCvBullets(
        university: University,
        profile: StudentProfile?,
        language: AppLanguage,
        onChunk: (String) -> Unit
    ): String {
        val langInstruction = when (language) {
            AppLanguage.FR -> "Write all sections and bullet points in crisp academic French."
            AppLanguage.AR -> "Write all sections and bullet points in crisp formal Arabic."
            AppLanguage.EN -> "Write all sections and bullet points in crisp academic English."
        }
        val studentSummary = buildStudentSummary(profile)
        val prompt = """
            You are an expert academic CV strategist for global scholarship admissions.
            $langInstruction
            Create high-impact, portal-ready Academic CV bullet points tailored specifically to ${university.name} (${university.program}, ${university.country}).
            Format cleanly using plain text headings and "-" bullet points (no markdown asterisks or code fences).

            Sections to include:
            1. Academic Profile Summary (2 concise bullets)
            2. Education & Honors (2-3 action-oriented bullets referencing GPA/stream)
            3. Technical / Research & Leadership Highlights (3 tailored bullets aligned with ${university.program})
            4. Languages & Certifications (1 compact bullet list)
            5. Suggested Scholarship Keywords to Highlight (1 bullet)

            Student Profile:
            $studentSummary
        """.trimIndent()

        return runWithFallback { model ->
            val buffer = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    buffer.append(delta)
                    onChunk(buffer.toString())
                }
            }
            buffer.toString()
        }
    }

    private fun buildStudentSummary(profile: StudentProfile?): String {
        if (profile == null) {
            return "Student has not yet completed their full profile. Use clean bracketed placeholders where personal details are needed."
        }
        val scaleStr = if (profile.gpaScale == "scale_4") "/4.0" else "/20"
        return buildString {
            appendLine("- Name: ${profile.fullName.ifBlank { "[Your Name]" }}")
            appendLine("- Current Level: ${profile.currentLevel}")
            appendLine("- Stream / Major: ${profile.streamMajor.ifBlank { "General Sciences" }}")
            appendLine("- GPA / Average: ${profile.gpaValue} $scaleStr")
            appendLine("- Languages: Arabic (${profile.arabicLevel}), French (${profile.frenchLevel}), English (${profile.englishLevel})")
            if (profile.tcfScore.isNotBlank()) appendLine("- TCF / DELF: ${profile.tcfScore}")
            if (profile.ieltsScore.isNotBlank()) appendLine("- IELTS / TOEFL: ${profile.ieltsScore}")
            if (profile.targetCountries.isNotEmpty()) appendLine("- Target Countries: ${profile.targetCountries.joinToString(", ")}")
            appendLine("- Annual Budget: $${profile.annualBudgetUsd}")
            if (profile.careerGoals.isNotBlank()) appendLine("- Career Goals: ${profile.careerGoals}")
        }
    }
}

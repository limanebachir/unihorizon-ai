package com.example.data

import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.TimeUnit
import kotlin.math.roundToInt

object MatchScoreCalculator {
    private fun cefrRank(level: String): Int = when (level.trim().lowercase()) {
        "none" -> 0
        "a1" -> 1
        "a2" -> 2
        "b1" -> 3
        "b2" -> 4
        "c1" -> 5
        "c2" -> 6
        "native" -> 6
        else -> 2
    }

    fun calculateScore(university: University, profile: StudentProfile?): Int {
        if (profile == null) return 72

        // 1. GPA Fit (35 pts)
        val gpaOn20 = when (GpaScale.fromKey(profile.gpaScale)) {
            GpaScale.SCALE_20 -> profile.gpaValue.coerceIn(0.0, 20.0)
            GpaScale.SCALE_4 -> (profile.gpaValue.coerceIn(0.0, 4.0) * 5.0)
        }
        val gpaDiff = gpaOn20 - university.minGpa20
        val gpaScore = when {
            gpaDiff >= 1.5 -> 35.0
            gpaDiff >= 0.0 -> 30.0 + (gpaDiff / 1.5) * 5.0
            gpaDiff >= -1.5 -> 20.0 + ((gpaDiff + 1.5) / 1.5) * 10.0
            gpaDiff >= -3.0 -> 10.0 + ((gpaDiff + 3.0) / 1.5) * 10.0
            else -> 6.0
        }

        // 2. Language Fit (25 pts)
        val reqRank = cefrRank(university.requiredLangLevel)
        val studentLangStr = if (university.language == "fr") profile.frenchLevel else profile.englishLevel
        var studentRank = cefrRank(studentLangStr)
        if (university.language == "fr" && profile.tcfScore.isNotBlank()) {
            if (profile.tcfScore.contains("C2", true) || profile.tcfScore.contains("C1", true)) {
                studentRank = maxOf(studentRank, 5)
            } else if (profile.tcfScore.contains("B2", true)) {
                studentRank = maxOf(studentRank, 4)
            }
        }
        if (university.language == "en" && profile.ieltsScore.isNotBlank()) {
            val ielts = profile.ieltsScore.filter { it.isDigit() || it == '.' }.toDoubleOrNull()
            if (ielts != null) {
                when {
                    ielts >= 7.5 -> studentRank = maxOf(studentRank, 5)
                    ielts >= 6.5 -> studentRank = maxOf(studentRank, 4)
                    ielts >= 5.5 -> studentRank = maxOf(studentRank, 3)
                }
            }
        }
        val langDiff = studentRank - reqRank
        val langScore = when {
            langDiff >= 1 -> 25.0
            langDiff == 0 -> 22.0
            langDiff == -1 -> 14.0
            else -> 6.0
        }

        // 3. Major / Stream Alignment (20 pts)
        val profileText = "${profile.streamMajor} ${profile.careerGoals}".lowercase()
        val matchedMajor = profileText.isNotBlank() && (
            university.targetMajors.any { profileText.contains(it.lowercase()) } ||
                university.program.lowercase().split(" ", ",", "&", "/").any { token ->
                    token.length >= 4 && profileText.contains(token)
                }
            )
        val majorScore = when {
            profileText.isBlank() -> 12.0
            matchedMajor -> 20.0
            else -> 9.0
        }

        // 4. Target Country & Level Fit (10 pts)
        val countryHit = profile.targetCountries.any {
            it.equals(university.country, ignoreCase = true)
        }
        val levelHit = when (EducationLevel.fromKey(profile.currentLevel)) {
            EducationLevel.BACCALAUREATE -> university.degree == "bachelors"
            EducationLevel.BACHELORS -> university.degree == "masters"
            EducationLevel.MASTERS -> university.degree == "masters" || university.degree == "phd"
        }
        val prefScore = (if (countryHit) 6.0 else if (profile.targetCountries.isEmpty()) 4.0 else 2.0) +
            (if (levelHit) 4.0 else 1.5)

        // 5. Budget & Scholarship Fit (10 pts)
        val budgetScore = when {
            university.fullScholarship -> 10.0
            profile.annualBudgetUsd >= university.annualTuitionUsd -> 10.0
            profile.annualBudgetUsd >= university.annualTuitionUsd * 0.5 -> 6.5
            else -> 3.0
        }

        return (gpaScore + langScore + majorScore + prefScore + budgetScore)
            .roundToInt()
            .coerceIn(38, 98)
    }

    fun daysUntilDeadline(deadlineIso: String): Long? {
        return try {
            val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US)
            val deadline = sdf.parse(deadlineIso.take(10)) ?: return null
            val today = sdf.parse(sdf.format(Date())) ?: return null
            val diffMs = deadline.time - today.time
            TimeUnit.MILLISECONDS.toDays(diffMs)
        } catch (_: Exception) {
            null
        }
    }
}

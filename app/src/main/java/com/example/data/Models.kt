package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class AppLanguage(val code: String, val nativeLabel: String) {
    EN("en", "English"),
    FR("fr", "Français"),
    AR("ar", "العربية");

    companion object {
        fun fromCode(code: String?): AppLanguage =
            entries.firstOrNull { it.code == code } ?: EN
    }
}

enum class ThemeMode(val code: String) {
    DARK("dark"),
    LIGHT("light"),
    SYSTEM("system");

    companion object {
        fun fromCode(code: String?): ThemeMode =
            entries.firstOrNull { it.code == code } ?: DARK
    }
}

enum class MatchFilter(val key: String) {
    ALL("all"),
    SCHOLARSHIPS("scholarships"),
    FRANCE_EUROPE("france_europe"),
    TURKEY("turkey"),
    CANADA("canada"),
    GCC_GULF("gcc_gulf"),
    HIGH_MATCH("high_match")
}

enum class ApplicationStatus(val key: String) {
    SAVED("saved"),
    PREPARING("preparing"),
    SUBMITTED("submitted"),
    INTERVIEW("interview"),
    ACCEPTED("accepted"),
    REJECTED("rejected");

    companion object {
        fun fromKey(key: String?): ApplicationStatus =
            entries.firstOrNull { it.key == key } ?: SAVED
    }
}

enum class EducationLevel(val key: String) {
    BACCALAUREATE("baccalaureate"),
    BACHELORS("bachelors"),
    MASTERS("masters");

    companion object {
        fun fromKey(key: String?): EducationLevel =
            entries.firstOrNull { it.key == key } ?: BACCALAUREATE
    }
}

enum class GpaScale(val key: String, val maxVal: Double) {
    SCALE_20("scale_20", 20.0),
    SCALE_4("scale_4", 4.0);

    companion object {
        fun fromKey(key: String?): GpaScale =
            entries.firstOrNull { it.key == key } ?: SCALE_20
    }
}

val CEFR_LEVELS = listOf("none", "A1", "A2", "B1", "B2", "C1", "C2", "native")

val TARGET_COUNTRY_OPTIONS = listOf(
    "France",
    "Germany",
    "Switzerland",
    "Belgium",
    "Italy",
    "Turkey",
    "Canada",
    "UAE",
    "Saudi Arabia",
    "Qatar"
)

data class ChecklistItemDef(
    val id: String
)

val DEFAULT_CHECKLIST_ITEMS = listOf(
    ChecklistItemDef("transcripts"),
    ChecklistItemDef("passport"),
    ChecklistItemDef("language_cert"),
    ChecklistItemDef("recommendations"),
    ChecklistItemDef("motivation_letter"),
    ChecklistItemDef("academic_cv"),
    ChecklistItemDef("diploma"),
    ChecklistItemDef("financial_form")
)

data class University(
    val id: String,
    val name: String,
    val country: String,
    val city: String,
    val region: String, // "france_europe", "turkey", "canada", "gcc_gulf"
    val program: String,
    val degree: String, // "bachelors", "masters", "phd"
    val scholarshipType: String,
    val fullScholarship: Boolean,
    val deadlineIso: String, // YYYY-MM-DD
    val portalUrl: String,
    val language: String, // "en" or "fr"
    val minGpa20: Double,
    val annualTuitionUsd: Int,
    val targetMajors: List<String>,
    val requiredLangLevel: String,
    val highlights: String = ""
)

@Keep
@IgnoreExtraProperties
data class StudentProfile(
    @DocumentId val docId: String = "",
    val userId: String = "",
    val fullName: String = "",
    val currentLevel: String = "baccalaureate",
    val streamMajor: String = "",
    val gpaScale: String = "scale_20",
    val gpaValue: Double = 15.0,
    val arabicLevel: String = "native",
    val frenchLevel: String = "B2",
    val englishLevel: String = "B2",
    val tcfScore: String = "",
    val ieltsScore: String = "",
    val targetCountries: List<String> = emptyList(),
    val annualBudgetUsd: Long = 5000L,
    val careerGoals: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ApplicationEntry(
    @DocumentId val docId: String = "",
    val userId: String = "",
    val universityId: String = "",
    val universityName: String = "",
    val country: String = "",
    val city: String = "",
    val program: String = "",
    val deadlineIso: String = "",
    val portalUrl: String = "",
    val scholarshipType: String = "",
    val saved: Boolean = true,
    val status: String = "saved",
    val notes: String = "",
    val applicationDate: String = "",
    val portalRefId: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class VaultEntry(
    @DocumentId val docId: String = "",
    val userId: String = "",
    val universityId: String = "",
    val docLanguage: String = "en",
    val motivationLetter: String = "",
    val academicCvBullets: String = "",
    val checklistDone: List<String> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

sealed interface AiStreamState {
    data object Idle : AiStreamState
    data class Loading(val target: AiDocTarget) : AiStreamState
    data class Streaming(val target: AiDocTarget, val text: String) : AiStreamState
    data class Success(val target: AiDocTarget, val text: String) : AiStreamState
    data class Error(val message: String) : AiStreamState
}

enum class AiDocTarget {
    LETTER,
    CV
}

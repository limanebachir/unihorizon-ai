package com.example.data

import org.json.JSONArray
import org.json.JSONObject

object FallbackUniversities {
    val DEFAULT_GITHUB_URL =
        "https://raw.githubusercontent.com/unihorizon-ai/data/main/data/universities.json"

    val list: List<University> = listOf(
        University(
            id = "paris_saclay_eiffel",
            name = "Université Paris-Saclay",
            country = "France",
            city = "Paris / Orsay",
            region = "france_europe",
            program = "Computer Science, AI & Applied Math",
            degree = "masters",
            scholarshipType = "Eiffel Excellence Scholarship",
            fullScholarship = true,
            deadlineIso = "2027-01-12",
            portalUrl = "https://www.universite-paris-saclay.fr/en/admission/scholarships-and-financial-aid",
            language = "fr",
            minGpa20 = 15.0,
            annualTuitionUsd = 4000,
            targetMajors = listOf("computer", "ai", "math", "science", "engineering", "informatique", "data"),
            requiredLangLevel = "B2",
            highlights = "Top-ranked French research university with full Eiffel stipend & housing support."
        ),
        University(
            id = "sorbonne_campus_france",
            name = "Sorbonne Université",
            country = "France",
            city = "Paris",
            region = "france_europe",
            program = "Sciences, Mathematics & Informatics",
            degree = "bachelors",
            scholarshipType = "Campus France / Bourse d'Excellence",
            fullScholarship = false,
            deadlineIso = "2027-01-22",
            portalUrl = "https://www.sorbonne-universite.fr/en/admissions",
            language = "fr",
            minGpa20 = 14.0,
            annualTuitionUsd = 3200,
            targetMajors = listOf("math", "science", "physics", "computer", "tech", "informatique"),
            requiredLangLevel = "B2",
            highlights = "Historic Parisian faculty with subsidized public tuition and research tracks."
        ),
        University(
            id = "eth_zurich_esop",
            name = "ETH Zürich",
            country = "Switzerland",
            city = "Zürich",
            region = "france_europe",
            program = "Engineering, Robotics & Computer Science",
            degree = "masters",
            scholarshipType = "Excellence Scholarship (ESOP)",
            fullScholarship = true,
            deadlineIso = "2027-01-31",
            portalUrl = "https://ethz.ch/students/en/studies/financial/scholarships/excellencescholarship.html",
            language = "en",
            minGpa20 = 16.5,
            annualTuitionUsd = 1600,
            targetMajors = listOf("engineering", "computer", "robotics", "math", "physics", "ai"),
            requiredLangLevel = "C1",
            highlights = "Full tuition waiver plus generous living grant for top international scholars."
        ),
        University(
            id = "tum_daad",
            name = "Technical University of Munich (TUM)",
            country = "Germany",
            city = "Munich",
            region = "france_europe",
            program = "Informatics, Data & Electrical Engineering",
            degree = "masters",
            scholarshipType = "DAAD Study Scholarship",
            fullScholarship = true,
            deadlineIso = "2027-02-15",
            portalUrl = "https://www.tum.de/en/studies/application",
            language = "en",
            minGpa20 = 14.8,
            annualTuitionUsd = 600,
            targetMajors = listOf("computer", "tech", "engineering", "data", "electrical", "ai"),
            requiredLangLevel = "B2",
            highlights = "Global engineering powerhouse with low fees and DAAD monthly stipend options."
        ),
        University(
            id = "ku_leuven_master_mind",
            name = "KU Leuven",
            country = "Belgium",
            city = "Leuven",
            region = "france_europe",
            program = "Artificial Intelligence & Engineering",
            degree = "masters",
            scholarshipType = "Master Mind Scholarship",
            fullScholarship = true,
            deadlineIso = "2027-02-01",
            portalUrl = "https://www.kuleuven.be/english/admissions",
            language = "en",
            minGpa20 = 14.5,
            annualTuitionUsd = 7500,
            targetMajors = listOf("ai", "computer", "engineering", "math", "science"),
            requiredLangLevel = "B2",
            highlights = "Awarded by the Government of Flanders with tuition waiver and €10,000+ grant."
        ),
        University(
            id = "polimi_dsu",
            name = "Politecnico di Milano",
            country = "Italy",
            city = "Milan",
            region = "france_europe",
            program = "Architecture, Design & Computer Engineering",
            degree = "bachelors",
            scholarshipType = "DSU Merit & Need Scholarship",
            fullScholarship = true,
            deadlineIso = "2027-03-05",
            portalUrl = "https://www.polimi.it/en/prospective-students",
            language = "en",
            minGpa20 = 13.5,
            annualTuitionUsd = 4200,
            targetMajors = listOf("engineering", "architecture", "design", "computer", "tech"),
            requiredLangLevel = "B2",
            highlights = "Leading European polytechnic offering full tuition waivers and campus meals."
        ),
        University(
            id = "metu_turkiye_burslari",
            name = "Middle East Technical University (METU)",
            country = "Turkey",
            city = "Ankara",
            region = "turkey",
            program = "Computer Engineering & Aerospace",
            degree = "bachelors",
            scholarshipType = "Türkiye Bursları (Full)",
            fullScholarship = true,
            deadlineIso = "2027-02-20",
            portalUrl = "https://www.turkiyeburslari.gov.tr/",
            language = "en",
            minGpa20 = 13.5,
            annualTuitionUsd = 1500,
            targetMajors = listOf("computer", "engineering", "aerospace", "math", "science", "tech"),
            requiredLangLevel = "B1",
            highlights = "Covers full tuition, flights, accommodation, health insurance, and monthly stipend."
        ),
        University(
            id = "koc_university_merit",
            name = "Koç University",
            country = "Turkey",
            city = "Istanbul",
            region = "turkey",
            program = "Data Science, Economics & Engineering",
            degree = "masters",
            scholarshipType = "Koç Full Merit Scholarship",
            fullScholarship = true,
            deadlineIso = "2027-03-15",
            portalUrl = "https://international.ku.edu.tr/",
            language = "en",
            minGpa20 = 14.5,
            annualTuitionUsd = 22000,
            targetMajors = listOf("data", "economics", "computer", "engineering", "business", "ai"),
            requiredLangLevel = "B2",
            highlights = "Highly selective research campus in Istanbul with 100% tuition & housing awards."
        ),
        University(
            id = "itu_istanbul_burs",
            name = "Istanbul Technical University (ITU)",
            country = "Turkey",
            city = "Istanbul",
            region = "turkey",
            program = "AI, Mechanical & Civil Engineering",
            degree = "bachelors",
            scholarshipType = "Türkiye Bursları (Full)",
            fullScholarship = true,
            deadlineIso = "2027-02-20",
            portalUrl = "https://www.itu.edu.tr/en/prospective-students",
            language = "en",
            minGpa20 = 13.0,
            annualTuitionUsd = 1800,
            targetMajors = listOf("engineering", "ai", "mechanical", "civil", "tech", "science"),
            requiredLangLevel = "B1",
            highlights = "Historic technical university with strong industry ties across Europe and Asia."
        ),
        University(
            id = "uoft_pearson",
            name = "University of Toronto",
            country = "Canada",
            city = "Toronto",
            region = "canada",
            program = "Computer Science & Machine Learning",
            degree = "bachelors",
            scholarshipType = "Lester B. Pearson Scholarship",
            fullScholarship = true,
            deadlineIso = "2027-01-15",
            portalUrl = "https://future.utoronto.ca/pearson/",
            language = "en",
            minGpa20 = 16.0,
            annualTuitionUsd = 45000,
            targetMajors = listOf("computer", "ai", "math", "science", "engineering", "data"),
            requiredLangLevel = "C1",
            highlights = "Covers 4 years of tuition, books, incidental fees, and full residence support."
        ),
        University(
            id = "mcgill_entrance",
            name = "McGill University",
            country = "Canada",
            city = "Montreal",
            region = "canada",
            program = "Software Engineering & Biomedical Sciences",
            degree = "bachelors",
            scholarshipType = "Major Entrance Scholarship",
            fullScholarship = false,
            deadlineIso = "2027-02-01",
            portalUrl = "https://www.mcgill.ca/undergraduate-admissions/",
            language = "en",
            minGpa20 = 15.2,
            annualTuitionUsd = 34000,
            targetMajors = listOf("software", "computer", "engineering", "bio", "science", "medicine"),
            requiredLangLevel = "B2",
            highlights = "Bilingual Montreal hub offering renewable merit scholarships up to $12,000/yr."
        ),
        University(
            id = "udem_exemption",
            name = "Université de Montréal",
            country = "Canada",
            city = "Montreal",
            region = "canada",
            program = "Intelligence Artificielle & Informatique",
            degree = "masters",
            scholarshipType = "UdeM Exemption Scholarship",
            fullScholarship = false,
            deadlineIso = "2027-02-10",
            portalUrl = "https://admission.umontreal.ca/en/",
            language = "fr",
            minGpa20 = 14.2,
            annualTuitionUsd = 16000,
            targetMajors = listOf("ai", "informatique", "computer", "math", "science", "data"),
            requiredLangLevel = "B2",
            highlights = "Home to Mila AI Institute; automatic tuition exemption grants for international students."
        ),
        University(
            id = "khalifa_university_uae",
            name = "Khalifa University",
            country = "UAE",
            city = "Abu Dhabi",
            region = "gcc_gulf",
            program = "Robotics, AI & Renewable Energy",
            degree = "masters",
            scholarshipType = "KU Full Graduate Scholarship",
            fullScholarship = true,
            deadlineIso = "2027-04-01",
            portalUrl = "https://www.ku.ac.ae/admissions",
            language = "en",
            minGpa20 = 14.8,
            annualTuitionUsd = 28000,
            targetMajors = listOf("robotics", "ai", "energy", "engineering", "computer", "tech"),
            requiredLangLevel = "B2",
            highlights = "100% tuition waiver, monthly stipend, medical insurance, and accommodation in Abu Dhabi."
        ),
        University(
            id = "kaust_fellowship",
            name = "KAUST",
            country = "Saudi Arabia",
            city = "Thuwal",
            region = "gcc_gulf",
            program = "Computer Science, AI & Bioengineering",
            degree = "masters",
            scholarshipType = "KAUST Full Fellowship",
            fullScholarship = true,
            deadlineIso = "2027-03-10",
            portalUrl = "https://admissions.kaust.edu.sa/",
            language = "en",
            minGpa20 = 15.5,
            annualTuitionUsd = 35000,
            targetMajors = listOf("computer", "ai", "bio", "science", "engineering", "math"),
            requiredLangLevel = "B2",
            highlights = "Every admitted student receives full tuition, $20K–$30K stipend, and free campus housing."
        ),
        University(
            id = "qatar_university_intl",
            name = "Qatar University",
            country = "Qatar",
            city = "Doha",
            region = "gcc_gulf",
            program = "Engineering, Computing & Architecture",
            degree = "bachelors",
            scholarshipType = "QU International Scholarship",
            fullScholarship = true,
            deadlineIso = "2027-03-20",
            portalUrl = "https://www.qu.edu.qa/en-us/students/admission/scholarships",
            language = "en",
            minGpa20 = 14.5,
            annualTuitionUsd = 14000,
            targetMajors = listOf("engineering", "computer", "architecture", "tech", "science", "math"),
            requiredLangLevel = "B2",
            highlights = "Full tuition exemption, textbooks, student housing, and round-trip airfare."
        )
    )

    fun normalizeId(raw: String): String {
        val cleaned = raw.trim().lowercase().replace(Regex("[^a-z0-9_\\-]"), "_").take(100)
        return cleaned.ifBlank { "uni_${System.currentTimeMillis()}" }
    }

    fun parseUniversitiesJson(rawJson: String): List<University> {
        val trimmed = rawJson.trim()
        val array: JSONArray = if (trimmed.startsWith("[")) {
            JSONArray(trimmed)
        } else {
            val root = JSONObject(trimmed)
            root.optJSONArray("universities") ?: JSONArray()
        }
        val result = mutableListOf<University>()
        for (i in 0 until array.length()) {
            val obj = array.optJSONObject(i) ?: continue
            val name = obj.optString("name").trim()
            if (name.isBlank()) continue
            val rawId = obj.optString("id").ifBlank { "${name}_$i" }
            val majorsArray = obj.optJSONArray("targetMajors") ?: obj.optJSONArray("majors")
            val majors = mutableListOf<String>()
            if (majorsArray != null) {
                for (j in 0 until majorsArray.length()) {
                    val m = majorsArray.optString(j).trim()
                    if (m.isNotBlank()) majors.add(m)
                }
            }
            val country = obj.optString("country", "Global")
            val inferredRegion = obj.optString("region").ifBlank { inferRegion(country) }
            result.add(
                University(
                    id = normalizeId(rawId),
                    name = name,
                    country = country,
                    city = obj.optString("city", ""),
                    region = inferredRegion,
                    program = obj.optString("program", "General Studies"),
                    degree = obj.optString("degree", "bachelors").lowercase(),
                    scholarshipType = obj.optString("scholarshipType", "Merit Scholarship"),
                    fullScholarship = obj.optBoolean("isFullScholarship", obj.optBoolean("fullScholarship", false)),
                    deadlineIso = obj.optString("deadlineIso", obj.optString("deadline", "2027-03-01")),
                    portalUrl = obj.optString("portalUrl", obj.optString("url", "")),
                    language = obj.optString("language", "en").lowercase().let { if (it == "fr") "fr" else "en" },
                    minGpa20 = obj.optDouble("minGpa20", 13.5),
                    annualTuitionUsd = obj.optInt("annualTuitionUsd", 5000),
                    targetMajors = majors,
                    requiredLangLevel = obj.optString("requiredLangLevel", "B2"),
                    highlights = obj.optString("highlights", "")
                )
            )
        }
        return result
    }

    private fun inferRegion(country: String): String {
        val c = country.lowercase()
        return when {
            c in listOf("france", "germany", "switzerland", "belgium", "italy", "spain", "netherlands", "uk") -> "france_europe"
            c == "turkey" || c == "türkiye" -> "turkey"
            c == "canada" -> "canada"
            c in listOf("uae", "saudi arabia", "qatar", "kuwait", "oman", "bahrain") -> "gcc_gulf"
            else -> "france_europe"
        }
    }
}

package com.custom.upscprep

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.time.LocalDate
import java.time.temporal.ChronoUnit
import java.time.temporal.TemporalAdjusters

enum class LearningMode(val label: String) {
    TEXT("📖 Text Mode"),
    VIDEO("🎥 Video Mode"),
    BALANCED("⚖️ Balanced")
}

data class DailyMetricRecord(
    val dateIso: String,
    val studyPercent: Float,
    val distractionPercent: Float,
    val sleepHours: Float,
    val sunlightDone: Boolean = false,
    val exerciseDone: Boolean = false,
    val bathDone: Boolean = false,
    val tasksCompletedCount: Int = 0,
    val lackCategory: String = "",
    val lackReasonDetail: String = ""
) {
    val isSleepOptimal: Boolean get() = sleepHours in 5.75f..8.25f
}

data class ChapterItem(
    val id: String,
    val title: String,
    val subject: String,
    val hasRealPyqs: Boolean,
    val learnedDone: Boolean = false,
    val chapterTestDone: Boolean = false,
    val pyqOrAiPracticeDone: Boolean = false,
    val accuracyPercent: Int = 0,
    val completedDateIso: String? = null
) {
    val progressPercent: Int
        get() = (if (learnedDone) 34 else 0) +
                (if (chapterTestDone) 33 else 0) +
                (if (pyqOrAiPracticeDone) 33 else 0)

    fun computeRevisionDates(): List<Pair<String, LocalDate>> {
        val base = completedDateIso?.let { runCatching { LocalDate.parse(it) }.getOrNull() } ?: LocalDate.now()
        val d7 = base.plusDays(7)
        val d14 = base.plusDays(14)
        val d21 = base.plusDays(21)
        val monthEnd = base.with(TemporalAdjusters.lastDayOfMonth()).let {
            if (!it.isAfter(d21)) it.plusMonths(1).with(TemporalAdjusters.lastDayOfMonth()) else it
        }
        return listOf(
            "7th Day" to d7,
            "14th Day" to d14,
            "21st Day" to d21,
            "Month-End" to monthEnd
        )
    }
}

data class SubjectTrack(
    val subjectName: String,
    val foundationBooks: String,
    val advancedStandardBooks: String,
    val hiddenEdgeArsenal: String,
    val chapters: List<ChapterItem>
) {
    val foundationChapters: List<ChapterItem> get() = chapters.filter { !it.id.startsWith("adv_") }
    val foundationPercent: Int
        get() = if (foundationChapters.isEmpty()) 100
        else foundationChapters.sumOf { it.progressPercent } / foundationChapters.size

    val isAdvancedUnlocked: Boolean get() = foundationPercent == 100
    val totalSubjectPercent: Int
        get() = if (chapters.isEmpty()) 0 else chapters.sumOf { it.progressPercent } / chapters.size
}

data class OfficialPortalItem(
    val name: String,
    val url: String,
    val cadence: String,
    val exactExtractionRule: String,
    val gsTag: String,
    val checkedThisCycle: Boolean = false
)

data class TodoScheduleItem(
    val id: String,
    val title: String,
    val timeSlot: String,
    val completed: Boolean = false
)

data class IntrospectionEntry(
    val dateIso: String,
    val reflectionText: String,
    val aiAdvice: String
)

object AspirantCognitiveProfile {
    const val PERSONALITY_SYSTEM_CONTEXT = """
ASPIRANT COGNITIVE & PERSONALITY PROFILE (Tailor all coaching, summaries, and recovery advice to this):
1. Visual & Concept-First Thinker: Learns best through pictures, maps, flowcharts, and first-principles 'why' logic—never circular definitions or dry rote drills.
2. All-or-Nothing Routine Guardrail: Flows intensely on good days, but risks total stops if perfection breaks or rumination/guilt loops start.
3. Anti-Rumination & Micro-Consistency Rules: Always apply 'Review BEFORE action, not guilt after action', 'Minimum over Perfection (5 minutes counts as a win)', 'Never skip two days in a row', and 'Return after a break with just 10 minutes'.
4. Preferred Self-Analysis Format: Use the 3-Line Formula (What happened -> Why the brain did it -> What it leads to) with clear tactical leverage.
"""
}

object ManualSeedData {
    fun defaultSubjectTracks(): List<SubjectTrack> = listOf(
        SubjectTrack(
            subjectName = "Indian Polity & Constitution (GS2)",
            foundationBooks = "Class 11 NCERT: Indian Constitution at Work (10 Ch) + Political Theory (8 Ch)",
            advancedStandardBooks = "M. Laxmikanth (Tier 1–3) + P.M. Bakshi Bare Act",
            hiddenEdgeArsenal = "25 Landmark SC Verdicts + Sarkaria/Punchhi & 2nd ARC Reports",
            chapters = listOf(
                ChapterItem("f_pol_1", "NCERT: Constitution Why & How, Rights & Writs", "Polity", true, true, true, true, 88, LocalDate.now().toString()),
                ChapterItem("f_pol_2", "NCERT: Executive, Legislature, Judiciary & Federalism", "Polity", true, true, true, false, 82),
                ChapterItem("adv_pol_1", "ADVANCED: Laxmikanth Tier-1 + Bare Act Arts. 12–368", "Polity", true, false, false, false, 0),
                ChapterItem("adv_pol_2", "ADVANCED: 25 SC Judgments & 2nd ARC Recommendations", "Polity", true, false, false, false, 0)
            )
        ),
        SubjectTrack(
            subjectName = "Mathematics Optional (500 Marks • B.Sc. Maths Aligned)",
            foundationBooks = "Sem 1–6 Core DSC/DSE + 10+2 PCM Mechanics/Calculus Base",
            advancedStandardBooks = "Gallian, Malik-Arora, Raisinghania (ODE/PDE/Fluid), Schaum's",
            hiddenEdgeArsenal = "Mode A (Pure Proof-Rigor) + Mode B (Applied Speed-Templates) + Formula Registers",
            chapters = listOf(
                ChapterItem("f_math_1", "Sem 1–2: Linear Algebra & Calculus Foundation", "Maths Optional", true, true, true, true, 92, LocalDate.now().toString()),
                ChapterItem("adv_math_1", "ADVANCED Mode A: Real & Complex Analysis Proof Rigor", "Maths Optional", true, false, false, false, 0),
                ChapterItem("adv_math_2", "ADVANCED Mode B: ODE/PDE, LPP & Fluid Dynamics Templates", "Maths Optional", true, false, false, false, 0)
            )
        ),
        SubjectTrack(
            subjectName = "Economy, Geography, History & Ethics (GS1/GS3/GS4)",
            foundationBooks = "Class 11–12 Macro/Indian Eco + 4 Geography NCERTs + TN Class 11 History (Vol 1 & 2)",
            advancedStandardBooks = "Vivek Singh, Spectrum (Units 3–9), G.C. Leong (Pt 2), PMF IAS Env, Lexicon",
            hiddenEdgeArsenal = "Economic Survey Charts, Global Chokepoint Maps & Real Administrator Example Bank",
            chapters = listOf(
                ChapterItem("f_gs_1", "Foundation: Macro NCERT (Ch 2,3,5,6) + Physical Geography", "GS Core", true, true, false, false, 79),
                ChapterItem("adv_gs_1", "ADVANCED: Vivek Singh + Spectrum Appendices + PMF IAS", "GS Core", true, false, false, false, 0)
            )
        )
    )

    fun defaultOfficialPortals(): List<OfficialPortalItem> = listOf(
        OfficialPortalItem("PIB (pib.gov.in)", "https://pib.gov.in", "Weekly (Sun 20m) + Yearly", "Weekly Explainers, Cabinet decisions & Dec/Jan Ministry Year-End Reviews", "GS2 & GS3"),
        OfficialPortalItem("PRS Legislative (prsindia.org)", "https://prsindia.org", "Monthly / Session-Wise", "2-page Bill Summaries, Standing Committee Reports & Vital Stats", "GS2 Polity"),
        OfficialPortalItem("Sansad TV (sansadtv.nic.in)", "https://sansadtv.nic.in", "Twice a Week (25m)", "Perspective panel discussions on national policy, SC rulings & summits", "GS2/GS3/Interview"),
        OfficialPortalItem("MEA Briefs (mea.gov.in)", "https://mea.gov.in", "Monthly / Summit-Wise", "Briefs on Foreign Relations & QUAD/BRICS/G20 joint statements", "GS2 IR"),
        OfficialPortalItem("RBI Reports (rbi.gov.in)", "https://rbi.gov.in", "Bi-Monthly + Yearly", "Monetary Policy Statement (Repo/SDF/Inflation) & Financial Stability Report", "GS3 Economy"),
        OfficialPortalItem("NITI Aayog (niti.gov.in)", "https://niti.gov.in", "Quarterly / As Released", "Executive summaries of MPI, SDG India Index & Export Preparedness", "GS1/GS2/GS3"),
        OfficialPortalItem("ISRO & MoEFCC", "https://isro.gov.in", "Monthly / Mission-Wise", "Launch vehicles/orbits + new Ramsar sites, Tiger Reserves & COP targets", "GS3 Sci-Tech/Env"),
        OfficialPortalItem("Union Budget & Eco Survey", "https://indiabudget.gov.in", "Yearly (Feb 1–15)", "Budget at a Glance & Economic Survey Chapter Summaries/Key Charts", "GS3 & Essay")
    )
}

class AppRepository(context: Context) {
    private val prefs = context.getSharedPreferences("upsc_prep_pro_prefs", Context.MODE_PRIVATE)

    var journeyStartDateIso: String
        get() {
            val saved = prefs.getString("journey_start_date", null)
            if (saved != null) return saved
            val todayIso = LocalDate.now().toString()
            prefs.edit().putString("journey_start_date", todayIso).apply()
            return todayIso
        }
        set(value) = prefs.edit().putString("journey_start_date", value).apply()

    fun getCurrentJourneyMonth(): Int {
        val start = runCatching { LocalDate.parse(journeyStartDateIso) }.getOrDefault(LocalDate.now())
        val monthsElapsed = ChronoUnit.MONTHS.between(start, LocalDate.now()).toInt()
        return (monthsElapsed + 1).coerceIn(1, 36)
    }

    var geminiApiKey: String
        get() = prefs.getString("gemini_api_key", "") ?: ""
        set(value) = prefs.edit().putString("gemini_api_key", value.trim()).apply()

    var uploadedResearchContext: String
        get() = prefs.getString("uploaded_research_context", "") ?: ""
        set(value) = prefs.edit().putString("uploaded_research_context", value).apply()

    var minStudyBenchmarkPercent: Float
        get() = prefs.getFloat("min_study_benchmark", 60f)
        set(value) = prefs.edit().putFloat("min_study_benchmark", value.coerceIn(10f, 100f)).apply()

    var maxDistractionBenchmarkPercent: Float
        get() = prefs.getFloat("max_distraction_benchmark", 15f)
        set(value) = prefs.edit().putFloat("max_distraction_benchmark", value.coerceIn(1f, 80f)).apply()

    var targetBedtimeHour: Int
        get() = prefs.getInt("bedtime_hour", 22)
        set(value) = prefs.edit().putInt("bedtime_hour", value.coerceIn(0, 23)).apply()

    var targetBedtimeMinute: Int
        get() = prefs.getInt("bedtime_minute", 30)
        set(value) = prefs.edit().putInt("bedtime_minute", value.coerceIn(0, 59)).apply()

    var targetWakeHour: Int
        get() = prefs.getInt("wake_hour", 5)
        set(value) = prefs.edit().putInt("wake_hour", value.coerceIn(0, 23)).apply()

    var targetWakeMinute: Int
        get() = prefs.getInt("wake_minute", 30)
        set(value) = prefs.edit().putInt("wake_minute", value.coerceIn(0, 59)).apply()

    var learningMode: LearningMode
        get() = runCatching {
            LearningMode.valueOf(prefs.getString("learning_mode", LearningMode.BALANCED.name) ?: LearningMode.BALANCED.name)
        }.getOrDefault(LearningMode.BALANCED)
        set(value) = prefs.edit().putString("learning_mode", value.name).apply()

    var integrityPoints: Float
        get() = prefs.getFloat("integrity_points", 100f)
        set(value) = prefs.edit().putFloat("integrity_points", value.coerceIn(0f, 100f)).apply()

    var totalIntegrityDropsCount: Int
        get() = prefs.getInt("integrity_drops_count", 0)
        set(value) = prefs.edit().putInt("integrity_drops_count", value.coerceAtLeast(0)).apply()

    val isOfficialFullTestBlockedByIntegrity: Boolean
        get() = integrityPoints < 80f

    var streakDays: Int
        get() = prefs.getInt("streak_days", 1)
        set(value) = prefs.edit().putInt("streak_days", value.coerceAtLeast(0)).apply()

    var blockerEnabled: Boolean
        get() = prefs.getBoolean("blocker_enabled", false)
        set(value) = prefs.edit().putBoolean("blocker_enabled", value).apply()

    var blockedPackages: Set<String>
        get() = prefs.getStringSet(
            "blocked_packages",
            setOf("com.instagram.android", "com.zhiliaoapp.musically", "com.facebook.katana", "com.snapchat.android")
        ) ?: emptySet()
        set(value) = prefs.edit().putStringSet("blocked_packages", value).apply()

    var lastPrelimsScorePercent: Float
        get() = prefs.getFloat("last_prelims_score", 62f)
        set(value) = prefs.edit().putFloat("last_prelims_score", value.coerceIn(0f, 100f)).apply()

    var lastMainsScorePercent: Float
        get() = prefs.getFloat("last_mains_score", 55f)
        set(value) = prefs.edit().putFloat("last_mains_score", value.coerceIn(0f, 100f)).apply()

    var lastPyqScorePercent: Float
        get() = prefs.getFloat("last_pyq_score", 65f)
        set(value) = prefs.edit().putFloat("last_pyq_score", value.coerceIn(0f, 100f)).apply()

    var lastAccuracyPercent: Float
        get() = prefs.getFloat("last_accuracy_percent", 70f)
        set(value) = prefs.edit().putFloat("last_accuracy_percent", value.coerceIn(0f, 100f)).apply()

    fun getIntegrityGainPerHonestPyq(): Float {
        // Gets harder to recover after repeated integrity drops
        val penaltyFactor = 1f + (totalIntegrityDropsCount * 0.25f)
        return (1.0f / penaltyFactor).coerceAtLeast(0.25f)
    }

    fun applyCheatingPenalty() {
        integrityPoints = (integrityPoints - 5.0f).coerceAtLeast(0f)
        totalIntegrityDropsCount += 1
    }

    fun rewardHonestPyqPractice(honestCount: Int): Float {
        val gain = honestCount * getIntegrityGainPerHonestPyq()
        integrityPoints = (integrityPoints + gain).coerceAtMost(100f)
        return gain
    }

    fun isOfficialExamLocked(examId: String): Boolean {
        return prefs.getBoolean("locked_exam_$examId", false)
    }

    fun lockOfficialExamForever(examId: String) {
        prefs.edit().putBoolean("locked_exam_$examId", true).apply()
    }

    fun saveDailyMetric(record: DailyMetricRecord) {
        val current = loadAllMetrics().toMutableList()
        val idx = current.indexOfFirst { it.dateIso == record.dateIso }
        if (idx >= 0) current[idx] = record else current.add(record)
        val sorted = current.sortedBy { it.dateIso }
        val arr = JSONArray()
        sorted.forEach { r ->
            arr.put(JSONObject().apply {
                put("dateIso", r.dateIso)
                put("studyPercent", r.studyPercent.toDouble())
                put("distractionPercent", r.distractionPercent.toDouble())
                put("sleepHours", r.sleepHours.toDouble())
                put("sunlightDone", r.sunlightDone)
                put("exerciseDone", r.exerciseDone)
                put("bathDone", r.bathDone)
                put("tasksCompletedCount", r.tasksCompletedCount)
                put("lackCategory", r.lackCategory)
                put("lackReasonDetail", r.lackReasonDetail)
            })
        }
        prefs.edit().putString("daily_metrics_json", arr.toString()).apply()

        streakDays = sorted.reversed().takeWhile {
            it.studyPercent >= minStudyBenchmarkPercent && it.distractionPercent <= maxDistractionBenchmarkPercent
        }.size.coerceAtLeast(if (record.studyPercent >= minStudyBenchmarkPercent) 1 else 0)
    }

    fun loadAllMetrics(): List<DailyMetricRecord> {
        val raw = prefs.getString("daily_metrics_json", null) ?: return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            (0 until arr.length()).map { i ->
                val o = arr.getJSONObject(i)
                DailyMetricRecord(
                    dateIso = o.getString("dateIso"),
                    studyPercent = o.optDouble("studyPercent", 0.0).toFloat(),
                    distractionPercent = o.optDouble("distractionPercent", 10.0).toFloat(),
                    sleepHours = o.optDouble("sleepHours", 7.0).toFloat(),
                    sunlightDone = o.optBoolean("sunlightDone", false),
                    exerciseDone = o.optBoolean("exerciseDone", false),
                    bathDone = o.optBoolean("bathDone", false),
                    tasksCompletedCount = o.optInt("tasksCompletedCount", 0),
                    lackCategory = o.optString("lackCategory", ""),
                    lackReasonDetail = o.optString("lackReasonDetail", "")
                )
            }
        }.getOrDefault(emptyList())
    }

    fun saveTodoItems(items: List<TodoScheduleItem>) {
        val arr = JSONArray()
        items.forEach { t ->
            arr.put(JSONObject().apply {
                put("id", t.id)
                put("title", t.title)
                put("timeSlot", t.timeSlot)
                put("completed", t.completed)
            })
        }
        prefs.edit().putString("todo_items_json", arr.toString()).apply()
    }

    fun loadTodoItems(): List<TodoScheduleItem> {
        val raw = prefs.getString("todo_items_json", null) ?: return listOf(
            TodoScheduleItem("t1", "Read The Hindu Editorial (35m) + Extract GS Notes (15m)", "07:00 AM"),
            TodoScheduleItem("t2", "Active Foundation / Standard Book Block (2 Hrs)", "09:00 AM"),
            TodoScheduleItem("t3", "Mathematics Optional Practice / Theorem Register (1.5 Hrs)", "02:30 PM"),
            TodoScheduleItem("t4", "Daily Anti-Cheat PYQ Drill + Review ⭐ Mistakes", "07:30 PM")
        )
        return runCatching {
            val arr = JSONArray(raw)
            (0 until arr.length()).map { i ->
                val o = arr.getJSONObject(i)
                TodoScheduleItem(
                    id = o.getString("id"),
                    title = o.getString("title"),
                    timeSlot = o.optString("timeSlot", ""),
                    completed = o.optBoolean("completed", false)
                )
            }
        }.getOrDefault(emptyList())
    }

    fun exportBackupJson(): String {
        return JSONObject().apply {
            put("journeyStartDateIso", journeyStartDateIso)
            put("integrityPoints", integrityPoints.toDouble())
            put("totalIntegrityDropsCount", totalIntegrityDropsCount)
            put("streakDays", streakDays)
            put("minStudyBenchmarkPercent", minStudyBenchmarkPercent.toDouble())
            put("maxDistractionBenchmarkPercent", maxDistractionBenchmarkPercent.toDouble())
            put("metrics", JSONArray(prefs.getString("daily_metrics_json", "[]") ?: "[]"))
            put("todos", JSONArray(prefs.getString("todo_items_json", "[]") ?: "[]"))
        }.toString(2)
    }

    fun importBackupJson(raw: String): Boolean {
        return runCatching {
            val o = JSONObject(raw)
            if (o.has("journeyStartDateIso")) journeyStartDateIso = o.getString("journeyStartDateIso")
            if (o.has("integrityPoints")) integrityPoints = o.getDouble("integrityPoints").toFloat()
            if (o.has("totalIntegrityDropsCount")) totalIntegrityDropsCount = o.getInt("totalIntegrityDropsCount")
            if (o.has("streakDays")) streakDays = o.getInt("streakDays")
            if (o.has("minStudyBenchmarkPercent")) minStudyBenchmarkPercent = o.getDouble("minStudyBenchmarkPercent").toFloat()
            if (o.has("maxDistractionBenchmarkPercent")) maxDistractionBenchmarkPercent = o.getDouble("maxDistractionBenchmarkPercent").toFloat()
            if (o.has("metrics")) prefs.edit().putString("daily_metrics_json", o.getJSONArray("metrics").toString()).apply()
            if (o.has("todos")) prefs.edit().putString("todo_items_json", o.getJSONArray("todos").toString()).apply()
            true
        }.getOrDefault(false)
    }
}

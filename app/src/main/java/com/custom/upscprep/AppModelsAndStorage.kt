package com.custom.upscprep

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.time.LocalDate
import java.util.UUID

enum class LearningMode(val title: String) {
    GUIDED_AI("AI Guided"),
    SELF_STUDY("Self Study")
}

data class DailyMetricRecord(
    val dateIso: String,
    val studyPercent: Float,
    val sleepHours: Float,
    val distractionPercent: Float,
    val tasksCompletedCount: Int,
    val sunlightDone: Boolean,
    val exerciseDone: Boolean,
    val bathDone: Boolean
)

data class SubjectTrack(
    val id: String = UUID.randomUUID().toString(),
    val name: String,
    val totalChapters: Int,
    val masteredChapters: Int,
    val revisionCount: Int = 0,
    val targetDateIso: String = LocalDate.now().plusMonths(3).toString()
)

data class StudyNote(
    val id: String = UUID.randomUUID().toString(),
    val subject: String,
    val title: String,
    val body: String,
    val updatedAtIso: String = LocalDate.now().toString()
)

data class MistakeRecord(
    val id: String = UUID.randomUUID().toString(),
    val subject: String,
    val topic: String,
    val reason: String,
    val fixPlan: String,
    val resolved: Boolean = false,
    val dateIso: String = LocalDate.now().toString()
)

data class DailyImprovementItem(
    val id: String = UUID.randomUUID().toString(),
    val area: String,
    val stepByStepFix: String,
    val improvedToday: Boolean = false
)

object AspirantCognitiveProfile {
    const val PERSONALITY_SYSTEM_CONTEXT = """
You are a disciplined, realistic UPSC Civil Services Examination mentor.
Prioritize high-yield Prelims and Mains clarity, NCERT-to-standard-book linkage, PYQ trend reasoning, and concise bullet-point action plans.
Avoid vague motivational fluff. Give structured answers ready for revision.
"""
}

class AppRepository(context: Context) {
    private val prefs = context.getSharedPreferences("upsc_prep_pro_prefs", Context.MODE_PRIVATE)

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

    var learningMode: LearningMode
        get() = runCatching {
            LearningMode.valueOf(prefs.getString("learning_mode", LearningMode.GUIDED_AI.name) ?: LearningMode.GUIDED_AI.name)
        }.getOrDefault(LearningMode.GUIDED_AI)
        set(value) = prefs.edit().putString("learning_mode", value.name).apply()

    var integrityPoints: Float
        get() = prefs.getFloat("integrity_points", 100f)
        set(value) = prefs.edit().putFloat("integrity_points", value.coerceIn(0f, 100f)).apply()

    var totalIntegrityDropsCount: Int
        get() = prefs.getInt("integrity_drops_count", 0)
        set(value) = prefs.edit().putInt("integrity_drops_count", value.coerceAtLeast(0)).apply()

    var streakDays: Int
        get() = prefs.getInt("streak_days", 1)
        set(value) = prefs.edit().putInt("streak_days", value.coerceAtLeast(0)).apply()

    var strictExamActive: Boolean
        get() = prefs.getBoolean("strict_exam_active", false)
        set(value) = prefs.edit().putBoolean("strict_exam_active", value).apply()

    var blockerEnabled: Boolean
        get() = prefs.getBoolean("blocker_enabled", false)
        set(value) = prefs.edit().putBoolean("blocker_enabled", value).apply()

    var blockedPackages: Set<String>
        get() = prefs.getStringSet(
            "blocked_packages",
            setOf("com.instagram.android", "com.zhiliaoapp.musically", "com.facebook.katana")
        ) ?: emptySet()
        set(value) = prefs.edit().putStringSet("blocked_packages", value).apply()

    var mandatoryFixedTestDoneDate: String
        get() = prefs.getString("mandatory_test_done_date", "") ?: ""
        set(value) = prefs.edit().putString("mandatory_test_done_date", value).apply()

    var lastPrelimsScorePercent: Float
        get() = prefs.getFloat("last_prelims_score", 62f)
        set(value) = prefs.edit().putFloat("last_prelims_score", value.coerceIn(0f, 100f)).apply()

    var lastMainsScorePercent: Float
        get() = prefs.getFloat("last_mains_score", 55f)
        set(value) = prefs.edit().putFloat("last_mains_score", value.coerceIn(0f, 100f)).apply()

    var lastPyqScorePercent: Float
        get() = prefs.getFloat("last_pyq_score", 64f)
        set(value) = prefs.edit().putFloat("last_pyq_score", value.coerceIn(0f, 100f)).apply()

    var lastAccuracyPercent: Float
        get() = prefs.getFloat("last_accuracy_percent", 68f)
        set(value) = prefs.edit().putFloat("last_accuracy_percent", value.coerceIn(0f, 100f)).apply()

    fun saveDailyMetric(record: DailyMetricRecord) {
        val current = loadAllMetrics().toMutableList()
        val existingIdx = current.indexOfFirst { it.dateIso == record.dateIso }
        if (existingIdx >= 0) {
            current[existingIdx] = record
        } else {
            current.add(record)
        }
        val sorted = current.sortedByDescending { it.dateIso }
        val arr = JSONArray()
        sorted.forEach { r ->
            arr.put(JSONObject().apply {
                put("dateIso", r.dateIso)
                put("studyPercent", r.studyPercent.toDouble())
                put("sleepHours", r.sleepHours.toDouble())
                put("distractionPercent", r.distractionPercent.toDouble())
                put("tasksCompletedCount", r.tasksCompletedCount)
                put("sunlightDone", r.sunlightDone)
                put("exerciseDone", r.exerciseDone)
                put("bathDone", r.bathDone)
            })
        }
        prefs.edit().putString("daily_metrics_json", arr.toString()).apply()

        if (record.studyPercent < minStudyBenchmarkPercent || record.distractionPercent > maxDistractionBenchmarkPercent) {
            integrityPoints = (integrityPoints - 5f).coerceAtLeast(0f)
            totalIntegrityDropsCount += 1
        } else {
            streakDays = sorted.takeWhile {
                it.studyPercent >= minStudyBenchmarkPercent && it.distractionPercent <= maxDistractionBenchmarkPercent
            }.size.coerceAtLeast(1)
        }
    }

    fun loadAllMetrics(): List<DailyMetricRecord> {
        val raw = prefs.getString("daily_metrics_json", null) ?: return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    add(
                        DailyMetricRecord(
                            dateIso = o.getString("dateIso"),
                            studyPercent = o.optDouble("studyPercent", 0.0).toFloat(),
                            sleepHours = o.optDouble("sleepHours", 7.0).toFloat(),
                            distractionPercent = o.optDouble("distractionPercent", 10.0).toFloat(),
                            tasksCompletedCount = o.optInt("tasksCompletedCount", 0),
                            sunlightDone = o.optBoolean("sunlightDone", false),
                            exerciseDone = o.optBoolean("exerciseDone", false),
                            bathDone = o.optBoolean("bathDone", false)
                        )
                    )
                }
            }
        }.getOrDefault(emptyList())
    }

    fun saveSubjectTracks(tracks: List<SubjectTrack>) {
        val arr = JSONArray()
        tracks.forEach { t ->
            arr.put(JSONObject().apply {
                put("id", t.id)
                put("name", t.name)
                put("totalChapters", t.totalChapters)
                put("masteredChapters", t.masteredChapters)
                put("revisionCount", t.revisionCount)
                put("targetDateIso", t.targetDateIso)
            })
        }
        prefs.edit().putString("subject_tracks_json", arr.toString()).apply()
    }

    fun loadSubjectTracks(): List<SubjectTrack> {
        val raw = prefs.getString("subject_tracks_json", null)
        if (raw.isNullOrBlank()) return defaultSubjectTracks()
        return runCatching {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    add(
                        SubjectTrack(
                            id = o.optString("id", UUID.randomUUID().toString()),
                            name = o.getString("name"),
                            totalChapters = o.optInt("totalChapters", 10),
                            masteredChapters = o.optInt("masteredChapters", 0),
                            revisionCount = o.optInt("revisionCount", 0),
                            targetDateIso = o.optString("targetDateIso", LocalDate.now().plusMonths(3).toString())
                        )
                    )
                }
            }
        }.getOrDefault(defaultSubjectTracks())
    }

    fun saveImprovements(items: List<DailyImprovementItem>) {
        val arr = JSONArray()
        items.forEach { item ->
            arr.put(JSONObject().apply {
                put("id", item.id)
                put("area", item.area)
                put("stepByStepFix", item.stepByStepFix)
                put("improvedToday", item.improvedToday)
            })
        }
        prefs.edit().putString("improvements_json", arr.toString()).apply()
    }

    fun loadImprovements(): List<DailyImprovementItem> {
        val raw = prefs.getString("improvements_json", null)
        if (raw.isNullOrBlank()) return defaultImprovements()
        return runCatching {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    add(
                        DailyImprovementItem(
                            id = o.optString("id", UUID.randomUUID().toString()),
                            area = o.getString("area"),
                            stepByStepFix = o.getString("stepByStepFix"),
                            improvedToday = o.optBoolean("improvedToday", false)
                        )
                    )
                }
            }
        }.getOrDefault(defaultImprovements())
    }

    fun exportAllDataJson(): String {
        val root = JSONObject()
        root.put("streakDays", streakDays)
        root.put("integrityPoints", integrityPoints.toDouble())
        root.put("totalIntegrityDropsCount", totalIntegrityDropsCount)
        root.put("minStudyBenchmarkPercent", minStudyBenchmarkPercent.toDouble())
        root.put("maxDistractionBenchmarkPercent", maxDistractionBenchmarkPercent.toDouble())
        root.put("targetBedtimeHour", targetBedtimeHour)
        root.put("targetBedtimeMinute", targetBedtimeMinute)
        root.put("metrics", JSONArray(prefs.getString("daily_metrics_json", "[]") ?: "[]"))
        root.put("tracks", JSONArray(prefs.getString("subject_tracks_json", "[]") ?: "[]"))
        root.put("improvements", JSONArray(prefs.getString("improvements_json", "[]") ?: "[]"))
        return root.toString(2)
    }

    fun importAllDataJson(jsonString: String): Boolean {
        return runCatching {
            val root = JSONObject(jsonString)
            if (root.has("streakDays")) streakDays = root.getInt("streakDays")
            if (root.has("integrityPoints")) integrityPoints = root.getDouble("integrityPoints").toFloat()
            if (root.has("totalIntegrityDropsCount")) totalIntegrityDropsCount = root.getInt("totalIntegrityDropsCount")
            if (root.has("minStudyBenchmarkPercent")) minStudyBenchmarkPercent = root.getDouble("minStudyBenchmarkPercent").toFloat()
            if (root.has("maxDistractionBenchmarkPercent")) maxDistractionBenchmarkPercent = root.getDouble("maxDistractionBenchmarkPercent").toFloat()
            if (root.has("targetBedtimeHour")) targetBedtimeHour = root.getInt("targetBedtimeHour")
            if (root.has("targetBedtimeMinute")) targetBedtimeMinute = root.getInt("targetBedtimeMinute")
            if (root.has("metrics")) prefs.edit().putString("daily_metrics_json", root.getJSONArray("metrics").toString()).apply()
            if (root.has("tracks")) prefs.edit().putString("subject_tracks_json", root.getJSONArray("tracks").toString()).apply()
            if (root.has("improvements")) prefs.edit().putString("improvements_json", root.getJSONArray("improvements").toString()).apply()
            true
        }.getOrDefault(false)
    }

    private fun defaultSubjectTracks() = listOf(
        SubjectTrack(name = "Polity (Laxmikanth)", totalChapters = 80, masteredChapters = 18, revisionCount = 1),
        SubjectTrack(name = "Modern History (Spectrum)", totalChapters = 39, masteredChapters = 10, revisionCount = 1),
        SubjectTrack(name = "Geography (NCERT + GC Leong)", totalChapters = 32, masteredChapters = 8, revisionCount = 0),
        SubjectTrack(name = "Economy (Macro + Current)", totalChapters = 24, masteredChapters = 6, revisionCount = 0),
        SubjectTrack(name = "Environment (Shankar / PMF)", totalChapters = 28, masteredChapters = 5, revisionCount = 0),
        SubjectTrack(name = "Science & Tech + CSAT", totalChapters = 20, masteredChapters = 4, revisionCount = 0)
    )

    private fun defaultImprovements() = listOf(
        DailyImprovementItem(
            area = "Morning Recall Latency",
            stepByStepFix = "Spend the first 20 minutes after waking recalling yesterday's 5 key concepts before opening any screen."
        ),
        DailyImprovementItem(
            area = "Phone Distraction Windows",
            stepByStepFix = "Enable App Blocker during 2x 90-minute deep study sprints and keep phone in another room."
        ),
        DailyImprovementItem(
            area = "Mains Answer Structure",
            stepByStepFix = "Write at least 1 timed 150-word answer daily: 2-line intro, 4 bulleted dimensions, 2-line way forward."
        )
    )
}

class NoteStorage(context: Context) {
    private val prefs = context.getSharedPreferences("upsc_notes_mistakes_prefs", Context.MODE_PRIVATE)

    fun loadNotes(): List<StudyNote> {
        val raw = prefs.getString("notes_json", null) ?: return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    add(
                        StudyNote(
                            id = o.optString("id", UUID.randomUUID().toString()),
                            subject = o.optString("subject", "General"),
                            title = o.optString("title", "Untitled"),
                            body = o.optString("body", ""),
                            updatedAtIso = o.optString("updatedAtIso", LocalDate.now().toString())
                        )
                    )
                }
            }
        }.getOrDefault(emptyList())
    }

    fun saveNotes(notes: List<StudyNote>) {
        val arr = JSONArray()
        notes.forEach { n ->
            arr.put(JSONObject().apply {
                put("id", n.id)
                put("subject", n.subject)
                put("title", n.title)
                put("body", n.body)
                put("updatedAtIso", n.updatedAtIso)
            })
        }
        prefs.edit().putString("notes_json", arr.toString()).apply()
    }

    fun loadMistakes(): List<MistakeRecord> {
        val raw = prefs.getString("mistakes_json", null) ?: return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    add(
                        MistakeRecord(
                            id = o.optString("id", UUID.randomUUID().toString()),
                            subject = o.optString("subject", "General"),
                            topic = o.optString("topic", ""),
                            reason = o.optString("reason", ""),
                            fixPlan = o.optString("fixPlan", ""),
                            resolved = o.optBoolean("resolved", false),
                            dateIso = o.optString("dateIso", LocalDate.now().toString())
                        )
                    )
                }
            }
        }.getOrDefault(emptyList())
    }

    fun saveMistakes(mistakes: List<MistakeRecord>) {
        val arr = JSONArray()
        mistakes.forEach { m ->
            arr.put(JSONObject().apply {
                put("id", m.id)
                put("subject", m.subject)
                put("topic", m.topic)
                put("reason", m.reason)
                put("fixPlan", m.fixPlan)
                put("resolved", m.resolved)
                put("dateIso", m.dateIso)
            })
        }
        prefs.edit().putString("mistakes_json", arr.toString()).apply()
    }
}

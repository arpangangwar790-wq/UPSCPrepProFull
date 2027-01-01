package com.custom.upscprep

import android.content.Context
import android.content.Intent
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject
import java.time.LocalDate
import java.time.MonthDay
import java.time.Period

// ==================== 1. WEEKLY AUDIT, CARRY-FORWARD & ALL-DATA SELF-HELP BOT ====================
data class TrackedWeaknessItem(
    val id: String,
    val problemTitle: String,
    val stepByStepFix: String,
    val weeksCarriedForward: Int = 0,
    val improvedToday: Boolean = false,
    val resolved: Boolean = false
)

class WeeklyAuditStorage(context: Context) {
    private val prefs = context.getSharedPreferences("upsc_weekly_audit", Context.MODE_PRIVATE)

    var latestWeeklyReportText: String
        get() = prefs.getString("latest_weekly_report", "") ?: ""
        set(value) = prefs.edit().putString("latest_weekly_report", value).apply()

    fun saveTrackedWeaknesses(items: List<TrackedWeaknessItem>) {
        val arr = JSONArray()
        items.forEach { w ->
            arr.put(JSONObject().apply {
                put("id", w.id)
                put("problemTitle", w.problemTitle)
                put("stepByStepFix", w.stepByStepFix)
                put("weeksCarriedForward", w.weeksCarriedForward)
                put("improvedToday", w.improvedToday)
                put("resolved", w.resolved)
            })
        }
        prefs.edit().putString("tracked_weaknesses_json", arr.toString()).apply()
    }

    fun loadTrackedWeaknesses(): List<TrackedWeaknessItem> {
        val raw = prefs.getString("tracked_weaknesses_json", null) ?: return listOf(
            TrackedWeaknessItem(
                id = "w_init_1",
                problemTitle = "Post-lunch distraction spike & rushed reading on multi-statement PYQs",
                stepByStepFix = "Step 1: Lock blocked apps 2:00–5:00 PM • Step 2: Underline 'not/incorrect' before picking options • Step 3: Re-solve 3 ⭐ mistakes tonight",
                weeksCarriedForward = 1,
                improvedToday = false
            )
        )
        val arr = JSONArray(raw)
        return (0 until arr.length()).map { i ->
            val o = arr.getJSONObject(i)
            TrackedWeaknessItem(
                id = o.getString("id"),
                problemTitle = o.getString("problemTitle"),
                stepByStepFix = o.getString("stepByStepFix"),
                weeksCarriedForward = o.optInt("weeksCarriedForward", 0),
                improvedToday = o.optBoolean("improvedToday", false),
                resolved = o.optBoolean("resolved", false)
            )
        }
    }

    fun rollOverUnimprovedToNextWeek() {
        val updated = loadTrackedWeaknesses().mapNotNull { item ->
            if (item.resolved || item.improvedToday) null
            else item.copy(weeksCarriedForward = item.weeksCarriedForward + 1, improvedToday = false)
        }
        saveTrackedWeaknesses(updated)
    }
}

@Composable
fun WeeklyAuditAndSelfHelpBotSection(
    repo: AppRepository,
    metricsList: List<DailyMetricRecord>,
    chapters: List<ChapterItem>,
    noteStorage: NotesAndMistakeStorage
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val auditStorage = remember { WeeklyAuditStorage(context) }

    var trackedWeaknesses by remember { mutableStateOf(auditStorage.loadTrackedWeaknesses()) }
    var weeklyReportOutput by remember {
        mutableStateOf(
            auditStorage.latestWeeklyReportText.ifBlank {
                "Tap 'Generate End-of-Week Report' every Sunday to audit where you lacked, get step-by-step fixes, and track daily improvement."
            }
        )
    }

    var botQuery by remember { mutableStateOf("") }
    var botAnswer by remember {
        mutableStateOf("Ask anything about your own study logs, sleep, distractions, chapters, notes, or ⭐ repeated mistakes...")
    }

    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Card(colors = CardDefaults.cardColors(containerColor = Color(0xFF1E293B)), shape = RoundedCornerShape(16.dp)) {
            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("📊 Weekly Weakness Report & Daily Carry-Forward", fontWeight = FontWeight.Bold, color = Color(0xFF38BDF8), fontSize = 15.sp)

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(onClick = {
                        scope.launch {
                            weeklyReportOutput = "Analyzing 7 days of study, sleep, distractions, lack reasons & ⭐ mistakes..."
                            val last7 = metricsList.takeLast(7)
                            val carriedOver = trackedWeaknesses.filter { !it.resolved && !it.improvedToday }
                                .joinToString("; ") { "${it.problemTitle} (Carried ${it.weeksCarriedForward}w)" }
                            val lackSummary = last7.filter { it.lackReasonDetail.isNotEmpty() || it.lackCategory.isNotEmpty() }
                                .joinToString("; ") { "${it.dateIso}: ${it.lackCategory} (${it.lackReasonDetail})" }
                            val topMistakes = noteStorage.loadMistakeBookmarks().take(5)
                                .joinToString("; ") { "${it.topic} [${it.errorTag}] missed ${it.wrongAttemptsCount}x" }

                            val prompt = """
Generate an End-of-Week Audit Report using the 3-Line Analytical Formula (What happened -> Why the brain did it -> What it leads to).
UNRESOLVED PROBLEMS CARRIED FROM LAST WEEK: ${carriedOver.ifBlank { "None" }}
LAST 7 DAYS METRICS: Avg Study=${last7.map { it.studyPercent }.average().toInt()}%, Avg Distraction=${last7.map { it.distractionPercent }.average().toInt()}%, Avg Sleep=${String.format("%.1f", last7.map { it.sleepHours }.average())}h.
LOGGED LACK REASONS: ${lackSummary.ifBlank { "None logged" }}
REPEATED MISTAKES: ${topMistakes.ifBlank { "None logged" }}

Output:
1. 🔍 Exact Weaknesses & Carried-Forward Bottlenecks
2. 🛠️ Step-by-Step Action Plan (Minimum-over-perfection 10-min return rules)
3. 📅 Daily Verification Metric to check every night this coming week.
                            """.trimIndent()

                            val report = GeminiAiClient.askGemini(repo.geminiApiKey, prompt, repo.uploadedResearchContext)
                            weeklyReportOutput = report
                            auditStorage.latestWeeklyReportText = report
                        }
                    }) { Text("Generate Weekly Report") }

                    OutlinedButton(onClick = {
                        auditStorage.rollOverUnimprovedToNextWeek()
                        trackedWeaknesses = auditStorage.loadTrackedWeaknesses()
                    }) { Text("Roll Unimproved → Next Week", fontSize = 11.sp) }
                }

                Text(weeklyReportOutput, color = Color(0xFFE2E8F0), fontSize = 12.sp)
                HorizontalDivider(color = Color(0xFF334155))
                Text("Daily Check-In: Did I Improve on Assigned Problems Today?", fontWeight = FontWeight.Bold, color = Color.White, fontSize = 13.sp)

                trackedWeaknesses.forEachIndexed { idx, item ->
                    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).background(Color(0xFF0F172A)).padding(10.dp)) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                "${item.problemTitle} ${if (item.weeksCarriedForward > 0) "[Carried ${item.weeksCarriedForward}w]" else ""}",
                                color = if (item.improvedToday) Color(0xFF4ADE80) else Color(0xFFFBBF24),
                                fontWeight = FontWeight.SemiBold, fontSize = 12.sp, modifier = Modifier.weight(1f)
                            )
                            FilterChip(
                                selected = item.improvedToday,
                                onClick = {
                                    val updated = trackedWeaknesses.toMutableList()
                                    updated[idx] = item.copy(improvedToday = !item.improvedToday)
                                    trackedWeaknesses = updated
                                    auditStorage.saveTrackedWeaknesses(updated)
                                },
                                label = { Text(if (item.improvedToday) "Improved ✓" else "Not Yet (Carry)", fontSize = 10.sp) }
                            )
                        }
                        Text(item.stepByStepFix, color = Color(0xFF94A3B8), fontSize = 11.sp)
                    }
                }
            }
        }

        // Personal All-Data AI Self-Help Search Bot
        Card(colors = CardDefaults.cardColors(containerColor = Color(0xFF1E293B)), shape = RoundedCornerShape(16.dp)) {
            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("🤖 Personal AI Self-Help Search Bot (All App Data)", fontWeight = FontWeight.Bold, color = Color(0xFF4ADE80), fontSize = 15.sp)
                OutlinedTextField(

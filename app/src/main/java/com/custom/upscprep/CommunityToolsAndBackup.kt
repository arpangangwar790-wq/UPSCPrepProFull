package com.custom.upscprep

import android.content.Context
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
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
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject
import java.time.LocalDate
import java.time.Period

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
        return runCatching {
            val arr = JSONArray(raw)
            (0 until arr.length()).map { i ->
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
        }.getOrDefault(emptyList())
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
                "Tap 'Generate Weekly Report' every Sunday to audit where you lacked, get step-by-step fixes, and track daily improvement."
            }
        )
    }

    var botQuery by remember { mutableStateOf("") }
    var botAnswer by remember {
        mutableStateOf("Ask anything about your own study logs, sleep, distractions, chapters, notes, or ⭐ repeated mistakes...")
    }
    var apiKeyInput by remember { mutableStateOf(repo.geminiApiKey) }
    var researchInput by remember { mutableStateOf(repo.uploadedResearchContext) }
    var backupJsonText by remember { mutableStateOf("") }
    var backupStatus by remember { mutableStateOf("") }

    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Card(
            colors = CardDefaults.cardColors(containerColor = Color(0xFF131C31)),
            border = BorderStroke(1.dp, Color(0xFF2B3A55)),
            shape = RoundedCornerShape(18.dp)
        ) {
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
                            val avgStudy = if (last7.isEmpty()) 0 else last7.map { it.studyPercent }.average().toInt()
                            val avgDist = if (last7.isEmpty()) 0 else last7.map { it.distractionPercent }.average().toInt()
                            val avgSleep = if (last7.isEmpty()) 7.0 else last7.map { it.sleepHours }.average()

                            val prompt = """
Generate an End-of-Week Audit Report using the 3-Line Analytical Formula (What happened -> Why the brain did it -> What it leads to).
UNRESOLVED PROBLEMS CARRIED FROM LAST WEEK: ${carriedOver.ifBlank { "None" }}
LAST 7 DAYS METRICS: Avg Study=$avgStudy%, Avg Distraction=$avgDist%, Avg Sleep=${String.format("%.1f", avgSleep)}h.
LOGGED LACK REASONS: ${lackSummary.ifBlank { "None logged" }}
REPEATED MISTAKES: ${topMistakes.ifBlank { "None logged" }}

Output:
1. Exact Weaknesses & Carried-Forward Bottlenecks
2. Step-by-Step Action Plan (Minimum-over-perfection 10-min return rules)
3. Daily Verification Metric to check every night this coming week.
""".trimIndent()

                            val report = GeminiAiClient.askGemini(repo.geminiApiKey, prompt, repo.uploadedResearchContext)
                            weeklyReportOutput = report
                            auditStorage.latestWeeklyReportText = report
                        }
                    }) { Text("Generate Weekly Report", fontSize = 11.sp) }

                    OutlinedButton(onClick = {
                        auditStorage.rollOverUnimprovedToNextWeek()
                        trackedWeaknesses = auditStorage.loadTrackedWeaknesses()
                    }) { Text("Roll Unimproved →", fontSize = 11.sp) }
                }

                Text(weeklyReportOutput, color = Color(0xFFE2E8F0), fontSize = 12.sp)
                HorizontalDivider(color = Color(0xFF334155))
                Text("Daily Check-In: Did I Improve Today?", fontWeight = FontWeight.Bold, color = Color.White, fontSize = 13.sp)

                trackedWeaknesses.forEachIndexed { idx, item ->
                    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).background(Color(0xFF0B1120)).padding(10.dp)) {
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
                                label = { Text(if (item.improvedToday) "Improved ✓" else "Carry", fontSize = 10.sp) }
                            )
                        }
                        Text(item.stepByStepFix, color = Color(0xFF94A3B8), fontSize = 11.sp)
                    }
                }
            }
        }

        Card(
            colors = CardDefaults.cardColors(containerColor = Color(0xFF131C31)),
            border = BorderStroke(1.dp, Color(0xFF2B3A55)),
            shape = RoundedCornerShape(18.dp)
        ) {
            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("🤖 Personal AI Self-Help Search Bot (All App Data)", fontWeight = FontWeight.Bold, color = Color(0xFF4ADE80), fontSize = 15.sp)
                OutlinedTextField(
                    value = apiKeyInput,
                    onValueChange = {
                        apiKeyInput = it
                        repo.geminiApiKey = it
                    },
                    label = { Text("Gemini API Key (Google AI Studio)") },
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = researchInput,
                    onValueChange = {
                        researchInput = it
                        repo.uploadedResearchContext = it
                    },
                    label = { Text("Uploaded Research Context / Syllabus Notes") },
                    modifier = Modifier.fillMaxWidth().height(80.dp)
                )
                OutlinedTextField(
                    value = botQuery,
                    onValueChange = { botQuery = it },
                    label = { Text("Ask about your logs, weak chapters, or ⭐ mistakes...") },
                    modifier = Modifier.fillMaxWidth()
                )
                Button(
                    onClick = {
                        if (botQuery.isNotBlank()) {
                            scope.launch {
                                botAnswer = "Scanning your app logs, notes & mistakes..."
                                val mastered = chapters.count { it.progressPercent == 100 }
                                val notesCount = noteStorage.loadNotes().size
                                val mistakeSummary = noteStorage.loadMistakeBookmarks().take(5)
                                    .joinToString("; ") { "${it.topic} (${it.wrongAttemptsCount}x)" }
                                val contextPrompt = """
USER STATS:
- Journey Month: ${repo.getCurrentJourneyMonth()}/36
- Integrity: ${repo.integrityPoints}/100 (Drops: ${repo.totalIntegrityDropsCount})
- Mastered Chapters: $mastered / ${chapters.size}
- Multimodal Notes Saved: $notesCount
- Top Repeated Mistakes: $mistakeSummary
- Question: $botQuery
""".trimIndent()
                                botAnswer = GeminiAiClient.askGemini(repo.geminiApiKey, contextPrompt, repo.uploadedResearchContext)
                            }
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                ) { Text("Ask Self-Help AI Bot") }
                Text(botAnswer, color = Color(0xFFE2E8F0), fontSize = 12.sp)
            }
        }

        Card(
            colors = CardDefaults.cardColors(containerColor = Color(0xFF131C31)),
            border = BorderStroke(1.dp, Color(0xFF2B3A55)),
            shape = RoundedCornerShape(18.dp)
        ) {
            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("💾 JSON Backup & Restore", fontWeight = FontWeight.Bold, color = Color(0xFF38BDF8), fontSize = 15.sp)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    Button(
                        onClick = {
                            backupJsonText = repo.exportBackupJson()
                            backupStatus = "✓ Backup JSON exported below."
                        },
                        modifier = Modifier.weight(1f)
                    ) { Text("Export") }
                    OutlinedButton(
                        onClick = {
                            val ok = repo.importBackupJson(backupJsonText)
                            backupStatus = if (ok) "✓ Backup restored!" else "⚠ Invalid JSON."
                        },
                        modifier = Modifier.weight(1f)
                    ) { Text("Restore") }
                }
                OutlinedTextField(
                    value = backupJsonText,
                    onValueChange = { backupJsonText = it },
                    label = { Text("Backup JSON Data") },
                    modifier = Modifier.fillMaxWidth().height(90.dp)
                )
                if (backupStatus.isNotEmpty()) {
                    Text(backupStatus, color = Color(0xFF4ADE80), fontSize = 11.sp)
                }
            }
        }
    }
}

data class BackupExamDetail(
    val name: String,
    val notificationCycle: String,
    val extraPrepNeeded: String,
    val purposeAndDuties: String,
    val timing: String
)

@Composable
fun ParallelBackupExamsSection() {
    val exams = listOf(
        BackupExamDetail(
            "UPSC CAPF (AC)",
            "Forms: Apr–May • Exam: Aug",
            "Paper 2 Grammar/Essay + Physical Efficiency Test (PET)",
            "Command Assistant Commandant units in CRPF, BSF, CISF, ITBP, SSB for border & internal security.",
            "Field / Shift-based duty"
        ),
        BackupExamDetail(
            "UPPSC PCS",
            "Forms: Jan–Feb • Prelims: Mid-year",
            "UP Special GK (Papers 5 & 6) + Hindi",
            "District/Sub-divisional administration (SDM, DSP, BDO, Tehsildar) implementing state schemes.",
            "Office + Field (10 AM–5 PM + emergencies)"
        ),
        BackupExamDetail(
            "SSC CGL",
            "Forms: Jun–Jul • Tier 1: Sep–Oct",
            "Speed Quant, Reasoning, English & DEST Typing",
            "Group B/C posts in Ministries, Income Tax, Excise, CAG (strong backup with B.Sc. Maths).",
            "Fixed desk hours (9:30 AM–6 PM, 5-day week)"
        ),
        BackupExamDetail(
            "UPSC EPFO (EO/AO)",
            "Vacancy-driven notification",
            "Labour Laws, Industrial Relations, Accountancy, Social Security",
            "Enforce PF & social security compliance, inspect establishments, settle worker claims.",
            "Office hours + periodic field inspections"
        )
    )
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        exams.forEach { e ->
            Card(
                colors = CardDefaults.cardColors(containerColor = Color(0xFF131C31)),
                border = BorderStroke(1.dp, Color(0xFF2B3A55)),
                shape = RoundedCornerShape(14.dp)
            ) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text("🎯 ${e.name}", color = Color(0xFFFDE047), fontWeight = FontWeight.Bold, fontSize = 14.sp)
                    Text(e.notificationCycle, color = Color(0xFF38BDF8), fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                    Text("Extra Prep: ${e.extraPrepNeeded}", color = Color(0xFF4ADE80), fontSize = 11.sp)
                    Text("Role: ${e.purposeAndDuties}", color = Color.White, fontSize = 11.sp)
                    Text("Timing: ${e.timing}", color = Color(0xFF94A3B8), fontSize = 10.sp)
                }
            }
        }
    }
}

@Composable
fun BookOfExamsToolsSection() {
    var mode by remember { mutableStateOf("UPSC (+2 / −0.66)") }
    var correctText by remember { mutableStateOf("65") }
    var wrongText by remember { mutableStateOf("20") }
    var dobText by remember { mutableStateOf("2008-05-15") }

    val correct = correctText.toIntOrNull()?.coerceAtLeast(0) ?: 0
    val wrong = wrongText.toIntOrNull()?.coerceAtLeast(0) ?: 0
    val neg = if (mode.startsWith("UPSC")) 0.66 else 0.50
    val score = (correct * 2.0) - (wrong * neg)

    val ageText = remember(dobText) {
        runCatching {
            val dob = LocalDate.parse(dobText.trim())
            val p = Period.between(dob, LocalDate.now())
            val upsc = if (p.years in 21..32) "Eligible" else if (p.years < 21) "Too young (${21 - p.years}y left)" else "Over limit"
            val ssc = if (p.years in 18..32) "Eligible" else "Check limit"
            "Age today: ${p.years}y ${p.months}m • UPSC: $upsc • SSC CGL: $ssc"
        }.getOrDefault("Enter DOB as YYYY-MM-DD (e.g., 2008-05-15)")
    }

    var typedInput by remember { mutableStateOf("") }
    val samplePassage = "The Indian Constitution synthesizes parliamentary sovereignty with judicial review to protect fundamental rights."
    val typedWords = typedInput.trim().split(Regex("\\s+")).filter { it.isNotEmpty() }.size
    val matchChars = typedInput.zip(samplePassage).count { it.first == it.second }
    val accuracy = if (typedInput.isEmpty()) 100 else (matchChars * 100) / typedInput.length.coerceAtLeast(1)

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Card(
            colors = CardDefaults.cardColors(containerColor = Color(0xFF131C31)),
            border = BorderStroke(1.dp, Color(0xFF2B3A55)),
            shape = RoundedCornerShape(18.dp)
        ) {
            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("± Marks Calculator (UPSC / SSC CGL)", color = Color(0xFF38BDF8), fontWeight = FontWeight.Bold, fontSize = 15.sp)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    FilterChip(selected = mode.startsWith("UPSC"), onClick = { mode = "UPSC (+2 / −0.66)" }, label = { Text("UPSC Prelims", fontSize = 10.sp) })
                    FilterChip(selected = mode.startsWith("SSC"), onClick = { mode = "SSC (+2 / −0.50)" }, label = { Text("SSC CGL", fontSize = 10.sp) })
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(correctText, { correctText = it }, label = { Text("Correct") }, modifier = Modifier.weight(1f))
                    OutlinedTextField(wrongText, { wrongText = it }, label = { Text("Wrong") }, modifier = Modifier.weight(1f))
                }
                Text("Estimated Score: ${String.format("%.2f", score)} / 200", color = Color(0xFF4ADE80), fontWeight = FontWeight.Bold, fontSize = 14.sp)
            }
        }

        Card(
            colors = CardDefaults.cardColors(containerColor = Color(0xFF131C31)),
            border = BorderStroke(1.dp, Color(0xFF2B3A55)),
            shape = RoundedCornerShape(18.dp)
        ) {
            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("📅 Age & Eligibility Checker", color = Color(0xFFFBBF24), fontWeight = FontWeight.Bold, fontSize = 15.sp)
                OutlinedTextField(dobText, { dobText = it }, label = { Text("DOB (YYYY-MM-DD)") }, modifier = Modifier.fillMaxWidth())
                Text(ageText, color = Color(0xFFE2E8F0), fontSize = 12.sp)
            }
        }

        Card(
            colors = CardDefaults.cardColors(containerColor = Color(0xFF131C31)),
            border = BorderStroke(1.dp, Color(0xFF2B3A55)),
            shape = RoundedCornerShape(18.dp)
        ) {
            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("⌨️ SSC DEST Typing Accuracy Drill", color = Color(0xFF4ADE80), fontWeight = FontWeight.Bold, fontSize = 15.sp)
                Text(samplePassage, color = Color(0xFF94A3B8), fontSize = 11.sp)
                OutlinedTextField(typedInput, { typedInput = it }, label = { Text("Type passage here...") }, modifier = Modifier.fillMaxWidth())
                Text("Words: $typedWords • Accuracy: $accuracy%", color = Color(0xFFFDE047), fontWeight = FontWeight.SemiBold, fontSize = 12.sp)
            }
        }
    }
}

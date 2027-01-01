package com.custom.upscprep

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

// ==================== 1. ANTI-CHEAT EXAM HALL & FIXED TEST GATE ====================
enum class ExamCategory(val label: String, val allowShuffledRetry: Boolean) {
    OFFICIAL_FULL_TEST("🏛️ Official Exact-Time Prelims / Mains Full Test (No Retry)", false),
    PRACTICE_MOCK_PYQ("📝 Practice PYQ / Mock Set (Shuffled Retry + Restores Integrity)", true)
}

data class ExamMcq(
    val id: String,
    val question: String,
    val options: List<String>,
    val correctOptionText: String
)

object SampleExamBank {
    fun getBaseQuestions(): List<ExamMcq> = listOf(
        ExamMcq(
            "q1",
            "Which Article empowers the Supreme Court to issue writs for enforcement of Fundamental Rights?",
            listOf("Article 226", "Article 32", "Article 136", "Article 143"),
            "Article 32"
        ),
        ExamMcq(
            "q2",
            "Under the Standing Deposit Facility (SDF) of RBI, what collateral is required from banks?",
            listOf("100% G-Secs", "50% Treasury Bills", "No collateral is required", "Corporate Bonds"),
            "No collateral is required"
        ),
        ExamMcq(
            "q3",
            "Which Constitutional Amendment gave constitutional status to Panchayati Raj Institutions?",
            listOf("74th Amendment", "73rd Amendment", "42nd Amendment", "86th Amendment"),
            "73rd Amendment"
        ),
        ExamMcq(
            "q4",
            "Which body publishes the Consumer Price Index (Combined) in India?",
            listOf("RBI", "NITI Aayog", "NSO (MoSPI)", "Ministry of Finance"),
            "NSO (MoSPI)"
        ),
        ExamMcq(
            "q5",
            "Which strait separates India and Sri Lanka?",
            listOf("Malacca Strait", "Palk Strait", "Hormuz Strait", "Bering Strait"),
            "Palk Strait"
        )
    )
}

@Composable
fun FixedScheduleAntiCheatExamCard(
    repo: AppRepository,
    noteStorage: NotesAndMistakeStorage,
    onMandatoryTestCompleted: () -> Unit
) {
    val lifecycleOwner = LocalLifecycleOwner.current
    var selectedCategory by remember { mutableStateOf(ExamCategory.PRACTICE_MOCK_PYQ) }
    val officialExamId = "sunday_official_full_test_wk1"
    var officialLocked by remember { mutableStateOf(repo.isOfficialExamLocked(officialExamId)) }

    var isExamActive by remember { mutableStateOf(false) }
    var questions by remember { mutableStateOf(SampleExamBank.getBaseQuestions()) }
    var currentIdx by remember { mutableIntStateOf(0) }
    var secondsLeft by remember { mutableIntStateOf(60) }
    var selectedOptionText by remember { mutableStateOf<String?>(null) }
    var scoreTotal by remember { mutableDoubleStateOf(0.0) }
    var honestAttemptedCount by remember { mutableIntStateOf(0) }

    var cheatingAlertMessage by remember { mutableStateOf("") }
    var resultSummary by remember { mutableStateOf("") }

    DisposableEffect(lifecycleOwner, isExamActive) {
        val observer = LifecycleEventObserver { _, event ->
            if (isExamActive && (event == Lifecycle.Event.ON_PAUSE || event == Lifecycle.Event.ON_STOP)) {
                isExamActive = false
                repo.applyCheatingPenalty()

                if (!selectedCategory.allowShuffledRetry) {
                    repo.lockOfficialExamForever(officialExamId)
                    officialLocked = true
                }

                cheatingAlertMessage =
                    "🚨 EXAM SWITCHED OFF — APP-SWITCH / CHEATING DETECTED!\n" +
                        "• Integrity Score reduced by −5.0 pts → Current Integrity: ${String.format("%.1f", repo.integrityPoints)}/100 (Drops count: ${repo.totalIntegrityDropsCount}).\n" +
                        "• Next PYQ Recovery Rate hardened to +${String.format("%.2f", repo.getIntegrityGainPerHonestPyq())} pts per honest question.\n" +
                        if (!selectedCategory.allowShuffledRetry) "• Official Exact-Time Full Test is now PERMANENTLY LOCKED (Zero Retries)."
                        else "• Practice Mock terminated: Retry upon reopening with SHUFFLED questions & options."
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    LaunchedEffect(isExamActive, secondsLeft, currentIdx) {
        if (isExamActive && secondsLeft > 0) {
            delay(1000L)
            secondsLeft -= 1
        } else if (isExamActive && secondsLeft == 0) {
            if (currentIdx + 1 < questions.size) {
                currentIdx += 1
                selectedOptionText = null
                secondsLeft = 60
            } else {
                isExamActive = false
                if (!selectedCategory.allowShuffledRetry) {
                    repo.lockOfficialExamForever(officialExamId)
                    officialLocked = true
                }
                val gained = if (selectedCategory.allowShuffledRetry) repo.rewardHonestPyqPractice(honestAttemptedCount) else 0f
                val pct = ((scoreTotal / (questions.size * 2.0)) * 100.0).coerceIn(0.0, 100.0).toFloat()
                repo.lastPrelimsScorePercent = pct
                repo.lastAccuracyPercent = pct
                onMandatoryTestCompleted()
                resultSummary = "⏱️ TIME UP! Window closed & auto-submitted. Score: ${String.format("%.2f", scoreTotal)} | Integrity +${String.format("%.2f", gained)} pts."
            }
        }
    }

    Card(colors = CardDefaults.cardColors(containerColor = Color(0xFF1E293B)), shape = RoundedCornerShape(16.dp)) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("🛡️ Fixed Test Gate & Anti-Cheat Exam Hall", fontWeight = FontWeight.Bold, color = Color(0xFF38BDF8), fontSize = 15.sp)
                Text(
                    "Int: ${String.format("%.1f", repo.integrityPoints)}/100",
                    color = if (repo.integrityPoints >= 80f) Color(0xFF4ADE80) else Color(0xFFEF4444),
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.sp
                )
            }
            Text("Must be completed before next study block—even if weekly study % wasn't 100% finished.", color = Color(0xFF94A3B8), fontSize = 11.sp)

            if (cheatingAlertMessage.isNotEmpty()) {
                Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).background(Color(0xFF450A0A)).padding(10.dp)) {
                    Text(cheatingAlertMessage, color = Color(0xFFFCA5A5), fontWeight = FontWeight.Bold, fontSize = 12.sp)
                }
            }

            if (!isExamActive) {
                ExamCategory.entries.forEach { cat ->
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth().clickable { selectedCategory = cat }) {
                        RadioButton(selected = selectedCategory == cat, onClick = { selectedCategory = cat })
                        Text(cat.label, color = Color.White, fontSize = 12.sp)
                    }
                }

                if (resultSummary.isNotEmpty()) {
                    Text(resultSummary, color = Color(0xFF4ADE80), fontWeight = FontWeight.Bold, fontSize = 12.sp)
                }

                val blockedByLowIntegrity = !selectedCategory.allowShuffledRetry && repo.isOfficialFullTestBlockedByIntegrity
                val canStart = (selectedCategory.allowShuffledRetry || !officialLocked) && !blockedByLowIntegrity

                Button(
                    enabled = canStart,
                    onClick = {
                        cheatingAlertMessage = ""
                        resultSummary = ""
                        scoreTotal = 0.0
                        honestAttemptedCount = 0
                        currentIdx = 0
                        secondsLeft = 60
                        selectedOptionText = null
                        questions = SampleExamBank.getBaseQuestions().shuffled().map { q ->
                            q.copy(options = q.options.shuffled())
                        }
                        isExamActive = true
                    }
                ) {
                    Text(
                        when {
                            blockedByLowIntegrity -> "🔒 Blocked: Integrity < 80.0 (Practice PYQs First)"
                            !canStart -> "🔒 Official Full Test Locked (Attempted / Terminated)"
                            cheatingAlertMessage.isNotEmpty() -> "🔄 Retry Practice PYQs (Shuffled Questions)"
                            else -> "Start Strict Anti-Cheat Exam"
                        }
                    )
                }
            } else {
                val q = questions[currentIdx]
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Q${currentIdx + 1}/${questions.size} • Do Not Leave App", color = Color(0xFFFBBF24), fontWeight = FontWeight.Bold, fontSize = 12.sp)
                    Text("⏱️ ${secondsLeft}s", color = if (secondsLeft <= 10) Color(0xFFEF4444) else Color(0xFF4ADE80), fontWeight = FontWeight.Bold)
                }

                Text(q.question, color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)

                q.options.forEach { opt ->
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { selectedOptionText = opt }
                    ) {
                        RadioButton(
                            selected = selectedOptionText == opt,
                            onClick = { selectedOptionText = opt }
                        )
                        Text(opt, color = Color(0xFFE2E8F0), fontSize = 13.sp)
                    }
                }

                Button(
                    onClick = {
                        val chosen = selectedOptionText
                        if (chosen != null) {
                            honestAttemptedCount += 1
                            if (chosen == q.correctOptionText) {
                                scoreTotal += 2.0
                            } else {
                                scoreTotal -= 0.66
                                noteStorage.recordWrongAttemptAndAutoBookmark(
                                    questionId = q.id,
                                    topic = "Prelims Drill",
                                    questionText = q.question,
                                    correctAnswer = q.correctOptionText
                                )
                            }
                        }
                        if (currentIdx + 1 < questions.size) {
                            currentIdx += 1
                            selectedOptionText = null
                            secondsLeft = 60
                        } else {
                            isExamActive = false
                            if (!selectedCategory.allowShuffledRetry) {
                                repo.lockOfficialExamForever(officialExamId)
                                officialLocked = true
                            }
                            val gained = if (selectedCategory.allowShuffledRetry) repo.rewardHonestPyqPractice(honestAttemptedCount) else 0f
                            val pct = ((scoreTotal / (questions.size * 2.0)) * 100.0).coerceIn(0.0, 100.0).toFloat()
                            repo.lastPrelimsScorePercent = pct
                            repo.lastAccuracyPercent = pct
                            onMandatoryTestCompleted()
                            resultSummary = "✓ Submitted! Score: ${String.format("%.2f", scoreTotal)} / ${questions.size * 2} | Integrity +${String.format("%.2f", gained)} pts."
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(if (currentIdx + 1 < questions.size) "Confirm & Next Question" else "Submit Strict Exam")
                }
            }
        }
    }
}

// ==================== 2. MAINS 6-POINT AI EXAMINER & MISTAKE BOOKMARKS ====================
@Composable
fun MainsAiExaminerCard(repo: AppRepository) {
    val scope = rememberCoroutineScope()
    var questionText by remember { mutableStateOf("Discuss how cooperative federalism strengthens disaster resilience in India. (150 words)") }
    var answerText by remember { mutableStateOf("") }
    var evaluationResult by remember { mutableStateOf("") }
    var evaluating by remember { mutableStateOf(false) }

    Card(colors = CardDefaults.cardColors(containerColor = Color(0xFF1E293B)), shape = RoundedCornerShape(16.dp)) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("📝 UPSC Mains & Essay 6-Point AI Examiner", fontWeight = FontWeight.Bold, color = Color(0xFF4ADE80), fontSize = 15.sp)
            OutlinedTextField(
                value = questionText,
                onValueChange = { questionText = it },
                label = { Text("Mains Question") },
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = answerText,
                onValueChange = { answerText = it },
                label = { Text("Write Your Answer") },
                modifier = Modifier.fillMaxWidth().height(120.dp)
            )
            Button(
                enabled = !evaluating && answerText.isNotBlank(),
                onClick = {
                    evaluating = true
                    scope.launch {
                        val prompt = """
Evaluate this UPSC Mains answer strictly on 6 points:
1) Score out of 10
2) Intro sharpness
3) Dimension breadth (Constitutional / Economic / Social / Tech)
4) Missing Articles / Committees / SC Verdicts / Data
5) Suggested diagram/flowchart idea
6) Upgraded 2-line conclusion

Question: $questionText
Answer: $answerText
""".trimIndent()
                        evaluationResult = GeminiAiClient.askGemini(repo.geminiApiKey, prompt, repo.uploadedResearchContext)
                        evaluating = false
                    }
                },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(if (evaluating) "Evaluating..." else "Evaluate with Gemini AI Examiner")
            }
            if (evaluationResult.isNotEmpty()) {
                Text(evaluationResult, color = Color(0xFFE2E8F0), fontSize = 12.sp)
            }
        }
    }
}

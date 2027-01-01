package com.custom.upscprep

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.time.LocalDate

data class ExamQuestion(
    val subject: String,
    val question: String,
    val options: List<String>,
    val correctOption: String,
    val explanation: String
)

object SampleExamBank {
    val questions = listOf(
        ExamQuestion(
            subject = "Polity",
            question = "Which Article of the Indian Constitution deals with the Uniform Civil Code?",
            options = listOf("Article 40", "Article 44", "Article 45", "Article 48"),
            correctOption = "Article 44",
            explanation = "Article 44 (DPSP) directs the State to endeavour to secure a Uniform Civil Code for citizens throughout India."
        ),
        ExamQuestion(
            subject = "Polity",
            question = "Money Bills can be introduced in:",
            options = listOf("Either House of Parliament", "Lok Sabha only", "Rajya Sabha only", "Joint sitting only"),
            correctOption = "Lok Sabha only",
            explanation = "Under Article 109 and 110, a Money Bill can only be introduced in the Lok Sabha with prior recommendation of the President."
        ),
        ExamQuestion(
            subject = "Modern History",
            question = "The Simon Commission was appointed primarily to:",
            options = listOf(
                "Review the working of the Government of India Act, 1919",
                "Draft the Partition Plan",
                "Reorganize Indian princely states",
                "Reform the Indian judiciary"
            ),
            correctOption = "Review the working of the Government of India Act, 1919",
            explanation = "The Indian Statutory Commission (1927) reviewed the constitutional reforms introduced under the 1919 Act."
        ),
        ExamQuestion(
            subject = "Economy",
            question = "Which body publishes the Consumer Price Index (Combined) in India?",
            options = listOf("RBI", "Ministry of Finance", "NSO (MoSPI)", "NITI Aayog"),
            correctOption = "NSO (MoSPI)",
            explanation = "The National Statistical Office under the Ministry of Statistics and Programme Implementation compiles CPI (Combined)."
        ),
        ExamQuestion(
            subject = "Geography",
            question = "Which strait separates India and Sri Lanka?",
            options = listOf("Malacca Strait", "Hormuz Strait", "Palk Strait", "Bering Strait"),
            correctOption = "Palk Strait",
            explanation = "The Palk Strait connects the Bay of Bengal in the northeast with the Gulf of Mannar in the southwest."
        )
    )
}

@Composable
fun ExamAndMainsTab(
    modifier: Modifier = Modifier,
    repo: AppRepository,
    onMandatoryTestCompleted: () -> Unit
) {
    val questions = remember { SampleExamBank.questions }
    var examStarted by remember { mutableStateOf(false) }
    var examFinished by remember { mutableStateOf(false) }
    var currentIdx by remember { mutableIntStateOf(0) }
    var secondsLeft by remember { mutableIntStateOf(45) }
    var selectedOptionText by remember { mutableStateOf("") }
    var correctCount by remember { mutableIntStateOf(0) }
    var lastExplanation by remember { mutableStateOf("") }

    var mainsPrompt by remember {
        mutableStateOf("Discuss the significance of Cooperative Federalism in India's economic growth. (150 words)")
    }
    var mainsAnswer by remember { mutableStateOf("") }
    var mainsFeedback by remember { mutableStateOf("") }
    var isEvaluating by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    LaunchedEffect(examStarted, currentIdx, examFinished) {
        if (examStarted && !examFinished) {
            secondsLeft = 45
            while (secondsLeft > 0) {
                delay(1000L)
                secondsLeft -= 1
            }
            if (currentIdx < questions.lastIndex) {
                currentIdx += 1
                selectedOptionText = ""
            } else {
                examFinished = true
                examStarted = false
                repo.strictExamActive = false
                val scorePercent = (correctCount.toFloat() / questions.size.toFloat()) * 100f
                repo.lastPrelimsScorePercent = scorePercent
                repo.lastAccuracyPercent = scorePercent
                repo.mandatoryFixedTestDoneDate = LocalDate.now().toString()
                onMandatoryTestCompleted()
            }
        }
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(Color(0xFF0F172A))
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = Color(0xFF1E293B)),
                shape = RoundedCornerShape(16.dp)
            ) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        "Strict Anti-Cheat Prelims Drill",
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFFFBBF24),
                        fontSize = 16.sp
                    )

                    if (!examStarted) {
                        if (examFinished) {
                            val pct = ((correctCount.toFloat() / questions.size.toFloat()) * 100f).toInt()
                            Text(
                                "Completed! Score: $correctCount/${questions.size} ($pct%)",
                                color = Color(0xFF4ADE80),
                                fontWeight = FontWeight.Bold
                            )
                            if (lastExplanation.isNotBlank()) {
                                Text(lastExplanation, color = Color(0xFFCBD5E1), fontSize = 12.sp)
                            }
                        } else {
                            Text(
                                "5 rapid-fire Prelims MCQs • 45s per question. Do not leave the app while active.",
                                color = Color(0xFFCBD5E1),
                                fontSize = 12.sp
                            )
                        }
                        Button(
                            onClick = {
                                correctCount = 0
                                currentIdx = 0
                                selectedOptionText = ""
                                lastExplanation = ""
                                examFinished = false
                                examStarted = true
                                repo.strictExamActive = true
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(if (examFinished) "Retake Strict Exam" else "Start Strict Anti-Cheat Exam")
                        }
                    } else {
                        val q = questions[currentIdx]
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(
                                "Q${currentIdx + 1}/${questions.size} • Do Not Leave App",
                                color = Color(0xFFFBBF24),
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp
                            )
                            Text(
                                "⏱ ${secondsLeft}s",
                                color = if (secondsLeft <= 10) Color(0xFFEF4444) else Color(0xFF4ADE80),
                                fontWeight = FontWeight.Bold
                            )
                        }

                        Text(q.question, color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)

                        q.options.forEach { opt ->
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { selectedOptionText = opt }
                                    .padding(vertical = 4.dp)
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
                                if (selectedOptionText == q.correctOption) {
                                    correctCount += 1
                                }
                                lastExplanation = "${q.subject}: ${q.explanation}"
                                if (currentIdx < questions.lastIndex) {
                                    currentIdx += 1
                                    selectedOptionText = ""
                                } else {
                                    examFinished = true
                                    examStarted = false
                                    repo.strictExamActive = false
                                    val scorePercent = (correctCount.toFloat() / questions.size.toFloat()) * 100f
                                    repo.lastPrelimsScorePercent = scorePercent
                                    repo.lastAccuracyPercent = scorePercent
                                    repo.mandatoryFixedTestDoneDate = LocalDate.now().toString()
                                    onMandatoryTestCompleted()
                                }
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(if (currentIdx == questions.lastIndex) "Submit Exam" else "Next Question")
                        }
                    }
                }
            }
        }

        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = Color(0xFF1E293B)),
                shape = RoundedCornerShape(16.dp)
            ) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        "Mains Answer Writing & AI Evaluator",
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF38BDF8),
                        fontSize = 16.sp
                    )
                    OutlinedTextField(
                        value = mainsPrompt,
                        onValueChange = { mainsPrompt = it },
                        label = { Text("Mains Question") },
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = mainsAnswer,
                        onValueChange = { mainsAnswer = it },
                        label = { Text("Write Your Answer (Intro + Body + Way Forward)") },
                        modifier = Modifier.fillMaxWidth(),
                        minLines = 5
                    )
                    Button(
                        onClick = {
                            if (mainsAnswer.isNotBlank() && !isEvaluating) {
                                isEvaluating = true
                                scope.launch {
                                    val evalPrompt = """
Evaluate this UPSC Mains answer out of 10 marks.
Give: 1) Score/10, 2) Strengths, 3) Missing dimensions/committees/articles, 4) One sharper intro line.

Question: $mainsPrompt
Answer: $mainsAnswer
""".trimIndent()
                                    mainsFeedback = GeminiAiClient.askGemini(
                                        repo.geminiApiKey,
                                        evalPrompt,
                                        repo.uploadedResearchContext
                                    )
                                    isEvaluating = false
                                }
                            }
                        },
                        modifier = Modifier.fillMaxWidth(),
                        enabled = !isEvaluating
                    ) {
                        Text(if (isEvaluating) "Evaluating..." else "Evaluate Answer with Gemini AI")
                    }
                    if (mainsFeedback.isNotBlank()) {
                        Text(mainsFeedback, color = Color(0xFFE2E8F0), fontSize = 12.sp)
                    }
                }
            }
        }
    }
}

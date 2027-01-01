package com.custom.upscprep

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.YearMonth

@Composable
fun BenchmarkBarGraph(
    values: List<Float>,
    maxValue: Float,
    benchmarkLow: Float?,
    benchmarkHigh: Float?,
    barGoodColor: Color,
    barWarnColor: Color
) {
    Canvas(
        modifier = Modifier
            .fillMaxWidth()
            .height(92.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(Color(0xFF0B1120))
            .padding(horizontal = 8.dp, vertical = 6.dp)
    ) {
        val count = values.size.coerceAtLeast(1)
        val slotW = size.width / (count * 2f)
        val dash = PathEffect.dashPathEffect(floatArrayOf(12f, 8f), 0f)

        // Shaded green optimal band when both low and high exist (6.0h–8.0h sleep)
        if (benchmarkLow != null && benchmarkHigh != null) {
            val topY = size.height * (1f - (benchmarkHigh / maxValue).coerceIn(0f, 1f))
            val botY = size.height * (1f - (benchmarkLow / maxValue).coerceIn(0f, 1f))
            drawRect(
                color = Color(0x2E22C55E),
                topLeft = Offset(0f, topY),
                size = Size(size.width, (botY - topY).coerceAtLeast(2f))
            )
        }

        values.forEachIndexed { i, v ->
            val x = (i * 2 + 1) * slotW
            val ratio = (v / maxValue).coerceIn(0.05f, 1f)
            val isGood = (benchmarkLow == null || v >= benchmarkLow) &&
                (benchmarkHigh == null || v <= benchmarkHigh)
            drawLine(
                color = if (isGood) barGoodColor else barWarnColor,
                start = Offset(x, size.height),
                end = Offset(x, size.height * (1f - ratio)),
                strokeWidth = slotW.coerceAtMost(28f),
                cap = StrokeCap.Round
            )
        }

        benchmarkLow?.let { low ->
            val y = size.height * (1f - (low / maxValue).coerceIn(0f, 1f))
            drawLine(Color(0xFF4ADE80), Offset(0f, y), Offset(size.width, y), strokeWidth = 3f, pathEffect = dash)
        }
        benchmarkHigh?.let { high ->
            val y = size.height * (1f - (high / maxValue).coerceIn(0f, 1f))
            drawLine(Color(0xFFF87171), Offset(0f, y), Offset(size.width, y), strokeWidth = 3f, pathEffect = dash)
        }
    }
}

@Composable
fun AnalyticsAndGuardrailsCard(
    repo: AppRepository,
    metricsList: List<DailyMetricRecord>
) {
    var graphSpan by remember { mutableStateOf("Weekly") }
    var studyBenchmark by remember { mutableStateOf(repo.minStudyBenchmarkPercent) }
    var distractionBenchmark by remember { mutableStateOf(repo.maxDistractionBenchmarkPercent) }

    val aggregated: Triple<List<Float>, List<Float>, List<Float>> = remember(metricsList, graphSpan) {
        if (metricsList.isEmpty()) {
            // Starter preview values until user logs real days
            when (graphSpan) {
                "Weekly" -> Triple(
                    listOf(72f, 58f, 80f, 65f, 74f, 62f, 78f),
                    listOf(12f, 19f, 9f, 14f, 10f, 17f, 11f),
                    listOf(7.0f, 5.4f, 7.5f, 6.8f, 8.5f, 6.2f, 7.1f)
                )
                "Monthly" -> Triple(
                    listOf(68f, 71f, 74f, 63f, 76f, 79f),
                    listOf(14f, 13f, 11f, 18f, 10f, 9f),
                    listOf(6.9f, 7.2f, 7.0f, 5.8f, 7.4f, 7.1f)
                )
                else -> Triple(
                    listOf(64f, 70f, 75f),
                    listOf(16f, 13f, 10f),
                    listOf(6.6f, 7.1f, 7.2f)
                )
            }
        } else {
            when (graphSpan) {
                "Weekly" -> {
                    val last7 = metricsList.takeLast(7)
                    Triple(
                        last7.map { it.studyPercent },
                        last7.map { it.distractionPercent },
                        last7.map { it.sleepHours }
                    )
                }
                "Monthly" -> {
                    val grouped = metricsList.groupBy { it.dateIso.take(7) }.toSortedMap()
                    Triple(
                        grouped.values.map { list -> list.map { it.studyPercent }.average().toFloat() },
                        grouped.values.map { list -> list.map { it.distractionPercent }.average().toFloat() },
                        grouped.values.map { list -> list.map { it.sleepHours }.average().toFloat() }
                    )
                }
                else -> {
                    val grouped = metricsList.groupBy { it.dateIso.take(4) }.toSortedMap()
                    Triple(
                        grouped.values.map { list -> list.map { it.studyPercent }.average().toFloat() },
                        grouped.values.map { list -> list.map { it.distractionPercent }.average().toFloat() },
                        grouped.values.map { list -> list.map { it.sleepHours }.average().toFloat() }
                    )
                }
            }
        }
    }

    val (studyVals, distractionVals, sleepVals) = aggregated

    Card(
        colors = CardDefaults.cardColors(containerColor = Color(0xFF131C31)),
        border = BorderStroke(1.dp, Color(0xFF2B3A55)),
        shape = RoundedCornerShape(18.dp)
    ) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Column {
                    Text("📊 Analytics & Guardrail Graphs", fontWeight = FontWeight.Bold, color = Color.White, fontSize = 15.sp)
                    Text(
                        if (metricsList.isEmpty()) "Preview mode • Save daily logs to plot your data" else "${metricsList.size} logged day(s)",
                        color = Color(0xFF94A3B8),
                        fontSize = 10.sp
                    )
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf("Weekly", "Monthly", "Yearly").forEach { span ->
                    FilterChip(
                        selected = graphSpan == span,
                        onClick = { graphSpan = span },
                        label = { Text(span, fontSize = 11.sp) }
                    )
                }
            }

            // 1. Study Graph + Editable Worst-Case Floor
            Text(
                "1) Study Graph ($graphSpan) — Min Floor: ${studyBenchmark.toInt()}% • Avg: ${studyVals.average().toInt()}%",
                color = Color(0xFF4ADE80),
                fontWeight = FontWeight.SemiBold,
                fontSize = 12.sp
            )
            Slider(
                value = studyBenchmark,
                onValueChange = {
                    studyBenchmark = it
                    repo.minStudyBenchmarkPercent = it
                },
                valueRange = 20f..95f
            )
            BenchmarkBarGraph(
                values = studyVals,
                maxValue = 100f,
                benchmarkLow = studyBenchmark,
                benchmarkHigh = null,
                barGoodColor = Color(0xFF22C55E),
                barWarnColor = Color(0xFFF59E0B)
            )

            // 2. Distraction Graph + Editable Max Ceiling
            Text(
                "2) Distraction Graph ($graphSpan) — Max Ceiling: ${distractionBenchmark.toInt()}% • Avg: ${distractionVals.average().toInt()}%",
                color = Color(0xFFF87171),
                fontWeight = FontWeight.SemiBold,
                fontSize = 12.sp
            )
            Slider(
                value = distractionBenchmark,
                onValueChange = {
                    distractionBenchmark = it
                    repo.maxDistractionBenchmarkPercent = it
                },
                valueRange = 5f..60f
            )
            BenchmarkBarGraph(
                values = distractionVals,
                maxValue = 100f,
                benchmarkLow = null,
                benchmarkHigh = distractionBenchmark,
                barGoodColor = Color(0xFF38BDF8),
                barWarnColor = Color(0xFFEF4444)
            )

            // 3. Sleep Graph — Strict 6.0h Min to 8.0h Max Shaded Band
            Text(
                "3) Sleep Graph ($graphSpan) — Strict 6.0h–8.0h Band (±15m) • Avg: ${String.format("%.1f", sleepVals.average())}h",
                color = Color(0xFFA78BFA),
                fontWeight = FontWeight.SemiBold,
                fontSize = 12.sp
            )
            BenchmarkBarGraph(
                values = sleepVals,
                maxValue = 12f,
                benchmarkLow = 6.0f,
                benchmarkHigh = 8.0f,
                barGoodColor = Color(0xFF8B5CF6),
                barWarnColor = Color(0xFFEF4444)
            )
        }
    }
}

@Composable
fun CrossMarkedCalendarAndLifeCard(
    repo: AppRepository,
    metricsList: List<DailyMetricRecord>
) {
    val today = LocalDate.now()
    val ym = YearMonth.from(today)
    val daysInMonth = ym.lengthOfMonth()
    val byDate = remember(metricsList) { metricsList.associateBy { it.dateIso } }

    var festivalMode by remember { mutableStateOf(false) }

    Card(
        colors = CardDefaults.cardColors(containerColor = Color(0xFF131C31)),
        border = BorderStroke(1.dp, Color(0xFF2B3A55)),
        shape = RoundedCornerShape(18.dp)
    ) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("📅 ${today.month.name} ${today.year} — Cross-Marked Calendar", fontWeight = FontWeight.Bold, color = Color(0xFF38BDF8), fontSize = 15.sp)
            Text("Green ✓ = Study ≥ ${repo.minStudyBenchmarkPercent.toInt()}% & Distract ≤ ${repo.maxDistractionBenchmarkPercent.toInt()}%", color = Color(0xFF94A3B8), fontSize = 10.sp)

            val days = (1..daysInMonth).toList()
            days.chunked(7).forEach { week ->
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    week.forEach { d ->
                        val iso = ym.atDay(d).toString()
                        val rec = byDate[iso]
                        val bg = when {
                            rec == null -> Color(0xFF0B1120)
                            rec.studyPercent >= repo.minStudyBenchmarkPercent && rec.distractionPercent <= repo.maxDistractionBenchmarkPercent -> Color(0xFF064E3B)
                            else -> Color(0xFF7F1D1D)
                        }
                        val symbol = when {
                            rec == null -> "$d"
                            rec.studyPercent >= repo.minStudyBenchmarkPercent && rec.distractionPercent <= repo.maxDistractionBenchmarkPercent -> "✓"
                            else -> "✗"
                        }
                        Box(
                            Modifier
                                .weight(1f)
                                .height(30.dp)
                                .clip(RoundedCornerShape(6.dp))
                                .background(bg),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(symbol, color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                    repeat(7 - week.size) {
                        Spacer(Modifier.weight(1f))
                    }
                }
            }

            HorizontalDivider(color = Color(0xFF334155))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("🪔 UP Festival Mode (Holi/Diwali/Chhath)", color = Color.White, fontSize = 12.sp)
                Switch(checked = festivalMode, onCheckedChange = { festivalMode = it })
            }
            if (festivalMode) {
                Text(
                    "Minimum-over-perfection active: Protect 2.5 hrs (1h static + 30m newspaper + 1h PYQ/recall) so your streak never breaks.",
                    color = Color(0xFFFDE047),
                    fontSize = 11.sp
                )
            }
            Text(
                "🤝 Social & Anti-Loneliness Cadence: 1–2x/week call family or close friend • 1x/month offline meet (or 2h solo self-talk / fun book).",
                color = Color(0xFFCBD5E1),
                fontSize = 11.sp
            )
        }
    }
}

@Composable
fun PostStudyRecallPhotoCard(repo: AppRepository) {
    val scope = rememberCoroutineScope()
    var topicInput by remember { mutableStateOf("") }
    var photoUri by remember { mutableStateOf<Uri?>(null) }
    var summary by remember { mutableStateOf("") }
    var loading by remember { mutableStateOf(false) }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        photoUri = uri
    }

    Card(
        colors = CardDefaults.cardColors(containerColor = Color(0xFF131C31)),
        border = BorderStroke(1.dp, Color(0xFF2B3A55)),
        shape = RoundedCornerShape(18.dp)
    ) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("📸 Post-Study Recall & Textbook Proof", fontWeight = FontWeight.Bold, color = Color(0xFF4ADE80), fontSize = 15.sp)
            OutlinedTextField(
                value = topicInput,
                onValueChange = { topicInput = it },
                label = { Text("What topic did you read or write in your textbook?") },
                modifier = Modifier.fillMaxWidth()
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                OutlinedButton(onClick = { picker.launch("image/*") }, modifier = Modifier.weight(1f)) {
                    Text(if (photoUri != null) "Photo Attached ✓" else "Attach Page Pic", fontSize = 11.sp)
                }
                Button(
                    enabled = !loading && topicInput.isNotBlank(),
                    onClick = {
                        loading = true
                        scope.launch {
                            summary = GeminiAiClient.askGemini(
                                repo.geminiApiKey,
                                "The aspirant just studied: '$topicInput'. Give a crisp 5-bullet active-recall summary + 2 likely Prelims traps.",
                                repo.uploadedResearchContext
                            )
                            loading = false
                        }
                    },
                    modifier = Modifier.weight(1f)
                ) { Text(if (loading) "Summarizing..." else "Summarize", fontSize = 11.sp) }
            }
            if (summary.isNotBlank()) {
                Text(summary, color = Color(0xFFE2E8F0), fontSize = 12.sp)
            }
        }
    }
}

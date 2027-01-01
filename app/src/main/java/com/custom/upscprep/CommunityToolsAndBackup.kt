package com.custom.upscprep

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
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
import kotlinx.coroutines.launch

@Composable
fun CommunityToolsAndBackupTab(
    modifier: Modifier = Modifier,
    repo: AppRepository,
    metricsList: List<DailyMetricRecord>,
    subjectTracks: List<SubjectTrack>
) {
    var selectedPeriod by remember { mutableStateOf(RankPeriod.WEEKLY) }
    var improvements by remember { mutableStateOf(repo.loadImprovements()) }
    var apiKeyInput by remember { mutableStateOf(repo.geminiApiKey) }
    var researchContext by remember { mutableStateOf(repo.uploadedResearchContext) }
    var searchQuery by remember { mutableStateOf("") }
    var aiReply by remember { mutableStateOf("") }
    var isAsking by remember { mutableStateOf(false) }
    var backupJson by remember { mutableStateOf("") }
    var backupStatus by remember { mutableStateOf("") }

    val scope = rememberCoroutineScope()
    val masteredTotal = subjectTracks.sumOf { it.masteredChapters }
    val userEntry = remember(metricsList, masteredTotal, repo.integrityPoints) {
        RankingEngine.calculateUserCompositeScore(
            repo = repo,
            metrics = metricsList,
            chaptersMastered = masteredTotal,
            prelimsMockMarksPercent = repo.lastPrelimsScorePercent,
            mainsMarksPercent = repo.lastMainsScorePercent,
            pyqMarksPercent = repo.lastPyqScorePercent,
            accuracyPercent = repo.lastAccuracyPercent
        )
    }
    val leaderboard = remember(selectedPeriod, userEntry) {
        RankingEngine.buildLeaderboard(selectedPeriod, userEntry)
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
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        "${selectedPeriod.stickerEmoji} Composite Leaderboard (${selectedPeriod.badgeName})",
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFFFBBF24),
                        fontSize = 15.sp
                    )
                    Text(
                        RankingEngine.getNextUpdateScheduleText(selectedPeriod),
                        color = Color(0xFF94A3B8),
                        fontSize = 11.sp
                    )
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        RankPeriod.entries.forEach { period ->
                            FilterChip(
                                selected = selectedPeriod == period,
                                onClick = { selectedPeriod = period },
                                label = { Text(period.title, fontSize = 10.sp) }
                            )
                        }
                    }
                    leaderboard.forEachIndexed { idx, student ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                "#${idx + 1} ${student.name}",
                                color = if (student.isCurrentUser) Color(0xFF4ADE80) else Color.White,
                                fontWeight = if (student.isCurrentUser) FontWeight.Bold else FontWeight.Normal,
                                fontSize = 13.sp
                            )
                            Text(
                                "${student.totalCompositeScore} pts • Int ${student.integrityPoints.toInt()}",
                                color = Color(0xFFCBD5E1),
                                fontSize = 11.sp
                            )
                        }
                    }
                }
            }
        }

        item {
            Text(
                "Daily Improvement Carry-Forward",
                color = Color(0xFF38BDF8),
                fontWeight = FontWeight.Bold,
                fontSize = 15.sp
            )
        }

        items(improvements, key = { it.id }) { item ->
            Card(
                colors = CardDefaults.cardColors(containerColor = Color(0xFF1E293B)),
                shape = RoundedCornerShape(12.dp)
            ) {
                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            item.area,
                            color = Color.White,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 13.sp,
                            modifier = Modifier.weight(1f)
                        )
                        FilterChip(
                            selected = item.improvedToday,
                            onClick = {
                                val updated = improvements.map {
                                    if (it.id == item.id) it.copy(improvedToday = !it.improvedToday) else it
                                }
                                improvements = updated
                                repo.saveImprovements(updated)
                            },
                            label = {
                                Text(
                                    if (item.improvedToday) "Improved ✓" else "Not Yet (Carry)",
                                    fontSize = 10.sp
                                )
                            }
                        )
                    }
                    Text(item.stepByStepFix, color = Color(0xFF94A3B8), fontSize = 11.sp)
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
                        "🤖 Personal AI Self-Help Search Bot (All App Data)",
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF4ADE80),
                        fontSize = 15.sp
                    )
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
                        value = researchContext,
                        onValueChange = {
                            researchContext = it
                            repo.uploadedResearchContext = it
                        },
                        label = { Text("Optional Notes / Research Context") },
                        modifier = Modifier.fillMaxWidth(),
                        minLines = 2
                    )
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        label = { Text("Ask AI Mentor About Your Progress or Topic") },
                        modifier = Modifier.fillMaxWidth()
                    )
                    Button(
                        onClick = {
                            if (searchQuery.isNotBlank() && !isAsking) {
                                isAsking = true
                                scope.launch {
                                    val summary = "Composite score: ${userEntry.totalCompositeScore}/1000, " +
                                        "Streak: ${repo.streakDays} days, Integrity: ${repo.integrityPoints}, " +
                                        "Mastered chapters: $masteredTotal."
                                    val prompt = "App Stats: $summary\nQuestion: $searchQuery"
                                    aiReply = GeminiAiClient.askGemini(
                                        repo.geminiApiKey,
                                        prompt,
                                        repo.uploadedResearchContext
                                    )
                                    isAsking = false
                                }
                            }
                        },
                        modifier = Modifier.fillMaxWidth(),
                        enabled = !isAsking
                    ) {
                        Text(if (isAsking) "Thinking..." else "Ask Gemini AI")
                    }
                    if (aiReply.isNotBlank()) {
                        Text(aiReply, color = Color(0xFFE2E8F0), fontSize = 12.sp)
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
                        "JSON Backup & Restore",
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF38BDF8),
                        fontSize = 15.sp
                    )
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = {
                                backupJson = repo.exportAllDataJson()
                                backupStatus = "Exported current progress JSON below."
                            },
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Export JSON")
                        }
                        OutlinedButton(
                            onClick = {
                                val ok = repo.importAllDataJson(backupJson)
                                backupStatus = if (ok) "Backup imported successfully." else "Invalid JSON format."
                            },
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Import JSON")
                        }
                    }
                    OutlinedTextField(
                        value = backupJson,
                        onValueChange = { backupJson = it },
                        label = { Text("Backup JSON Payload") },
                        modifier = Modifier.fillMaxWidth(),
                        minLines = 4
                    )
                    if (backupStatus.isNotBlank()) {
                        Text(backupStatus, color = Color(0xFF4ADE80), fontSize = 11.sp)
                    }
                }
            }
        }
    }
}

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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun ManualAndRebalancerTab(
    modifier: Modifier = Modifier,
    repo: AppRepository,
    subjectTracks: List<SubjectTrack>,
    onTracksUpdated: (List<SubjectTrack>) -> Unit
) {
    var availableHoursText by remember { mutableStateOf("6") }
    var daysRemainingText by remember { mutableStateOf("180") }
    var pass1StoryDone by remember { mutableStateOf(false) }
    var pass2PencilAtlasDone by remember { mutableStateOf(false) }
    var pass3MarginBulletsDone by remember { mutableStateOf(false) }
    var selectedSprintMinutes by remember { mutableIntStateOf(90) }

    val availableHours = availableHoursText.toFloatOrNull()?.coerceAtLeast(1f) ?: 6f
    val daysRemaining = daysRemainingText.toIntOrNull()?.coerceAtLeast(1) ?: 180
    val remainingChapters = subjectTracks.sumOf { (it.totalChapters - it.masteredChapters).coerceAtLeast(0) }
    val chaptersPerDay = remainingChapters.toFloat() / daysRemaining.toFloat()
    val hoursPerChapter = if (chaptersPerDay > 0f) (availableHours / chaptersPerDay).coerceAtMost(24f) else 0f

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
                        "Backlog & Study Rebalancer",
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF38BDF8),
                        fontSize = 16.sp
                    )
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = availableHoursText,
                            onValueChange = { availableHoursText = it },
                            label = { Text("Daily Hours") },
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = daysRemainingText,
                            onValueChange = { daysRemainingText = it },
                            label = { Text("Days Left") },
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Text(
                        "Remaining Chapters: $remainingChapters • Required Pace: ${"%.2f".format(chaptersPerDay)} ch/day (~${"%.1f".format(hoursPerChapter)}h/ch)",
                        color = Color(0xFFFBBF24),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(60, 90, 120).forEach { mins ->
                            OutlinedButton(
                                onClick = { selectedSprintMinutes = mins },
                                modifier = Modifier.weight(1f)
                            ) {
                                Text(if (selectedSprintMinutes == mins) "✓ ${mins}m" else "${mins}m")
                            }
                        }
                    }
                    Text(
                        "Recommended sprints/day: ${(availableHours * 60 / selectedSprintMinutes).toInt()} × ${selectedSprintMinutes}m blocks",
                        color = Color(0xFFCBD5E1),
                        fontSize = 12.sp
                    )
                }
            }
        }

        items(subjectTracks, key = { it.id }) { track ->
            val progress = if (track.totalChapters > 0) {
                (track.masteredChapters.toFloat() / track.totalChapters.toFloat()).coerceIn(0f, 1f)
            } else 0f

            Card(
                colors = CardDefaults.cardColors(containerColor = Color(0xFF1E293B)),
                shape = RoundedCornerShape(14.dp)
            ) {
                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(track.name, color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                        Text(
                            "${track.masteredChapters}/${track.totalChapters} • Rev ${track.revisionCount}",
                            color = Color(0xFF4ADE80),
                            fontSize = 11.sp
                        )
                    }
                    LinearProgressIndicator(
                        progress = { progress },
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = {
                                val updated = subjectTracks.map {
                                    if (it.id == track.id && it.masteredChapters < it.totalChapters) {
                                        it.copy(masteredChapters = it.masteredChapters + 1)
                                    } else it
                                }
                                repo.saveSubjectTracks(updated)
                                onTracksUpdated(updated)
                            },
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("+1 Chapter")
                        }
                        OutlinedButton(
                            onClick = {
                                val updated = subjectTracks.map {
                                    if (it.id == track.id) it.copy(revisionCount = it.revisionCount + 1) else it
                                }
                                repo.saveSubjectTracks(updated)
                                onTracksUpdated(updated)
                            },
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("+1 Revision")
                        }
                    }
                }
            }
        }

        item {
            ThreePassReadingCard(
                pass1StoryDone = pass1StoryDone,
                onPass1Change = { pass1StoryDone = it },
                pass2PencilAtlasDone = pass2PencilAtlasDone,
                onPass2Change = { pass2PencilAtlasDone = it },
                pass3MarginBulletsDone = pass3MarginBulletsDone,
                onPass3Change = { pass3MarginBulletsDone = it }
            )
        }
    }
}

@Composable
fun ThreePassReadingCard(
    pass1StoryDone: Boolean,
    onPass1Change: (Boolean) -> Unit,
    pass2PencilAtlasDone: Boolean,
    onPass2Change: (Boolean) -> Unit,
    pass3MarginBulletsDone: Boolean,
    onPass3Change: (Boolean) -> Unit
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = Color(0xFF1E293B)),
        shape = RoundedCornerShape(16.dp)
    ) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                "3-Pass Standard Book Reading Method",
                fontWeight = FontWeight.Bold,
                color = Color(0xFFFBBF24),
                fontSize = 15.sp
            )
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.clickable { onPass1Change(!pass1StoryDone) }
            ) {
                Checkbox(checked = pass1StoryDone, onCheckedChange = onPass1Change)
                Text(
                    "Pass 1: Pure Story Flow (20–25 pages, ZERO pen/highlighter)",
                    color = Color.White,
                    fontSize = 12.sp
                )
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.clickable { onPass2Change(!pass2PencilAtlasDone) }
            ) {
                Checkbox(checked = pass2PencilAtlasDone, onCheckedChange = onPass2Change)
                Text(
                    "Pass 2: Atlas Open + Pencil Underline Definitions & Articles",
                    color = Color.White,
                    fontSize = 12.sp
                )
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.clickable { onPass3Change(!pass3MarginBulletsDone) }
            ) {
                Checkbox(checked = pass3MarginBulletsDone, onCheckedChange = onPass3Change)
                Text(
                    "Pass 3: Write 3–4 Bullet Margin Summary (No separate thick notebook)",
                    color = Color.White,
                    fontSize = 12.sp
                )
            }
        }
    }
}

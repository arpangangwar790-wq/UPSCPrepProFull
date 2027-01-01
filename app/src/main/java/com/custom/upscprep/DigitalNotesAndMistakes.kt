package com.custom.upscprep

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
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
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.time.LocalDate

@Composable
fun DigitalNotesAndMistakesTab(
    modifier: Modifier = Modifier,
    noteStorage: NoteStorage
) {
    var notes by remember { mutableStateOf(noteStorage.loadNotes()) }
    var mistakes by remember { mutableStateOf(noteStorage.loadMistakes()) }

    var noteSubject by remember { mutableStateOf("Polity") }
    var noteTitle by remember { mutableStateOf("") }
    var noteBody by remember { mutableStateOf("") }

    var mistakeSubject by remember { mutableStateOf("Polity") }
    var mistakeTopic by remember { mutableStateOf("") }
    var mistakeReason by remember { mutableStateOf("") }
    var mistakeFix by remember { mutableStateOf("") }

    var strokes by remember { mutableStateOf(listOf<List<Offset>>()) }
    var currentStroke by remember { mutableStateOf(listOf<Offset>()) }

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
                        "Quick Digital Notes",
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF38BDF8),
                        fontSize = 16.sp
                    )
                    OutlinedTextField(
                        value = noteSubject,
                        onValueChange = { noteSubject = it },
                        label = { Text("Subject") },
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = noteTitle,
                        onValueChange = { noteTitle = it },
                        label = { Text("Note Title") },
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = noteBody,
                        onValueChange = { noteBody = it },
                        label = { Text("Key Points / Facts / Articles") },
                        modifier = Modifier.fillMaxWidth(),
                        minLines = 3
                    )
                    Button(
                        onClick = {
                            if (noteTitle.isNotBlank() && noteBody.isNotBlank()) {
                                val updated = listOf(
                                    StudyNote(
                                        subject = noteSubject.ifBlank { "General" },
                                        title = noteTitle.trim(),
                                        body = noteBody.trim(),
                                        updatedAtIso = LocalDate.now().toString()
                                    )
                                ) + notes
                                notes = updated
                                noteStorage.saveNotes(updated)
                                noteTitle = ""
                                noteBody = ""
                            }
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Save Note")
                    }
                }
            }
        }

        if (notes.isNotEmpty()) {
            items(notes, key = { it.id }) { note ->
                Card(
                    colors = CardDefaults.cardColors(containerColor = Color(0xFF1E293B)),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                "${note.subject} • ${note.title}",
                                color = Color.White,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 14.sp
                            )
                            Text(note.updatedAtIso, color = Color(0xFF94A3B8), fontSize = 10.sp)
                        }
                        Text(note.body, color = Color(0xFFCBD5E1), fontSize = 12.sp)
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
                        "Error & Mistake Register",
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFFFBBF24),
                        fontSize = 16.sp
                    )
                    OutlinedTextField(
                        value = mistakeSubject,
                        onValueChange = { mistakeSubject = it },
                        label = { Text("Subject") },
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = mistakeTopic,
                        onValueChange = { mistakeTopic = it },
                        label = { Text("Topic / Question") },
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = mistakeReason,
                        onValueChange = { mistakeReason = it },
                        label = { Text("Why You Got It Wrong") },
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = mistakeFix,
                        onValueChange = { mistakeFix = it },
                        label = { Text("Fix Rule / Fact to Remember") },
                        modifier = Modifier.fillMaxWidth()
                    )
                    Button(
                        onClick = {
                            if (mistakeTopic.isNotBlank()) {
                                val updated = listOf(
                                    MistakeRecord(
                                        subject = mistakeSubject.ifBlank { "General" },
                                        topic = mistakeTopic.trim(),
                                        reason = mistakeReason.trim(),
                                        fixPlan = mistakeFix.trim()
                                    )
                                ) + mistakes
                                mistakes = updated
                                noteStorage.saveMistakes(updated)
                                mistakeTopic = ""
                                mistakeReason = ""
                                mistakeFix = ""
                            }
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Log Mistake")
                    }
                }
            }
        }

        if (mistakes.isNotEmpty()) {
            items(mistakes, key = { it.id }) { m ->
                Card(
                    colors = CardDefaults.cardColors(containerColor = Color(0xFF1E293B)),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                "${m.subject}: ${m.topic}",
                                color = Color.White,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 13.sp,
                                modifier = Modifier.weight(1f)
                            )
                            FilterChip(
                                selected = m.resolved,
                                onClick = {
                                    val updated = mistakes.map {
                                        if (it.id == m.id) it.copy(resolved = !it.resolved) else it
                                    }
                                    mistakes = updated
                                    noteStorage.saveMistakes(updated)
                                },
                                label = { Text(if (m.resolved) "Fixed ✓" else "Pending", fontSize = 10.sp) }
                            )
                        }
                        if (m.reason.isNotBlank()) {
                            Text("Reason: ${m.reason}", color = Color(0xFFFCA5A5), fontSize = 11.sp)
                        }
                        if (m.fixPlan.isNotBlank()) {
                            Text("Fix: ${m.fixPlan}", color = Color(0xFF86EFAC), fontSize = 11.sp)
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
                        "Quick Scratchpad / Mind-Map Canvas",
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF38BDF8),
                        fontSize = 15.sp
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(150.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color(0xFF0F172A))
                            .border(1.dp, Color(0xFF38BDF8), RoundedCornerShape(12.dp))
                            .pointerInput(Unit) {
                                detectDragGestures(
                                    onDragStart = { offset -> currentStroke = listOf(offset) },
                                    onDrag = { change, _ ->
                                        change.consume()
                                        currentStroke = currentStroke + change.position
                                    },
                                    onDragEnd = {
                                        if (currentStroke.isNotEmpty()) {
                                            strokes = strokes + listOf(currentStroke)
                                            currentStroke = emptyList()
                                        }
                                    },
                                    onDragCancel = { currentStroke = emptyList() }
                                )
                            }
                    ) {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val allStrokes = if (currentStroke.isNotEmpty()) strokes + listOf(currentStroke) else strokes
                            allStrokes.forEach { pts ->
                                if (pts.size > 1) {
                                    val path = Path().apply {
                                        moveTo(pts.first().x, pts.first().y)
                                        for (i in 1 until pts.size) {
                                            lineTo(pts[i].x, pts[i].y)
                                        }
                                    }
                                    drawPath(
                                        path = path,
                                        color = Color(0xFF38BDF8),
                                        style = Stroke(width = 5f, cap = StrokeCap.Round)
                                    )
                                }
                            }
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = { if (strokes.isNotEmpty()) strokes = strokes.dropLast(1) },
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Undo")
                        }
                        OutlinedButton(
                            onClick = {
                                strokes = emptyList()
                                currentStroke = emptyList()
                            },
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Clear")
                        }
                    }
                }
            }
        }
    }
}

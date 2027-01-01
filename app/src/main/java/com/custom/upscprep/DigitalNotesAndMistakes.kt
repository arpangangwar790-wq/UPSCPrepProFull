package com.custom.upscprep

import android.content.Context
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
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
import org.json.JSONArray
import org.json.JSONObject
import java.time.LocalDate
import java.util.UUID

data class MultimodalNote(
    val id: String,
    val masterFolder: String,
    val topicTitle: String,
    val typedText: String,
    val imageUriString: String = "",
    val hasHandDrawnDiagram: Boolean = false,
    val dateIso: String = LocalDate.now().toString()
)

data class BookmarkedMistakeQuestion(
    val questionId: String,
    val topic: String,
    val questionText: String,
    val correctAnswer: String,
    val wrongAttemptsCount: Int,
    val errorTag: String,
    val isHighPriorityBookmark: Boolean = true
)

class NotesAndMistakeStorage(context: Context) {
    private val prefs = context.getSharedPreferences("upsc_notes_mistakes", Context.MODE_PRIVATE)

    fun saveNote(note: MultimodalNote) {
        val list = loadNotes().toMutableList()
        list.add(0, note)
        val arr = JSONArray()
        list.forEach { n ->
            arr.put(JSONObject().apply {
                put("id", n.id)
                put("masterFolder", n.masterFolder)
                put("topicTitle", n.topicTitle)
                put("typedText", n.typedText)
                put("imageUriString", n.imageUriString)
                put("hasHandDrawnDiagram", n.hasHandDrawnDiagram)
                put("dateIso", n.dateIso)
            })
        }
        prefs.edit().putString("notes_json", arr.toString()).apply()
    }

    fun loadNotes(): List<MultimodalNote> {
        val raw = prefs.getString("notes_json", null) ?: return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            (0 until arr.length()).map { i ->
                val o = arr.getJSONObject(i)
                MultimodalNote(
                    id = o.getString("id"),
                    masterFolder = o.getString("masterFolder"),
                    topicTitle = o.getString("topicTitle"),
                    typedText = o.getString("typedText"),
                    imageUriString = o.optString("imageUriString", ""),
                    hasHandDrawnDiagram = o.optBoolean("hasHandDrawnDiagram", false),
                    dateIso = o.optString("dateIso", LocalDate.now().toString())
                )
            }
        }.getOrDefault(emptyList())
    }

    fun recordWrongAttemptAndAutoBookmark(
        questionId: String,
        topic: String,
        questionText: String,
        correctAnswer: String,
        errorTag: String = "[CG] Conceptual Gap"
    ) {
        val current = loadMistakeBookmarks().toMutableList()
        val existingIdx = current.indexOfFirst { it.questionId == questionId }
        if (existingIdx >= 0) {
            val old = current[existingIdx]
            current[existingIdx] = old.copy(
                wrongAttemptsCount = old.wrongAttemptsCount + 1,
                errorTag = errorTag,
                isHighPriorityBookmark = true
            )
        } else {
            current.add(
                0,
                BookmarkedMistakeQuestion(
                    questionId = questionId,
                    topic = topic,
                    questionText = questionText,
                    correctAnswer = correctAnswer,
                    wrongAttemptsCount = 1,
                    errorTag = errorTag,
                    isHighPriorityBookmark = true
                )
            )
        }
        saveMistakeList(current)
    }

    fun loadMistakeBookmarks(): List<BookmarkedMistakeQuestion> {
        val raw = prefs.getString("mistakes_json", null) ?: return listOf(
            BookmarkedMistakeQuestion(
                "q_pol_32",
                "Fundamental Rights (Art. 32)",
                "Which writs can be issued against private individuals as well as public authorities?",
                "Habeas Corpus (Art. 32 / 226)",
                wrongAttemptsCount = 3,
                errorTag = "[CG] Conceptual Gap"
            ),
            BookmarkedMistakeQuestion(
                "q_eco_mpc",
                "Monetary Policy Committee",
                "Consider statements regarding Standing Deposit Facility (SDF) collateral requirements...",
                "No government security collateral is required under SDF",
                wrongAttemptsCount = 2,
                errorTag = "[SR] Silly Reading Error"
            )
        )
        return runCatching {
            val arr = JSONArray(raw)
            (0 until arr.length()).map { i ->
                val o = arr.getJSONObject(i)
                BookmarkedMistakeQuestion(
                    questionId = o.getString("questionId"),
                    topic = o.getString("topic"),
                    questionText = o.getString("questionText"),
                    correctAnswer = o.getString("correctAnswer"),
                    wrongAttemptsCount = o.getInt("wrongAttemptsCount"),
                    errorTag = o.getString("errorTag"),
                    isHighPriorityBookmark = o.optBoolean("isHighPriorityBookmark", true)
                )
            }.sortedByDescending { it.wrongAttemptsCount }
        }.getOrDefault(emptyList())
    }

    private fun saveMistakeList(list: List<BookmarkedMistakeQuestion>) {
        val arr = JSONArray()
        list.forEach { m ->
            arr.put(JSONObject().apply {
                put("questionId", m.questionId)
                put("topic", m.topic)
                put("questionText", m.questionText)
                put("correctAnswer", m.correctAnswer)
                put("wrongAttemptsCount", m.wrongAttemptsCount)
                put("errorTag", m.errorTag)
                put("isHighPriorityBookmark", m.isHighPriorityBookmark)
            })
        }
        prefs.edit().putString("mistakes_json", arr.toString()).apply()
    }
}

@Composable
fun MultimodalNoteCreatorCard(
    currentTopic: String,
    storage: NotesAndMistakeStorage,
    onNoteSaved: () -> Unit
) {
    var selectedFolder by remember { mutableStateOf("GS2_Master") }
    var typedBody by remember { mutableStateOf("") }
    var selectedImageUri by remember { mutableStateOf<Uri?>(null) }
    var showHandwritingPad by remember { mutableStateOf(false) }
    var saveStatus by remember { mutableStateOf("") }

    val strokes = remember { mutableStateListOf<List<Offset>>() }
    var currentStroke by remember { mutableStateOf<List<Offset>>(emptyList()) }

    val imagePicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        selectedImageUri = uri
    }

    Card(colors = CardDefaults.cardColors(containerColor = Color(0xFF1E293B)), shape = RoundedCornerShape(16.dp)) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("✍️ Multimodal Digital Note & Visual Diagram Pad", fontWeight = FontWeight.Bold, color = Color.White)
            Text("Topic: $currentTopic", color = Color(0xFF38BDF8), fontSize = 12.sp)

            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                listOf("GS1_Master", "GS2_Master", "GS3_Master", "GS4_Master", "Maths_P1").forEach { folder ->
                    FilterChip(
                        selected = selectedFolder == folder,
                        onClick = { selectedFolder = folder },
                        label = { Text(folder, fontSize = 9.sp) }
                    )
                }
            }

            OutlinedTextField(
                value = typedBody,
                onValueChange = { typedBody = it },
                label = { Text("Type crisp note, Bare Act clause, or formula...") },
                modifier = Modifier.fillMaxWidth().height(95.dp)
            )

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = { imagePicker.launch("image/*") }) {
                    Text(if (selectedImageUri != null) "📸 Screenshot Attached ✓" else "📸 Add Pic / Figure", fontSize = 11.sp)
                }
                OutlinedButton(onClick = { showHandwritingPad = !showHandwritingPad }) {
                    Text(if (showHandwritingPad) "Hide Sketchpad" else "🖊️ Handwrite / Map", fontSize = 11.sp)
                }
            }

            if (showHandwritingPad) {
                Text("Draw 15s Map, Flowchart, or Math Derivation below:", color = Color(0xFF94A3B8), fontSize = 11.sp)
                Canvas(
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
                                        strokes.add(currentStroke)
                                        currentStroke = emptyList()
                                    }
                                },
                                onDragCancel = { currentStroke = emptyList() }
                            )
                        }
                ) {
                    val allStrokes = if (currentStroke.isNotEmpty()) strokes + listOf(currentStroke) else strokes.toList()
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
                                style = Stroke(width = 4f, cap = StrokeCap.Round)
                            )
                        }
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = { if (strokes.isNotEmpty()) strokes.removeAt(strokes.lastIndex) }) {
                        Text("Undo")
                    }
                    OutlinedButton(onClick = {
                        strokes.clear()
                        currentStroke = emptyList()
                    }) {
                        Text("Clear Pad")
                    }
                }
            }

            Button(
                onClick = {
                    if (typedBody.isNotBlank() || selectedImageUri != null || strokes.isNotEmpty()) {
                        storage.saveNote(
                            MultimodalNote(
                                id = UUID.randomUUID().toString(),
                                masterFolder = selectedFolder,
                                topicTitle = currentTopic,
                                typedText = typedBody.trim(),
                                imageUriString = selectedImageUri?.toString() ?: "",
                                hasHandDrawnDiagram = strokes.isNotEmpty(),
                                dateIso = LocalDate.now().toString()
                            )
                        )
                        typedBody = ""
                        selectedImageUri = null
                        strokes.clear()
                        currentStroke = emptyList()
                        saveStatus = "✓ Saved into $selectedFolder"
                        onNoteSaved()
                    }
                },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Save Note to $selectedFolder")
            }

            if (saveStatus.isNotEmpty()) {
                Text(saveStatus, color = Color(0xFF4ADE80), fontSize = 11.sp)
            }
        }
    }
}

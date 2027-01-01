package com.custom.upscprep

import android.Manifest
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.speech.tts.TextToSpeech
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.util.Locale

class MainActivity : ComponentActivity(), TextToSpeech.OnInitListener {
    private var tts: TextToSpeech? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        tts = TextToSpeech(this, this)
        DisciplineNotifications.ensureChannel(this)
        DisciplineWorker.schedulePeriodicChecks(this)

        val repo = AppRepository(this)
        AlarmReceiver.scheduleDailyPreSleepAlarm(this, repo.targetBedtimeHour, repo.targetBedtimeMinute)

        if (repo.blockerEnabled) {
            startService(Intent(this, AppBlockerMonitorService::class.java))
        }

        setContent {
            MaterialTheme(
                colorScheme = darkColorScheme(
                    primary = Color(0xFF38BDF8),
                    secondary = Color(0xFF6366F1),
                    tertiary = Color(0xFF10B981),
                    background = Color(0xFF060B18),
                    surface = Color(0xFF0E172A),
                    surfaceVariant = Color(0xFF131F38)
                )
            ) {
                Surface(modifier = Modifier.fillMaxSize(), color = Color(0xFF060B18)) {
                    UpscMasterAppShell(onSpeak = { text ->
                        tts?.speak(text, TextToSpeech.QUEUE_FLUSH, null, "briefing_tts")
                    })
                }
            }
        }
    }

    override fun onInit(status: Int) {
        if (status == TextToSpeech.SUCCESS) tts?.language = Locale.US
    }

    override fun onDestroy() {
        tts?.shutdown()
        super.onDestroy()
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun UpscMasterAppShell(onSpeak: (String) -> Unit) {
    val context = LocalContext.current
    val repo = remember { AppRepository(context) }
    val noteStorage = remember { NotesAndMistakeStorage(context) }

    val notifPerm = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {}
    LaunchedEffect(Unit) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            notifPerm.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    var selectedTab by remember { mutableIntStateOf(0) }
    var showHelpDeskDialog by remember { mutableStateOf(false) }
    var learningMode by remember { mutableStateOf(repo.learningMode) }
    var metricsList by remember { mutableStateOf(repo.loadAllMetrics()) }
    val subjectTracks = remember { mutableStateListOf(*ManualSeedData.defaultSubjectTracks().toTypedArray()) }
    var mandatoryFixedTestDone by remember { mutableStateOf(false) }

    if (showHelpDeskDialog) {
        AlertDialog(
            onDismissRequest = { showHelpDeskDialog = false },
            containerColor = Color(0xFF0E172A),
            title = {
                Text("🧭 UPSCIAS Tool Directory", color = Color(0xFF38BDF8), fontWeight = FontWeight.Bold, fontSize = 16.sp)
            },
            text = {
                LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    val toolDirectory = listOf(
                        Triple("🔥 Streak, Calendar & UP Festival Mode", "Home", 0),
                        Triple("🌐 Connected Hub (Maps, Timelines, Polity, Cards)", "Study", 1),
                        Triple("📚 Book Combos, Sketchpad & Photo Recall", "Study", 1),
                        Triple("📰 Today's Pulse, The Hindu AI & 8 Portals", "News", 2),
                        Triple("🛡️ CBT Exam Hall, Palette & Mains AI", "Exam", 3),
                        Triple("🎯 Backup Jobs (Duties/Timing) & Tools", "Backup", 4),
                        Triple("📊 3 Benchmark Graphs (Study/Distract/Sleep)", "Ranks/AI", 5),
                        Triple("🏆 Leaderboards, Weekly Audit & AI Bot", "Ranks/AI", 5)
                    )
                    items(toolDirectory.size) { idx ->
                        val (toolName, tabLabel, tabIndex) = toolDirectory[idx]
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(Color(0xFF060B18))
                                .clickable {
                                    selectedTab = tabIndex
                                    showHelpDeskDialog = false
                                }
                                .padding(10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(toolName, color = Color.White, fontSize = 12.sp, modifier = Modifier.weight(1f))
                            Text("→ $tabLabel", color = Color(0xFF10B981), fontWeight = FontWeight.Bold, fontSize = 11.sp)
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showHelpDeskDialog = false }) { Text("Close") }
            }
        )
    }

    val navColors = NavigationBarItemDefaults.colors(
        selectedIconColor = Color(0xFF38BDF8),
        selectedTextColor = Color(0xFF38BDF8),
        indicatorColor = Color(0xFF1E3A5F),
        unselectedIconColor = Color(0xFF64748B),
        unselectedTextColor = Color(0xFF64748B)
    )

    Scaffold(
        containerColor = Color(0xFF060B18),
        topBar = {
            Column {
                TopAppBar(
                    colors = TopAppBarDefaults.topAppBarColors(containerColor = Color(0xFF0A1224)),
                    title = {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Box(
                                Modifier
                                    .size(34.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(Brush.linearGradient(listOf(Color(0xFF0EA5E9), Color(0xFF6366F1)))),
                                contentAlignment = Alignment.Center
                            ) {
                                Text("U", color = Color.White, fontWeight = FontWeight.ExtraBold, fontSize = 16.sp)
                            }
                            Column {
                                Text("UPSC Prep Pro", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                                Text(
                                    "● Int ${String.format("%.0f", repo.integrityPoints)}/100 • M${repo.getCurrentJourneyMonth()}/36",
                                    color = Color(0xFF10B981),
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    },
                    actions = {
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = Color(0xFF13223D),
                            border = BorderStroke(1.dp, Color(0xFF263B5E)),
                            modifier = Modifier.padding(end = 10.dp).clickable { showHelpDeskDialog = true }
                        ) {
                            Text(
                                "🧭 Explore",
                                color = Color(0xFFBAE6FD),
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                            )
                        }
                    }
                )
                HorizontalDivider(color = Color(0xFF1A2742), thickness = 1.dp)
            }
        },
        bottomBar = {
            Column {
                HorizontalDivider(color = Color(0xFF1A2742), thickness = 1.dp)
                NavigationBar(containerColor = Color(0xFF0A1224)) {
                    NavigationBarItem(selected = selectedTab == 0, onClick = { selectedTab = 0 }, colors = navColors, icon = { Icon(Icons.Default.Home, null) }, label = { Text("Home", fontSize = 9.sp) })
                    NavigationBarItem(selected = selectedTab == 1, onClick = { selectedTab = 1 }, colors = navColors, icon = { Icon(Icons.Default.MenuBook, null) }, label = { Text("Study", fontSize = 9.sp) })
                    NavigationBarItem(selected = selectedTab == 2, onClick = { selectedTab = 2 }, colors = navColors, icon = { Icon(Icons.Default.Newspaper, null) }, label = { Text("News", fontSize = 9.sp) })
                    NavigationBarItem(selected = selectedTab == 3, onClick = { selectedTab = 3 }, colors = navColors, icon = { Icon(Icons.Default.Timer, null) }, label = { Text("Exam", fontSize = 9.sp) })
                    NavigationBarItem(selected = selectedTab == 4, onClick = { selectedTab = 4 }, colors = navColors, icon = { Icon(Icons.Default.Work, null) }, label = { Text("Backup", fontSize = 9.sp) })
                    NavigationBarItem(selected = selectedTab == 5, onClick = { selectedTab = 5 }, colors = navColors, icon = { Icon(Icons.Default.Leaderboard, null) }, label = { Text("Ranks/AI", fontSize = 9.sp) })
                }
            }
        }
    ) { padding ->
        when (selectedTab) {
            0 -> IntegratedHomeTab(
                modifier = Modifier.padding(padding),
                repo = repo,
                learningMode = learningMode,
                onModeChange = { learningMode = it; repo.learningMode = it },
                metricsList = metricsList,
                subjectTracks = subjectTracks,
                onSaveToday = { repo.saveDailyMetric(it); metricsList = repo.loadAllMetrics() },
                onQuickNavigate = { selectedTab = it }
            )
            1 -> IntegratedStudyTab(
                modifier = Modifier.padding(padding),
                repo = repo,
                learningMode = learningMode,
                subjectTracks = subjectTracks,
                noteStorage = noteStorage,
                mandatoryFixedTestDone = mandatoryFixedTestDone,
                onJumpToTest = { selectedTab = 3 }
            )
            2 -> IntegratedNewsTab(
                modifier = Modifier.padding(padding),
                repo = repo,
                onSpeak = onSpeak
            )
            3 -> IntegratedExamTab(
                modifier = Modifier.padding(padding),
                repo = repo,
                noteStorage = noteStorage,
                onMandatoryTestCompleted = { mandatoryFixedTestDone = true }
            )
            4 -> IntegratedBackupTab(modifier = Modifier.padding(padding))
            5 -> IntegratedRanksAndAiTab(
                modifier = Modifier.padding(padding),
                repo = repo,
                metricsList = metricsList,
                subjectTracks = subjectTracks,
                noteStorage = noteStorage
            )
        }
    }
}

@Composable
fun IntegratedHomeTab(
    modifier: Modifier = Modifier,
    repo: AppRepository,
    learningMode: LearningMode,
    onModeChange: (LearningMode) -> Unit,
    metricsList: List<DailyMetricRecord>,
    subjectTracks: List<SubjectTrack>,
    onSaveToday: (DailyMetricRecord) -> Unit,
    onQuickNavigate: (Int) -> Unit
) {
    val context = LocalContext.current
    var studyText by remember { mutableStateOf("75") }
    var distractionText by remember { mutableStateOf("10") }
    var sleepText by remember { mutableStateOf("7.0") }
    var sunlightDone by remember { mutableStateOf(true) }
    var exerciseDone by remember { mutableStateOf(true) }
    var bathDone by remember { mutableStateOf(true) }
    var lackCategory by remember { mutableStateOf("Time Wasting") }
    var lackDetail by remember { mutableStateOf("") }
    var savedMsg by remember { mutableStateOf("") }
    var todos by remember { mutableStateOf(repo.loadTodoItems()) }
    var blockerOn by remember { mutableStateOf(repo.blockerEnabled) }

    val allChapters = subjectTracks.flatMap { it.chapters }
    val mastered = allChapters.count { it.progressPercent == 100 }
    val weekDays = listOf("M", "T", "W", "T", "F", "S", "S")
    val studyVal = studyText.toFloatOrNull() ?: 75f
    val below50 = studyVal < 50f

    LazyColumn(
        modifier = modifier.fillMaxSize().padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // UPSCIAS Signature Hero Card
        item {
            Surface(
                shape = RoundedCornerShape(22.dp),
                border = BorderStroke(1.dp, Color(0xFF284370)),
                color = Color.Transparent
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.linearGradient(
                                listOf(Color(0xFF0F2654), Color(0xFF1E1B4B), Color(0xFF091124))
                            )
                        )
                        .padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        Modifier
                            .clip(RoundedCornerShape(50))
                            .background(Color(0xFF38BDF8).copy(alpha = 0.14f))
                            .padding(horizontal = 10.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Box(Modifier.size(6.dp).clip(CircleShape).background(Color(0xFF38BDF8)))
                        Text("THE CONNECTED LEARNING OS", color = Color(0xFF7DD3FC), fontSize = 9.sp, fontWeight = FontWeight.Bold)
                    }

                    Text(
                        "Stop Searching Across 10 Apps.\nMaster UPSC in One System.",
                        color = Color.White,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 20.sp,
                        lineHeight = 25.sp
                    )
                    Text(
                        "Static GS, Current Affairs, Maps, Timelines, CBT Mocks & Guardrail Graphs — all linked together.",
                        color = Color(0xFFA5B4FC),
                        fontSize = 11.sp
                    )

                    Row(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                        weekDays.forEachIndexed { idx, d ->
                            val active = idx < repo.streakDays.coerceAtMost(7)
                            Box(
                                Modifier
                                    .size(28.dp)
                                    .clip(CircleShape)
                                    .background(if (active) Color(0xFFF59E0B) else Color(0x28FFFFFF)),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(d, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 11.sp)
                            }
                        }
                    }

                    // 3x2 Live Stat Grid
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        HeroStatBox(Modifier.weight(1f), "🔥 ${repo.streakDays}d", "Streak", Color(0xFFFBBF24))
                        HeroStatBox(Modifier.weight(1f), "${repo.integrityPoints.toInt()}", "Integrity", Color(0xFF10B981))
                        HeroStatBox(Modifier.weight(1f), "${repo.lastAccuracyPercent.toInt()}%", "Accuracy", Color(0xFF38BDF8))
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        HeroStatBox(Modifier.weight(1f), "$mastered/${allChapters.size}", "Mastered", Color(0xFFA78BFA))
                        HeroStatBox(Modifier.weight(1f), "8", "Map Nodes", Color(0xFF38BDF8))
                        HeroStatBox(Modifier.weight(1f), "3", "Graphs", Color(0xFF10B981))
                    }

                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = { onQuickNavigate(1) },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(12.dp)
                        ) { Text("Explore Connected", fontSize = 11.sp, fontWeight = FontWeight.Bold) }
                        OutlinedButton(
                            onClick = { onQuickNavigate(5) },
                            modifier = Modifier.weight(1f),
                            border = BorderStroke(1.dp, Color(0xFF38BDF8)),
                            shape = RoundedCornerShape(12.dp)
                        ) { Text("3 Graphs", color = Color(0xFF7DD3FC), fontSize = 11.sp, fontWeight = FontWeight.Bold) }
                    }
                }
            }
        }

        item {
            CrossMarkedCalendarAndLifeCard(repo = repo, metricsList = metricsList)
        }

        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = Color(0xFF0E172A)),
                border = BorderStroke(1.dp, Color(0xFF1F2E4A)),
                shape = RoundedCornerShape(18.dp)
            ) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        LearningMode.entries.forEach { mode ->
                            FilterChip(
                                selected = learningMode == mode,
                                onClick = { onModeChange(mode) },
                                label = { Text(mode.label, fontSize = 10.sp) }
                            )
                        }
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("🛡 Distraction App Blocker Monitor", color = Color.White, fontSize = 12.sp)
                        Switch(
                            checked = blockerOn,
                            onCheckedChange = { enabled ->
                                blockerOn = enabled
                                repo.blockerEnabled = enabled
                                val svc = Intent(context, AppBlockerMonitorService::class.java)
                                if (enabled) context.startService(svc) else context.stopService(svc)
                            }
                        )
                    }
                }
            }
        }

        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = Color(0xFF0E172A)),
                border = BorderStroke(1.dp, Color(0xFF1F2E4A)),
                shape = RoundedCornerShape(18.dp)
            ) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("🌙 Compulsory Pre-Sleep To-Do (30m Before Bed)", color = Color(0xFF38BDF8), fontWeight = FontWeight.Bold, fontSize = 15.sp)
                    todos.forEachIndexed { idx, task ->
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth().clickable {
                                val updated = todos.toMutableList()
                                updated[idx] = task.copy(completed = !task.completed)
                                todos = updated
                                repo.saveTodoItems(updated)
                            }
                        ) {
                            Checkbox(
                                checked = task.completed,
                                onCheckedChange = { checked ->
                                    val updated = todos.toMutableList()
                                    updated[idx] = task.copy(completed = checked)
                                    todos = updated
                                    repo.saveTodoItems(updated)
                                }
                            )
                            Text("${task.timeSlot} • ${task.title}", color = Color.White, fontSize = 12.sp)
                        }
                    }
                }
            }
        }

        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = Color(0xFF0E172A)),
                border = BorderStroke(1.dp, Color(0xFF1F2E4A)),
                shape = RoundedCornerShape(18.dp)
            ) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Log Today (${LocalDate.now()})", color = Color(0xFF10B981), fontWeight = FontWeight.Bold, fontSize = 15.sp)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(studyText, { studyText = it }, label = { Text("Study %") }, modifier = Modifier.weight(1f))
                        OutlinedTextField(distractionText, { distractionText = it }, label = { Text("Distract %") }, modifier = Modifier.weight(1f))
                        OutlinedTextField(sleepText, { sleepText = it }, label = { Text("Sleep h") }, modifier = Modifier.weight(1f))
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(sunlightDone, { sunlightDone = it })
                        Text("Sunlight", color = Color.White, fontSize = 11.sp)
                        Checkbox(exerciseDone, { exerciseDone = it })
                        Text("Exercise", color = Color.White, fontSize = 11.sp)
                        Checkbox(bathDone, { bathDone = it })
                        Text("Bath", color = Color.White, fontSize = 11.sp)
                    }
                    if (below50) {
                        Text("⚠ Goal Below 50%! Was it due to:", color = Color(0xFFFCA5A5), fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            FilterChip(selected = lackCategory == "Time Wasting", onClick = { lackCategory = "Time Wasting" }, label = { Text("Time Wasting", fontSize = 10.sp) })
                            FilterChip(selected = lackCategory == "No Time Left", onClick = { lackCategory = "No Time Left" }, label = { Text("No Time Left", fontSize = 10.sp) })
                        }
                        Text(
                            if (lackCategory == "Time Wasting") "Fix: Lock blocked apps for a 20-min sprint & return with a 10-min task."
                            else "Fix: Trim tomorrow's to-do list to the 2 highest-yield tasks.",
                            color = Color(0xFFFDE047),
                            fontSize = 11.sp
                        )
                    }
                    OutlinedTextField(
                        value = lackDetail,
                        onValueChange = { lackDetail = it },
                        label = { Text("Reason if you lacked today (saved for Sunday Audit)") },
                        modifier = Modifier.fillMaxWidth()
                    )
                    Button(
                        onClick = {
                            onSaveToday(
                                DailyMetricRecord(
                                    dateIso = LocalDate.now().toString(),
                                    studyPercent = studyText.toFloatOrNull()?.coerceIn(0f, 100f) ?: 0f,
                                    distractionPercent = distractionText.toFloatOrNull()?.coerceIn(0f, 100f) ?: 10f,
                                    sleepHours = sleepText.toFloatOrNull()?.coerceIn(0f, 16f) ?: 7f,
                                    sunlightDone = sunlightDone,
                                    exerciseDone = exerciseDone,
                                    bathDone = bathDone,
                                    tasksCompletedCount = todos.count { it.completed },
                                    lackCategory = if (below50) lackCategory else "",
                                    lackReasonDetail = lackDetail.trim()
                                )
                            )
                            savedMsg = "✓ Saved! Check your 3 updated graphs in Ranks/AI tab."
                        },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp)
                    ) { Text("Save Today's Discipline Log") }
                    if (savedMsg.isNotEmpty()) Text(savedMsg, color = Color(0xFF10B981), fontSize = 11.sp)
                }
            }
        }

        item {
            DynamicScheduleRebalancerCard(repo = repo, subjectTracks = subjectTracks)
        }
    }
}

@Composable
private fun HeroStatBox(modifier: Modifier = Modifier, value: String, label: String, color: Color) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(Color(0x40060B18))
            .padding(vertical = 8.dp, horizontal = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(value, color = color, fontWeight = FontWeight.ExtraBold, fontSize = 15.sp)
        Text(label, color = Color(0xFF94A3B8), fontSize = 9.sp)
    }
}

@Composable
fun IntegratedStudyTab(
    modifier: Modifier = Modifier,
    repo: AppRepository,
    learningMode: LearningMode,
    subjectTracks: List<SubjectTrack>,
    noteStorage: NotesAndMistakeStorage,
    mandatoryFixedTestDone: Boolean,
    onJumpToTest: () -> Unit
) {
    var savedNotes by remember { mutableStateOf(noteStorage.loadNotes()) }

    LazyColumn(
        modifier = modifier.fillMaxSize().padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item { ConnectedLearningHubSection() }
        item { ManualBookCombinationCard(repo = repo, learningMode = learningMode) }
        item { PostStudyRecallPhotoCard(repo = repo) }
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = Color(0xFF0E172A)),
                border = BorderStroke(1.dp, Color(0xFF1F2E4A)),
                shape = RoundedCornerShape(18.dp)
            ) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("🎯 Foundation → Advanced 100% Chapter Gate", fontWeight = FontWeight.Bold, color = Color(0xFFFDE047), fontSize = 15.sp)
                    if (!mandatoryFixedTestDone) {
                        OutlinedButton(onClick = onJumpToTest, modifier = Modifier.fillMaxWidth()) {
                            Text("Complete Mandatory Strict Test in Exam Tab →")
                        }
                    }
                    subjectTracks.forEach { track ->
                        Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).background(Color(0xFF060B18)).padding(10.dp)) {
                            Text(track.subjectName, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                            Text("Foundation: ${track.foundationPercent}% • Advanced: ${if (track.isAdvancedUnlocked) "UNLOCKED ✓" else "LOCKED"}", color = Color(0xFF10B981), fontSize = 11.sp)
                            Text("Books: ${track.foundationBooks}", color = Color(0xFFCBD5E1), fontSize = 11.sp)
                        }
                    }
                }
            }
        }
        item {
            MultimodalNoteCreatorCard(
                currentTopic = "Active Chapter Summary",
                storage = noteStorage,
                onNoteSaved = { savedNotes = noteStorage.loadNotes() }
            )
        }
        if (savedNotes.isNotEmpty()) {
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = Color(0xFF0E172A)),
                    border = BorderStroke(1.dp, Color(0xFF1F2E4A)),
                    shape = RoundedCornerShape(18.dp)
                ) {
                    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("Saved Master Notes (${savedNotes.size})", color = Color(0xFF38BDF8), fontWeight = FontWeight.Bold)
                        savedNotes.take(5).forEach { n ->
                            Text("• [${n.masterFolder}] ${n.topicTitle}: ${n.typedText.take(80)}", color = Color(0xFFE2E8F0), fontSize = 11.sp)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun IntegratedNewsTab(
    modifier: Modifier = Modifier,
    repo: AppRepository,
    onSpeak: (String) -> Unit
) {
    val scope = rememberCoroutineScope()
    val portals = remember { ManualSeedData.defaultOfficialPortals() }
    var articleText by remember { mutableStateOf("") }
    var extractedBrief by remember { mutableStateOf("") }
    var extracting by remember { mutableStateOf(false) }

    val pulseCards = listOf(
        Triple("Polity • Art. 21", "Constitutional Liberty & Preventive Detention Debates", "Connected to: Right to Freedom • SC Verdicts"),
        Triple("Economy • RBI", "Monetary Policy Stance & SDF Liquidity Trends", "Connected to: Macro NCERT • Banking Terms"),
        Triple("Env • Wildlife", "Grassland Ecosystems & Conservation Act Updates", "Connected to: Biosphere Reserves Map • GS3")
    )

    LazyColumn(
        modifier = modifier.fillMaxSize().padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = Color(0xFF0E172A)),
                border = BorderStroke(1.dp, Color(0xFF1F2E4A)),
                shape = RoundedCornerShape(18.dp)
            ) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("⚡ Today's Pulse (Connected Current Affairs)", fontWeight = FontWeight.Bold, color = Color(0xFFFDE047), fontSize = 15.sp)
                    pulseCards.forEach { (tag, title, link) ->
                        Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(Color(0xFF060B18)).padding(12.dp)) {
                            Text(tag, color = Color(0xFF38BDF8), fontSize = 10.sp, fontWeight = FontWeight.Bold)
                            Text(title, color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 12.sp)
                            Text(link, color = Color(0xFF10B981), fontSize = 10.sp)
                        }
                    }
                }
            }
        }
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = Color(0xFF0E172A)),
                border = BorderStroke(1.dp, Color(0xFF1F2E4A)),
                shape = RoundedCornerShape(18.dp)
            ) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("📰 50-Min The Hindu AI Extractor", fontWeight = FontWeight.Bold, color = Color(0xFF38BDF8), fontSize = 15.sp)
                    OutlinedTextField(
                        value = articleText,
                        onValueChange = { articleText = it },
                        label = { Text("Paste Editorial / Current Affairs text...") },
                        modifier = Modifier.fillMaxWidth().height(110.dp)
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        Button(
                            enabled = !extracting && articleText.isNotBlank(),
                            onClick = {
                                extracting = true
                                scope.launch {
                                    val prompt = "Extract GS1/GS2/GS3/GS4 tagged crisp Prelims facts, Mains arguments, and 3 key vocab terms from this article:\n$articleText"
                                    extractedBrief = GeminiAiClient.askGemini(repo.geminiApiKey, prompt, repo.uploadedResearchContext)
                                    extracting = false
                                }
                            },
                            modifier = Modifier.weight(1f)
                        ) { Text(if (extracting) "Extracting..." else "Extract with AI") }
                        OutlinedButton(
                            enabled = extractedBrief.isNotBlank(),
                            onClick = { onSpeak(extractedBrief) }
                        ) { Text("🔊 Listen") }
                    }
                    if (extractedBrief.isNotBlank()) {
                        Text(extractedBrief, color = Color(0xFFE2E8F0), fontSize = 12.sp)
                    }
                }
            }
        }
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = Color(0xFF0E172A)),
                border = BorderStroke(1.dp, Color(0xFF1F2E4A)),
                shape = RoundedCornerShape(18.dp)
            ) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("🏛️ 8 Official Government Portals", fontWeight = FontWeight.Bold, color = Color(0xFFFDE047), fontSize = 15.sp)
                    portals.forEach { p ->
                        Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).background(Color(0xFF060B18)).padding(10.dp)) {
                            Text("${p.name} • [${p.gsTag}]", color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 12.sp)
                            Text("${p.cadence} — ${p.exactExtractionRule}", color = Color(0xFF94A3B8), fontSize = 11.sp)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun IntegratedExamTab(
    modifier: Modifier = Modifier,
    repo: AppRepository,
    noteStorage: NotesAndMistakeStorage,
    onMandatoryTestCompleted: () -> Unit
) {
    val scope = rememberCoroutineScope()
    val mistakes = remember { noteStorage.loadMistakeBookmarks() }
    var compiledSheet by remember { mutableStateOf("") }
    var compiling by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = modifier.fillMaxSize().padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = Color(0xFF0E172A)),
                border = BorderStroke(1.dp, Color(0xFF1F2E4A)),
                shape = RoundedCornerShape(18.dp)
            ) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("⚡ Pre-Mock Last-Minute Revision Compiler", fontWeight = FontWeight.Bold, color = Color(0xFFFDE047), fontSize = 15.sp)
                    Button(
                        enabled = !compiling,
                        onClick = {
                            compiling = true
                            scope.launch {
                                val notesText = noteStorage.loadNotes().take(8).joinToString("; ") { "${it.topicTitle}: ${it.typedText.take(80)}" }
                                val mistText = mistakes.take(6).joinToString("; ") { "${it.topic} (${it.wrongAttemptsCount}x): ${it.correctAnswer}" }
                                compiledSheet = GeminiAiClient.askGemini(
                                    repo.geminiApiKey,
                                    "Compile a crisp 1-page last-minute revision sheet before a mock.\nNOTES: $notesText\nREPEATED MISTAKES: $mistText",
                                    repo.uploadedResearchContext
                                )
                                compiling = false
                            }
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) { Text(if (compiling) "Compiling..." else "Compile Notes + Mistakes Sheet") }
                    if (compiledSheet.isNotBlank()) Text(compiledSheet, color = Color(0xFFE2E8F0), fontSize = 12.sp)
                }
            }
        }
        item {
            FixedScheduleAntiCheatExamCard(
                repo = repo,
                noteStorage = noteStorage,
                onMandatoryTestCompleted = onMandatoryTestCompleted
            )
        }
        item { PatternLabCard() }
        item { MainsAiExaminerCard(repo = repo) }
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = Color(0xFF0E172A)),
                border = BorderStroke(1.dp, Color(0xFF1F2E4A)),
                shape = RoundedCornerShape(18.dp)
            ) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("⭐ Repeated Mistake Bookmarks (${mistakes.size})", fontWeight = FontWeight.Bold, color = Color(0xFFFBBF24), fontSize = 15.sp)
                    mistakes.forEach { m ->
                        Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).background(Color(0xFF060B18)).padding(10.dp)) {
                            Text("${m.topic} • Missed ${m.wrongAttemptsCount}x ${m.errorTag}", color = Color(0xFFFCA5A5), fontWeight = FontWeight.SemiBold, fontSize = 12.sp)
                            Text(m.questionText, color = Color.White, fontSize = 11.sp)
                            Text("Answer: ${m.correctAnswer}", color = Color(0xFF10B981), fontSize = 11.sp)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun IntegratedBackupTab(modifier: Modifier = Modifier) {
    LazyColumn(
        modifier = modifier.fillMaxSize().padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item { Text("🎯 Backup Exams & BookOfExams Tools", color = Color(0xFF38BDF8), fontWeight = FontWeight.Bold, fontSize = 16.sp) }
        item { BookOfExamsToolsSection() }
        item { ParallelBackupExamsSection() }
    }
}

@Composable
fun IntegratedRanksAndAiTab(
    modifier: Modifier = Modifier,
    repo: AppRepository,
    metricsList: List<DailyMetricRecord>,
    subjectTracks: List<SubjectTrack>,
    noteStorage: NotesAndMistakeStorage
) {
    var selectedPeriod by remember { mutableStateOf(RankPeriod.WEEKLY) }
    val allChapters = subjectTracks.flatMap { it.chapters }
    val masteredCount = allChapters.count { it.progressPercent == 100 }
    val userEntry = remember(metricsList, masteredCount, repo.integrityPoints) {
        RankingEngine.calculateUserCompositeScore(
            repo = repo,
            metrics = metricsList,
            chaptersMastered = masteredCount,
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
        modifier = modifier.fillMaxSize().padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = Color(0xFF0E172A)),
                border = BorderStroke(1.dp, Color(0xFF1F2E4A)),
                shape = RoundedCornerShape(18.dp)
            ) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        "${selectedPeriod.stickerEmoji} Shining Leaderboard • ${selectedPeriod.badgeName}",
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFFFDE047),
                        fontSize = 15.sp
                    )
                    Text(RankingEngine.getNextUpdateScheduleText(selectedPeriod), color = Color(0xFF94A3B8), fontSize = 11.sp)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        RankPeriod.entries.forEach { p ->
                            FilterChip(
                                selected = selectedPeriod == p,
                                onClick = { selectedPeriod = p },
                                label = { Text(p.title, fontSize = 10.sp) }
                            )
                        }
                    }
                    leaderboard.forEachIndexed { idx, s ->
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(
                                "${if (idx == 0) "✨ " else ""}#${idx + 1} ${s.name}",
                                color = if (idx == 0) Color(0xFFFDE047) else if (s.isCurrentUser) Color(0xFF10B981) else Color.White,
                                fontWeight = if (idx == 0 || s.isCurrentUser) FontWeight.Bold else FontWeight.Normal,
                                fontSize = 13.sp
                            )
                            Text("${s.totalCompositeScore} pts • Int ${s.integrityPoints.toInt()}", color = Color(0xFFCBD5E1), fontSize = 11.sp)
                        }
                    }
                }
            }
        }

        item {
            AnalyticsAndGuardrailsCard(repo = repo, metricsList = metricsList)
        }

        item {
            WeeklyAuditAndSelfHelpBotSection(
                repo = repo,
                metricsList = metricsList,
                chapters = allChapters,
                noteStorage = noteStorage
            )
        }
    }
}

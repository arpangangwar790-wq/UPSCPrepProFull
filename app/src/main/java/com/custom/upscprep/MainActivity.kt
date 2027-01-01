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
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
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
            MaterialTheme(colorScheme = darkColorScheme()) {
                Surface(modifier = Modifier.fillMaxSize(), color = Color(0xFF0F172A)) {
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

    // Global Help Desk & Direct Tool Navigator Dialog
    if (showHelpDeskDialog) {
        AlertDialog(
            onDismissRequest = { showHelpDeskDialog = false },
            containerColor = Color(0xFF1E293B),
            title = {
                Text(
                    "🧭 Aspirant Help Desk & Direct Tool Finder",
                    color = Color(0xFF38BDF8),
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp
                )
            },
            text = {
                LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    val toolDirectory = listOf(
                        Triple("📅 Cross-Marked Calendar, 4 Daily Tasks & Sleep/Vitality", "Tab 1: Home", 0),
                        Triple("🔄 Dynamic Schedule Rebalancer & 3-Year Gate Cross-Check", "Tab 1: Home", 0),
                        Triple("🌙 Compulsory Pre-Sleep To-Do (30m before sleep) & UP Festivals", "Tab 1: Home", 0),
                        Triple("📚 Active Book Combinations, 100% Chapter Gate & Multimodal Notes", "Tab 2: Study", 1),
                        Triple("📸 Post-Study Textbook Photo Verification & UPSCIAS Explorers", "Tab 2: Study", 1),
                        Triple("📰 50-Min The Hindu AI Extractor, 8 Govt Portals (PIB/PRS/RBI) & Vocab", "Tab 3: News", 2),
                        Triple("⚡ Pre-Mock Last-Minute AI Revision Sheet Compiler", "Tab 4: Exam", 3),
                        Triple("🛡️ Anti-Cheat Timed Exam Hall & ⭐ Repeated Mistake Bookmarks", "Tab 4: Exam", 3),
                        Triple("📝 UPSC Mains & Essay 6-Point AI Examiner (Diagrams & Errors)", "Tab 4: Exam", 3),
                        Triple("🎯 Parallel Backup Exams (CAPF, UPPSC, SSC CGL, EPFO) & Calculators", "Tab 5: Backup", 4),
                        Triple("🏆 Shining #1 Leaderboards, 100-Pt Integrity & Benchmark Graphs", "Tab 6: Ranks/AI", 5),
                        Triple("🤖 All-Data Self-Help AI Bot, Research Uploader & App/Sleep Blocker", "Tab 6: Ranks/AI", 5)
                    )
                    items(toolDirectory.size) { idx ->
                        val (toolName, tabLabel, tabIndex) = toolDirectory[idx]
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .background(Color(0xFF0F172A))
                                .clickable {
                                    selectedTab = tabIndex
                                    showHelpDeskDialog = false
                                }
                                .padding(10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(toolName, color = Color.White, fontSize = 12.sp, modifier = Modifier.weight(1f))
                            Text("Go → $tabLabel", color = Color(0xFF4ADE80), fontWeight = FontWeight.Bold, fontSize = 11.sp)
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showHelpDeskDialog = false }) { Text("Close Help Desk") }
            }
        )
    }

    Scaffold(
        containerColor = Color(0xFF0F172A),
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Color(0xFF1E293B)),
                title = {
                    Column {
                        Text("UPSC CSE Top-5 OS", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                        Text(
                            "Integrity: ${String.format("%.1f", repo.integrityPoints)}/100 • Month ${repo.getCurrentJourneyMonth()}/36",
                            color = Color(0xFF4ADE80),
                            fontSize = 11.sp
                        )
                    }
                },
                actions = {
                    FilledTonalButton(onClick = { showHelpDeskDialog = true }) {
                        Text("🧭 Help Desk", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }
                }
            )
        },
        bottomBar = {
            NavigationBar(containerColor = Color(0xFF1E293B)) {
                NavigationBarItem(selected = selectedTab == 0, onClick = { selectedTab = 0 }, icon = { Icon(Icons.Default.Home, null) }, label = { Text("Home", fontSize = 9.sp) })
                NavigationBarItem(selected = selectedTab == 1, onClick = { selectedTab = 1 }, icon = { Icon(Icons.Default.MenuBook, null) }, label = { Text("Study", fontSize = 9.sp) })
                NavigationBarItem(selected = selectedTab == 2, onClick = { selectedTab = 2 }, icon = { Icon(Icons.Default.Newspaper, null) }, label = { Text("News", fontSize = 9.sp) })
                NavigationBarItem(selected = selectedTab == 3, onClick = { selectedTab = 3 }, icon = { Icon(Icons.Default.Timer, null) }, label = { Text("Exam", fontSize = 9.sp) })
                NavigationBarItem(selected = selectedTab == 4, onClick = { selectedTab = 4 }, icon = { Icon(Icons.Default.Work, null) }, label = { Text("Backup", fontSize = 9.sp) })
                NavigationBarItem(selected = selectedTab == 5, onClick = { selectedTab = 5 }, icon = { Icon(Icons.Default.Leaderboard, null) }, label = { Text("Ranks/AI", fontSize = 9.sp) })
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
                onSaveToday = { repo.saveDailyMetric(it); metricsList = repo.loadAllMetrics() }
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
    onSaveToday: (DailyMetricRecord) -> Unit
) {
    val context = LocalContext.current
    var studyText by remember { mutableStateOf("75") }
    var distractionText by remember { mutableStateOf("10") }
    var sleepText by remember { mutableStateOf("7.0") }
    var sunlightDone by remember { mutableStateOf(true) }
    var exerciseDone by remember { mutableStateOf(true) }
    var bathDone by remember { mutableStateOf(true) }
    var lackDetail by remember { mutableStateOf("") }
    var savedMsg by remember { mutableStateOf("") }
    var todos by remember { mutableStateOf(repo.loadTodoItems()) }
    var blockerOn by remember { mutableStateOf(repo.blockerEnabled) }

    LazyColumn(
        modifier = modifier.fillMaxSize().padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Card(colors = CardDefaults.cardColors(containerColor = Color(0xFF1E293B)), shape = RoundedCornerShape(16.dp)) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("🔥 Streak: ${repo.streakDays} days • Logs: ${metricsList.size}", color = Color(0xFFFDE047), fontWeight = FontWeight.Bold, fontSize = 15.sp)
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
            Card(colors = CardDefaults.cardColors(containerColor = Color(0xFF1E293B)), shape = RoundedCornerShape(16.dp)) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("🌙 4 Daily Tasks & Pre-Sleep Check-In", color = Color(0xFF38BDF8), fontWeight = FontWeight.Bold, fontSize = 15.sp)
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
            Card(colors = CardDefaults.cardColors(containerColor = Color(0xFF1E293B)), shape = RoundedCornerShape(16.dp)) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Log Today (${LocalDate.now()})", color = Color(0xFF4ADE80), fontWeight = FontWeight.Bold, fontSize = 15.sp)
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
                    OutlinedTextField(
                        value = lackDetail,
                        onValueChange = { lackDetail = it },
                        label = { Text("If you lacked today, note why (for Sunday Audit)") },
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
                                    lackCategory = if (lackDetail.isNotBlank()) "Self-Reported" else "",
                                    lackReasonDetail = lackDetail.trim()
                                )
                            )
                            savedMsg = "✓ Daily check-in saved!"
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("Save Today's Discipline Log") }
                    if (savedMsg.isNotEmpty()) Text(savedMsg, color = Color(0xFF4ADE80), fontSize = 11.sp)
                }
            }
        }

        item {
            DynamicScheduleRebalancerCard(repo = repo, subjectTracks = subjectTracks)
        }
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
        item {
            ManualBookCombinationCard(repo = repo, learningMode = learningMode)
        }

        item {
            Card(colors = CardDefaults.cardColors(containerColor = Color(0xFF1E293B)), shape = RoundedCornerShape(16.dp)) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("🎯 Foundation → Advanced 100% Chapter Gate", fontWeight = FontWeight.Bold, color = Color(0xFFFDE047), fontSize = 15.sp)
                    if (!mandatoryFixedTestDone) {
                        OutlinedButton(onClick = onJumpToTest, modifier = Modifier.fillMaxWidth()) {
                            Text("Complete Mandatory Strict Test in Exam Tab →")
                        }
                    }
                    subjectTracks.forEach { track ->
                        Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).background(Color(0xFF0F172A)).padding(10.dp)) {
                            Text(track.subjectName, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                            Text("Foundation: ${track.foundationPercent}% • Advanced Unlocked: ${if (track.isAdvancedUnlocked) "YES ✓" else "LOCKED"}", color = Color(0xFF4ADE80), fontSize = 11.sp)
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
                Card(colors = CardDefaults.cardColors(containerColor = Color(0xFF1E293B)), shape = RoundedCornerShape(16.dp)) {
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

    LazyColumn(
        modifier = modifier.fillMaxSize().padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Card(colors = CardDefaults.cardColors(containerColor = Color(0xFF1E293B)), shape = RoundedCornerShape(16.dp)) {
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
            Card(colors = CardDefaults.cardColors(containerColor = Color(0xFF1E293B)), shape = RoundedCornerShape(16.dp)) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("🏛️ 8 Official Government Portals", fontWeight = FontWeight.Bold, color = Color(0xFFFDE047), fontSize = 15.sp)
                    portals.forEach { p ->
                        Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).background(Color(0xFF0F172A)).padding(10.dp)) {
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
    val mistakes = remember { noteStorage.loadMistakeBookmarks() }

    LazyColumn(
        modifier = modifier.fillMaxSize().padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            FixedScheduleAntiCheatExamCard(
                repo = repo,
                noteStorage = noteStorage,
                onMandatoryTestCompleted = onMandatoryTestCompleted
            )
        }
        item {
            MainsAiExaminerCard(repo = repo)
        }
        item {
            Card(colors = CardDefaults.cardColors(containerColor = Color(0xFF1E293B)), shape = RoundedCornerShape(16.dp)) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("⭐ Repeated Mistake Bookmarks (${mistakes.size})", fontWeight = FontWeight.Bold, color = Color(0xFFFBBF24), fontSize = 15.sp)
                    mistakes.forEach { m ->
                        Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).background(Color(0xFF0F172A)).padding(10.dp)) {
                            Text("${m.topic} • Missed ${m.wrongAttemptsCount}x ${m.errorTag}", color = Color(0xFFFCA5A5), fontWeight = FontWeight.SemiBold, fontSize = 12.sp)
                            Text(m.questionText, color = Color.White, fontSize = 11.sp)
                            Text("Answer: ${m.correctAnswer}", color = Color(0xFF4ADE80), fontSize = 11.sp)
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
        item {
            Text("🎯 Parallel Backup Exams Strategy", color = Color(0xFF38BDF8), fontWeight = FontWeight.Bold, fontSize = 16.sp)
        }
        item {
            ParallelBackupExamsSection()
        }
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
            Card(colors = CardDefaults.cardColors(containerColor = Color(0xFF1E293B)), shape = RoundedCornerShape(16.dp)) {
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
                                "#${idx + 1} ${s.name}",
                                color = if (s.isCurrentUser) Color(0xFF4ADE80) else Color.White,
                                fontWeight = if (s.isCurrentUser) FontWeight.Bold else FontWeight.Normal,
                                fontSize = 13.sp
                            )
                            Text("${s.totalCompositeScore} pts • Int ${s.integrityPoints.toInt()}", color = Color(0xFFCBD5E1), fontSize = 11.sp)
                        }
                    }
                }
            }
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

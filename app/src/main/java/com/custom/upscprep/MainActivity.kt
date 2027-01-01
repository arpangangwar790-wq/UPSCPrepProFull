package com.custom.upscprep

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Assessment
import androidx.compose.material.icons.filled.Book
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material.icons.filled.Leaderboard
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.darkColorScheme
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
import androidx.core.content.ContextCompat
import java.time.LocalDate

class MainActivity : ComponentActivity() {
    private val notificationPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { /* Permission handled gracefully */ }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        DisciplineNotifications.ensureChannel(this)
        DisciplineWorker.schedulePeriodicChecks(this)

        val repo = AppRepository(this)
        AlarmReceiver.scheduleDailyBedtimeAlarm(this, repo.targetBedtimeHour, repo.targetBedtimeMinute)

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS)
                != PackageManager.PERMISSION_GRANTED
            ) {
                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }

        if (repo.blockerEnabled) {
            startService(Intent(this, AppBlockerMonitorService::class.java))
        }

        setContent {
            MaterialTheme(
                colorScheme = darkColorScheme(
                    primary = Color(0xFF38BDF8),
                    background = Color(0xFF0F172A),
                    surface = Color(0xFF1E293B)
                )
            ) {
                UPSCPrepProApp(
                    repo = repo,
                    noteStorage = remember { NoteStorage(this) },
                    onToggleBlockerService = { enabled ->
                        repo.blockerEnabled = enabled
                        val svc = Intent(this, AppBlockerMonitorService::class.java)
                        if (enabled) startService(svc) else stopService(svc)
                    }
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun UPSCPrepProApp(
    repo: AppRepository,
    noteStorage: NoteStorage,
    onToggleBlockerService: (Boolean) -> Unit
) {
    var selectedTab by remember { mutableIntStateOf(0) }
    var learningMode by remember { mutableStateOf(repo.learningMode) }
    var metricsList by remember { mutableStateOf(repo.loadAllMetrics()) }
    var subjectTracks by remember { mutableStateOf(repo.loadSubjectTracks()) }
    var mandatoryFixedTestDone by remember {
        mutableStateOf(repo.mandatoryFixedTestDoneDate == LocalDate.now().toString())
    }

    val tabItems = listOf(
        Pair("Home", Icons.Default.Assessment),
        Pair("Study", Icons.Default.Book),
        Pair("Notes", Icons.Default.EditNote),
        Pair("Exam", Icons.Default.Timer),
        Pair("Plan", Icons.Default.CheckCircle),
        Pair("AI", Icons.Default.Leaderboard)
    )

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        "UPSC Prep Pro • 🔥 ${repo.streakDays}d",
                        fontWeight = FontWeight.Bold,
                        fontSize = 18.sp
                    )
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Color(0xFF1E293B),
                    titleContentColor = Color.White
                )
            )
        },
        bottomBar = {
            NavigationBar(containerColor = Color(0xFF1E293B)) {
                tabItems.forEachIndexed { index, (label, icon) ->
                    NavigationBarItem(
                        selected = selectedTab == index,
                        onClick = { selectedTab = index },
                        icon = { Icon(icon, contentDescription = label) },
                        label = { Text(label, fontSize = 10.sp) }
                    )
                }
            }
        }
    ) { padding ->
        when (selectedTab) {
            0 -> DashboardTab(
                modifier = Modifier.padding(padding),
                repo = repo,
                learningMode = learningMode,
                onModeChange = {
                    learningMode = it
                    repo.learningMode = it
                },
                metricsList = metricsList,
                subjectTracks = subjectTracks,
                onSaveToday = { record ->
                    repo.saveDailyMetric(record)
                    metricsList = repo.loadAllMetrics()
                },
                onToggleBlockerService = onToggleBlockerService
            )
            1 -> IntegratedStudyTab(
                modifier = Modifier.padding(padding),
                repo = repo,
                learningMode = learningMode,
                subjectTracks = subjectTracks,
                mandatoryFixedTestDone = mandatoryFixedTestDone,
                onJumpToTest = { selectedTab = 3 },
                onJumpToNotes = { selectedTab = 2 }
            )
            2 -> DigitalNotesAndMistakesTab(
                modifier = Modifier.padding(padding),
                noteStorage = noteStorage
            )
            3 -> ExamAndMainsTab(
                modifier = Modifier.padding(padding),
                repo = repo,
                onMandatoryTestCompleted = { mandatoryFixedTestDone = true }
            )
            4 -> ManualAndRebalancerTab(
                modifier = Modifier.padding(padding),
                repo = repo,
                subjectTracks = subjectTracks,
                onTracksUpdated = { subjectTracks = it }
            )
            5 -> CommunityToolsAndBackupTab(
                modifier = Modifier.padding(padding),
                repo = repo,
                metricsList = metricsList,
                subjectTracks = subjectTracks
            )
        }
    }
}

@Composable
fun DashboardTab(
    modifier: Modifier = Modifier,
    repo: AppRepository,
    learningMode: LearningMode,
    onModeChange: (LearningMode) -> Unit,
    metricsList: List<DailyMetricRecord>,
    subjectTracks: List<SubjectTrack>,
    onSaveToday: (DailyMetricRecord) -> Unit,
    onToggleBlockerService: (Boolean) -> Unit
) {
    var studyPercentText by remember { mutableStateOf("75") }
    var sleepHoursText by remember { mutableStateOf("7.0") }
    var distractionText by remember { mutableStateOf("10") }
    var tasksCountText by remember { mutableStateOf("3") }
    var sunlightDone by remember { mutableStateOf(true) }
    var exerciseDone by remember { mutableStateOf(true) }
    var bathDone by remember { mutableStateOf(true) }
    var blockerOn by remember { mutableStateOf(repo.blockerEnabled) }
    var savedMessage by remember { mutableStateOf("") }

    val masteredChapters = subjectTracks.sumOf { it.masteredChapters }
    val totalChapters = subjectTracks.sumOf { it.totalChapters }.coerceAtLeast(1)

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
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        "Aspirant Snapshot",
                        color = Color(0xFF38BDF8),
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp
                    )
                    Text(
                        "Streak: ${repo.streakDays} days • Integrity: ${repo.integrityPoints.toInt()}/100",
                        color = Color(0xFFFBBF24),
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 13.sp
                    )
                    Text(
                        "Syllabus Mastery: $masteredChapters / $totalChapters chapters • Logs: ${metricsList.size} days",
                        color = Color(0xFFCBD5E1),
                        fontSize = 12.sp
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        LearningMode.entries.forEach { mode ->
                            FilterChip(
                                selected = learningMode == mode,
                                onClick = { onModeChange(mode) },
                                label = { Text(mode.title, fontSize = 11.sp) }
                            )
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Focus App Blocker Monitor", color = Color.White, fontSize = 13.sp)
                        Switch(
                            checked = blockerOn,
                            onCheckedChange = {
                                blockerOn = it
                                onToggleBlockerService(it)
                            }
                        )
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
                        "Today's Discipline Log (${LocalDate.now()})",
                        color = Color(0xFF4ADE80),
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp
                    )
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = studyPercentText,
                            onValueChange = { studyPercentText = it },
                            label = { Text("Study %") },
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = sleepHoursText,
                            onValueChange = { sleepHoursText = it },
                            label = { Text("Sleep (h)") },
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = distractionText,
                            onValueChange = { distractionText = it },
                            label = { Text("Distract %") },
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = tasksCountText,
                            onValueChange = { tasksCountText = it },
                            label = { Text("Tasks / 4") },
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(checked = sunlightDone, onCheckedChange = { sunlightDone = it })
                        Text("Sunlight", color = Color.White, fontSize = 12.sp)
                        Checkbox(checked = exerciseDone, onCheckedChange = { exerciseDone = it })
                        Text("Exercise", color = Color.White, fontSize = 12.sp)
                        Checkbox(checked = bathDone, onCheckedChange = { bathDone = it })
                        Text("Cold Bath", color = Color.White, fontSize = 12.sp)
                    }
                    Button(
                        onClick = {
                            val record = DailyMetricRecord(
                                dateIso = LocalDate.now().toString(),
                                studyPercent = studyPercentText.toFloatOrNull()?.coerceIn(0f, 100f) ?: 0f,
                                sleepHours = sleepHoursText.toFloatOrNull()?.coerceIn(0f, 16f) ?: 7f,
                                distractionPercent = distractionText.toFloatOrNull()?.coerceIn(0f, 100f) ?: 10f,
                                tasksCompletedCount = tasksCountText.toIntOrNull()?.coerceIn(0, 4) ?: 0,
                                sunlightDone = sunlightDone,
                                exerciseDone = exerciseDone,
                                bathDone = bathDone
                            )
                            onSaveToday(record)
                            savedMessage = "Saved today's log! Integrity: ${repo.integrityPoints.toInt()}/100."
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Save Today's Log")
                    }
                    if (savedMessage.isNotBlank()) {
                        Text(savedMessage, color = Color(0xFF4ADE80), fontSize = 11.sp)
                    }
                }
            }
        }
    }
}

@Composable
fun IntegratedStudyTab(
    modifier: Modifier = Modifier,
    repo: AppRepository,
    learningMode: LearningMode,
    subjectTracks: List<SubjectTrack>,
    mandatoryFixedTestDone: Boolean,
    onJumpToTest: () -> Unit,
    onJumpToNotes: () -> Unit
) {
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
                        "Daily Study Hub (${learningMode.title})",
                        color = Color(0xFF38BDF8),
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp
                    )
                    Text(
                        if (mandatoryFixedTestDone) {
                            "✓ Mandatory daily strict test completed for ${LocalDate.now()}."
                        } else {
                            "⚠ Mandatory daily strict test is still pending."
                        },
                        color = if (mandatoryFixedTestDone) Color(0xFF4ADE80) else Color(0xFFFBBF24),
                        fontSize = 13.sp
                    )
                    Text(
                        "Bedtime target: ${repo.targetBedtimeHour}:${repo.targetBedtimeMinute.toString().padStart(2, '0')} • Keep sleep in 5.75h–8.25h.",
                        color = Color(0xFFCBD5E1),
                        fontSize = 12.sp
                    )
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(onClick = onJumpToTest, modifier = Modifier.weight(1f)) {
                            Text("Go to Exam")
                        }
                        OutlinedButton(onClick = onJumpToNotes, modifier = Modifier.weight(1f)) {
                            Text("Open Notes")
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
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        "Active Subject Priorities",
                        color = Color(0xFFFBBF24),
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp
                    )
                    subjectTracks.forEach { track ->
                        val pct = if (track.totalChapters > 0) (track.masteredChapters * 100) / track.totalChapters else 0
                        Text(
                            "• ${track.name}: $pct% mastered (${track.masteredChapters}/${track.totalChapters})",
                            color = Color(0xFFE2E8F0),
                            fontSize = 12.sp
                        )
                    }
                }
            }
        }
    }
}

package com.custom.upscprep

import android.Manifest
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.speech.tts.TextToSpeech
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.LocalTime
import java.time.YearMonth
import java.util.Locale

class MainActivity : ComponentActivity(), TextToSpeech.OnInitListener {
    private var tts: TextToSpeech? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        tts = TextToSpeech(this, this)
        DisciplineWorker.schedulePeriodicChecks(this)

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
                onJumpToTest = { selectedTab = 3 },

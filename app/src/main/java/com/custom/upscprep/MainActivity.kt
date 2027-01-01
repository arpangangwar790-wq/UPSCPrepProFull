package com.custom.upscprep

import android.os.Bundle
import android.speech.tts.TextToSpeech
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.util.Locale

class MainActivity : ComponentActivity(), TextToSpeech.OnInitListener {
    private var tts: TextToSpeech? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        tts = TextToSpeech(this, this)
        DisciplineWorker.schedulePeriodicChecks(this)

        setContent {
            MaterialTheme(
                colorScheme = WorkspaceLightColorScheme,
                typography = WorkspaceTypography
            ) {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = WorkspaceBg
                ) {
                    UpscMasterAppShell(
                        onSpeak = { text ->
                            tts?.speak(text, TextToSpeech.QUEUE_FLUSH, null, "briefing_tts")
                        }
                    )
                }
            }
        }
    }

    override fun onInit(status: Int) {
        if (status == TextToSpeech.SUCCESS) {
            tts?.language = Locale("en", "IN")
        }
    }

    override fun onDestroy() {
        tts?.stop()
        tts?.shutdown()
        super.onDestroy()
    }
}

private data class NextTopicItem(
    val id: Int,
    val title: String,
    val subject: String,
    val status: String = "Not started"
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun UpscMasterAppShell(onSpeak: (String) -> Unit) {
    val context = LocalContext.current
    val repo = remember { AppRepository(context) }
    val noteStorage = remember { NotesAndMistakeStorage(context) }
    val metricsList = remember { repo.loadAllMetrics() }
    val drawerState = rememberDrawerState(DrawerValue.Closed)
    val scope = rememberCoroutineScope()

    var currentTab by remember { mutableStateOf(WorkspaceTab.DASHBOARD) }
    var showProfileTab by remember { mutableStateOf(false) }

    val readArticleIds = remember { mutableStateListOf<String>() }
    var focusMinutesToday by remember { mutableIntStateOf(45) }
    var streakDays by remember { mutableIntStateOf(repo.streakDays.coerceAtLeast(0)) }

    val nextTopics = remember {
        mutableStateListOf(
            NextTopicItem(1, "The Montagu-Chelmsford Reforms and Repression", "Modern History"),
            NextTopicItem(2, "Solid Waste Management and Town Planning in Hills", "Environment"),
            NextTopicItem(3, "Pollutants and their Classifications", "Environment"),
            NextTopicItem(4, "Aquatic Organisms & Wetland Food Webs", "Geography")
        )
    }
    val requestedSubjects = remember { mutableStateListOf<String>() }

    val navigateTo: (WorkspaceTab) -> Unit = { tab ->
        showProfileTab = false
        currentTab = tab
        scope.launch { drawerState.close() }
    }

    val integrityScore = repo.integrityPoints.toInt()

    ModalNavigationDrawer(
        drawerState = drawerState,
        drawerContent = {
            ModalDrawerSheet(
                drawerContainerColor = WorkspaceCard,
                modifier = Modifier.width(292.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 14.dp, vertical = 16.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.padding(horizontal = 6.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(WorkspacePrimary),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                "U",
                                color = Color.White,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 18.sp
                            )
                        }
                        Column {
                            Text("UPSC Prep Pro", style = WorkspaceTypography.titleMedium)
                            Spacer(Modifier.height(2.dp))
                            WorkspacePillBadge(
                                text = "Free Plan · CSE 2030",
                                textColor = WorkspaceMuted,
                                bgColor = WorkspaceDivider
                            )
                        }
                    }

                    Spacer(Modifier.height(14.dp))
                    HorizontalDivider(color = WorkspaceDivider)
                    Spacer(Modifier.height(10.dp))

                    LazyColumn(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        item {
                            Text(
                                text = "WORKSPACE",
                                style = WorkspaceTypography.labelMedium,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                            )
                        }
                        WorkspaceTab.entries
                            .filter { it.group == "WORKSPACE" }
                            .forEach { tab ->
                                item(key = tab.name) {
                                    DrawerNavRow(
                                        tab = tab,
                                        selected = !showProfileTab && currentTab == tab,
                                        onClick = { navigateTo(tab) }
                                    )
                                }
                            }

                        item {
                            Spacer(Modifier.height(10.dp))
                            HorizontalDivider(color = WorkspaceDivider)
                            Text(
                                text = "PLANNING & ANALYTICS",
                                style = WorkspaceTypography.labelMedium,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
                            )
                        }
                        WorkspaceTab.entries
                            .filter { it.group == "PLANNING & ANALYTICS" }
                            .forEach { tab ->
                                item(key = tab.name) {
                                    DrawerNavRow(
                                        tab = tab,
                                        selected = !showProfileTab && currentTab == tab,
                                        onClick = { navigateTo(tab) }
                                    )
                                }
                            }
                    }

                    HorizontalDivider(color = WorkspaceDivider)
                    Spacer(Modifier.height(10.dp))

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .clickable {
                                readArticleIds.clear()
                                focusMinutesToday = 0
                                streakDays = 0
                                repo.streakDays = 0
                                scope.launch { drawerState.close() }
                            }
                            .padding(vertical = 8.dp, horizontal = 10.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            Icons.Outlined.Delete,
                            contentDescription = null,
                            tint = WorkspaceMuted,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text("Reset local progress", color = WorkspaceMuted, fontSize = 13.sp)
                    }

                    Spacer(Modifier.height(6.dp))
                    Button(
                        onClick = { navigateTo(WorkspaceTab.FOCUS_GROVE) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(44.dp),
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = WorkspacePrimary)
                    ) {
                        Text("Start Focus Session", fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }
    ) {
        Scaffold(
            containerColor = WorkspaceBg,
            topBar = {
                Surface(color = WorkspaceCard) {
                    Column {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 8.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                IconButton(onClick = { scope.launch { drawerState.open() } }) {
                                    Icon(
                                        Icons.Default.Menu,
                                        contentDescription = "Open Menu",
                                        tint = WorkspaceInk
                                    )
                                }
                                Text(
                                    text = if (showProfileTab) "Profile" else if (currentTab == WorkspaceTab.DASHBOARD) "UPSC Prep Pro" else currentTab.label,
                                    style = WorkspaceTypography.titleLarge
                                )
                            }
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                modifier = Modifier.padding(end = 6.dp)
                            ) {
                                IconButton(onClick = { navigateTo(WorkspaceTab.GLOBAL_SEARCH) }) {
                                    Icon(
                                        Icons.Outlined.Search,
                                        contentDescription = "Global Search",
                                        tint = WorkspaceMuted
                                    )
                                }
                            }
                        }
                        HorizontalDivider(color = WorkspaceBorder)
                    }
                }
            },
            bottomBar = {
                Surface(color = WorkspaceCard) {
                    Column {
                        HorizontalDivider(color = WorkspaceBorder)
                        NavigationBar(
                            containerColor = WorkspaceCard,
                            tonalElevation = 0.dp,
                            modifier = Modifier.height(64.dp)
                        ) {
                            val isDash = !showProfileTab && currentTab == WorkspaceTab.DASHBOARD
                            val isStudy = !showProfileTab && currentTab == WorkspaceTab.STUDY_MATERIALS
                            val isMap = !showProfileTab && currentTab == WorkspaceTab.INTERACTIVE_MAP

                            NavigationBarItem(
                                selected = isDash,
                                onClick = { navigateTo(WorkspaceTab.DASHBOARD) },
                                icon = { Icon(Icons.Outlined.Home, contentDescription = "Dashboard", modifier = Modifier.size(22.dp)) },
                                label = { Text("Dashboard", fontSize = 11.sp) },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = WorkspacePrimary,
                                    selectedTextColor = WorkspacePrimary,
                                    indicatorColor = Color.Transparent,
                                    unselectedIconColor = WorkspaceMuted,
                                    unselectedTextColor = WorkspaceMuted
                                )
                            )
                            NavigationBarItem(
                                selected = isStudy,
                                onClick = { navigateTo(WorkspaceTab.STUDY_MATERIALS) },
                                icon = { Icon(Icons.Outlined.MenuBook, contentDescription = "Study", modifier = Modifier.size(22.dp)) },
                                label = { Text("Study", fontSize = 11.sp) },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = WorkspacePrimary,
                                    selectedTextColor = WorkspacePrimary,
                                    indicatorColor = Color.Transparent,
                                    unselectedIconColor = WorkspaceMuted,
                                    unselectedTextColor = WorkspaceMuted
                                )
                            )
                            NavigationBarItem(
                                selected = isMap,
                                onClick = { navigateTo(WorkspaceTab.INTERACTIVE_MAP) },
                                icon = { Icon(Icons.Outlined.LocationOn, contentDescription = "Map", modifier = Modifier.size(22.dp)) },
                                label = { Text("Map", fontSize = 11.sp) },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = WorkspacePrimary,
                                    selectedTextColor = WorkspacePrimary,
                                    indicatorColor = Color.Transparent,
                                    unselectedIconColor = WorkspaceMuted,
                                    unselectedTextColor = WorkspaceMuted
                                )
                            )
                            NavigationBarItem(
                                selected = showProfileTab,
                                onClick = {
                                    showProfileTab = true
                                    scope.launch { drawerState.close() }
                                },
                                icon = { Icon(Icons.Outlined.Person, contentDescription = "Profile", modifier = Modifier.size(22.dp)) },
                                label = { Text("Profile", fontSize = 11.sp) },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = WorkspacePrimary,
                                    selectedTextColor = WorkspacePrimary,
                                    indicatorColor = Color.Transparent,
                                    unselectedIconColor = WorkspaceMuted,
                                    unselectedTextColor = WorkspaceMuted
                                )
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (showProfileTab) {
                    ProfileWorkspaceScreen(
                        integrityScore = integrityScore,
                        streakDays = streakDays,
                        focusMinutesToday = focusMinutesToday,
                        readCount = readArticleIds.size,
                        onNavigate = navigateTo
                    )
                } else {
                    when (currentTab) {
                        WorkspaceTab.DASHBOARD -> EnhancedUpsciasDashboard(
                            readCount = readArticleIds.size,
                            focusMinutesToday = focusMinutesToday,
                            streakDays = streakDays,
                            integrityScore = integrityScore,
                            nextTopics = nextTopics,
                            requestedSubjects = requestedSubjects,
                            onCycleTopicStatus = { idx ->
                                val item = nextTopics[idx]
                                val nextStatus = when (item.status) {
                                    "Not started" -> "In progress"
                                    "In progress" -> "Completed"
                                    else -> "Not started"
                                }
                                nextTopics[idx] = item.copy(status = nextStatus)
                            },
                            onAddRequest = { subj ->
                                if (subj.isNotBlank() && !requestedSubjects.contains(subj.trim())) {
                                    requestedSubjects.add(0, subj.trim())
                                }
                            },
                            onNavigate = navigateTo
                        )

                        WorkspaceTab.STUDY_MATERIALS -> LazyColumn(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(WorkspaceBg),
                            contentPadding = PaddingValues(16.dp),
                            verticalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            item { PolityExplorerCard() }
                            item { ManualBookCombinationCard(repo = repo, learningMode = repo.learningMode) }
                        }

                        WorkspaceTab.QUIZ_PRACTICE -> LazyColumn(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(WorkspaceBg),
                            contentPadding = PaddingValues(16.dp),
                            verticalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            item {
                                FixedScheduleAntiCheatExamCard(
                                    repo = repo,
                                    noteStorage = noteStorage,
                                    onMandatoryTestCompleted = { }
                                )
                            }
                            item { MainsAiExaminerCard(repo = repo) }
                        }

                        WorkspaceTab.GLOBAL_SEARCH -> GlobalSearchScreen(onNavigate = navigateTo)

                        WorkspaceTab.CURRENT_AFFAIRS -> CurrentAffairsScreen(
                            readArticleIds = readArticleIds.toSet(),
                            onToggleRead = { id ->
                                if (readArticleIds.contains(id)) readArticleIds.remove(id)
                                else readArticleIds.add(id)
                            },
                            onNavigate = navigateTo
                        )

                        WorkspaceTab.INTERACTIVE_MAP -> InteractiveAtlasScreen(onNavigate = navigateTo)

                        WorkspaceTab.TIMELINES -> TimelinesScreen()

                        WorkspaceTab.MY_NOTES -> LazyColumn(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(WorkspaceBg),
                            contentPadding = PaddingValues(16.dp),
                            verticalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            item {
                                MultimodalNoteCreatorCard(
                                    currentTopic = "General Studies",
                                    storage = noteStorage,
                                    onNoteSaved = { }
                                )
                            }
                            item { PostStudyRecallPhotoCard(repo = repo) }
                        }

                        WorkspaceTab.FLASHCARDS -> FlashcardsScreen()

                        WorkspaceTab.FOCUS_GROVE -> FocusGroveScreen(
                            focusMinutesToday = focusMinutesToday,
                            onCompleteSession = { mins, _ ->
                                focusMinutesToday += mins
                                if (streakDays == 0) {
                                    streakDays = 1
                                    repo.streakDays = 1
                                }
                            }
                        )

                        WorkspaceTab.ANALYTICS_GRAPHS -> LazyColumn(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(WorkspaceBg),
                            contentPadding = PaddingValues(16.dp),
                            verticalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            item { AnalyticsAndGuardrailsCard(repo = repo, metricsList = metricsList) }
                            item { CrossMarkedCalendarAndLifeCard(repo = repo, metricsList = metricsList) }
                        }

                        WorkspaceTab.SCHEDULE_BACKUP -> LazyColumn(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(WorkspaceBg),
                            contentPadding = PaddingValues(16.dp),
                            verticalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            item { DynamicScheduleRebalancerCard(repo = repo, subjectTracks = emptyList()) }
                            item { ParallelBackupExamsSection() }
                            item { BookOfExamsToolsSection() }
                        }

                        WorkspaceTab.RANKS_AI -> LazyColumn(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(WorkspaceBg),
                            contentPadding = PaddingValues(16.dp),
                            verticalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            item {
                                WorkspaceCardBox {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column {
                                            Text("INTEGRITY SCORE", style = WorkspaceTypography.labelMedium)
                                            Text("$integrityScore / 100", style = WorkspaceTypography.headlineMedium)
                                        }
                                        WorkspacePillBadge(
                                            text = if (integrityScore >= 80) "Mocks Unlocked" else "Recovery Required",
                                            textColor = if (integrityScore >= 80) WorkspaceEmerald else WorkspaceRose,
                                            bgColor = if (integrityScore >= 80) WorkspaceEmeraldTint else WorkspaceRoseTint
                                        )
                                    }
                                }
                            }
                            item {
                                AiReportAndAnalysisCard(
                                    focusMinutesToday = focusMinutesToday,
                                    streakDays = streakDays,
                                    readArticlesCount = readArticleIds.size,
                                    integrityScore = integrityScore,
                                    onSpeak = onSpeak
                                )
                            }
                            item {
                                WeeklyAuditAndSelfHelpBotSection(
                                    repo = repo,
                                    metricsList = metricsList,
                                    chapters = emptyList(),
                                    noteStorage = noteStorage
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun EnhancedUpsciasDashboard(
    readCount: Int,
    focusMinutesToday: Int,
    streakDays: Int,
    integrityScore: Int,
    nextTopics: List<NextTopicItem>,
    requestedSubjects: List<String>,
    onCycleTopicStatus: (Int) -> Unit,
    onAddRequest: (String) -> Unit,
    onNavigate: (WorkspaceTab) -> Unit
) {
    val hour = remember { LocalTime.now().hour }
    val greeting = when {
        hour < 12 -> "Good morning"
        hour < 17 -> "Good afternoon"
        else -> "Good evening"
    }
    val todayText = remember { LocalDate.now().format(DateTimeFormatter.ofPattern("EEE, d MMM")) }
    val dayLabels = listOf("M", "T", "W", "T", "F", "S", "S")

    var showRequestDialog by remember { mutableStateOf(false) }
    var showMyRequests by remember { mutableStateOf(false) }
    var requestInput by remember { mutableStateOf("") }

    if (showRequestDialog) {
        AlertDialog(
            onDismissRequest = { showRequestDialog = false },
            title = { Text("Request a UPSC Subject") },
            text = {
                OutlinedTextField(
                    value = requestInput,
                    onValueChange = { requestInput = it },
                    placeholder = { Text("e.g., Ethics Case Studies, Maths Optional") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onAddRequest(requestInput)
                        requestInput = ""
                        showRequestDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = WorkspacePrimary)
                ) { Text("Submit") }
            },
            dismissButton = {
                TextButton(onClick = { showRequestDialog = false }) { Text("Cancel") }
            }
        )
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(WorkspaceBg),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            WorkspaceCardBox {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("$greeting, Aspirant", style = WorkspaceTypography.headlineMedium)
                    WorkspacePillBadge("LIVE", WorkspaceEmerald, WorkspaceEmeraldTint, WorkspaceEmerald)
                }
                Spacer(Modifier.height(4.dp))
                Text("$todayText · $readCount read today · ${focusMinutesToday}m focus", style = WorkspaceTypography.bodyMedium)
                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    dayLabels.forEachIndexed { idx, label ->
                        val active = idx < streakDays.coerceIn(0, 7)
                        Box(
                            modifier = Modifier
                                .size(32.dp)
                                .clip(CircleShape)
                                .background(if (active) WorkspacePrimary else WorkspacePrimaryTint),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = label,
                                color = if (active) Color.White else WorkspacePrimary,
                                fontWeight = FontWeight.Bold,
                                fontSize = 11.sp
                            )
                        }
                    }
                }
            }
        }

        item {
            WorkspaceCardBox {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        Icons.Outlined.ErrorOutline,
                        contentDescription = null,
                        tint = WorkspaceAmber,
                        modifier = Modifier.size(18.dp)
                    )
                    Text("Needs Your Attention", style = WorkspaceTypography.titleMedium)
                }
                Spacer(Modifier.height(10.dp))
                HorizontalDivider(color = WorkspaceDivider)
                Spacer(Modifier.height(18.dp))
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Icon(
                        imageVector = if (integrityScore >= 80) Icons.Outlined.CheckCircle else Icons.Outlined.WarningAmber,
                        contentDescription = null,
                        tint = if (integrityScore >= 80) Color(0xFF94A3B8) else WorkspaceRose,
                        modifier = Modifier.size(38.dp)
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = if (integrityScore >= 80) "You're on track!" else "Integrity recovery needed",
                        style = WorkspaceTypography.titleMedium.copy(color = WorkspaceMuted)
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = if (integrityScore >= 80) "No weak areas detected yet." else "Score dropped to $integrityScore/100 — open Quiz Practice.",
                        style = WorkspaceTypography.bodyMedium
                    )
                }
                Spacer(Modifier.height(10.dp))
            }
        }

        item {
            WorkspaceCardBox {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        Icons.Outlined.AutoAwesome,
                        contentDescription = null,
                        tint = WorkspaceViolet,
                        modifier = Modifier.size(18.dp)
                    )
                    Text("What to Start Next", style = WorkspaceTypography.titleMedium)
                }
                Spacer(Modifier.height(10.dp))
                HorizontalDivider(color = WorkspaceDivider)
                Spacer(Modifier.height(8.dp))

                nextTopics.forEachIndexed { idx, item ->
                    val statusColor = when (item.status) {
                        "Completed" -> WorkspaceEmerald
                        "In progress" -> WorkspacePrimary
                        else -> WorkspaceMuted
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { onCycleTopicStatus(idx) }
                            .padding(vertical = 10.dp, horizontal = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(30.dp)
                                .clip(CircleShape)
                                .background(WorkspaceVioletTint),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = item.id.toString(),
                                color = WorkspaceViolet,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = item.title,
                                style = WorkspaceTypography.bodyLarge.copy(fontWeight = FontWeight.Medium),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = item.status,
                                color = statusColor,
                                fontSize = 12.sp
                            )
                        }
                    }
                }
            }
        }

        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(Color(0xFFEEF2F8))
                    .border(1.dp, Color(0xFFDDE5F0), RoundedCornerShape(16.dp))
                    .padding(16.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.Top,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        Icons.Outlined.AutoAwesome,
                        contentDescription = null,
                        tint = WorkspacePrimary,
                        modifier = Modifier.size(18.dp).padding(top = 2.dp)
                    )
                    Text(
                        text = "Missing a subject? Request it and we prioritise by demand.",
                        style = WorkspaceTypography.bodyLarge.copy(color = WorkspaceInk)
                    )
                }
                Spacer(Modifier.height(12.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Button(
                        onClick = { showRequestDialog = true },
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = WorkspacePrimary),
                        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 10.dp)
                    ) {
                        Text("Request a subject", fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                    }
                    Text(
                        text = "My requests (${requestedSubjects.size})  →",
                        color = WorkspaceInk,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.clickable { showMyRequests = !showMyRequests }
                    )
                }
                if (showMyRequests && requestedSubjects.isNotEmpty()) {
                    Spacer(Modifier.height(10.dp))
                    requestedSubjects.forEach { req ->
                        Text("• $req (queued)", fontSize = 12.sp, color = WorkspaceMuted)
                    }
                }
            }
        }

        item {
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf(
                    WorkspaceTab.CURRENT_AFFAIRS,
                    WorkspaceTab.INTERACTIVE_MAP,
                    WorkspaceTab.TIMELINES,
                    WorkspaceTab.FLASHCARDS,
                    WorkspaceTab.FOCUS_GROVE,
                    WorkspaceTab.ANALYTICS_GRAPHS,
                    WorkspaceTab.RANKS_AI
                ).forEach { tab ->
                    AssistChip(
                        onClick = { onNavigate(tab) },
                        label = { Text(tab.label, fontSize = 12.sp) },
                        leadingIcon = { Icon(tab.icon, contentDescription = null, modifier = Modifier.size(16.dp)) }
                    )
                }
            }
        }
    }
}

@Composable
private fun ProfileWorkspaceScreen(
    integrityScore: Int,
    streakDays: Int,
    focusMinutesToday: Int,
    readCount: Int,
    onNavigate: (WorkspaceTab) -> Unit
) {
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(WorkspaceBg),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            WorkspaceCardBox {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(54.dp)
                            .clip(CircleShape)
                            .background(WorkspacePrimary),
                        contentAlignment = Alignment.Center
                    ) {
                        Text("A", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 22.sp)
                    }
                    Column {
                        Text("UPSC Aspirant", style = WorkspaceTypography.titleLarge)
                        Text("Target: CSE 2030 · Mathematics Optional", style = WorkspaceTypography.bodyMedium)
                        Spacer(Modifier.height(4.dp))
                        WorkspacePillBadge("Free Plan · Active")
                    }
                }
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                ProfileStatBox("Streak", "$streakDays days", WorkspacePrimary, Modifier.weight(1f))
                ProfileStatBox("Focus", "${focusMinutesToday}m", WorkspaceEmerald, Modifier.weight(1f))
                ProfileStatBox("Integrity", "$integrityScore%", WorkspaceAmber, Modifier.weight(1f))
            }
        }

        item {
            WorkspaceCardBox {
                Text("QUICK TOOLS", style = WorkspaceTypography.labelMedium)
                Spacer(Modifier.height(8.dp))
                ProfileActionRow("3 Graphs & Calendar", "Study · Distraction · Sleep", Icons.Default.BarChart) {
                    onNavigate(WorkspaceTab.ANALYTICS_GRAPHS)
                }
                ProfileActionRow("AI Report & Analysis Bot", "Gemini API mentor", Icons.Default.AutoAwesome) {
                    onNavigate(WorkspaceTab.RANKS_AI)
                }
                ProfileActionRow("Schedule & Backup Exams", "BookOfExams tools", Icons.Default.CalendarMonth) {
                    onNavigate(WorkspaceTab.SCHEDULE_BACKUP)
                }
                ProfileActionRow("Current Affairs ($readCount read)", "Daily connected pulse", Icons.Default.Newspaper) {
                    onNavigate(WorkspaceTab.CURRENT_AFFAIRS)
                }
            }
        }
    }
}

@Composable
private fun ProfileStatBox(label: String, value: String, color: Color, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(WorkspaceCard)
            .border(1.dp, WorkspaceBorder, RoundedCornerShape(14.dp))
            .padding(12.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(value, fontWeight = FontWeight.Bold, fontSize = 18.sp, color = color)
        Text(label, fontSize = 11.sp, color = WorkspaceMuted)
    }
}

@Composable
private fun ProfileActionRow(
    title: String,
    subtitle: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(
            modifier = Modifier
                .size(36.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(WorkspacePrimaryTint),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, contentDescription = null, tint = WorkspacePrimary, modifier = Modifier.size(18.dp))
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = WorkspaceTypography.titleMedium)
            Text(subtitle, style = WorkspaceTypography.labelSmall)
        }
        Icon(Icons.Default.ChevronRight, contentDescription = null, tint = WorkspaceSubtle)
    }
}

@Composable
private fun DrawerNavRow(
    tab: WorkspaceTab,
    selected: Boolean,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(if (selected) WorkspacePrimaryTint else Color.Transparent)
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Icon(
            imageVector = tab.icon,
            contentDescription = tab.label,
            tint = if (selected) WorkspacePrimary else WorkspaceMuted,
            modifier = Modifier.size(19.dp)
        )
        Text(
            text = tab.label,
            color = if (selected) WorkspacePrimary else Color(0xFF475569),
            fontSize = 14.sp,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium
        )
    }
}

package com.custom.upscprep

import android.os.Bundle
import android.speech.tts.TextToSpeech
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun UpscMasterAppShell(onSpeak: (String) -> Unit) {
    val context = LocalContext.current
    val repo = remember { AppRepository(context) }
    val drawerState = rememberDrawerState(DrawerValue.Closed)
    val scope = rememberCoroutineScope()

    var currentTab by remember { mutableStateOf(WorkspaceTab.DASHBOARD) }
    val readArticleIds = remember { mutableStateListOf<String>() }
    var focusMinutesToday by remember { mutableIntStateOf(45) }
    var streakDays by remember { mutableIntStateOf(3) }

    val navigateTo: (WorkspaceTab) -> Unit = { tab ->
        currentTab = tab
        scope.launch { drawerState.close() }
    }

    val quickBottomTabs = listOf(
        WorkspaceTab.DASHBOARD to "Home",
        WorkspaceTab.STUDY_MATERIALS to "Materials",
        WorkspaceTab.QUIZ_PRACTICE to "Quiz",
        WorkspaceTab.GLOBAL_SEARCH to "Search",
        WorkspaceTab.FOCUS_GROVE to "Focus"
    )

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
                    // Header brand + Free Plan chip (matches top of 782.png)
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
                                        selected = currentTab == tab,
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
                                        selected = currentTab == tab,
                                        onClick = { navigateTo(tab) }
                                    )
                                }
                            }
                    }

                    HorizontalDivider(color = WorkspaceDivider)
                    Spacer(Modifier.height(10.dp))

                    // Bottom action footer (mirrors 782.png)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .clickable {
                                readArticleIds.clear()
                                focusMinutesToday = 0
                                streakDays = 0
                                scope.launch { drawerState.close() }
                            }
                            .padding(vertical = 8.dp, horizontal = 10.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            Icons.Default.DeleteOutline,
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
                Surface(
                    color = WorkspaceCard,
                    shadowElevation = 0.dp
                ) {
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
                                        contentDescription = "Open Workspace Menu",
                                        tint = WorkspaceInk
                                    )
                                }
                                Text(
                                    text = currentTab.label,
                                    style = WorkspaceTypography.titleLarge
                                )
                            }
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier.padding(end = 6.dp)
                            ) {
                                WorkspacePillBadge(
                                    text = "${streakDays}d streak",
                                    textColor = WorkspaceAmber,
                                    bgColor = WorkspaceAmberTint
                                )
                                IconButton(onClick = { navigateTo(WorkspaceTab.GLOBAL_SEARCH) }) {
                                    Icon(
                                        Icons.Default.Search,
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
                            quickBottomTabs.forEach { (tab, shortLabel) ->
                                val selected = currentTab == tab
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = { currentTab = tab },
                                    icon = {
                                        Icon(
                                            tab.icon,
                                            contentDescription = shortLabel,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    },
                                    label = {
                                        Text(
                                            shortLabel,
                                            fontSize = 10.sp,
                                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal
                                        )
                                    },
                                    colors = NavigationBarItemDefaults.colors(
                                        selectedIconColor = WorkspacePrimary,
                                        selectedTextColor = WorkspacePrimary,
                                        indicatorColor = WorkspacePrimaryTint,
                                        unselectedIconColor = WorkspaceMuted,
                                        unselectedTextColor = WorkspaceMuted
                                    )
                                )
                            }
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
                when (currentTab) {
                    WorkspaceTab.DASHBOARD -> UpsciasDashboardScreen(
                        readArticleIds = readArticleIds.toSet(),
                        focusMinutesToday = focusMinutesToday,
                        streakDays = streakDays,
                        onNavigate = navigateTo,
                        onOpenDeepFocus = { navigateTo(WorkspaceTab.FOCUS_GROVE) }
                    )

                    WorkspaceTab.STUDY_MATERIALS -> LazyColumn(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(WorkspaceBg),
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        item { PolityExplorerCard() }
                        item { ManualBookCombinationCard() }
                    }

                    WorkspaceTab.QUIZ_PRACTICE -> LazyColumn(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(WorkspaceBg),
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        item { PatternLabCard() }
                        item { MainsAiExaminerCard() }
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
                        item { MultimodalNoteCreatorCard(context = context) }
                        item { PostStudyRecallPhotoCard() }
                    }

                    WorkspaceTab.FLASHCARDS -> FlashcardsScreen()

                    WorkspaceTab.FOCUS_GROVE -> FocusGroveScreen(
                        focusMinutesToday = focusMinutesToday,
                        onCompleteSession = { mins, _ ->
                            focusMinutesToday += mins
                            if (streakDays == 0) streakDays = 1
                        }
                    )

                    WorkspaceTab.ANALYTICS_GRAPHS -> LazyColumn(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(WorkspaceBg),
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        item { AnalyticsAndGuardrailsCard() }
                        item { CrossMarkedCalendarAndLifeCard() }
                    }

                    WorkspaceTab.SCHEDULE_BACKUP -> LazyColumn(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(WorkspaceBg),
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        item { DynamicScheduleRebalancerCard() }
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
                                        Text("${repo.getIntegrityPoints()} / 100", style = WorkspaceTypography.headlineMedium)
                                    }
                                    WorkspacePillBadge(
                                        text = if (repo.getIntegrityPoints() >= 80) "Mocks Unlocked" else "Recovery Required",
                                        textColor = if (repo.getIntegrityPoints() >= 80) WorkspaceEmerald else WorkspaceRose,
                                        bgColor = if (repo.getIntegrityPoints() >= 80) WorkspaceEmeraldTint else WorkspaceRoseTint
                                    )
                                }
                            }
                        }
                        item { WeeklyAuditAndSelfHelpBotSection(onSpeak = onSpeak) }
                    }
                }
            }
        }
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

package com.custom.upscprep

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter

// =====================================================================
// UPSCIAS WORKSPACE DESIGN SYSTEM
// =====================================================================

val WorkspaceBg = Color(0xFFF8FAFC)
val WorkspaceCard = Color(0xFFFFFFFF)
val WorkspaceBorder = Color(0xFFE2E8F0)
val WorkspaceDivider = Color(0xFFF1F5F9)
val WorkspacePrimary = Color(0xFF1D4ED8)
val WorkspacePrimaryHover = Color(0xFF1E40AF)
val WorkspacePrimaryTint = Color(0xFFEFF6FF)
val WorkspaceInk = Color(0xFF0F172A)
val WorkspaceMuted = Color(0xFF64748B)
val WorkspaceSubtle = Color(0xFF94A3B8)
val WorkspaceEmerald = Color(0xFF059669)
val WorkspaceEmeraldTint = Color(0xFFECFDF5)
val WorkspaceAmber = Color(0xFFD97706)
val WorkspaceAmberTint = Color(0xFFFFFBEB)
val WorkspaceRose = Color(0xFFDC2626)
val WorkspaceRoseTint = Color(0xFFFEF2F2)
val WorkspaceViolet = Color(0xFF7C3AED)
val WorkspaceVioletTint = Color(0xFFF5F3FF)

val WorkspaceLightColorScheme = lightColorScheme(
    primary = WorkspacePrimary,
    onPrimary = Color.White,
    primaryContainer = WorkspacePrimaryTint,
    onPrimaryContainer = WorkspacePrimaryHover,
    secondary = WorkspaceViolet,
    onSecondary = Color.White,
    background = WorkspaceBg,
    onBackground = WorkspaceInk,
    surface = WorkspaceCard,
    onSurface = WorkspaceInk,
    surfaceVariant = Color(0xFFF1F5F9),
    onSurfaceVariant = WorkspaceMuted,
    outline = WorkspaceBorder,
    error = WorkspaceRose,
    onError = Color.White
)

val WorkspaceTypography = Typography(
    headlineLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 26.sp,
        lineHeight = 32.sp,
        letterSpacing = (-0.5).sp,
        color = WorkspaceInk
    ),
    headlineMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 21.sp,
        lineHeight = 28.sp,
        letterSpacing = (-0.3).sp,
        color = WorkspaceInk
    ),
    titleLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 18.sp,
        lineHeight = 24.sp,
        letterSpacing = (-0.2).sp,
        color = WorkspaceInk
    ),
    titleMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 15.sp,
        lineHeight = 21.sp,
        color = WorkspaceInk
    ),
    bodyLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp,
        lineHeight = 21.sp,
        color = WorkspaceInk
    ),
    bodyMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 13.sp,
        lineHeight = 19.sp,
        color = WorkspaceMuted
    ),
    labelLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 13.sp,
        lineHeight = 18.sp,
        color = WorkspaceInk
    ),
    labelMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 11.sp,
        lineHeight = 14.sp,
        letterSpacing = 0.8.sp,
        color = WorkspaceSubtle
    ),
    labelSmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 10.sp,
        lineHeight = 14.sp,
        letterSpacing = 0.4.sp,
        color = WorkspaceMuted
    )
)

// =====================================================================
// NAVIGATION TABS
// =====================================================================

enum class WorkspaceTab(
    val label: String,
    val icon: ImageVector,
    val group: String
) {
    DASHBOARD("Dashboard", Icons.Default.Dashboard, "WORKSPACE"),
    STUDY_MATERIALS("Study Materials", Icons.Default.MenuBook, "WORKSPACE"),
    QUIZ_PRACTICE("Quiz Practice", Icons.Default.Quiz, "WORKSPACE"),
    GLOBAL_SEARCH("Global Search", Icons.Default.Search, "WORKSPACE"),
    CURRENT_AFFAIRS("Current Affairs", Icons.Default.Newspaper, "WORKSPACE"),
    INTERACTIVE_MAP("Interactive Map", Icons.Default.Map, "WORKSPACE"),
    TIMELINES("Timelines", Icons.Default.Timeline, "WORKSPACE"),
    MY_NOTES("My Notes", Icons.Default.EditNote, "WORKSPACE"),
    FLASHCARDS("Flashcards", Icons.Default.Style, "WORKSPACE"),
    FOCUS_GROVE("Focus Grove", Icons.Default.Park, "WORKSPACE"),

    ANALYTICS_GRAPHS("3 Graphs & Calendar", Icons.Default.BarChart, "PLANNING & ANALYTICS"),
    SCHEDULE_BACKUP("Schedule & Exams", Icons.Default.CalendarMonth, "PLANNING & ANALYTICS"),
    RANKS_AI("Ranks & AI Mentor", Icons.Default.EmojiEvents, "PLANNING & ANALYTICS")
}

// =====================================================================
// DATA MODELS & CURATED UPSC DATA
// =====================================================================

data class CaArticle(
    val id: String,
    val title: String,
    val gsPaper: String,
    val source: String,
    val readMinutes: Int,
    val summary: String,
    val prelimsPoints: List<String>,
    val mainsAngle: String,
    val linkedTab: WorkspaceTab,
    val linkedLabel: String
)

data class TimelineNode(
    val id: String,
    val year: String,
    val era: String,
    val title: String,
    val details: String,
    val examTip: String
)

data class FlashcardItem(
    val id: String,
    val subject: String,
    val question: String,
    val answer: String,
    val mnemonic: String
)

data class PolityArticleItem(
    val article: String,
    val category: String,
    val title: String,
    val summary: String
)

data class FocusSessionRecord(
    val id: String,
    val subject: String,
    val minutes: Int,
    val date: String
)

object UpsciasData {
    val currentAffairs = listOf(
        CaArticle(
            id = "ca1",
            title = "Constitutional Bench Review on Governor Bill Assent (Art. 200)",
            gsPaper = "GS-II",
            source = "The Hindu - Polity",
            readMinutes = 6,
            summary = "Clarifies reasonable timelines for returning or reserving state bills and limits indefinite pocket vetoes in federal governance.",
            prelimsPoints = listOf(
                "Art. 200 lists 4 options: assent, withhold, return (non-money bill), reserve for President.",
                "If returned bill is passed again, Governor must give assent.",
                "Art. 201 governs the President consideration of reserved state bills."
            ),
            mainsAngle = "Federalism balance, Sarkaria and Punchhi Commission recommendations on Governor discretionary role.",
            linkedTab = WorkspaceTab.STUDY_MATERIALS,
            linkedLabel = "Polity: Art. 200 & 201"
        ),
        CaArticle(
            id = "ca2",
            title = "Biosphere Reserves & Climate Corridor Mapping in Eastern Himalayas",
            gsPaper = "GS-III",
            source = "PIB - Environment",
            readMinutes = 5,
            summary = "Strengthening buffer-zone connectivity around Nokrek and Manas to protect migratory wildlife and carbon sinks.",
            prelimsPoints = listOf(
                "UNESCO MAB network includes 12 of India 18 Biosphere Reserves.",
                "Core zone allows strictly non-destructive monitoring; transition zone supports sustainable living.",
                "Manas overlaps a National Park, Tiger Reserve, and Elephant Reserve."
            ),
            mainsAngle = "Integrating tribal livelihoods with biodiversity conservation under the Kunming-Montreal Framework.",
            linkedTab = WorkspaceTab.INTERACTIVE_MAP,
            linkedLabel = "Open on Interactive Map"
        ),
        CaArticle(
            id = "ca3",
            title = "UPI International Expansion & Digital Public Infrastructure Push",
            gsPaper = "GS-III",
            source = "Indian Express - Economy",
            readMinutes = 4,
            summary = "Cross-border QR interoperability lowers remittance costs and strengthens financial diplomacy across Asia and Europe.",
            prelimsPoints = listOf(
                "UPI is operated by NPCI under Payment and Settlement Systems Act, 2007.",
                "LRS and FEMA compliance govern cross-border retail merchant payments.",
                "DPI stack combines Aadhaar, UPI, and DigiLocker."
            ),
            mainsAngle = "Soft power diplomacy, financial inclusion, and cybersecurity resilience for payment rails.",
            linkedTab = WorkspaceTab.FLASHCARDS,
            linkedLabel = "Drill Economy Flashcards"
        ),
        CaArticle(
            id = "ca4",
            title = "106th Amendment & Women Reservation Rollout Timeline",
            gsPaper = "GS-II",
            source = "PRS India - Governance",
            readMinutes = 5,
            summary = "Examines how delimitation and census synchronization govern the 33% reservation for women in Lok Sabha and State Assemblies.",
            prelimsPoints = listOf(
                "Nari Shakti Vandan Adhiniyam (128th Bill -> 106th Amendment Act, 2023).",
                "Sunsets after 15 years unless extended by Parliament.",
                "Also applies inside SC/ST reserved seats."
            ),
            mainsAngle = "Substantive vs. descriptive representation in Indian legislatures.",
            linkedTab = WorkspaceTab.TIMELINES,
            linkedLabel = "View Polity Timeline"
        )
    )

    val timelines = listOf(
        TimelineNode("t1", "1857", "Modern India", "First War of Independence", "Spread across Meerut, Delhi, Kanpur, Lucknow, and Jhansi; ended East India Company rule.", "Led to GOI Act, 1858."),
        TimelineNode("t2", "1885", "Modern India", "Formation of Indian National Congress", "First session in Bombay presided over by W.C. Bonnerjee with 72 delegates.", "Moderate phase (1885-1905)."),
        TimelineNode("t3", "1905", "Modern India", "Partition of Bengal & Swadeshi", "Lord Curzon partitioned Bengal; triggered boycott and national education.", "Annulled in 1911."),
        TimelineNode("t4", "1919", "Modern India", "Rowlatt Act & Montagu-Chelmsford", "Introduced Dyarchy in provinces; Jallianwala Bagh tragedy followed.", "Led to Non-Cooperation (1920)."),
        TimelineNode("t5", "1930", "Modern India", "Dandi March & Civil Disobedience", "240-mile march from Sabarmati to Dandi breaking the salt law.", "Gandhi-Irwin Pact (1931)."),
        TimelineNode("t6", "1942", "Modern India", "Quit India Movement", "Call of Do or Die at Gowalia Tank; spontaneous mass uprising.", "Parallel govts in Satara, Ballia."),
        TimelineNode("t7", "322 BCE", "Ancient & Medieval", "Mauryan Empire Founded", "Chandragupta Maurya overthrew Nandas with Chanakya guidance.", "Edicts decoded by Prinsep (1837)."),
        TimelineNode("t8", "1526", "Ancient & Medieval", "First Battle of Panipat", "Babur defeated Ibrahim Lodi using Tulughma tactics and artillery.", "Founded Mughal rule in India."),
        TimelineNode("t9", "1976", "Polity Amendments", "42nd Amendment Act", "Added Socialist, Secular, Integrity, Fundamental Duties (Art. 51A), and Tribunals.", "Known as Mini-Constitution."),
        TimelineNode("t10", "1978", "Polity Amendments", "44th Amendment Act", "Moved Right to Property to Art. 300A; protected Art. 20 & 21 in Emergency.", "Replaced internal disturbance."),
        TimelineNode("t11", "1992", "Polity Amendments", "73rd & 74th Amendments", "Constitutional status to Panchayati Raj (11th Schedule) & Municipalities (12th).", "Local self-government."),
        TimelineNode("t12", "2016", "Polity Amendments", "101st Amendment (GST)", "Introduced Goods and Services Tax & GST Council under Art. 279A.", "Cooperative federalism."),
        TimelineNode("t13", "2023", "Polity Amendments", "106th Amendment Act", "33% reservation for women in Lok Sabha, State Assemblies & Delhi Assembly.", "Post census & delimitation."),
        TimelineNode("t14", "1991", "Economy Milestones", "LPG Economic Reforms", "Liberalization, Privatization & Globalization under BoP crisis.", "SEBI statutory status (1992)."),
        TimelineNode("t15", "2016", "Economy Milestones", "IBC & Monetary Policy Committee", "Time-bound insolvency resolution and 4% +/- 2% CPI inflation targeting.", "Credit discipline & RBI.")
    )

    val flashcards = listOf(
        FlashcardItem("f1", "Polity", "Which Article allows Parliament to legislate on a State List subject in national interest?", "Article 249 (requires a Rajya Sabha resolution passed by 2/3rd present & voting).", "2-4-9 = Two-thirds RS for National Interest."),
        FlashcardItem("f2", "Polity", "Which Fundamental Rights are NEVER suspended during a National Emergency (Art. 352)?", "Article 20 (conviction protection) and Article 21 (Right to Life & Liberty).", "44th Amendment locked 20 & 21."),
        FlashcardItem("f3", "Polity", "What is the writ of Quo Warranto?", "Literally By what authority or warrant — prevents illegal usurpation of a public office.", "Q = Query the Qualification."),
        FlashcardItem("f4", "History", "Who presided over the 1929 Lahore Session declaring Purna Swaraj?", "Jawaharlal Nehru (Jan 26, 1930 observed as first Independence Day).", "L-N-29 = Lahore, Nehru, 1929."),
        FlashcardItem("f5", "History", "What was the Ilbert Bill Controversy (1883)?", "Proposed allowing senior Indian magistrates to try European British subjects.", "Triggered political mobilization."),
        FlashcardItem("f6", "Geography", "Which rivers flow westwards through rift valleys into the Arabian Sea?", "Narmada, Tapi, and Mahi (Mahi crosses Tropic of Cancer twice!).", "N-T-M flow West."),
        FlashcardItem("f7", "Environment", "How does a Biosphere Reserve differ from a National Park?", "Biosphere Reserves protect entire ecosystems + human transition zones; National Parks focus strictly on wildlife.", "BR = Bigger + Transition Zone."),
        FlashcardItem("f8", "Economy", "What does Repo Rate mean?", "The rate at which commercial banks borrow short-term funds from the RBI against government securities.", "Higher Repo = Tighter money."),
        FlashcardItem("f9", "Economy", "Difference between Nominal GDP and Real GDP?", "Real GDP adjusts for inflation using base-year prices; Nominal GDP uses current market prices.", "Deflator = Nominal / Real x 100.")
    )

    val polityArticles = listOf(
        PolityArticleItem("Art. 14", "Fundamental Rights", "Equality before law", "Equality before law & equal protection of laws within India."),
        PolityArticleItem("Art. 19", "Fundamental Rights", "Six Freedoms", "Speech, assembly, association, movement, residence, profession."),
        PolityArticleItem("Art. 21", "Fundamental Rights", "Life & Personal Liberty", "Fair, just, and reasonable procedure established by law."),
        PolityArticleItem("Art. 32", "Fundamental Rights", "Constitutional Remedies", "Direct Supreme Court writs for enforcing Fundamental Rights."),
        PolityArticleItem("Art. 40", "DPSP", "Village Panchayats", "State shall organize village panchayats as self-government units."),
        PolityArticleItem("Art. 44", "DPSP", "Uniform Civil Code", "State shall endeavor to secure a UCC throughout India."),
        PolityArticleItem("Art. 200", "Federalism", "Assent to State Bills", "Governor options: assent, withhold, return, or reserve."),
        PolityArticleItem("Art. 280", "Constitutional Body", "Finance Commission", "Quasi-judicial body constituted every 5 years."),
        PolityArticleItem("Art. 315", "Constitutional Body", "UPSC & State PSCs", "Recruiting agencies with constitutional independence."),
        PolityArticleItem("Art. 356", "Emergency", "President Rule", "Failure of constitutional machinery; S.R. Bommai review.")
    )
}

// =====================================================================
// SHARED UI ATOMS
// =====================================================================

@Composable
fun WorkspaceCardBox(
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(16.dp),
    content: @Composable ColumnScope.() -> Unit
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(WorkspaceCard)
            .border(1.dp, WorkspaceBorder, RoundedCornerShape(16.dp))
            .padding(contentPadding),
        content = content
    )
}

@Composable
fun WorkspacePillBadge(
    text: String,
    textColor: Color = WorkspacePrimary,
    bgColor: Color = WorkspacePrimaryTint,
    dotColor: Color? = null
) {
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(99.dp))
            .background(bgColor)
            .padding(horizontal = 10.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        if (dotColor != null) {
            Box(
                modifier = Modifier
                    .size(6.dp)
                    .clip(CircleShape)
                    .background(dotColor)
            )
        }
        Text(
            text = text,
            color = textColor,
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1
        )
    }
}

// =====================================================================
// GLOBAL SEARCH SCREEN
// =====================================================================

private data class SearchResultRow(
    val title: String,
    val subtitle: String,
    val category: String,
    val tab: WorkspaceTab
)

@Composable
fun GlobalSearchScreen(onNavigate: (WorkspaceTab) -> Unit) {
    var query by remember { mutableStateOf("") }
    var selectedFilter by remember { mutableStateOf("All") }
    val filters = listOf("All", "Articles", "Atlas", "Timelines", "Polity", "Flashcards")

    val allItems = remember {
        buildList {
            UpsciasData.currentAffairs.forEach {
                add(SearchResultRow(it.title, "${it.gsPaper} - ${it.source}", "Articles", WorkspaceTab.CURRENT_AFFAIRS))
            }
            UpsciasData.timelines.forEach {
                add(SearchResultRow("${it.year} - ${it.title}", "${it.era} - ${it.examTip}", "Timelines", WorkspaceTab.TIMELINES))
            }
            UpsciasData.polityArticles.forEach {
                add(SearchResultRow("${it.article}: ${it.title}", "${it.category} - ${it.summary}", "Polity", WorkspaceTab.STUDY_MATERIALS))
            }
            UpsciasData.flashcards.forEach {
                add(SearchResultRow(it.question, "${it.subject} - ${it.answer}", "Flashcards", WorkspaceTab.FLASHCARDS))
            }
        }
    }

    val results = remember(query, selectedFilter) {
        allItems.filter { row ->
            val matchesCat = selectedFilter == "All" || row.category == selectedFilter
            val q = query.trim().lowercase()
            val matchesQuery = q.isEmpty() ||
                row.title.lowercase().contains(q) ||
                row.subtitle.lowercase().contains(q)
            matchesCat && matchesQuery
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(WorkspaceBg),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                placeholder = { Text("Search articles, timelines, Polity, cards...", color = WorkspaceSubtle) },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = WorkspacePrimary) },
                trailingIcon = {
                    if (query.isNotEmpty()) {
                        IconButton(onClick = { query = "" }) {
                            Icon(Icons.Default.Close, contentDescription = "Clear", tint = WorkspaceMuted)
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = WorkspaceCard,
                    unfocusedContainerColor = WorkspaceCard,
                    focusedBorderColor = WorkspacePrimary,
                    unfocusedBorderColor = WorkspaceBorder
                ),
                modifier = Modifier.fillMaxWidth()
            )
        }
        item {
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                filters.forEach { filter ->
                    FilterChip(
                        selected = selectedFilter == filter,
                        onClick = { selectedFilter = filter },
                        label = { Text(filter, fontSize = 12.sp) }
                    )
                }
            }
        }
        items(results) { row ->
            WorkspaceCardBox(
                modifier = Modifier.clickable { onNavigate(row.tab) },
                contentPadding = PaddingValues(14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    WorkspacePillBadge(text = row.category)
                    Icon(Icons.Default.ChevronRight, contentDescription = null, tint = WorkspaceSubtle)
                }
                Spacer(Modifier.height(6.dp))
                Text(row.title, style = WorkspaceTypography.titleMedium)
                Spacer(Modifier.height(3.dp))
                Text(row.subtitle, style = WorkspaceTypography.bodyMedium, maxLines = 2, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}

// =====================================================================
// CURRENT AFFAIRS SCREEN
// =====================================================================

@Composable
fun CurrentAffairsScreen(
    readArticleIds: Set<String>,
    onToggleRead: (String) -> Unit,
    onNavigate: (WorkspaceTab) -> Unit
) {
    var gsFilter by remember { mutableStateOf("All") }
    val filters = listOf("All", "GS-II", "GS-III")
    val filtered = UpsciasData.currentAffairs.filter { gsFilter == "All" || it.gsPaper == gsFilter }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(WorkspaceBg),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text("Daily Current Affairs", style = WorkspaceTypography.headlineMedium)
                    Text("${readArticleIds.size}/${UpsciasData.currentAffairs.size} marked read", style = WorkspaceTypography.bodyMedium)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    filters.forEach { f ->
                        FilterChip(
                            selected = gsFilter == f,
                            onClick = { gsFilter = f },
                            label = { Text(f, fontSize = 11.sp) }
                        )
                    }
                }
            }
        }
        items(filtered, key = { it.id }) { article ->
            val isRead = readArticleIds.contains(article.id)
            WorkspaceCardBox {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        WorkspacePillBadge(article.gsPaper)
                        WorkspacePillBadge("${article.readMinutes} min", WorkspaceMuted, WorkspaceDivider)
                    }
                    TextButton(onClick = { onToggleRead(article.id) }) {
                        Icon(
                            imageVector = if (isRead) Icons.Default.CheckCircle else Icons.Default.RadioButtonUnchecked,
                            contentDescription = null,
                            tint = if (isRead) WorkspaceEmerald else WorkspaceMuted,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = if (isRead) "Read" else "Mark read",
                            color = if (isRead) WorkspaceEmerald else WorkspacePrimary,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
                Text(article.title, style = WorkspaceTypography.titleMedium)
                Spacer(Modifier.height(4.dp))
                Text(article.summary, style = WorkspaceTypography.bodyMedium)
                Spacer(Modifier.height(8.dp))
                article.prelimsPoints.forEach { pt ->
                    Text("- $pt", style = WorkspaceTypography.bodyLarge.copy(fontSize = 13.sp), modifier = Modifier.padding(vertical = 2.dp))
                }
                Spacer(Modifier.height(8.dp))
                OutlinedButton(
                    onClick = { onNavigate(article.linkedTab) },
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Default.Link, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Connect -> ${article.linkedLabel}", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}

// =====================================================================
// TIMELINES SCREEN
// =====================================================================

@Composable
fun TimelinesScreen() {
    var selectedEra by remember { mutableStateOf("Modern India") }
    val eras = listOf("Modern India", "Ancient & Medieval", "Polity Amendments", "Economy Milestones")
    val nodes = UpsciasData.timelines.filter { it.era == selectedEra }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(WorkspaceBg),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text("Interactive Timelines", style = WorkspaceTypography.headlineMedium)
            Text("Chronological anchors for Prelims and Mains.", style = WorkspaceTypography.bodyMedium)
            Spacer(Modifier.height(8.dp))
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                eras.forEach { era ->
                    FilterChip(
                        selected = selectedEra == era,
                        onClick = { selectedEra = era },
                        label = { Text(era, fontSize = 12.sp) }
                    )
                }
            }
        }
        items(nodes, key = { it.id }) { node ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.width(66.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(WorkspacePrimary)
                            .padding(horizontal = 8.dp, vertical = 5.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(node.year, color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                    }
                    Box(
                        modifier = Modifier
                            .width(2.dp)
                            .height(64.dp)
                            .background(WorkspaceBorder)
                    )
                }
                WorkspaceCardBox(
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(14.dp)
                ) {
                    Text(node.title, style = WorkspaceTypography.titleMedium)
                    Spacer(Modifier.height(4.dp))
                    Text(node.details, style = WorkspaceTypography.bodyMedium)
                    Spacer(Modifier.height(6.dp))
                    WorkspacePillBadge(node.examTip, WorkspaceEmerald, WorkspaceEmeraldTint)
                }
            }
        }
    }
}

// =====================================================================
// FLASHCARDS SCREEN (3D Flip)
// =====================================================================

@Composable
fun FlashcardsScreen() {
    var selectedSubject by remember { mutableStateOf("All") }
    val subjects = listOf("All", "Polity", "History", "Geography", "Environment", "Economy")
    val deck = remember(selectedSubject) {
        UpsciasData.flashcards.filter { selectedSubject == "All" || it.subject == selectedSubject }
    }
    var index by remember(selectedSubject) { mutableIntStateOf(0) }
    var isFlipped by remember(selectedSubject, index) { mutableStateOf(false) }
    val masteredIds = remember { mutableStateListOf<String>() }

    val card = deck.getOrNull(index % deck.size.coerceAtLeast(1))
    val rotation by animateFloatAsState(
        targetValue = if (isFlipped) 180f else 0f,
        animationSpec = tween(durationMillis = 360, easing = FastOutSlowInEasing),
        label = "flashcard_flip"
    )

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(WorkspaceBg),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text("Spaced Repetition Flashcards", style = WorkspaceTypography.headlineMedium)
                    Text("Mastered ${masteredIds.size}/${UpsciasData.flashcards.size} cards", style = WorkspaceTypography.bodyMedium)
                }
                WorkspacePillBadge("${index + 1} / ${deck.size}")
            }
            Spacer(Modifier.height(8.dp))
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                subjects.forEach { subj ->
                    FilterChip(
                        selected = selectedSubject == subj,
                        onClick = { selectedSubject = subj },
                        label = { Text(subj, fontSize = 12.sp) }
                    )
                }
            }
        }
        if (card != null) {
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(240.dp)
                        .graphicsLayer {
                            rotationY = rotation
                            cameraDistance = 12f * density
                        }
                        .clip(RoundedCornerShape(18.dp))
                        .background(if (rotation <= 90f) WorkspaceCard else WorkspacePrimaryTint)
                        .border(1.5.dp, if (rotation <= 90f) WorkspaceBorder else WorkspacePrimary, RoundedCornerShape(18.dp))
                        .clickable { isFlipped = !isFlipped }
                        .padding(22.dp),
                    contentAlignment = Alignment.Center
                ) {
                    if (rotation <= 90f) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            WorkspacePillBadge(card.subject)
                            Spacer(Modifier.height(14.dp))
                            Text(card.question, style = WorkspaceTypography.titleLarge, textAlign = TextAlign.Center)
                            Spacer(Modifier.height(18.dp))
                            Text("Tap card to flip answer", style = WorkspaceTypography.labelSmall)
                        }
                    } else {
                        Column(
                            modifier = Modifier.graphicsLayer { rotationY = 180f },
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            WorkspacePillBadge("ANSWER", WorkspaceEmerald, WorkspaceEmeraldTint)
                            Spacer(Modifier.height(12.dp))
                            Text(card.answer, style = WorkspaceTypography.bodyLarge, textAlign = TextAlign.Center)
                            Spacer(Modifier.height(12.dp))
                            Text("Mnemonic: ${card.mnemonic}", fontSize = 12.sp, color = WorkspacePrimary, fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center)
                        }
                    }
                }
            }
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Button(
                        onClick = {
                            masteredIds.remove(card.id)
                            index = (index + 1) % deck.size
                        },
                        modifier = Modifier.weight(1f).height(46.dp),
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = WorkspaceRose)
                    ) { Text("Again", fontWeight = FontWeight.SemiBold) }
                    Button(
                        onClick = { index = (index + 1) % deck.size },
                        modifier = Modifier.weight(1f).height(46.dp),
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = WorkspaceAmber)
                    ) { Text("Good", fontWeight = FontWeight.SemiBold) }
                    Button(
                        onClick = {
                            if (!masteredIds.contains(card.id)) masteredIds.add(card.id)
                            index = (index + 1) % deck.size
                        },
                        modifier = Modifier.weight(1f).height(46.dp),
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = WorkspaceEmerald)
                    ) { Text("Easy", fontWeight = FontWeight.SemiBold) }
                }
            }
        }
    }
}

// =====================================================================
// FOCUS GROVE SCREEN
// =====================================================================

@Composable
fun FocusGroveScreen(
    focusMinutesToday: Int,
    onCompleteSession: (minutes: Int, subject: String) -> Unit
) {
    val presets = listOf(25, 45, 60, 90)
    val subjects = listOf("Polity", "Maths Opt.", "History", "Economy", "Current Affairs")

    var selectedMinutes by remember { mutableIntStateOf(25) }
    var selectedSubject by remember { mutableStateOf("Polity") }
    var remainingSeconds by remember { mutableIntStateOf(25 * 60) }
    var isRunning by remember { mutableStateOf(false) }
    var sessions by remember {
        mutableStateOf(listOf(FocusSessionRecord("s1", "Polity", 45, LocalDate.now().toString())))
    }

    LaunchedEffect(isRunning, remainingSeconds) {
        if (isRunning && remainingSeconds > 0) {
            delay(1000L)
            remainingSeconds -= 1
        } else if (isRunning && remainingSeconds == 0) {
            isRunning = false
            sessions = listOf(
                FocusSessionRecord("s_${System.currentTimeMillis()}", selectedSubject, selectedMinutes, LocalDate.now().toString())
            ) + sessions
            onCompleteSession(selectedMinutes, selectedSubject)
            remainingSeconds = selectedMinutes * 60
        }
    }

    val progress = 1f - (remainingSeconds.toFloat() / (selectedMinutes * 60f).coerceAtLeast(1f))
    val mins = remainingSeconds / 60
    val secs = remainingSeconds % 60
    val stageName = when {
        progress < 0.25f -> "Seedling"
        progress < 0.55f -> "Sprout"
        progress < 0.85f -> "Sapling"
        else -> "Mighty Banyan"
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(WorkspaceBg),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text("Focus Grove", style = WorkspaceTypography.headlineMedium)
                    Text("Stay focused to grow your tree.", style = WorkspaceTypography.bodyMedium)
                }
                WorkspacePillBadge("${focusMinutesToday}m today", WorkspaceEmerald, WorkspaceEmeraldTint)
            }
        }
        item {
            WorkspaceCardBox {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    WorkspacePillBadge(stageName, WorkspaceEmerald, WorkspaceEmeraldTint)
                    Spacer(Modifier.height(10.dp))
                    Canvas(modifier = Modifier.size(150.dp)) {
                        val cx = size.width / 2f
                        val groundY = size.height * 0.85f
                        drawArc(
                            color = Color(0xFF854D0E),
                            startAngle = 180f,
                            sweepAngle = 180f,
                            useCenter = true,
                            topLeft = Offset(cx - 52.dp.toPx(), groundY - 12.dp.toPx()),
                            size = Size(104.dp.toPx(), 24.dp.toPx())
                        )
                        val trunkHeight = (20f + 64f * progress).dp.toPx()
                        drawLine(
                            color = Color(0xFF78350F),
                            start = Offset(cx, groundY - 6.dp.toPx()),
                            end = Offset(cx, groundY - trunkHeight),
                            strokeWidth = (5f + 5f * progress).dp.toPx(),
                            cap = StrokeCap.Round
                        )
                        val r = (15f + 34f * progress).dp.toPx()
                        drawCircle(Color(0xFF10B981).copy(alpha = 0.88f), radius = r, center = Offset(cx, groundY - trunkHeight))
                    }
                    Text(String.format("%02d:%02d", mins, secs), style = WorkspaceTypography.headlineLarge.copy(fontSize = 38.sp))
                    Text("Subject: $selectedSubject", style = WorkspaceTypography.bodyMedium)
                    Spacer(Modifier.height(12.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        presets.forEach { m ->
                            FilterChip(
                                selected = selectedMinutes == m,
                                onClick = {
                                    if (!isRunning) {
                                        selectedMinutes = m
                                        remainingSeconds = m * 60
                                    }
                                },
                                label = { Text("${m}m", fontSize = 12.sp) }
                            )
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        subjects.forEach { s ->
                            FilterChip(
                                selected = selectedSubject == s,
                                onClick = { if (!isRunning) selectedSubject = s },
                                label = { Text(s, fontSize = 11.sp) }
                            )
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Button(
                            onClick = { isRunning = !isRunning },
                            modifier = Modifier.weight(1f).height(46.dp),
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = if (isRunning) WorkspaceAmber else WorkspacePrimary)
                        ) {
                            Icon(if (isRunning) Icons.Default.Pause else Icons.Default.PlayArrow, contentDescription = null)
                            Spacer(Modifier.width(6.dp))
                            Text(if (isRunning) "Pause" else "Start Focus", fontWeight = FontWeight.SemiBold)
                        }
                        OutlinedButton(
                            onClick = {
                                isRunning = false
                                remainingSeconds = selectedMinutes * 60
                            },
                            modifier = Modifier.height(46.dp),
                            shape = RoundedCornerShape(10.dp)
                        ) { Text("Reset") }
                    }
                }
            }
        }
        items(sessions, key = { it.id }) { rec ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(WorkspaceCard)
                    .border(1.dp, WorkspaceBorder, RoundedCornerShape(12.dp))
                    .padding(14.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(rec.subject, style = WorkspaceTypography.titleMedium)
                    Text(rec.date, style = WorkspaceTypography.labelSmall)
                }
                WorkspacePillBadge("${rec.minutes} min", WorkspaceEmerald, WorkspaceEmeraldTint)
            }
        }
    }
}

// =====================================================================
// POLITY EXPLORER CARD
// =====================================================================

@Composable
fun PolityExplorerCard() {
    var filter by remember { mutableStateOf("All") }
    val cats = listOf("All", "Fundamental Rights", "DPSP", "Federalism", "Constitutional Body", "Emergency")
    val list = UpsciasData.polityArticles.filter { filter == "All" || it.category == filter }

    WorkspaceCardBox {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text("POLITY EXPLORER", style = WorkspaceTypography.labelMedium)
                Text("Key Constitutional Articles", style = WorkspaceTypography.titleMedium)
            }
            WorkspacePillBadge("${list.size} Articles")
        }
        Spacer(Modifier.height(8.dp))
        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            cats.forEach { c ->
                FilterChip(
                    selected = filter == c,
                    onClick = { filter = c },
                    label = { Text(c, fontSize = 11.sp) }
                )
            }
        }
        Spacer(Modifier.height(8.dp))
        list.forEach { item ->
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 5.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(WorkspaceBg)
                    .border(1.dp, WorkspaceBorder, RoundedCornerShape(10.dp))
                    .padding(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(item.article, color = WorkspacePrimary, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                    Text(item.category, color = WorkspaceMuted, fontSize = 11.sp)
                }
                Text(item.title, style = WorkspaceTypography.titleMedium.copy(fontSize = 14.sp))
                Text(item.summary, style = WorkspaceTypography.bodyMedium.copy(fontSize = 12.sp))
            }
        }
    }
}

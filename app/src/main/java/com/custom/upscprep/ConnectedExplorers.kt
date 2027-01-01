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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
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
// UPSCIAS WORKSPACE DESIGN SYSTEM (Matched to Screenshot 782.png)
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
// NAVIGATION TABS (All 10 WORKSPACE tabs + 3 MHTML/BookOfExams sections)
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
// CURATED CONNECTED LEARNING DATA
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

data class MapPinItem(
    val id: String,
    val name: String,
    val category: String,
    val state: String,
    val area: String,
    val normX: Float, // 0f..1f within India canvas
    val normY: Float, // 0f..1f within India canvas
    val keyFact: String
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
    val completed: Boolean,
    val date: String
)

object UpsciasData {
    val currentAffairs = listOf(
        CaArticle(
            id = "ca1",
            title = "Constitutional Bench Review on Governor's Bill Assent under Art. 200",
            gsPaper = "GS-II",
            source = "The Hindu · Polity",
            readMinutes = 6,
            summary = "Clarifies reasonable timelines for returning or reserving state bills and limits indefinite pocket vetoes in federal governance.",
            prelimsPoints = listOf(
                "Art. 200 lists 4 options: assent, withhold, return (non-money bill), reserve for President.",
                "If returned bill is passed again, Governor must give assent.",
                "Art. 201 governs the President's consideration of reserved state bills."
            ),
            mainsAngle = "Federalism balance, Sarkaria & Punchhi Commission recommendations on Governor's discretionary role.",
            linkedTab = WorkspaceTab.STUDY_MATERIALS,
            linkedLabel = "Polity: Art. 200 & 201"
        ),
        CaArticle(
            id = "ca2",
            title = "Biosphere Reserves & Climate Corridor Mapping in Eastern Himalayas",
            gsPaper = "GS-III",
            source = "PIB · Environment",
            readMinutes = 5,
            summary = "Strengthening buffer-zone connectivity around Nokrek and Manas to protect migratory wildlife and carbon sinks.",
            prelimsPoints = listOf(
                "UNESCO MAB network includes 12 of India's 18 Biosphere Reserves.",
                "Core zone allows strictly non-destructive monitoring; transition zone supports sustainable living.",
                "Manas overlaps a National Park, Tiger Reserve, and Elephant Reserve."
            ),
            mainsAngle = "Integrating tribal livelihoods with biodiversity conservation under the Kunming-Montreal Framework.",
            linkedTab = WorkspaceTab.INTERACTIVE_MAP,
            linkedLabel = "Open on Interactive Map"
        ),
        CaArticle(
            id = "ca3",
            title = "UPI International Expansion & Digital Public Infrastructure (DPI) Push",
            gsPaper = "GS-III",
            source = "Indian Express · Economy",
            readMinutes = 4,
            summary = "Cross-border QR interoperability lowers remittance costs and strengthens India's financial diplomacy across Asia and Europe.",
            prelimsPoints = listOf(
                "UPI is operated by NPCI, set up by RBI and IBA under Payment & Settlement Systems Act, 2007.",
                "LRS and FEMA compliance govern cross-border retail merchant payments.",
                "DPI stack combines Aadhaar, UPI, and DigiLocker."
            ),
            mainsAngle = "Soft power diplomacy, financial inclusion, and cybersecurity resilience for payment rails.",
            linkedTab = WorkspaceTab.FLASHCARDS,
            linkedLabel = "Drill Economy Flashcards"
        ),
        CaArticle(
            id = "ca4",
            title = "106th Amendment & Women's Reservation Rollout Timeline",
            gsPaper = "GS-II",
            source = "PRS India · Governance",
            readMinutes = 5,
            summary = "Examines how delimitation and census synchronization govern the 33% reservation for women in Lok Sabha and State Assemblies.",
            prelimsPoints = listOf(
                "Nari Shakti Vandan Adhiniyam (128th Amendment Bill -> 106th Act, 2023).",
                "Sunsets after 15 years unless extended by Parliament.",
                "Also applies inside SC/ST reserved seats."
            ),
            mainsAngle = "Substantive vs. descriptive representation in Indian legislatures.",
            linkedTab = WorkspaceTab.TIMELINES,
            linkedLabel = "View Polity Timeline"
        )
    )

    val mapPins = listOf(
        MapPinItem("m1", "Nilgiri", "Biosphere Reserve", "TN / KL / KA", "5,520 km²", 0.34f, 0.78f, "India's 1st Biosphere Reserve (1986); Nilgiri Tahr & Lion-tailed Macaque."),
        MapPinItem("m2", "Nanda Devi", "Biosphere Reserve", "Uttarakhand", "2,236.74 km²", 0.42f, 0.24f, "Part of UNESCO MAB; Valley of Flowers National Park lies within its core."),
        MapPinItem("m3", "Nokrek", "Biosphere Reserve", "Meghalaya", "820 km²", 0.76f, 0.38f, "West Garo Hills; known for Citrus indica gene pool & Red Panda."),
        MapPinItem("m4", "Manas", "Biosphere Reserve", "Assam", "2,837 km²", 0.74f, 0.32f, "Manas River (Brahmaputra tributary); Pygmy Hog & Golden Langur."),
        MapPinItem("m5", "Sunderbans", "Biosphere Reserve", "West Bengal", "9,630 km²", 0.67f, 0.48f, "Largest mangrove delta; Royal Bengal Tiger adapted to tidal habitat."),
        MapPinItem("m6", "Gulf of Mannar", "Biosphere Reserve", "Tamil Nadu", "10,500 km²", 0.40f, 0.88f, "Marine biosphere reserve; famous for Dugong (sea cow) & coral reefs."),
        MapPinItem("m7", "Great Nicobar", "Biosphere Reserve", "A&N Islands", "885 km²", 0.84f, 0.90f, "Southernmost reserve; Indira Point, Nicobar Megapode & Leatherback turtle."),
        MapPinItem("m8", "Similipal", "Biosphere Reserve", "Odisha", "4,374 km²", 0.60f, 0.52f, "Famous for melanistic tigers, Barehipani & Joranda waterfalls."),
        MapPinItem("m9", "Chilika Lake", "Ramsar Wetland", "Odisha", "1,165 km²", 0.61f, 0.58f, "Asia's largest brackish water lagoon; Irrawaddy dolphin."),
        MapPinItem("m10", "Loktak Lake", "Ramsar Wetland", "Manipur", "266 km²", 0.83f, 0.40f, "Only floating national park (Keibul Lamjao); Sangai deer & phumdis."),
        MapPinItem("m11", "Keoladeo", "Ramsar Wetland", "Rajasthan", "28.7 km²", 0.32f, 0.34f, "Man-made waterfowl sanctuary; historic Siberian crane wintering site."),
        MapPinItem("m12", "Wular Lake", "Ramsar Wetland", "J&K", "189 km²", 0.28f, 0.14f, "India's largest freshwater lake; fed by Jhelum River."),
        MapPinItem("m13", "Zoji La", "Mountain Pass", "Ladakh", "3,528 m", 0.30f, 0.12f, "Connects Srinagar valley to Drass/Kargil on NH-1."),
        MapPinItem("m14", "Nathu La", "Mountain Pass", "Sikkim", "4,310 m", 0.68f, 0.29f, "Historic Silk Route trade pass connecting Sikkim to Tibet."),
        MapPinItem("m15", "Shipki La", "Mountain Pass", "Himachal Pradesh", "3,930 m", 0.38f, 0.20f, "Satluj River enters India through this pass from Tibet.")
    )

    val timelines = listOf(
        TimelineNode("t1", "1857", "Modern India", "First War of Independence", "Spread across Meerut, Delhi, Kanpur, Lucknow, and Jhansi; ended East India Company rule.", "Led directly to Government of India Act, 1858."),
        TimelineNode("t2", "1885", "Modern India", "Formation of Indian National Congress", "First session in Bombay presided over by W.C. Bonnerjee with 72 delegates.", "Moderate phase (1885–1905) emphasized petitions & drain theory."),
        TimelineNode("t3", "1905", "Modern India", "Partition of Bengal & Swadeshi", "Lord Curzon partitioned Bengal; triggered boycott, national education & Vandemataram.", "Annulled at Delhi Durbar of 1911."),
        TimelineNode("t4", "1919", "Modern India", "Rowlatt Act & Montagu-Chelmsford", "Introduced Dyarchy in provinces and triggered Jallianwala Bagh massacre.", "Followed by Non-Cooperation Movement (1920)."),
        TimelineNode("t5", "1930", "Modern India", "Dandi March & Civil Disobedience", "240-mile march from Sabarmati to Dandi breaking salt law.", "Paved way for Gandhi-Irwin Pact (1931)."),
        TimelineNode("t6", "1942", "Modern India", "Quit India Movement", "Gowalia Tank session call of 'Do or Die'; spontaneous leaderless mass uprising.", "Parallel governments in Satara, Ballia, Tamluk."),
        TimelineNode("t7", "322 BCE", "Ancient & Medieval", "Mauryan Empire Founded", "Chandragupta Maurya overthrew Nandas with Chanakya's guidance.", "Ashokan edicts decoded by James Prinsep (1837)."),
        TimelineNode("t8", "1526", "Ancient & Medieval", "First Battle of Panipat", "Babur defeated Ibrahim Lodi using Tulughma tactics and artillery.", "Established Mughal rule in North India."),
        TimelineNode("t9", "1976", "Polity Amendments", "42nd Amendment Act", "Added Socialist, Secular, Integrity, Fundamental Duties (Art. 51A), and Tribunals.", "Known as the 'Mini-Constitution'."),
        TimelineNode("t10", "1978", "Polity Amendments", "44th Amendment Act", "Moved Right to Property to Art. 300A; replaced 'internal disturbance' with 'armed rebellion'.", "Protected Art. 20 & 21 during Emergency."),
        TimelineNode("t11", "1992", "Polity Amendments", "73rd & 74th Amendments", "Constitutional status to Panchayati Raj (11th Schedule) & Municipalities (12th Schedule).", "Three-tier democratic decentralization."),
        TimelineNode("t12", "2016", "Polity Amendments", "101st Amendment (GST)", "Introduced Goods and Services Tax & GST Council under Art. 279A.", "Cooperative federalism landmark."),
        TimelineNode("t13", "2023", "Polity Amendments", "106th Amendment Act", "33% reservation for women in Lok Sabha, State Assemblies & Delhi Assembly.", "Effective post census & delimitation."),
        TimelineNode("t14", "1991", "Economy Milestones", "LPG Economic Reforms", "Liberalization, Privatization & Globalization under BoP crisis; abolition of License Raj.", "Devaluation of rupee & SEBI statutory status (1992)."),
        TimelineNode("t15", "2016", "Economy Milestones", "Insolvency & Bankruptcy Code + MPC", "Time-bound insolvency resolution and 4% ± 2% CPI inflation targeting.", "Strengthened credit discipline & RBI independence.")
    )

    val flashcards = listOf(
        FlashcardItem("f1", "Polity", "Which Article allows Parliament to legislate on a State List subject in national interest?", "Article 249 (requires a Rajya Sabha resolution passed by 2/3rd present & voting).", "2-4-9 = Two-thirds RS for National Interest."),
        FlashcardItem("f2", "Polity", "Which Fundamental Rights are NEVER suspended even during a National Emergency (Art. 352)?", "Article 20 (Protection in respect of conviction) and Article 21 (Right to Life & Personal Liberty).", "44th Amendment locked 20 & 21."),
        FlashcardItem("f3", "Polity", "What is the writ of Quo Warranto?", "Literally 'By what authority or warrant' — prevents illegal usurpation of a public office.", "Q = Query the Qualification of office-holder."),
        FlashcardItem("f4", "History", "Who presided over the historic 1929 Lahore Session of INC declaring Purna Swaraj?", "Jawaharlal Nehru (Jan 26, 1930 observed as first Independence Day).", "L-N-29 = Lahore, Nehru, 1929."),
        FlashcardItem("f5", "History", "What was the Ilbert Bill Controversy (1883)?", "Proposed allowing senior Indian magistrates to try European British subjects.", "Paved the way for educated Indian political mobilization."),
        FlashcardItem("f6", "Geography", "Which rivers flow westwards through rift valleys into the Arabian Sea?", "Narmada, Tapi, and Mahi (Mahi crosses the Tropic of Cancer twice!).", "N-T-M flow West."),
        FlashcardItem("f7", "Environment", "How does a Biosphere Reserve differ from a National Park?", "Biosphere Reserves protect entire ecosystems + human transition zones; National Parks focus on wildlife with zero grazing/forestry.", "BR = Bigger + People in Buffer/Transition."),
        FlashcardItem("f8", "Economy", "What does Repo Rate mean?", "The rate at which commercial banks borrow short-term funds from the RBI against government securities.", "Higher Repo = Tighter money = Lower inflation."),
        FlashcardItem("f9", "Economy", "What is the difference between Nominal GDP and Real GDP?", "Real GDP adjusts for inflation using constant base-year prices; Nominal GDP uses current market prices.", "Real removes price illusion (GDP Deflator = Nominal/Real × 100).")
    )

    val polityArticles = listOf(
        PolityArticleItem("Art. 14", "Fundamental Rights", "Equality before law", "Equality before law & equal protection of laws within India (citizens & foreigners)."),
        PolityArticleItem("Art. 19", "Fundamental Rights", "Six Freedoms", "Speech, assembly, association, movement, residence, profession (citizens only)."),
        PolityArticleItem("Art. 21", "Fundamental Rights", "Life & Personal Liberty", "No deprivation except according to procedure established by law (fair, just & reasonable)."),
        PolityArticleItem("Art. 32", "Fundamental Rights", "Constitutional Remedies", "Dr. Ambedkar's 'Heart & Soul'; direct Supreme Court writs for FR enforcement."),
        PolityArticleItem("Art. 40", "DPSP", "Village Panchayats", "State shall organize village panchayats as units of self-government."),
        PolityArticleItem("Art. 44", "DPSP", "Uniform Civil Code", "State shall endeavor to secure a UCC throughout India."),
        PolityArticleItem("Art. 200", "Federalism", "Assent to State Bills", "Governor's options: assent, withhold, return, or reserve for President."),
        PolityArticleItem("Art. 280", "Constitutional Body", "Finance Commission", "Quasi-judicial body constituted every 5 years for fiscal federalism."),
        PolityArticleItem("Art. 315", "Constitutional Body", "UPSC & State PSCs", "Recruiting agencies with constitutional independence under Art. 316–323."),
        PolityArticleItem("Art. 356", "Emergency", "President's Rule", "Failure of constitutional machinery in a state; subject to S.R. Bommai judicial review.")
    )
}

// =====================================================================
// SHARED UI ATOMS (Crisp white cards, royal blue pills, slate badges)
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
// 1. DASHBOARD SCREEN (Exact visual layout from Screenshot 782.png)
// =====================================================================

@Composable
fun UpsciasDashboardScreen(
    readArticleIds: Set<String>,
    focusMinutesToday: Int,
    streakDays: Int,
    onNavigate: (WorkspaceTab) -> Unit,
    onOpenDeepFocus: () -> Unit
) {
    val hour = remember { LocalTime.now().hour }
    val greeting = when {
        hour < 12 -> "Good morning"
        hour < 17 -> "Good afternoon"
        else -> "Good evening"
    }
    val todayText = remember {
        LocalDate.now().format(DateTimeFormatter.ofPattern("EEE, d MMM yyyy"))
    }
    val dayLabels = listOf("M", "T", "W", "T", "F", "S", "S")
    val activeDayCount = streakDays.coerceIn(0, 7)

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(WorkspaceBg),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Greeting Card (matches top card in 782.png)
        item {
            WorkspaceCardBox {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "$greeting, Aspirant",
                        style = WorkspaceTypography.headlineMedium
                    )
                    WorkspacePillBadge(
                        text = "LIVE",
                        textColor = WorkspaceEmerald,
                        bgColor = WorkspaceEmeraldTint,
                        dotColor = WorkspaceEmerald
                    )
                }
                Spacer(Modifier.height(6.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Schedule,
                        contentDescription = null,
                        tint = WorkspaceMuted,
                        modifier = Modifier.size(15.dp)
                    )
                    Text(
                        text = "$todayText · Target: UPSC CSE 2030",
                        style = WorkspaceTypography.bodyMedium
                    )
                }
                Spacer(Modifier.height(12.dp))
                HorizontalDivider(color = WorkspaceDivider)
                Spacer(Modifier.height(12.dp))
                Text(
                    text = "Your daily learning pulse",
                    style = WorkspaceTypography.bodyMedium
                )
                Spacer(Modifier.height(4.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "${readArticleIds.size} read · ${focusMinutesToday}m focus",
                        style = WorkspaceTypography.titleMedium.copy(
                            color = WorkspaceInk,
                            fontWeight = FontWeight.Bold
                        )
                    )
                    Text(
                        text = "Open Pulse →",
                        color = WorkspacePrimary,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.clickable { onNavigate(WorkspaceTab.CURRENT_AFFAIRS) }
                    )
                }
            }
        }

        // Join Daily Circle Banner Card (matches middle card in 782.png)
        item {
            WorkspaceCardBox {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(WorkspacePrimaryTint),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Send,
                        contentDescription = null,
                        tint = WorkspacePrimary,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Spacer(Modifier.height(12.dp))
                Text(
                    text = "Join the Daily Revision Loop",
                    style = WorkspaceTypography.titleLarge
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "Connect every daily editorial directly to Polity articles, India map pins, timelines, flashcards, and PYQs in one flow.",
                    style = WorkspaceTypography.bodyMedium
                )
                Spacer(Modifier.height(14.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Button(
                        onClick = { onNavigate(WorkspaceTab.CURRENT_AFFAIRS) },
                        modifier = Modifier
                            .weight(1f)
                            .height(44.dp),
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = WorkspacePrimary)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Send,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text("Start Today's Read", fontWeight = FontWeight.SemiBold)
                    }
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .border(1.dp, WorkspaceBorder, RoundedCornerShape(10.dp))
                            .background(WorkspaceCard)
                            .clickable { onNavigate(WorkspaceTab.FLASHCARDS) },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.CardGiftcard,
                            contentDescription = "Flashcards",
                            tint = WorkspaceInk,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
        }

        // Study Streak Card (matches bottom card in 782.png)
        item {
            WorkspaceCardBox {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "STUDY STREAK",
                        style = WorkspaceTypography.labelMedium
                    )
                    WorkspacePillBadge(
                        text = "Focus Grove Active",
                        textColor = WorkspaceEmerald,
                        bgColor = WorkspaceEmeraldTint
                    )
                }
                Spacer(Modifier.height(6.dp))
                Text(
                    text = "$streakDays days",
                    style = WorkspaceTypography.headlineLarge
                )
                Spacer(Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    dayLabels.forEachIndexed { idx, label ->
                        val active = idx < activeDayCount
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(if (active) WorkspacePrimary else WorkspacePrimaryTint),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = label,
                                color = if (active) Color.White else WorkspacePrimary,
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp
                            )
                        }
                    }
                }
                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Next milestone: ${if (streakDays < 7) 7 else streakDays + 7} days",
                        style = WorkspaceTypography.bodyMedium
                    )
                    Text(
                        text = "Grow a tree →",
                        color = WorkspacePrimary,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.clickable { onOpenDeepFocus() }
                    )
                }
            }
        }

        // Connected Learning Flow Strip (1 Topic -> 6 Connections)
        item {
            WorkspaceCardBox {
                Text("CONNECTED LEARNING", style = WorkspaceTypography.labelMedium)
                Spacer(Modifier.height(4.dp))
                Text("One Article. Six Connections.", style = WorkspaceTypography.titleMedium)
                Spacer(Modifier.height(10.dp))
                val nodes = listOf(
                    "Editorial" to WorkspaceTab.CURRENT_AFFAIRS,
                    "Polity" to WorkspaceTab.STUDY_MATERIALS,
                    "Map" to WorkspaceTab.INTERACTIVE_MAP,
                    "Timeline" to WorkspaceTab.TIMELINES,
                    "Cards" to WorkspaceTab.FLASHCARDS,
                    "Quiz" to WorkspaceTab.QUIZ_PRACTICE
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    nodes.forEachIndexed { idx, (label, tab) ->
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .background(WorkspacePrimaryTint)
                                .border(1.dp, WorkspaceBorder, RoundedCornerShape(10.dp))
                                .clickable { onNavigate(tab) }
                                .padding(horizontal = 12.dp, vertical = 8.dp)
                        ) {
                            Text(
                                text = label,
                                color = WorkspacePrimary,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                        if (idx < nodes.lastIndex) {
                            Text("→", color = WorkspaceSubtle, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }

        // 2x2 Workspace Module Quick Grid
        item {
            Text(
                text = "QUICK WORKSPACE MODULES",
                style = WorkspaceTypography.labelMedium,
                modifier = Modifier.padding(top = 4.dp, bottom = 2.dp)
            )
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    QuickModuleTile(
                        title = "Interactive Map",
                        subtitle = "${UpsciasData.mapPins.size} India pins",
                        icon = Icons.Default.Map,
                        tint = WorkspaceEmerald,
                        bgTint = WorkspaceEmeraldTint,
                        modifier = Modifier.weight(1f),
                        onClick = { onNavigate(WorkspaceTab.INTERACTIVE_MAP) }
                    )
                    QuickModuleTile(
                        title = "Timelines",
                        subtitle = "${UpsciasData.timelines.size} milestones",
                        icon = Icons.Default.Timeline,
                        tint = WorkspaceAmber,
                        bgTint = WorkspaceAmberTint,
                        modifier = Modifier.weight(1f),
                        onClick = { onNavigate(WorkspaceTab.TIMELINES) }
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    QuickModuleTile(
                        title = "Flashcards",
                        subtitle = "${UpsciasData.flashcards.size} active cards",
                        icon = Icons.Default.Style,
                        tint = WorkspaceViolet,
                        bgTint = WorkspaceVioletTint,
                        modifier = Modifier.weight(1f),
                        onClick = { onNavigate(WorkspaceTab.FLASHCARDS) }
                    )
                    QuickModuleTile(
                        title = "3 Graphs",
                        subtitle = "Study · Distract · Sleep",
                        icon = Icons.Default.BarChart,
                        tint = WorkspacePrimary,
                        bgTint = WorkspacePrimaryTint,
                        modifier = Modifier.weight(1f),
                        onClick = { onNavigate(WorkspaceTab.ANALYTICS_GRAPHS) }
                    )
                }
            }
        }

        item { Spacer(Modifier.height(12.dp)) }
    }
}

@Composable
private fun QuickModuleTile(
    title: String,
    subtitle: String,
    icon: ImageVector,
    tint: Color,
    bgTint: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(WorkspaceCard)
            .border(1.dp, WorkspaceBorder, RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(14.dp)
    ) {
        Box(
            modifier = Modifier
                .size(36.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(bgTint),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, contentDescription = title, tint = tint, modifier = Modifier.size(19.dp))
        }
        Spacer(Modifier.height(10.dp))
        Text(title, style = WorkspaceTypography.titleMedium)
        Text(subtitle, style = WorkspaceTypography.labelSmall)
    }
}

// =====================================================================
// 2. GLOBAL SEARCH SCREEN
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
    val filters = listOf("All", "Articles", "Map", "Timelines", "Polity", "Flashcards")

    val allItems = remember {
        buildList {
            UpsciasData.currentAffairs.forEach {
                add(SearchResultRow(it.title, "${it.gsPaper} · ${it.source}", "Articles", WorkspaceTab.CURRENT_AFFAIRS))
            }
            UpsciasData.mapPins.forEach {
                add(SearchResultRow(it.name, "${it.category} · ${it.state} (${it.area})", "Map", WorkspaceTab.INTERACTIVE_MAP))
            }
            UpsciasData.timelines.forEach {
                add(SearchResultRow("${it.year} — ${it.title}", "${it.era} · ${it.examTip}", "Timelines", WorkspaceTab.TIMELINES))
            }
            UpsciasData.polityArticles.forEach {
                add(SearchResultRow("${it.article}: ${it.title}", "${it.category} · ${it.summary}", "Polity", WorkspaceTab.STUDY_MATERIALS))
            }
            UpsciasData.flashcards.forEach {
                add(SearchResultRow(it.question, "${it.subject} · ${it.answer}", "Flashcards", WorkspaceTab.FLASHCARDS))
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
                placeholder = { Text("Search articles, maps, timelines, Polity, cards…", color = WorkspaceSubtle) },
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
                    val selected = selectedFilter == filter
                    FilterChip(
                        selected = selected,
                        onClick = { selectedFilter = filter },
                        label = { Text(filter, fontSize = 12.sp) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = WorkspacePrimary,
                            selectedLabelColor = Color.White,
                            containerColor = WorkspaceCard,
                            labelColor = WorkspaceMuted
                        )
                    )
                }
            }
        }

        item {
            Text(
                text = "${results.size} results across your UPSC workspace",
                style = WorkspaceTypography.labelSmall
            )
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
                    Icon(
                        Icons.Default.ChevronRight,
                        contentDescription = null,
                        tint = WorkspaceSubtle,
                        modifier = Modifier.size(18.dp)
                    )
                }
                Spacer(Modifier.height(6.dp))
                Text(row.title, style = WorkspaceTypography.titleMedium)
                Spacer(Modifier.height(3.dp))
                Text(
                    row.subtitle,
                    style = WorkspaceTypography.bodyMedium,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

// =====================================================================
// 3. CURRENT AFFAIRS SCREEN (With Read Toggle & 6-Connection Links)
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
                    Text("${readArticleIds.size}/${UpsciasData.currentAffairs.size} briefs marked read", style = WorkspaceTypography.bodyMedium)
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
                        WorkspacePillBadge(
                            text = "${article.readMinutes} min",
                            textColor = WorkspaceMuted,
                            bgColor = WorkspaceDivider
                        )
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
                Spacer(Modifier.height(10.dp))
                Text("PRELIMS POINTERS", style = WorkspaceTypography.labelMedium)
                Spacer(Modifier.height(4.dp))
                article.prelimsPoints.forEach { pt ->
                    Text(
                        text = "• $pt",
                        style = WorkspaceTypography.bodyLarge.copy(fontSize = 13.sp),
                        modifier = Modifier.padding(vertical = 2.dp)
                    )
                }
                Spacer(Modifier.height(8.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(WorkspaceAmberTint)
                        .padding(10.dp)
                ) {
                    Text(
                        text = "Mains Angle: ${article}

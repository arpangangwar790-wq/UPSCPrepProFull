package com.custom.upscprep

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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

// =====================================================================
// MULTI-SUBJECT INTERACTIVE INDIA ATLAS (UPSCIAS-Style Detailed View)
// =====================================================================

enum class AtlasSubject(val label: String, val color: Color, val tint: Color) {
    ALL("All", WorkspaceInk, WorkspaceDivider),
    NEWS("News", Color(0xFFDC2626), Color(0xFFFEF2F2)),
    HISTORY("History", Color(0xFFD97706), Color(0xFFFFFBEB)),
    GEOGRAPHY("Geography", Color(0xFF1D4ED8), Color(0xFFEFF6FF)),
    ENVIRONMENT("Environment", Color(0xFF059669), Color(0xFFECFDF5)),
    POLITY("Polity", Color(0xFF7C3AED), Color(0xFFF5F3FF)),
    ECONOMY("Economy", Color(0xFF0D9488), Color(0xFFF0FDFA)),
    CULTURE("Art & Culture", Color(0xFF4F46E5), Color(0xFFEEF2FF))
}

data class AtlasPlace(
    val id: String,
    val name: String,
    val subject: AtlasSubject,
    val subTag: String,
    val state: String,
    val coordinates: String,
    val metric: String,
    val normX: Float, // 0f..1f inside India canvas
    val normY: Float, // 0f..1f inside India canvas
    val whyItMatters: String,
    val prelimsPointers: List<String>,
    val mainsAngle: String,
    val linkedTab: WorkspaceTab,
    val linkedLabel: String
)

object UpsciasAtlasRepository {
    val places = listOf(
        // ---------------- NEWS & CURRENT AFFAIRS ----------------
        AtlasPlace(
            id = "n1", name = "Great Nicobar Project", subject = AtlasSubject.NEWS,
            subTag = "Infrastructure · Ecology", state = "Andaman & Nicobar",
            coordinates = "6.80° N, 93.82° E", metric = "Galathea Bay",
            normX = 0.85f, normY = 0.90f,
            whyItMatters = "Proposed international container transshipment terminal, airport & township near Indira Point balancing strategic security and ecology.",
            prelimsPointers = listOf(
                "Indira Point is India's southernmost tip on Great Nicobar.",
                "Home to Shompen (PVTG) and Nicobarese tribes.",
                "Key nesting habitat of Giant Leatherback sea turtles."
            ),
            mainsAngle = "GS-III: Strategic Indo-Pacific logistics vs. island biodiversity conservation & tribal rights.",
            linkedTab = WorkspaceTab.CURRENT_AFFAIRS, linkedLabel = "Open Current Affairs"
        ),
        AtlasPlace(
            id = "n2", name = "Vizhinjam Port", subject = AtlasSubject.NEWS,
            subTag = "Maritime News", state = "Kerala",
            coordinates = "8.38° N, 76.99° E", metric = "20m Natural Draft",
            normX = 0.35f, normY = 0.88f,
            whyItMatters = "India's first automated deep-water international transshipment port built to recapture cargo routed through Colombo and Singapore.",
            prelimsPointers = listOf(
                "Located just ~10 nautical miles from the main east-west shipping lane.",
                "Developed under PPP model with minimal dredging requirement."
            ),
            mainsAngle = "GS-III: Maritime India Vision 2030 & supply-chain sovereignty.",
            linkedTab = WorkspaceTab.CURRENT_AFFAIRS, linkedLabel = "View Maritime Briefs"
        ),
        AtlasPlace(
            id = "n3", name = "Ken-Betwa Link", subject = AtlasSubject.NEWS,
            subTag = "River Interlinking", state = "MP / UP",
            coordinates = "24.75° N, 79.92° E", metric = "Daudhan Dam",
            normX = 0.44f, normY = 0.41f,
            whyItMatters = "First project under India's National Perspective Plan for interlinking rivers, transferring surplus Ken water to water-scarce Bundelkhand.",
            prelimsPointers = listOf(
                "Both Ken and Betwa are tributaries of the Yamuna River.",
                "Submergence impacts core/buffer areas of Panna Tiger Reserve."
            ),
            mainsAngle = "GS-I/III: Drought-proofing Bundelkhand vs. ecological river-flow disruption.",
            linkedTab = WorkspaceTab.CURRENT_AFFAIRS, linkedLabel = "Check River News"
        ),
        AtlasPlace(
            id = "n4", name = "Joshimath", subject = AtlasSubject.NEWS,
            subTag = "Land Subsidence", state = "Uttarakhand",
            coordinates = "30.55° N, 79.56° E", metric = "1,875 m elev.",
            normX = 0.41f, normY = 0.22f,
            whyItMatters = "Highlight of Himalayan urban carrying-capacity risk due to fragile glacial moraine geology and unregulated construction.",
            prelimsPointers = listOf(
                "Lies on an ancient landslide deposit in Seismic Zone V.",
                "Gateway to Badrinath, Hemkund Sahib & Valley of Flowers."
            ),
            mainsAngle = "GS-III: Disaster management, NDMA guidelines & sustainable Himalayan development.",
            linkedTab = WorkspaceTab.TIMELINES, linkedLabel = "See Disaster Context"
        ),
        AtlasPlace(
            id = "n5", name = "Amaravati Capital", subject = AtlasSubject.NEWS,
            subTag = "Urban Governance", state = "Andhra Pradesh",
            coordinates = "16.51° N, 80.52° E", metric = "Krishna Riverbank",
            normX = 0.48f, normY = 0.67f,
            whyItMatters = "Revived greenfield capital using land-pooling model; historic Buddhist site of Satavahana period.",
            prelimsPointers = listOf(
                "Ancient Amaravati Stupa was famous for white marble sculptures.",
                "Built along the right bank of the Krishna River."
            ),
            mainsAngle = "GS-II/I: Federal capital planning & land-pooling governance.",
            linkedTab = WorkspaceTab.CURRENT_AFFAIRS, linkedLabel = "Read Governance Brief"
        ),

        // ---------------- HISTORY ----------------
        AtlasPlace(
            id = "h1", name = "Lothal", subject = AtlasSubject.HISTORY,
            subTag = "Indus Valley Site", state = "Gujarat",
            coordinates = "22.52° N, 72.25° E", metric = "c. 2400 BCE",
            normX = 0.19f, normY = 0.47f,
            whyItMatters = "World's earliest known tidal dockyard connected to the Sabarmati-Bhogava channel; major Harappan maritime trade hub.",
            prelimsPointers = listOf(
                "Excavated by S.R. Rao; National Maritime Heritage Complex site.",
                "Evidence of rice husk, bead-making factory, fire altars & double burial."
            ),
            mainsAngle = "GS-I: Harappan urban engineering, town planning & external trade with Mesopotamia.",
            linkedTab = WorkspaceTab.TIMELINES, linkedLabel = "Open Ancient Timeline"
        ),
        AtlasPlace(
            id = "h2", name = "Sarnath", subject = AtlasSubject.HISTORY,
            subTag = "Mauryan · Buddhism", state = "Uttar Pradesh",
            coordinates = "25.38° N, 83.02° E", metric = "Dhammachakra",
            normX = 0.52f, normY = 0.36f,
            whyItMatters = "Site of Buddha's first sermon (Dhammacakkappavattana Sutta) and Ashoka's Lion Capital (India's National Emblem).",
            prelimsPointers = listOf(
                "Dhamek Stupa marks the exact spot of the first sermon.",
                "Four-lion abacus features horse, bull, elephant, and lion."
            ),
            mainsAngle = "GS-I: Buddhist philosophy & Mauryan pillar architecture.",
            linkedTab = WorkspaceTab.TIMELINES, linkedLabel = "Open History Timeline"
        ),
        AtlasPlace(
            id = "h3", name = "Nalanda Mahavihara", subject = AtlasSubject.HISTORY,
            subTag = "Ancient University", state = "Bihar",
            coordinates = "25.14° N, 85.44° E", metric = "UNESCO 2016",
            normX = 0.60f, normY = 0.37f,
            whyItMatters = "Premier ancient residential university patronized by Kumaragupta I (Gupta era) and Harshavardhana.",
            prelimsPointers = listOf(
                "Visited by Chinese travelers Xuanzang (Hiuen Tsang) & I-tsing.",
                "New Nalanda University campus revived as an international institution."
            ),
            mainsAngle = "GS-I: India's soft power & ancient higher-education heritage.",
            linkedTab = WorkspaceTab.TIMELINES, linkedLabel = "Open Timeline"
        ),
        AtlasPlace(
            id = "h4", name = "Dandi", subject = AtlasSubject.HISTORY,
            subTag = "Civil Disobedience", state = "Gujarat",
            coordinates = "20.89° N, 72.79° E", metric = "6 April 1930",
            normX = 0.21f, normY = 0.52f,
            whyItMatters = "Endpoint of Mahatma Gandhi's 240-mile Salt March from Sabarmati Ashram challenging the British salt monopoly.",
            prelimsPointers = listOf(
                "78 marchers started on 12 March 1930.",
                "Catalyzed nationwide mass protest and led to Gandhi-Irwin Pact (1931)."
            ),
            mainsAngle = "GS-I: Symbolism of salt in unifying class, caste, and region.",
            linkedTab = WorkspaceTab.TIMELINES, linkedLabel = "Open Modern Timeline"
        ),
        AtlasPlace(
            id = "h5", name = "Jhansi", subject = AtlasSubject.HISTORY,
            subTag = "1857 Revolt", state = "Uttar Pradesh",
            coordinates = "25.45° N, 78.57° E", metric = "June 1857",
            normX = 0.40f, normY = 0.39f,
            whyItMatters = "Key stronghold of Rani Lakshmibai against Dalhousie's Doctrine of Lapse during the First War of Independence.",
            prelimsPointers = listOf(
                "British commander opposing Jhansi was Sir Hugh Rose.",
                "Joined forces with Tatya Tope to capture Gwalior fort."
            ),
            mainsAngle = "GS-I: Causes, spread, and long-term administrative impact of 1857 (GOI Act 1858).",
            linkedTab = WorkspaceTab.FLASHCARDS, linkedLabel = "Drill History Cards"
        ),
        AtlasPlace(
            id = "h6", name = "Chauri Chaura", subject = AtlasSubject.HISTORY,
            subTag = "Non-Cooperation", state = "Uttar Pradesh",
            coordinates = "26.64° N, 83.59° E", metric = "Feb 1922",
            normX = 0.54f, normY = 0.33f,
            whyItMatters = "Violent incident leading Gandhi to withdraw the Non-Cooperation Movement via the Bardoli Resolution.",
            prelimsPointers = listOf(
                "Triggered split in Congress & rise of Swaraj Party (C.R. Das & Motilal Nehru)."
            ),
            mainsAngle = "GS-I: Strategic withdrawal vs. revolutionary impatience in Gandhian mass struggle.",
            linkedTab = WorkspaceTab.TIMELINES, linkedLabel = "View Modern Timeline"
        ),

        // ---------------- GEOGRAPHY ----------------
        AtlasPlace(
            id = "g1", name = "Zoji La", subject = AtlasSubject.GEOGRAPHY,
            subTag = "Mountain Pass", state = "Ladakh",
            coordinates = "34.28° N, 75.47° E", metric = "3,528 m",
            normX = 0.30f, normY = 0.12f,
            whyItMatters = "Strategic high-altitude pass linking Kashmir Valley with Drass and Kargil along NH-1.",
            prelimsPointers = listOf(
                "Zoji La tunnel under construction for all-weather Ladakh connectivity.",
                "Part of the Greater Himalayan range."
            ),
            mainsAngle = "GS-I/III: Border infrastructure & geo-strategic mobility.",
            linkedTab = WorkspaceTab.FLASHCARDS, linkedLabel = "Drill Geo Cards"
        ),
        AtlasPlace(
            id = "g2", name = "Nathu La", subject = AtlasSubject.GEOGRAPHY,
            subTag = "Mountain Pass", state = "Sikkim",
            coordinates = "27.39° N, 88.83° E", metric = "4,310 m",
            normX = 0.68f, normY = 0.29f,
            whyItMatters = "Historic Silk Route trade pass connecting Sikkim with Tibet's Chumbi Valley.",
            prelimsPointers = listOf(
                "One of three open border trade posts between India & China.",
                "Reopened for trade in 2006; gateway to Kailash Mansarovar route."
            ),
            mainsAngle = "GS-II: India-China border management & Himalayan diplomacy.",
            linkedTab = WorkspaceTab.STUDY_MATERIALS, linkedLabel = "Open Study Materials"
        ),
        AtlasPlace(
            id = "g3", name = "Shipki La", subject = AtlasSubject.GEOGRAPHY,
            subTag = "River Pass", state = "Himachal Pradesh",
            coordinates = "31.81° N, 78.74° E", metric = "3,930 m",
            normX = 0.37f, normY = 0.20f,
            whyItMatters = "Trans-Himalayan pass where the Satluj River (originating near Rakshastal) enters India.",
            prelimsPointers = listOf(
                "Satluj is an antecedent river cutting deep gorges across the Himalayas."
            ),
            mainsAngle = "GS-I: Antecedent vs. consequent Himalayan drainage systems.",
            linkedTab = WorkspaceTab.FLASHCARDS, linkedLabel = "Drill Geo Cards"
        ),
        AtlasPlace(
            id = "g4", name = "Majuli Island", subject = AtlasSubject.GEOGRAPHY,
            subTag = "Riverine Island", state = "Assam",
            coordinates = "26.95° N, 94.16° E", metric = "Brahmaputra",
            normX = 0.80f, normY = 0.31f,
            whyItMatters = "One of the world's largest inhabited riverine islands, severely threatened by Brahmaputra bank erosion.",
            prelimsPointers = listOf(
                "Center of neo-Vaishnavite Satra culture founded by Srimanta Sankardev.",
                "Formed by the Brahmaputra and its anabranch Kherkutia Xuti."
            ),
            mainsAngle = "GS-I/III: Riverine geomorphology, flood control & cultural preservation.",
            linkedTab = WorkspaceTab.STUDY_MATERIALS, linkedLabel = "Review Geography"
        ),
        AtlasPlace(
            id = "g5", name = "Lonar Lake", subject = AtlasSubject.GEOGRAPHY,
            subTag = "Crater Lake", state = "Maharashtra",
            coordinates = "19.98° N, 76.51° E", metric = "Ramsar 2020",
            normX = 0.34f, normY = 0.56f,
            whyItMatters = "Rare hyper-velocity meteorite impact crater carved in Deccan basaltic rock; both saline and alkaline.",
            prelimsPointers = listOf(
                "Located in Buldhana district; declared National Geo-Heritage Monument.",
                "Pink hue phenomenon linked to Haloarchaea microbes."
            ),
            mainsAngle = "GS-I: Deccan Traps vulcanism & geo-heritage conservation.",
            linkedTab = WorkspaceTab.FLASHCARDS, linkedLabel = "Drill Wetlands"
        ),
        AtlasPlace(
            id = "g6", name = "Palghat Gap", subject = AtlasSubject.GEOGRAPHY,
            subTag = "Western Ghats Pass", state = "KL / TN",
            coordinates = "10.78° N, 76.65° E", metric = "~30 km wide",
            normX = 0.34f, normY = 0.81f,
            whyItMatters = "Major low mountain pass separating Nilgiri Hills (north) from Anaimalai Hills (south).",
            prelimsPointers = listOf(
                "Allows southwest monsoon winds to penetrate inland into Coimbatore.",
                "Key rail/road corridor connecting Kochi and Chennai."
            ),
            mainsAngle = "GS-I: Orographic rainfall & monsoon shadows across Peninsular India.",
            linkedTab = WorkspaceTab.STUDY_MATERIALS, linkedLabel = "Open Monsoon Notes"
        ),

        // ---------------- ENVIRONMENT ----------------
        AtlasPlace(
            id = "e1", name = "Nilgiri BR", subject = AtlasSubject.ENVIRONMENT,
            subTag = "Biosphere Reserve", state = "TN / KL / KA",
            coordinates = "11.50° N, 76.60° E", metric = "5,520 km²",
            normX = 0.33f, normY = 0.77f,
            whyItMatters = "India's FIRST Biosphere Reserve (1986) and UNESCO MAB site linking Western and Eastern Ghats.",
            prelimsPointers = listOf(
                "Encompasses Mudumalai, Bandipur, Nagarhole, Wayanad & Silent Valley.",
                "Flagship endemic species: Nilgiri Tahr & Lion-tailed Macaque."
            ),
            mainsAngle = "GS-III: Landscape-scale wildlife corridors vs. linear infrastructure.",
            linkedTab = WorkspaceTab.FLASHCARDS, linkedLabel = "Drill Eco Cards"
        ),
        AtlasPlace(
            id = "e2", name = "Nanda Devi BR", subject = AtlasSubject.ENVIRONMENT,
            subTag = "Biosphere Reserve", state = "Uttarakhand",
            coordinates = "30.38° N, 79.97° E", metric = "2,236.74 km²",
            normX = 0.43f, normY = 0.25f,
            whyItMatters = "High-altitude UNESCO MAB site surrounding India's second-highest peak entirely within India.",
            prelimsPointers = listOf(
                "Core includes both Nanda Devi NP & Valley of Flowers NP.",
                "Habitats Snow Leopard, Himalayan Musk Deer & Blue Sheep."
            ),
            mainsAngle = "GS-III: Glacial retreat & alpine biodiversity vulnerability.",
            linkedTab = WorkspaceTab.FLASHCARDS, linkedLabel = "Drill Eco Cards"
        ),
        AtlasPlace(
            id = "e3", name = "Nokrek BR", subject = AtlasSubject.ENVIRONMENT,
            subTag = "Biosphere Reserve", state = "Meghalaya",
            coordinates = "25.46° N, 90.33° E", metric = "820 km²",
            normX = 0.75f, normY = 0.38f,
            whyItMatters = "West Garo Hills UNESCO MAB reserve protecting the wild citrus gene pool (Citrus indica).",
            prelimsPointers = listOf(
                "Source of Simsang River; habitats Red Panda & Hoolock Gibbon."
            ),
            mainsAngle = "GS-III: In-situ gene-pool conservation & community reserves.",
            linkedTab = WorkspaceTab.CURRENT_AFFAIRS, linkedLabel = "Open Eco Brief"
        ),
        AtlasPlace(
            id = "e4", name = "Manas BR", subject = AtlasSubject.ENVIRONMENT,
            subTag = "Biosphere Reserve", state = "Assam",
            coordinates = "26.72° N, 90.94° E", metric = "2,837 km²",
            normX = 0.74f, normY = 0.32f,
            whyItMatters = "Eastern Himalayan foothills sanctuary holding rare endemic grassland species.",
            prelimsPointers = listOf(
                "Simultaneously a UNESCO World Heritage Site, Tiger, Elephant & Biosphere Reserve.",
                "Home to Pygmy Hog, Golden Langur & Hispid Hare."
            ),
            mainsAngle = "GS-III: Transboundary conservation with Royal Manas NP (Bhutan).",
            linkedTab = WorkspaceTab.CURRENT_AFFAIRS, linkedLabel = "Open Eco Brief"
        ),
        AtlasPlace(
            id = "e5", name = "Sunderbans BR", subject = AtlasSubject.ENVIRONMENT,
            subTag = "Biosphere Reserve", state = "West Bengal",
            coordinates = "21.95° N, 88.90° E", metric = "9,630 km²",
            normX = 0.67f, normY = 0.48f,
            whyItMatters = "World's largest contiguous mangrove ecosystem formed at the Ganga-Brahmaputra-Meghna delta.",
            prelimsPointers = listOf(
                "UNESCO World Heritage Site & Ramsar Wetland of International Importance.",
                "Blue carbon sink protecting Kolkata from Bay of Bengal cyclones."
            ),
            mainsAngle = "GS-III: Sea-level rise, mangrove shields & human-tiger conflict.",
            linkedTab = WorkspaceTab.FLASHCARDS, linkedLabel = "Drill Eco Cards"
        ),
        AtlasPlace(
            id = "e6", name = "Gulf of Mannar BR", subject = AtlasSubject.ENVIRONMENT,
            subTag = "Marine Biosphere", state = "Tamil Nadu",
            coordinates = "9.12° N, 79.10° E", metric = "10,500 km²",
            normX = 0.40f, normY = 0.87f,
            whyItMatters = "India's first marine Biosphere Reserve featuring 21 coral islands between Rameswaram and Thoothukudi.",
            prelimsPointers = listOf(
                "Primary habitat of Dugong (sea cow) — State Animal of A&N Islands.",
                "Rich seagrass beds acting as carbon sinks."
            ),
            mainsAngle = "GS-III: Coral bleaching & sustainable artisanal fisheries.",
            linkedTab = WorkspaceTab.FLASHCARDS, linkedLabel = "Drill Eco Cards"
        ),
        AtlasPlace(
            id = "e7", name = "Similipal BR", subject = AtlasSubject.ENVIRONMENT,
            subTag = "Biosphere Reserve", state = "Odisha",
            coordinates = "21.75° N, 86.35° E", metric = "4,374 km²",
            normX = 0.60f, normY = 0.52f,
            whyItMatters = "Only habitat in the world with wild pseudo-melanistic (black) Bengal tigers.",
            prelimsPointers = listOf(
                "Houses Barehipani (India's 2nd tallest) and Joranda waterfalls.",
                "Sal-dominated forests with Eka/Ho tribal communities."
            ),
            mainsAngle = "GS-III: Forest-fire mitigation & genetic bottleneck conservation.",
            linkedTab = WorkspaceTab.FLASHCARDS, linkedLabel = "Drill Eco Cards"
        ),
        AtlasPlace(
            id = "e8", name = "Loktak Lake", subject = AtlasSubject.ENVIRONMENT,
            subTag = "Ramsar · Montreux", state = "Manipur",
            coordinates = "24.55° N, 93.81° E", metric = "266 km²",
            normX = 0.83f, normY = 0.40f,
            whyItMatters = "Largest freshwater lake in NE India featuring floating 'phumdis' and Keibul Lamjao National Park.",
            prelimsPointers = listOf(
                "World's only floating national park; habitat of endangered Sangai deer.",
                "Listed on the Montreux Record of threatened Ramsar sites."
            ),
            mainsAngle = "GS-III: Hydropower (Ithum barrage) vs. wetland hydrology.",
            linkedTab = WorkspaceTab.FLASHCARDS, linkedLabel = "Drill Wetlands"
        ),
        AtlasPlace(
            id = "e9", name = "Chilika Lake", subject = AtlasSubject.ENVIRONMENT,
            subTag = "Ramsar Wetland", state = "Odisha",
            coordinates = "19.72° N, 85.32° E", metric = "1,165 km²",
            normX = 0.61f, normY = 0.58f,
            whyItMatters = "Asia's largest brackish water lagoon and India's first Ramsar site (1981); removed from Montreux Record after restoration.",
            prelimsPointers = listOf(
                "Home to Irrawaddy dolphins and migratory waterfowl at Nalabana Island."
            ),
            mainsAngle = "GS-III: Success story of science-led wetland restoration.",
            linkedTab = WorkspaceTab.FLASHCARDS, linkedLabel = "Drill Wetlands"
        ),

        // ---------------- POLITY & GOVERNANCE ----------------
        AtlasPlace(
            id = "p1", name = "Siliguri Corridor", subject = AtlasSubject.POLITY,
            subTag = "Geo-Politics", state = "West Bengal",
            coordinates = "26.72° N, 88.43° E", metric = "~22 km wide",
            normX = 0.69f, normY = 0.34f,
            whyItMatters = "Narrow 'Chicken's Neck' land strip linking mainland India with all 8 Northeastern states.",
            prelimsPointers = listOf(
                "Flanked by Nepal, Bangladesh, Bhutan, and close to Chumbi Valley (China)."
            ),
            mainsAngle = "GS-II/III: Internal security, connectivity & Act East Policy.",
            linkedTab = WorkspaceTab.STUDY_MATERIALS, linkedLabel = "Open Polity Notes"
        ),
        AtlasPlace(
            id = "p2", name = "Shillong (6th Sch.)", subject = AtlasSubject.POLITY,
            subTag = "Sixth Schedule", state = "Meghalaya",
            coordinates = "25.57° N, 91.89° E", metric = "ADCs · Art. 244",
            normX = 0.77f, normY = 0.36f,
            whyItMatters = "Illustrates Autonomous District Councils under the Sixth Schedule (Assam, Meghalaya, Tripura, Mizoram).",
            prelimsPointers = listOf(
                "ADCs enjoy legislative, executive & limited judicial powers over land/customs.",
                "5th Schedule covers Tribal Areas in 10 other states."
            ),
            mainsAngle = "GS-II: Asymmetric federalism & indigenous self-governance.",
            linkedTab = WorkspaceTab.STUDY_MATERIALS, linkedLabel = "View Art. 244"
        ),
        AtlasPlace(
            id = "p3", name = "Cauvery Basin", subject = AtlasSubject.POLITY,
            subTag = "Art. 262 Dispute", state = "KA / TN / KL / PY",
            coordinates = "11.35° N, 77.72° E", metric = "CWMA",
            normX = 0.38f, normY = 0.76f,
            whyItMatters = "Classic inter-state river water dispute governed under Art. 262 & Inter-State River Water Disputes Act, 1956.",
            prelimsPointers = listOf(
                "Parliament may exclude Supreme Court jurisdiction over river water disputes by law."
            ),
            mainsAngle = "GS-II: Cooperative federalism & basin-level water governance.",
            linkedTab = WorkspaceTab.STUDY_MATERIALS, linkedLabel = "Explore Polity"
        ),
        AtlasPlace(
            id = "p4", name = "Puducherry (UT)", subject = AtlasSubject.POLITY,
            subTag = "Art. 239A UT", state = "Puducherry",
            coordinates = "11.94° N, 79.81° E", metric = "4 Enclaves",
            normX = 0.45f, normY = 0.79f,
            whyItMatters = "Union Territory with a Legislative Assembly distributed across 3 states (TN, Kerala, AP).",
            prelimsPointers = listOf(
                "4 enclaves: Puducherry, Karaikal (TN), Mahe (Kerala), Yanam (AP).",
                "Participates in Presidential Electoral College (70th Amendment)."
            ),
            mainsAngle = "GS-II: LG vs. elected Council of Ministers powers in UTs.",
            linkedTab = WorkspaceTab.STUDY_MATERIALS, linkedLabel = "Open Polity Explorer"
        ),

        // ---------------- ECONOMY ----------------
        AtlasPlace(
            id = "ec1", name = "GIFT City (IFSC)", subject = AtlasSubject.ECONOMY,
            subTag = "Financial Hub", state = "Gujarat",
            coordinates = "23.16° N, 72.68° E", metric = "IFSCA Regulated",
            normX = 0.21f, normY = 0.43f,
            whyItMatters = "India's first operational International Financial Services Centre competing with Singapore and Dubai.",
            prelimsPointers = listOf(
                "Unified regulator IFSCA combines roles of RBI, SEBI, IRDAI & PFRDA inside IFSC.",
                "Treated as a non-resident zone under FEMA."
            ),
            mainsAngle = "GS-III: Onshoring offshore rupee trading & green bond capital inflows.",
            linkedTab = WorkspaceTab.CURRENT_AFFAIRS, linkedLabel = "Open Economy Brief"
        ),
        AtlasPlace(
            id = "ec2", name = "Mundra Port", subject = AtlasSubject.ECONOMY,
            subTag = "Major SEZ / Port", state = "Gujarat",
            coordinates = "22.84° N, 69.70° E", metric = "Gulf of Kutch",
            normX = 0.14f, normY = 0.43f,
            whyItMatters = "India's largest commercial non-major port by cargo volume, serving the northern industrial hinterland.",
            prelimsPointers = listOf(
                "Major ports are on Union List; non-major ports are on Concurrent List."
            ),
            mainsAngle = "GS-III: Port-led industrialization under Sagarmala.",
            linkedTab = WorkspaceTab.FLASHCARDS, linkedLabel = "Drill Economy Cards"
        ),
        AtlasPlace(
            id = "ec3", name = "Kudankulam", subject = AtlasSubject.ECONOMY,
            subTag = "Nuclear Power", state = "Tamil Nadu",
            coordinates = "8.17° N, 77.71° E", metric = "VVER-1000 MW",
            normX = 0.38f, normY = 0.90f,
            whyItMatters = "India's largest nuclear power station built with Russian collaboration using Pressurized Water Reactors.",
            prelimsPointers = listOf(
                "Uses enriched Uranium fuel (imported under IAEA safeguards)."
            ),
            mainsAngle = "GS-III: Clean baseload energy transition toward Net-Zero 2070.",
            linkedTab = WorkspaceTab.STUDY_MATERIALS, linkedLabel = "Open Energy Notes"
        ),
        AtlasPlace(
            id = "ec4", name = "Jamshedpur", subject = AtlasSubject.ECONOMY,
            subTag = "Steel Corridor", state = "Jharkhand",
            coordinates = "22.80° N, 86.20° E", metric = "Chota Nagpur",
            normX = 0.59f, normY = 0.47f,
            whyItMatters = "Classic Weberian industrial location theory example: proximity to iron ore, coking coal & Subarnarekha water.",
            prelimsPointers = listOf(
                "TISCO founded in 1907 at Sakchi near confluence of Subarnarekha & Kharkai."
            ),
            mainsAngle = "GS-I: Factors influencing distribution of heavy industries.",
            linkedTab = WorkspaceTab.STUDY_MATERIALS, linkedLabel = "Open Industry Notes"
        ),

        // ---------------- ART & CULTURE ----------------
        AtlasPlace(
            id = "c1", name = "Ajanta & Ellora", subject = AtlasSubject.CULTURE,
            subTag = "Rock-cut Caves", state = "Maharashtra",
            coordinates = "20.55° N, 75.70° E", metric = "UNESCO 1983",
            normX = 0.32f, normY = 0.54f,
            whyItMatters = "Ajanta (exclusively Buddhist, mural frescoes) & Ellora (Buddhist, Hindu & Jain; monolithic Kailasanatha Temple).",
            prelimsPointers = listOf(
                "Ajanta lies in a horseshoe gorge of the Waghora River.",
                "Ellora's Kailasanatha Temple (Cave 16) built by Rashtrakuta King Krishna I."
            ),
            mainsAngle = "GS-I: Religious syncretism & rock-cut architectural evolution.",
            linkedTab = WorkspaceTab.TIMELINES, linkedLabel = "Open Culture Timeline"
        ),
        AtlasPlace(
            id = "c2", name = "Hampi", subject = AtlasSubject.CULTURE,
            subTag = "Vijayanagara Capital", state = "Karnataka",
            coordinates = "15.34° N, 76.46° E", metric = "Tungabhadra",
            normX = 0.34f, normY = 0.69f,
            whyItMatters = "Capital of the Vijayanagara Empire under Krishnadevaraya; renowned for Vittala Temple's musical pillars & stone chariot.",
            prelimsPointers = listOf(
                "Destroyed after Battle of Talikota (1565) by Deccan Sultanates.",
                "Features Virupaksha Temple & Indo-Islamic Lotus Mahal."
            ),
            mainsAngle = "GS-I: Urban hydraulics, trade & temple patronage in South India.",
            linkedTab = WorkspaceTab.TIMELINES, linkedLabel = "Open Medieval Timeline"
        ),
        AtlasPlace(
            id = "c3", name = "Konark Sun Temple", subject = AtlasSubject.CULTURE,
            subTag = "Kalinga Architecture", state = "Odisha",
            coordinates = "19.89° N, 86.09° E", metric = "13th Century",
            normX = 0.62f, normY = 0.56f,
            whyItMatters = "Black Pagoda designed as Surya's colossal chariot with 24 carved wheels acting as sundials.",
            prelimsPointers = listOf(
                "Built by Eastern Ganga King Narasimhadeva I (1250 CE).",
                "Featured on the reverse of India's ₹10 banknote."
            ),
            mainsAngle = "GS-I: Kalinga school (Rekha Deul, Pidha Deul) vs. Nagara/Dravida styles.",
            linkedTab = WorkspaceTab.STUDY_MATERIALS, linkedLabel = "Open Art & Culture"
        ),
        AtlasPlace(
            id = "c4", name = "Dholavira", subject = AtlasSubject.CULTURE,
            subTag = "UNESCO 2021 · IVC", state = "Gujarat",
            coordinates = "23.89° N, 70.21° E", metric = "Rann of Kutch",
            normX = 0.14f, normY = 0.40f,
            whyItMatters = "India's 40th UNESCO site; unique three-tier Harappan city (Citadel, Middle Town, Lower Town) with rock-cut reservoirs.",
            prelimsPointers = listOf(
                "Famous for the 10-sign Indus script signboard near the north gate.",
                "No mortal remains found in standard graves; symbolic memorials."
            ),
            mainsAngle = "GS-I: Arid-region water harvesting lessons from Harappan engineering.",
            linkedTab = WorkspaceTab.TIMELINES, linkedLabel = "Open Ancient Timeline"
        ),
        AtlasPlace(
            id = "c5", name = "Sanchi Stupa", subject = AtlasSubject.CULTURE,
            subTag = "UNESCO · Mauryan", state = "Madhya Pradesh",
            coordinates = "23.48° N, 77.74° E", metric = "Great Stupa No. 1",
            normX = 0.39f, normY = 0.45f,
            whyItMatters = "Oldest stone structure in India originally commissioned by Ashoka and enlarged with carved Toranas under Sungas/Satavahanas.",
            prelimsPointers = listOf(
                "Depicts Buddha symbolically (empty throne, footprint, lotus, wheel)."
            ),
            mainsAngle = "GS-I: Hinayana symbolism & stupa anatomy (Anda, Harmika, Yashti, Torana).",
            linkedTab = WorkspaceTab.STUDY_MATERIALS, linkedLabel = "Review Art & Culture"
        )
    )
}

@Composable
fun InteractiveAtlasScreen(onNavigate: (WorkspaceTab) -> Unit) {
    var selectedSubject by remember { mutableStateOf(AtlasSubject.ALL) }
    var searchQuery by remember { mutableStateOf("") }

    val filteredPlaces = remember(selectedSubject, searchQuery) {
        UpsciasAtlasRepository.places.filter { p ->
            val matchSubj = selectedSubject == AtlasSubject.ALL || p.subject == selectedSubject
            val q = searchQuery.trim().lowercase()
            val matchQuery = q.isEmpty() ||
                p.name.lowercase().contains(q) ||
                p.state.lowercase().contains(q) ||
                p.subTag.lowercase().contains(q) ||
                p.whyItMatters.lowercase().contains(q)
            matchSubj && matchQuery
        }
    }

    var selectedPlace by remember(selectedSubject, searchQuery) {
        mutableStateOf(filteredPlaces.firstOrNull())
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(WorkspaceBg),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Header + Search
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text("Interactive UPSC Atlas", style = WorkspaceTypography.headlineMedium)
                    Text("${filteredPlaces.size} connected places across 7 subjects", style = WorkspaceTypography.bodyMedium)
                }
                WorkspacePillBadge("LIVE MAP", WorkspaceEmerald, WorkspaceEmeraldTint, WorkspaceEmerald)
            }
            Spacer(Modifier.height(10.dp))
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text("Search place, state, river, cave, port…", fontSize = 13.sp, color = WorkspaceSubtle) },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = WorkspacePrimary) },
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                        IconButton(onClick = { searchQuery = "" }) {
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
            Spacer(Modifier.height(8.dp))
            // Subject Filter Chips
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                AtlasSubject.entries.forEach { subj ->
                    val isSelected = selectedSubject == subj
                    FilterChip(
                        selected = isSelected,
                        onClick = { selectedSubject = subj },
                        label = { Text(subj.label, fontSize = 11.sp, fontWeight = FontWeight.Medium) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = subj.color,
                            selectedLabelColor = Color.White,
                            containerColor = WorkspaceCard,
                            labelColor = WorkspaceMuted
                        )
                    )
                }
            }
        }

        // Interactive Canvas India Map
        item {
            WorkspaceCardBox(contentPadding = PaddingValues(10.dp)) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(315.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color(0xFFEFF6FF))
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val w = size.width
                        val h = size.height

                        // Latitude/longitude grid
                        val gridColor = Color(0xFFDBEAFE)
                        for (i in 1..6) {
                            drawLine(gridColor, Offset(0f, h * i / 7f), Offset(w, h * i / 7f), 1.dp.toPx())
                            drawLine(gridColor, Offset(w * i / 7f, 0f), Offset(w * i / 7f, h), 1.dp.toPx())
                        }

                        // Stylized India Outline + Islands
                        val india = Path().apply {
                            moveTo(w * 0.28f, h * 0.08f)
                            lineTo(w * 0.39f, h * 0.14f)
                            lineTo(w * 0.45f, h * 0.24f)
                            lineTo(w * 0.62f, h * 0.31f)
                            lineTo(w * 0.72f, h * 0.26f)
                            lineTo(w * 0.87f, h * 0.30f)
                            lineTo(w * 0.85f, h * 0.44f)
                            lineTo(w * 0.76f, h * 0.46f)
                            lineTo(w * 0.69f, h * 0.41f)
                            lineTo(w * 0.65f, h * 0.50f)
                            lineTo(w * 0.56f, h * 0.64f)
                            lineTo(w * 0.45f, h * 0.78f)
                            lineTo(w * 0.39f, h * 0.90f)
                            lineTo(w * 0.32f, h * 0.80f)
                            lineTo(w * 0.25f, h * 0.62f)
                            lineTo(w * 0.17f, h * 0.47f)
                            lineTo(w * 0.14f, h * 0.39f)
                            lineTo(w * 0.24f, h * 0.28f)
                            close()
                        }
                        drawPath(india, color = Color.White)
                        drawPath(india, color = Color(0xFF93C5FD), style = Stroke(width = 2.dp.toPx()))

                        // Andaman & Nicobar indicator
                        drawOval(
                            color = Color.White,
                            topLeft = Offset(w * 0.82f, h * 0.78f),
                            size = androidx.compose.ui.geometry.Size(10.dp.toPx(), 42.dp.toPx())
                        )

                        // Draw all filtered subject pins
                        filteredPlaces.forEach { place ->
                            val px = w * place.normX
                            val py = h * place.normY
                            val active = place.id == selectedPlace?.id
                            if (active) {
                                drawCircle(
                                    color = place.subject.color.copy(alpha = 0.24f),
                                    radius = 16.dp.toPx(),
                                    center = Offset(px, py)
                                )
                            }
                            drawCircle(
                                color = place.subject.color,
                                radius = if (active) 7.5.dp.toPx() else 4.8.dp.toPx(),
                                center = Offset(px, py)
                            )
                            drawCircle(Color.White, radius = 1.8.dp.toPx(), center = Offset(px, py))
                        }
                    }

                    // Active pin floating badge
                    selectedPlace?.let { p ->
                        Row(
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(8.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(Color.White.copy(alpha = 0.95f))
                                .border(1.dp, p.subject.color.copy(alpha = 0.4f), RoundedCornerShape(8.dp))
                                .padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Box(modifier = Modifier.size(7.dp).clip(CircleShape).background(p.subject.color))
                            Text(p.name, fontSize = 11.sp, fontWeight = FontWeight.Bold, color = WorkspaceInk)
                        }
                    }

                    // Color Legend Strip
                    Row(
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .fillMaxWidth()
                            .background(Color.White.copy(alpha = 0.9f))
                            .horizontalScroll(rememberScrollState())
                            .padding(horizontal = 10.dp, vertical = 5.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        AtlasSubject.entries.filter { it != AtlasSubject.ALL }.forEach { s ->
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Box(modifier = Modifier.size(7.dp).clip(CircleShape).background(s.color))
                                Text(s.label, fontSize = 10.sp, color = WorkspaceInk, fontWeight = FontWeight.Medium)
                            }
                        }
                    }
                }
            }
        }

        // Full Detailed Place Card (UPSCIAS-style breakdown)
        selectedPlace?.let { place ->
            item {
                WorkspaceCardBox {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        WorkspacePillBadge(
                            text = "${place.subject.label} · ${place.subTag}",
                            textColor = place.subject.color,
                            bgColor = place.subject.tint,
                            dotColor = place.subject.color
                        )
                        Text(place.metric, fontSize = 11.sp, fontWeight = FontWeight.Bold, color = WorkspacePrimary)
                    }
                    Spacer(Modifier.height(8.dp))
                    Text(place.name, style = WorkspaceTypography.headlineMedium)
                    Text("${place.state}  ·  ${place.coordinates}", style = WorkspaceTypography.bodyMedium)

                    Spacer(Modifier.height(10.dp))
                    HorizontalDivider(color = WorkspaceDivider)
                    Spacer(Modifier.height(10.dp))

                    Text("WHY IT MATTERS", style = WorkspaceTypography.labelMedium)
                    Spacer(Modifier.height(4.dp))
                    Text(place.whyItMatters, style = WorkspaceTypography.bodyLarge)

                    Spacer(Modifier.height(10.dp))
                    Text("PRELIMS POINTERS", style = WorkspaceTypography.labelMedium)
                    Spacer(Modifier.height(4.dp))
                    place.prelimsPointers.forEach { ptr ->
                        Text(
                            text = "• $ptr",
                            style = WorkspaceTypography.bodyLarge.copy(fontSize = 13.sp),
                            modifier = Modifier.padding(vertical = 2.dp)
                        )
                    }

                    Spacer(Modifier.height(10.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(place.subject.tint)
                            .border(1.dp, place.subject.color.copy(alpha = 0.25f), RoundedCornerShape(10.dp))
                            .padding(10.dp)
                    ) {
                        Text(
                            text = "Mains Link: ${place.mainsAngle}",
                            fontSize = 12.sp,
                            color = WorkspaceInk,
                            fontWeight = FontWeight.Medium
                        )
                    }

                    Spacer(Modifier.height(10.dp))
                    Button(
                        onClick = { onNavigate(place.linkedTab) },
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = place.subject.color),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Default.Link, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(place.linkedLabel, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }

        // Scrollable Place Directory
        item {
            Text(
                text = "ALL MATCHING PLACES (${filteredPlaces.size})",
                style = WorkspaceTypography.labelMedium
            )
        }
        items(filteredPlaces, key = { it.id }) { place ->
            val active = place.id == selectedPlace?.id
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(if (active) place.subject.tint else WorkspaceCard)
                    .border(
                        width = if (active) 1.5.dp else 1.dp,
                        color = if (active) place.subject.color else WorkspaceBorder,
                        shape = RoundedCornerShape(12.dp)
                    )
                    .clickable { selectedPlace = place }
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(10.dp)
                        .clip(CircleShape)
                        .background(place.subject.color)
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(place.name, style = WorkspaceTypography.titleMedium)
                    Text(
                        "${place.subject.label} · ${place.state} · ${place.subTag}",
                        style = WorkspaceTypography.labelSmall,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Text(place.metric, fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = place.subject.color)
            }
        }
    }
}

package com.custom.upscprep

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.time.LocalDate
import java.time.temporal.ChronoUnit

// ==================== 1. RELATIVE 3-YEAR BOOK COMBINATIONS ====================
data class RelativeBookWindow(
    val id: String,
    val shortChip: String,
    val phaseLabel: String,
    val startMonth: Int,
    val endMonth: Int,
    val pairingRuleTitle: String,
    val exactBookCombination: String,
    val exactChaptersAndOmissions: String,
    val newspaperAndSkillPair: String
)

object ManualCurriculumSchedule {
    val allWindows = listOf(
        RelativeBookWindow(
            id = "m1_2",
            shortChip = "M1–2",
            phaseLabel = "Months 1–2 • Foundation Step 1 (Polity Base)",
            startMonth = 1,
            endMonth = 2,
            pairingRuleTitle = "Single-Stream NCERT + Daily Newspaper (1.5–2 Hrs)",
            exactBookCombination = "Class 11 NCERT: Indian Constitution at Work + The Hindu",
            exactChaptersAndOmissions = "All 10 Chapters. Strictly omit Class 6–10 Social Science NCERTs & do NOT open Laxmikanth yet.",
            newspaperAndSkillPair = "Read The Hindu independently (35m) → AI extraction into GS1–GS4 Master Docs (10m) → Manual edit (10m)."
        ),
        RelativeBookWindow(
            id = "m3_4",
            shortChip = "M3–4",
            phaseLabel = "Months 3–4 • Foundation Step 2 (Polity Theory + Economy)",
            startMonth = 3,
            endMonth = 4,
            pairingRuleTitle = "Polity Theory + Macro/Indian Economy Base",
            exactBookCombination = "Class 11 NCERT: Political Theory + Indian Economic Development + Class 12: Introductory Macroeconomics",
            exactChaptersAndOmissions = "Political Theory (All 8 Ch) + Indian Eco Dev (All 10 Ch) + Class 12 Macro (Ch. 2, 3, 5, 6 ONLY).",
            newspaperAndSkillPair = "Daily The Hindu + Weekly Sunday PIB Explainers (20m) + start saving real IAS/IPS examples in GS4_Master."
        ),
        RelativeBookWindow(
            id = "m5_6",
            shortChip = "M5–6",
            phaseLabel = "Months 5–6 • Foundation Step 3 (Geography, History & Env)",
            startMonth = 5,
            endMonth = 6,
            pairingRuleTitle = "Geography + Atlas + TN History + Fine Arts + Environment",
            exactBookCombination = "All 4 Geography NCERTs + Oxford Student Atlas + Tamil Nadu Class 11 History (Vol 1 & 2) + Class 11 Fine Arts + Class 12 Biology (Ch 13–16)",
            exactChaptersAndOmissions = "Class 11 Physical Geo (16 Ch) + India Physical (7 Ch) + TN History Vol 1 & 2 + Indian Art (8 Ch) + Bio Environment (Ch 13–16 ONLY).",
            newspaperAndSkillPair = "Daily The Hindu + 15-min Sunday Atlas mapping + consolidate all Foundation margin notes before Standard Books."
        ),
        RelativeBookWindow(
            id = "m7_18",
            shortChip = "M7–18",
            phaseLabel = "Months 7–18 • Year-1 Standard Books & Optional Paper 1",
            startMonth = 7,
            endMonth = 18,
            pairingRuleTitle = "Two-Block Pairing: 1 GS Standard Book (2h) + 1 Maths Optional Unit (1.5h)",
            exactBookCombination = "GS: Laxmikanth + Spectrum + PMF IAS Env + G.C. Leong (Pt 2) + Vivek Singh + Nitin Singhania (9 Ch) | Maths P1: Schaum's + Malik-Arora + Raisinghania + Krishna",
            exactChaptersAndOmissions = "Spectrum Units 3–9 + Appendices; Singhania ONLY 9 selected chapters; G.C. Leong Ch 13–25 only; Maths Paper 1 all 6 units + PYQs.",
            newspaperAndSkillPair = "Daily The Hindu (45m) + lock Maths Paper 1 Theorem & Formula Register."
        ),
        RelativeBookWindow(
            id = "m19_22",
            shortChip = "M19–22",
            phaseLabel = "Months 19–22 • Mains Completion & Optional Paper 2",
            startMonth = 19,
            endMonth = 22,
            pairingRuleTitle = "Two-Block Pairing: GS Mains/Ethics (2.5h) + Maths Paper 2 (1.5h)",
            exactBookCombination = "GS: Lexicon Ethics + 2nd ARC (1,4,10,12) + Ashok Kumar Security + Vision Post-Ind/World/IR | Maths P2: Gallian + Raisinghania PDE/Fluid + Kanti Swarup LPP + Jain/Iyengar",
            exactChaptersAndOmissions = "100% first reading of all GS1–GS4 & all 13 Maths Optional units finished by Month 22.",
            newspaperAndSkillPair = "Daily The Hindu + PRS Bill Summaries + MEA Country Briefs + lock Maths Paper 2 Formula Register."
        ),
        RelativeBookWindow(
            id = "m23_36",
            shortChip = "M23–36",
            phaseLabel = "Months 23–36 • 4 Full Revision Cycles, Mains & Prelims Strike",
            startMonth = 23,
            endMonth = 36,
            pairingRuleTitle = "Revision Cycles 1–4 + 24 Full Mains Tests + 45 Prelims Mocks",
            exactBookCombination = "1-Page GS1–GS4 Micro-Notes + Maths Paper 1 & 2 Formula Registers + PT/Mains 365 + Mistake Logbook",
            exactChaptersAndOmissions = "Zero new books. Months 23–32: 3 Revisions + Mains/Optional tests. Months 33–36: 100% Prelims + CSAT PYQs + 72-Hr Mistake Logbook.",
            newspaperAndSkillPair = "Merge personal GS1–GS4 master docs with PT/Mains 365 and revise 3 times."
        )
    )

    fun getWindowForMonth(monthNumber: Int): RelativeBookWindow {
        return allWindows.firstOrNull { monthNumber in it.startMonth..it.endMonth } ?: allWindows.first()
    }
}

@Composable
fun ManualBookCombinationCard(repo: AppRepository, learningMode: LearningMode) {
    val currentMonth = remember { repo.getCurrentJourneyMonth() }
    val defaultWindow = remember { ManualCurriculumSchedule.getWindowForMonth(currentMonth) }
    var selectedWindow by remember { mutableStateOf(defaultWindow) }

    var pass1StoryDone by remember { mutableStateOf(false) }
    var pass2PencilAtlasDone by remember { mutableStateOf(false) }
    var pass3MarginBulletsDone by remember { mutableStateOf(false) }

    Card(colors = CardDefaults.cardColors(containerColor = Color(0xFF1E293B)), shape = RoundedCornerShape(16.dp)) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("📚 Active 3-Year Book Combination", fontWeight = FontWeight.Bold, color = Color(0xFF38BDF8), fontSize = 15.sp)
                Text("Month $currentMonth of 36", color = Color(0xFF4ADE80), fontSize = 11.sp, fontWeight = FontWeight.Bold)
            }

            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                ManualCurriculumSchedule.allWindows.forEach { win ->
                    FilterChip(
                        selected = selectedWindow.id == win.id,
                        onClick = { selectedWindow = win },
                        label = { Text(win.shortChip, fontSize = 10.sp) }
                    )
                }
            }

            Column(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).background(Color(0xFF0F172A)).padding(10.dp),
                verticalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Text(selectedWindow.phaseLabel, color = Color(0xFFFDE047), fontWeight = FontWeight.Bold, fontSize = 12.sp)
                Text("🔗 Pairing Rule: ${selectedWindow.pairingRuleTitle}", color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 12.sp)
                Text("📖 Exact Books: ${selectedWindow.exactBookCombination}", color = Color(0xFF4ADE80), fontSize = 12.sp)
                Text("✂️ Scope & Anti-Overload: ${selectedWindow.exactChaptersAndOmissions}", color = Color(0xFFCBD5E1), fontSize = 11.sp)
                Text("📰 Newspaper Pair: ${selectedWindow.newspaperAndSkillPair}", color = Color(0xFF94A3B8), fontSize = 11.sp)
            }

            Text(
                if (learningMode == LearningMode.VIDEO)
                    "🎥 Video-First Protocol: Book-First (20m) → Targeted Educator Video (20m, Zero-Clash) → Closed-Book Recall"
                else
                    "📖 3-Pass Novel Reading Protocol (Today's Chapter):",
                color = Color(0xFF38BDF8), fontWeight = FontWeight.SemiBold, fontSize = 12.sp
            )

            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.clickable { pass1StoryDone = !pass1StoryDone }) {
                Checkbox(checked = pass1StoryDone, onCheckedChange = { pass1StoryDone = it })
                Text("Pass 1: Pure Story Flow (20–25 pages, ZERO pen/highlighter)", color = Color.White, fontSize = 12.sp)
            }
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.clickable { pass2PencilAtlasDone = !pass2PencilAtlasDone }) {
                Checkbox(checked = pass2PencilAtlasDone, onCheckedChange = { pass2PencilAtlasDone = it })
                Text("Pass 2: Atlas Open + Pencil Underline Definitions & Articles", color = Color.White, fontSize = 12.sp)
            }
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.clickable { pass3MarginBulletsDone = !pass3MarginBulletsDone }) {
                Checkbox(checked = pass3MarginBulletsDone, onCheckedChange = { pass3MarginBulletsDone = it })
                Text("Pass 3: Write 3–4 Bullet Margin Summary (No separate thick notebook)", color = Color.White, fontSize = 12.sp)
            }
        }
    }
}

// ==================== 2. DYNAMIC 3-YEAR GATE REBALANCER ====================
@Composable
fun DynamicScheduleRebalancerCard(repo: AppRepository, subjectTracks: List<SubjectTrack>) {
    var missedDaysText by remember { mutableStateOf("0") }
    val gate1Deadline = remember { runCatching { LocalDate.parse(repo.journeyStartDateIso).plusMonths(6) }.getOrDefault(LocalDate.now().plusMonths(6)) }
    val daysToGate1 = ChronoUnit.DAYS.between(LocalDate.now(), gate1Deadline).coerceAtLeast(1)
    val missedDays = missedDaysText.toIntOrNull()?.coerceAtLeast(0) ?: 0

    val allChapters = subjectTracks.flatMap { it.chapters }
    val remaining = allChapters.count { it.progressPercent < 100 }
    val dailyHoursAdjustment = (missedDays * 0.25f).coerceAtMost(2.0f)

    Card(colors = CardDefaults.cardColors(containerColor = Color(0xFF1E293B)), shape = RoundedCornerShape(16.dp)) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("🔄 Dynamic Schedule Rebalancer (3-Year Gate)", fontWeight = FontWeight.Bold, color = Color(0xFFFBBF24), fontSize = 15.sp)
            Text("Foundation Gate (Month 6): $gate1Deadline ($daysToGate1 days left) • Pending units: $remaining", color = Color(0xFFCBD5E1), fontSize = 11.sp)
            OutlinedTextField(
                value = missedDaysText,
                onValueChange = { missedDaysText = it },
                label = { Text("Missed Days This Month") },
                modifier = Modifier.fillMaxWidth()
            )
            Text(
                if (missedDays == 0) {
                    "✓ On track! Keep steady micro-consistency (never skip 2 days in a row)."
                } else {
                    "Recovery Plan: Add +${String.format("%.2f", dailyHoursAdjustment)} hrs/day across next 10 days OR start with just a 10-min return block today."
                },
                color = if (missedDays == 0) Color(0xFF4ADE80) else Color(0xFFFDE047),
                fontSize = 12.sp
            )
        }
    }
}

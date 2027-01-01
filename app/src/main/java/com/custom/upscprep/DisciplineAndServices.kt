package com.custom.upscprep

import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.app.usage.UsageStatsManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.graphics.PixelFormat
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.provider.Settings
import android.view.Gravity
import android.view.WindowManager
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.app.NotificationCompat
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.provideContent
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Column
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.YearMonth
import java.time.temporal.TemporalAdjusters
import java.util.Calendar
import java.util.concurrent.TimeUnit

enum class RankPeriod(val title: String, val badgeName: String, val stickerEmoji: String) {
    WEEKLY("Weekly", "Sprint Crown", "⚡"),
    MONTHLY("Monthly", "Vanguard Crest", "🛡"),
    HALF_YEARLY("Half-Yearly", "Phoenix Emblem", "🔥"),
    YEARLY("Yearly", "Grand Sovereign", "👑")
}

data class RankedStudent(
    val name: String,
    val isCurrentUser: Boolean,
    val totalCompositeScore: Int,
    val integrityPoints: Float,
    val lifetimeIntegrityDrops: Int,
    val avgDistractionPercent: Float,
    val sleepDeviationHours: Float,
    val avgSleepHours: Float
)

object RankingEngine {
    // Strict optimal retention sleep window: 6h to 8h +- 15 mins (5.75h to 8.25h)
    fun computeSleepDeviation(hours: Float): Float {
        return when {
            hours in 5.75f..8.25f -> 0.0f
            hours < 5.75f -> 5.75f - hours
            else -> hours - 8.25f
        }
    }

    fun calculateUserCompositeScore(
        repo: AppRepository,
        metrics: List<DailyMetricRecord>,
        chaptersMastered: Int,
        prelimsMockMarksPercent: Float,
        mainsMarksPercent: Float,
        pyqMarksPercent: Float,
        accuracyPercent: Float
    ): RankedStudent {
        // 1. Study & Daily Consistency across ALL days (Max 350 pts)
        val avgStudy = if (metrics.isEmpty()) 70f else metrics.map { it.studyPercent }.average().toFloat()
        val avgDailyTasks = if (metrics.isEmpty()) 75f else metrics.map { (it.tasksCompletedCount / 4f) * 100f }.average().toFloat()
        val studyScore = (((avgStudy * 0.6f + avgDailyTasks * 0.4f) / 100f) * 300f) + (chaptersMastered * 10f).coerceAtMost(50f)

        // 2. Sleep Retention Score across ALL days (Max 300 pts — full inside 5.75h..8.25h)
        val avgSleep = if (metrics.isEmpty()) 7.0f else metrics.map { it.sleepHours }.average().toFloat()
        val sleepScore = if (metrics.isEmpty()) 300f else {
            metrics.map { rec ->
                val dev = computeSleepDeviation(rec.sleepHours)
                (300f - (dev * 120f)).coerceIn(0f, 300f)
            }.average().toFloat()
        }

        // 3. Mocks, Mains, PYQs & Accuracy (Max 250 pts)
        val examAvg = (prelimsMockMarksPercent + mainsMarksPercent + pyqMarksPercent + accuracyPercent) / 4f
        val examScore = (examAvg / 100f) * 250f

        // 4. Minus Distraction & Vitality Habits (Max 100 pts - Distraction Deduction)
        val avgDistraction = if (metrics.isEmpty()) 10f else metrics.map { it.distractionPercent }.average().toFloat()
        val habitScore = if (metrics.isEmpty()) 80f else {
            metrics.map { r ->
                (((if (r.sunlightDone) 1 else 0) + (if (r.exerciseDone) 1 else 0) + (if (r.bathDone) 1 else 0)) / 3f) * 100f
            }.average().toFloat()
        }
        val netDistractionScore = (habitScore - (avgDistraction * 1.2f)).coerceIn(-60f, 100f)
        val totalPoints = (studyScore + sleepScore + examScore + netDistractionScore).toInt().coerceIn(0, 1000)

        return RankedStudent(
            name = "You (Aspirant)",
            isCurrentUser = true,
            totalCompositeScore = totalPoints,
            integrityPoints = repo.integrityPoints,
            lifetimeIntegrityDrops = repo.totalIntegrityDropsCount,
            avgDistractionPercent = avgDistraction,
            sleepDeviationHours = computeSleepDeviation(avgSleep),
            avgSleepHours = avgSleep
        )
    }

    fun getNextUpdateScheduleText(period: RankPeriod, now: LocalDateTime = LocalDateTime.now()): String {
        return when (period) {
            RankPeriod.WEEKLY -> {
                var nextSunday = now.with(TemporalAdjusters.nextOrSame(DayOfWeek.SUNDAY))
                    .withHour(10).withMinute(30).withSecond(0)
                if (!nextSunday.isAfter(now)) nextSunday = nextSunday.plusWeeks(1)
                "Updates Sunday, ${nextSunday.toLocalDate()} at 10:30 AM"
            }
            RankPeriod.MONTHLY -> {
                val lastDay = YearMonth.from(now).atEndOfMonth()
                "Updates on Month-End: $lastDay (11:59 PM)"
            }
            RankPeriod.HALF_YEARLY -> {
                val june30 = LocalDate.of(now.year, 6, 30)
                val target = if (!now.toLocalDate().isAfter(june30)) june30 else LocalDate.of(now.year, 12, 31)
                "Updates Half-Yearly on: $target"
            }
            RankPeriod.YEARLY -> {
                val dec31 = LocalDate.of(now.year, 12, 31)
                "Updates Yearly on: $dec31"
            }
        }
    }

    fun buildLeaderboard(period: RankPeriod, userEntry: RankedStudent): List<RankedStudent> {
        val bonus = when (period) {
            RankPeriod.WEEKLY -> 0
            RankPeriod.MONTHLY -> 12
            RankPeriod.HALF_YEARLY -> 24
            RankPeriod.YEARLY -> 35
        }
        val allStudents = listOf(
            RankedStudent("Aarav Sharma", false, (915 + bonus).coerceAtMost(995), 100f, 0, 6.5f, 0.0f, 7.1f),
            RankedStudent("Ananya Verma", false, (880 + bonus).coerceAtMost(985), 100f, 0, 8.0f, 0.0f, 6.8f),
            RankedStudent("Rohan Kulkarni", false, userEntry.totalCompositeScore, 100f, 0, 9.0f, 0.0f, 7.0f),
            RankedStudent("Priya Nair", false, (790 + bonus).coerceAtMost(940), 95f, 1, 12.0f, 0.25f, 5.5f),
            userEntry
        )

        // Exact 5-Step Tie-Breaker Chain
        return allStudents.sortedWith(
            compareByDescending<RankedStudent> { it.totalCompositeScore }
                .thenByDescending { it.integrityPoints }
                .thenBy { it.lifetimeIntegrityDrops }
                .thenBy { it.avgDistractionPercent }
                .thenBy { it.sleepDeviationHours }
        )
    }
}

object GeminiAiClient {
    private val client = OkHttpClient.Builder()
        .connectTimeout(25, TimeUnit.SECONDS)
        .readTimeout(45, TimeUnit.SECONDS)
        .build()

    suspend fun askGemini(
        apiKey: String,
        prompt: String,
        uploadedResearchMaterial: String = ""
    ): String = withContext(Dispatchers.IO) {
        if (apiKey.isBlank()) {
            return@withContext "⚠ Add your free Google AI Studio Gemini API Key in Tab 6 (Ranks/AI) to run live AI briefings, PYQ generators, and evaluations."
        }
        try {
            val enrichedPrompt = buildString {
                appendLine(AspirantCognitiveProfile.PERSONALITY_SYSTEM_CONTEXT)
                if (uploadedResearchMaterial.isNotBlank()) {
                    appendLine("\n=== USER'S UPLOADED RESEARCH MATERIAL (PRIORITIZE & GROUND ANSWERS HERE + WEB KNOWLEDGE) ===")
                    appendLine(uploadedResearchMaterial.take(4000))
                }
                appendLine("\n=== TASK ===")
                appendLine(prompt)
            }

            // Fixed: removed duplicated https://
            val url = "https://generativelanguage.googleapis.com/v1beta/models/gemini-2.5-flash:generateContent?key=$apiKey"
            val bodyJson = JSONObject().apply {
                put("contents", JSONArray().put(JSONObject().apply {
                    put("parts", JSONArray().put(JSONObject().put("text", enrichedPrompt)))
                }))
            }
            val request = Request.Builder()
                .url(url)
                .post(bodyJson.toString().toRequestBody("application/json".toMediaType()))
                .build()
            client.newCall(request).execute().use { resp ->
                val raw = resp.body?.string() ?: return@withContext "Empty response from Gemini."
                if (!resp.isSuccessful) {
                    return@withContext "Gemini API Error (${resp.code}): ${raw.take(300)}"
                }
                val json = JSONObject(raw)
                json.getJSONArray("candidates")
                    .getJSONObject(0)
                    .getJSONObject("content")
                    .getJSONArray("parts")
                    .getJSONObject(0)
                    .getString("text")
            }
        } catch (e: Exception) {
            "AI Connection Notice: ${e.localizedMessage ?: "Check internet & API key"}"
        }
    }
}

object DisciplineNotifications {
    const val CHANNEL_ID = "upsc_discipline_channel"

    fun ensureChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val mgr = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            val channel = NotificationChannel(
                CHANNEL_ID,
                "UPSC Discipline Alerts",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Daily bedtime, study streak, and mock test reminders"
            }
            mgr.createNotificationChannel(channel)
        }
    }

    fun sendNotification(context: Context, id: Int, title: String, message: String) {
        ensureChannel(context)
        val mgr = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val openIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pi = PendingIntent.getActivity(
            context,
            id,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setContentTitle(title)
            .setContentText(message)
            .setStyle(NotificationCompat.BigTextStyle().bigText(message))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setContentIntent(pi)
            .setAutoCancel(true)
            .build()
        runCatching { mgr.notify(id, notification) }
    }
}

class DisciplineWorker(appContext: Context, params: WorkerParameters) : CoroutineWorker(appContext, params) {
    override suspend fun doWork(): Result {
        val repo = AppRepository(applicationContext)
        val now = LocalTime.now()
        val today = LocalDate.now()
        val tomorrowIso = today.plusDays(1).toString()

        val bedtime = LocalTime.of(repo.targetBedtimeHour, repo.targetBedtimeMinute)
        val todayMetric = repo.loadAllMetrics().firstOrNull { it.dateIso == today.toString() }

        if (now.isAfter(bedtime.minusMinutes(30)) && now.isBefore(bedtime.plusMinutes(30))) {
            DisciplineNotifications.sendNotification(
                applicationContext,
                1001,
                "Bedtime Wind-Down",
                "Target sleep is ${repo.targetBedtimeHour}:${repo.targetBedtimeMinute.toString().padStart(2, '0')}. Log today's study and plan for $tomorrowIso."
            )
        }

        if (todayMetric == null && now.hour >= 19) {
            DisciplineNotifications.sendNotification(
                applicationContext,
                1002,
                "Daily Check-in Pending",
                "You haven't logged today's study, sleep, or distraction percentage yet. Keep your ${repo.streakDays}-day streak alive."
            )
        }

        if (repo.mandatoryFixedTestDoneDate != today.toString() && now.hour in 17..21) {
            DisciplineNotifications.sendNotification(
                applicationContext,
                1003,
                "Daily Strict Test Reminder",
                "Complete your fixed anti-cheat Prelims drill today to protect your Integrity Score."
            )
        }

        return Result.success()
    }

    companion object {
        private const val WORK_NAME = "upsc_discipline_periodic_work"

        fun schedulePeriodicChecks(context: Context) {
            val request = PeriodicWorkRequestBuilder<DisciplineWorker>(2, TimeUnit.HOURS).build()
            WorkManager.getInstance(context).enqueueUniquePeriodicWork(
                WORK_NAME,
                ExistingPeriodicWorkPolicy.KEEP,
                request
            )
        }
    }
}

class AlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val title = intent.getStringExtra("title") ?: "UPSC Study Alarm"
        val message = intent.getStringExtra("message") ?: "Time for your scheduled study sprint."
        DisciplineNotifications.sendNotification(context, 2001, title, message)
    }

    companion object {
        fun scheduleDailyBedtimeAlarm(context: Context, hour: Int, minute: Int) {
            val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
            val intent = Intent(context, AlarmReceiver::class.java).apply {
                putExtra("title", "Sleep Discipline Alert")
                putExtra("message", "Protect your 6–8h retention window. Put the phone away and rest.")
            }
            val pendingIntent = PendingIntent.getBroadcast(
                context,
                2001,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            val cal = Calendar.getInstance().apply {
                set(Calendar.HOUR_OF_DAY, hour)
                set(Calendar.MINUTE, minute)
                set(Calendar.SECOND, 0)
                if (timeInMillis <= System.currentTimeMillis()) {
                    add(Calendar.DAY_OF_YEAR, 1)
                }
            }
            runCatching {
                alarmManager.setInexactRepeating(
                    AlarmManager.RTC_WAKEUP,
                    cal.timeInMillis,
                    AlarmManager.INTERVAL_DAY,
                    pendingIntent
                )
            }
        }
    }
}

class AppBlockerMonitorService : Service() {
    private val handler = Handler(Looper.getMainLooper())
    private var windowManager: WindowManager? = null
    private var overlayView: LinearLayout? = null
    private lateinit var repo: AppRepository

    private val checkRunnable = object : Runnable {
        override fun run() {
            if (::repo.isInitialized && repo.blockerEnabled) {
                val fgPkg = getForegroundPackageName()
                if (fgPkg != null && fgPkg in repo.blockedPackages) {
                    showBlockOverlay(fgPkg)
                } else {
                    removeBlockOverlay()
                }
            } else {
                removeBlockOverlay()
            }
            handler.postDelayed(this, 3000L)
        }
    }

    override fun onCreate() {
        super.onCreate()
        repo = AppRepository(applicationContext)
        windowManager = getSystemService(Context.WINDOW_SERVICE) as WindowManager
        handler.post(checkRunnable)
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        return START_STICKY
    }

    override fun onDestroy() {
        handler.removeCallbacks(checkRunnable)
        removeBlockOverlay()
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    private fun getForegroundPackageName(): String? {
        val usm = getSystemService(Context.USAGE_STATS_SERVICE) as? UsageStatsManager ?: return null
        val end = System.currentTimeMillis()
        val start = end - 10_000L
        val stats = runCatching {
            usm.queryUsageStats(UsageStatsManager.INTERVAL_DAILY, start, end)
        }.getOrNull() ?: return null
        return stats.maxByOrNull { it.lastTimeUsed }?.packageName
    }

    private fun showBlockOverlay(packageName: String) {
        if (overlayView != null) return
        if (!Settings.canDrawOverlays(this)) {
            DisciplineNotifications.sendNotification(
                this,
                3001,
                "Distraction App Detected",
                "Close $packageName and return to your UPSC study plan."
            )
            return
        }

        val container = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(48, 48, 48, 48)
            setBackgroundColor(android.graphics.Color.parseColor("#E60F172A"))
        }

        val title = TextView(this).apply {
            text = "Focus Lock Active"
            textSize = 22f
            setTextColor(android.graphics.Color.parseColor("#F8FAFC"))
            gravity = Gravity.CENTER
        }
        val subtitle = TextView(this).apply {
            text = "Blocked app detected ($packageName).\nReturn to UPSC Prep Pro."
            textSize = 15f
            setTextColor(android.graphics.Color.parseColor("#CBD5E1"))
            gravity = Gravity.CENTER
            setPadding(0, 20, 0, 32)
        }
        val backBtn = Button(this).apply {
            text = "Return to Study"
            setOnClickListener {
                removeBlockOverlay()
                val home = Intent(this@AppBlockerMonitorService, MainActivity::class.java).apply {
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                }
                startActivity(home)
            }
        }

        container.addView(title)
        container.addView(subtitle)
        container.addView(backBtn)

        val layoutType = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
        } else {
            @Suppress("DEPRECATION")
            WindowManager.LayoutParams.TYPE_PHONE
        }

        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.MATCH_PARENT,
            layoutType,
            WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT
        )

        runCatching {
            windowManager?.addView(container, params)
            overlayView = container
        }
    }

    private fun removeBlockOverlay() {
        overlayView?.let { view ->
            runCatching { windowManager?.removeView(view) }
            overlayView = null
        }
    }
}

class StreakWidget : GlanceAppWidget() {
    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val repo = AppRepository(context)
        val streak = repo.streakDays
        val integrity = repo.integrityPoints.toInt()

        provideContent {
            Column(
                modifier = GlanceModifier
                    .fillMaxSize()
                    .background(Color(0xFF0F172A))
                    .padding(12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "🔥 $streak-Day Streak",
                    style = TextStyle(
                        color = ColorProvider(Color(0xFFFBBF24)),
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold
                    )
                )
                Spacer(modifier = GlanceModifier.height(4.dp))
                Text(
                    text = "Integrity: $integrity/100 • UPSC Prep Pro",
                    style = TextStyle(
                        color = ColorProvider(Color(0xFFE2E8F0)),
                        fontSize = 12.sp
                    )
                )
            }
        }
    }
}

class StreakWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = StreakWidget()
}

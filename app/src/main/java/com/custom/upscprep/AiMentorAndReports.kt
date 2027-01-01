package com.custom.upscprep

import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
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
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.TimeUnit

// =====================================================================
// AI PROVIDER CONFIGURATION (Saved locally on device, never in GitHub!)
// =====================================================================

enum class AiProvider(val displayName: String, val model: String, val keyHint: String) {
    GEMINI("Google Gemini", "gemini-2.5-flash", "AIza..."),
    GROQ("Groq (Fast)", "llama-3.3-70b-versatile", "gsk_..."),
    OPENAI("OpenAI", "gpt-4o-mini", "sk-...")
}

data class AiChatMessage(
    val id: String,
    val isUser: Boolean,
    val text: String,
    val tag: String = "Mentor"
)

class AiConfigStorage(context: Context) {
    private val prefs = context.getSharedPreferences("upsc_ai_mentor_prefs", Context.MODE_PRIVATE)

    fun saveProvider(provider: AiProvider) {
        prefs.edit().putString("provider", provider.name).apply()
    }

    fun getProvider(): AiProvider {
        val raw = prefs.getString("provider", AiProvider.GEMINI.name) ?: AiProvider.GEMINI.name
        return runCatching { AiProvider.valueOf(raw) }.getOrDefault(AiProvider.GEMINI)
    }

    fun saveApiKey(provider: AiProvider, key: String) {
        prefs.edit().putString("key_${provider.name}", key.trim()).apply()
    }

    fun getApiKey(provider: AiProvider): String {
        return prefs.getString("key_${provider.name}", "")?.trim().orEmpty()
    }
}

// =====================================================================
// MULTI-PROVIDER REST CLIENT (Gemini + Groq + OpenAI using OkHttp)
// =====================================================================

object AiMentorApiClient {
    private val client = OkHttpClient.Builder()
        .connectTimeout(25, TimeUnit.SECONDS)
        .readTimeout(45, TimeUnit.SECONDS)
        .writeTimeout(25, TimeUnit.SECONDS)
        .build()

    private val jsonMediaType = "application/json; charset=utf-8".toMediaType()

    suspend fun generateAnalysis(
        provider: AiProvider,
        apiKey: String,
        systemPrompt: String,
        userPrompt: String
    ): Result<String> = withContext(Dispatchers.IO) {
        if (apiKey.isBlank()) {
            return@withContext Result.failure(
                IllegalArgumentException("No API key saved for ${provider.displayName}. Tap API Settings to add one.")
            )
        }
        try {
            when (provider) {
                AiProvider.GEMINI -> callGemini(apiKey, systemPrompt, userPrompt)
                AiProvider.GROQ -> callOpenAiCompatible(
                    url = "https://api.groq.com/openai/v1/chat/completions",
                    model = provider.model,
                    apiKey = apiKey,
                    systemPrompt = systemPrompt,
                    userPrompt = userPrompt
                )
                AiProvider.OPENAI -> callOpenAiCompatible(
                    url = "https://api.openai.com/v1/chat/completions",
                    model = provider.model,
                    apiKey = apiKey,
                    systemPrompt = systemPrompt,
                    userPrompt = userPrompt
                )
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private fun callGemini(
        apiKey: String,
        systemPrompt: String,
        userPrompt: String
    ): Result<String> {
        // FIXED: clean valid Gemini v1beta endpoint
        val url = "https://generativelanguage.googleapis.com/v1beta/models/gemini-2.5-flash:generateContent?key=$apiKey"

        val bodyJson = JSONObject().apply {
            put("system_instruction", JSONObject().apply {
                put("parts", JSONArray().put(JSONObject().put("text", systemPrompt)))
            })
            put("contents", JSONArray().put(
                JSONObject().apply {
                    put("role", "user")
                    put("parts", JSONArray().put(JSONObject().put("text", userPrompt)))
                }
            ))
            put("generationConfig", JSONObject().apply {
                put("temperature", 0.45)
                put("maxOutputTokens", 1024)
            })
        }

        val request = Request.Builder()
            .url(url)
            .post(bodyJson.toString().toRequestBody(jsonMediaType))
            .build()

        client.newCall(request).execute().use { response ->
            val raw = response.body?.string().orEmpty()
            if (!response.isSuccessful) {
                val errMsg = runCatching {
                    JSONObject(raw).optJSONObject("error")?.optString("message")
                }.getOrNull().orEmpty().ifBlank { "HTTP ${response.code}: $raw" }
                return Result.failure(RuntimeException("Gemini error: $errMsg"))
            }
            val parsed = JSONObject(raw)
            val text = parsed
                .optJSONArray("candidates")
                ?.optJSONObject(0)
                ?.optJSONObject("content")
                ?.optJSONArray("parts")
                ?.optJSONObject(0)
                ?.optString("text")
                .orEmpty()
            return if (text.isNotBlank()) Result.success(text.trim())
            else Result.failure(RuntimeException("Gemini returned an empty response."))
        }
    }

    private fun callOpenAiCompatible(
        url: String,
        model: String,
        apiKey: String,
        systemPrompt: String,
        userPrompt: String
    ): Result<String> {
        val messages = JSONArray()
            .put(JSONObject().put("role", "system").put("content", systemPrompt))
            .put(JSONObject().put("role", "user").put("content", userPrompt))

        val bodyJson = JSONObject().apply {
            put("model", model)
            put("messages", messages)
            put("temperature", 0.45)
            put("max_tokens", 1024)
        }

        val request = Request.Builder()
            .url(url)
            .addHeader("Authorization", "Bearer $apiKey")
            .addHeader("Content-Type", "application/json")
            .post(bodyJson.toString().toRequestBody(jsonMediaType))
            .build()

        client.newCall(request).execute().use { response ->
            val raw = response.body?.string().orEmpty()
            if (!response.isSuccessful) {
                val errMsg = runCatching {
                    JSONObject(raw).optJSONObject("error")?.optString("message")
                }.getOrNull().orEmpty().ifBlank { "HTTP ${response.code}: $raw" }
                return Result.failure(RuntimeException("API error: $errMsg"))
            }
            val text = JSONObject(raw)
                .optJSONArray("choices")
                ?.optJSONObject(0)
                ?.optJSONObject("message")
                ?.optString("content")
                .orEmpty()
            return if (text.isNotBlank()) Result.success(text.trim())
            else Result.failure(RuntimeException("Model returned an empty response."))
        }
    }
}

// =====================================================================
// IN-APP AI REPORT & ANALYSIS CHATBOT UI (Matches light workspace theme)
// =====================================================================

@Composable
fun AiReportAndAnalysisCard(
    focusMinutesToday: Int,
    streakDays: Int,
    readArticlesCount: Int,
    integrityScore: Int,
    onSpeak: (String) -> Unit
) {
    val context = LocalContext.current
    val storage = remember { AiConfigStorage(context) }
    val scope = rememberCoroutineScope()

    var provider by remember { mutableStateOf(storage.getProvider()) }
    var apiKey by remember(provider) { mutableStateOf(storage.getApiKey(provider)) }
    var showKeySettings by remember { mutableStateOf(apiKey.isBlank()) }
    var revealKey by remember { mutableStateOf(false) }
    var statusText by remember { mutableStateOf("") }
    var isLoading by remember { mutableStateOf(false) }
    var inputPrompt by remember { mutableStateOf("") }

    val messages = remember {
        mutableStateListOf(
            AiChatMessage(
                id = "welcome",
                isUser = false,
                text = "Connected to your UPSC Mentor Engine. Add your free Gemini API key in Settings, then tap any one-tap report below for a personalized analysis based on today's live metrics.",
                tag = "System"
            )
        )
    }

    val systemPrompt = remember(focusMinutesToday, streakDays, readArticlesCount, integrityScore) {
        """
        You are an expert UPSC CSE mentor, study-analytics auditor, and Mains examiner.
        Analyze the aspirant's data objectively, highlight exact bottlenecks, and give crisp, actionable next steps.
        Use short sections, bullet points, and concrete hourly/daily targets. No fluff.

        Live aspirant context today:
        - Deep focus completed today: $focusMinutesToday minutes
        - Active study streak: $streakDays days
        - Current Affairs briefs read today: $readArticlesCount
        - Exam Integrity Score: $integrityScore / 100
        - Target exam: UPSC CSE 2030 (Mathematics Optional)
        """.trimIndent()
    }

    fun sendQuery(promptText: String, labelTag: String = "Analysis") {
        val clean = promptText.trim()
        if (clean.isEmpty() || isLoading) return

        messages.add(
            AiChatMessage(
                id = "u_${System.currentTimeMillis()}",
                isUser = true,
                text = clean,
                tag = labelTag
            )
        )
        inputPrompt = ""
        isLoading = true
        statusText = "Generating $labelTag via ${provider.displayName}…"

        scope.launch {
            val result = AiMentorApiClient.generateAnalysis(
                provider = provider,
                apiKey = apiKey,
                systemPrompt = systemPrompt,
                userPrompt = clean
            )
            isLoading = false
            result.onSuccess { reply ->
                statusText = "Updated via ${provider.model}"
                messages.add(
                    AiChatMessage(
                        id = "a_${System.currentTimeMillis()}",
                        isUser = false,
                        text = reply,
                        tag = labelTag
                    )
                )
            }.onFailure { err ->
                statusText = err.message ?: "Request failed."
                messages.add(
                    AiChatMessage(
                        id = "e_${System.currentTimeMillis()}",
                        isUser = false,
                        text = "Error: ${err.message}\n\nTip: Double-check your API key in API Settings and make sure internet is enabled on your device.",
                        tag = "Error"
                    )
                )
            }
        }
    }

    WorkspaceCardBox {
        // Header Row
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text("AI REPORT & ANALYSIS BOT", style = WorkspaceTypography.labelMedium)
                Text("${provider.displayName} · ${provider.model}", style = WorkspaceTypography.titleMedium)
            }
            TextButton(onClick = { showKeySettings = !showKeySettings }) {
                Icon(Icons.Default.Key, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text(if (showKeySettings) "Hide Key" else "API Key", fontSize = 12.sp)
            }
        }

        // Collapsible API Key Settings Panel
        if (showKeySettings) {
            Spacer(Modifier.height(8.dp))
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(WorkspaceBg)
                    .border(1.dp, WorkspaceBorder, RoundedCornerShape(12.dp))
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text("Choose AI Provider", style = WorkspaceTypography.labelLarge)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    AiProvider.entries.forEach { p ->
                        FilterChip(
                            selected = provider == p,
                            onClick = {
                                provider = p
                                storage.saveProvider(p)
                                apiKey = storage.getApiKey(p)
                                statusText = ""
                            },
                            label = { Text(p.displayName, fontSize = 11.sp) }
                        )
                    }
                }

                OutlinedTextField(
                    value = apiKey,
                    onValueChange = { apiKey = it },
                    label = { Text("${provider.displayName} API Key (${provider.keyHint})") },
                    singleLine = true,
                    visualTransformation = if (revealKey) VisualTransformation.None else PasswordVisualTransformation(),
                    trailingIcon = {
                        IconButton(onClick = { revealKey = !revealKey }) {
                            Icon(
                                imageVector = if (revealKey) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                                contentDescription = "Toggle key visibility"
                            )
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(10.dp)
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = {
                            storage.saveApiKey(provider, apiKey)
                            statusText = "Saved locally on device."
                            showKeySettings = false
                        },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = WorkspacePrimary)
                    ) {
                        Text("Save Key", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                    }
                    OutlinedButton(
                        onClick = {
                            storage.saveApiKey(provider, apiKey)
                            sendQuery(
                                promptText = "Reply with one short line confirming the API connection works and give 1 motivational UPSC tip.",
                                labelTag = "Connection Test"
                            )
                        },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Text("Test Key", fontSize = 12.sp)
                    }
                }
            }
        }

        if (statusText.isNotBlank()) {
            Spacer(Modifier.height(6.dp))
            Text(statusText, fontSize = 11.sp, color = WorkspaceMuted)
        }

        Spacer(Modifier.height(10.dp))

        // One-Tap Structured Report Generators
        Text("ONE-TAP REPORTS", style = WorkspaceTypography.labelMedium)
        Spacer(Modifier.height(6.dp))
        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            AssistChip(
                onClick = {
                    sendQuery(
                        "Generate a structured Daily & Weekly UPSC Progress Report using my live stats. Include: (1) Score out of 10, (2) Strengths, (3) Top 2 Risks, (4) Exact Tomorrow Schedule.",
                        labelTag = "Progress Report"
                    )
                },
                label = { Text("Weekly Report", fontSize = 11.sp) },
                leadingIcon = { Icon(Icons.Default.Assessment, contentDescription = null, modifier = Modifier.size(16.dp)) }
            )
            AssistChip(
                onClick = {
                    sendQuery(
                        "Audit my Study vs. Distraction vs. Sleep discipline. My study floor target is 60%, distraction ceiling is 15%, and strict sleep band is 6.0h–8.0h. Give corrective guardrails for the next 7 days.",
                        labelTag = "3-Graph Audit"
                    )
                },
                label = { Text("Study/Sleep Audit", fontSize = 11.sp) },
                leadingIcon = { Icon(Icons.Default.BarChart, contentDescription = null, modifier = Modifier.size(16.dp)) }
            )
            AssistChip(
                onClick = {
                    sendQuery(
                        "Diagnose why I might drop below 50% of a daily study goal (Time Wasting vs. No Time Left) and give a 3-step recovery protocol.",
                        labelTag = "Goal Recovery"
                    )
                },
                label = { Text("Below-50% Fix", fontSize = 11.sp) },
                leadingIcon = { Icon(Icons.Default.Healing, contentDescription = null, modifier = Modifier.size(16.dp)) }
            )
            AssistChip(
                onClick = {
                    sendQuery(
                        "Give me a 150-word Mains GS-II practice question on Federalism/Governor's assent and a model Answer Blueprint (Intro, Body, Commissions, Way Forward).",
                        labelTag = "Mains Examiner"
                    )
                },
                label = { Text("Mains Blueprint", fontSize = 11.sp) },
                leadingIcon = { Icon(Icons.Default.EditNote, contentDescription = null, modifier = Modifier.size(16.dp)) }
            )
        }

        Spacer(Modifier.height(10.dp))

        // Chat Transcript
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            messages.takeLast(8).forEach { msg ->
                val bg = when {
                    msg.tag == "Error" -> WorkspaceRoseTint
                    msg.isUser -> WorkspacePrimaryTint
                    else -> WorkspaceBg
                }
                val borderCol = when {
                    msg.tag == "Error" -> WorkspaceRose.copy(alpha = 0.4f)
                    msg.isUser -> WorkspacePrimary.copy(alpha = 0.35f)
                    else -> WorkspaceBorder
                }
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(bg)
                        .border(1.dp, borderCol, RoundedCornerShape(12.dp))
                        .padding(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (msg.isUser) "You · ${msg.tag}" else "AI Mentor · ${msg.tag}",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = if (msg.tag == "Error") WorkspaceRose else WorkspacePrimary
                        )
                        if (!msg.isUser && msg.tag != "Error") {
                            IconButton(
                                onClick = { onSpeak(msg.text.take(600)) },
                                modifier = Modifier.size(24.dp)
                            ) {
                                Icon(
                                    Icons.Default.VolumeUp,
                                    contentDescription = "Read report aloud",
                                    tint = WorkspaceMuted,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = msg.text,
                        style = WorkspaceTypography.bodyLarge.copy(fontSize = 13.sp),
                        color = WorkspaceInk
                    )
                }
            }
        }

        if (isLoading) {
            Spacer(Modifier.height(8.dp))
            LinearProgressIndicator(
                modifier = Modifier.fillMaxWidth(),
                color = WorkspacePrimary,
                trackColor = WorkspacePrimaryTint
            )
        }

        Spacer(Modifier.height(10.dp))

        // Message Composer
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedTextField(
                value = inputPrompt,
                onValueChange = { inputPrompt = it },
                placeholder = { Text("Ask for a custom report or paste Mains answer…", fontSize = 12.sp) },
                modifier = Modifier.weight(1f),
                maxLines = 3,
                shape = RoundedCornerShape(10.dp)
            )
            IconButton(
                onClick = { sendQuery(inputPrompt, "Custom") },
                enabled = !isLoading && inputPrompt.isNotBlank(),
                modifier = Modifier
                    .size(46.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(if (inputPrompt.isNotBlank() && !isLoading) WorkspacePrimary else WorkspaceBorder)
            ) {
                Icon(
                    Icons.Default.Send,
                    contentDescription = "Send",
                    tint = Color.White,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

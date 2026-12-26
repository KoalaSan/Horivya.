package com.horivya.app.ui.ai

import com.horivya.app.ui.common.HorivyaLeafShape

import com.horivya.app.ui.common.HorivyaGlyphs

import android.speech.tts.TextToSpeech
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.horivya.app.HorivyaApp
import com.horivya.app.R
import com.horivya.app.ai.AiOrchestrator
import com.horivya.app.ai.AiActionExecutor
import com.horivya.app.ai.AiActionRequest
import com.horivya.app.ai.GeminiChatMessage
import com.horivya.app.ai.GeminiGateway
import com.horivya.app.ai.GeminiResult
import com.horivya.app.ai.localized
import com.horivya.app.ai.GeminiSecureStore
import com.horivya.app.data.db.AiMessageEntity
import com.horivya.app.ui.common.AnimatedExpand
import com.horivya.app.ui.common.pressScale
import com.horivya.app.ui.common.rememberPulseScale
import com.horivya.app.ui.common.savedAppLanguage
import com.horivya.app.ui.common.staggeredEntrance
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch
import org.json.JSONObject

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AiScreen(
    openFocus: (Long) -> Unit,
    openSettings: () -> Unit,
    prefill: String? = null,
    startVoice: Boolean = false,
    onRequestConsumed: () -> Unit = {},
    openSearch: () -> Unit = {},
    openNightReview: () -> Unit = {},
    openRoutines: () -> Unit = {},
) {
    val context = LocalContext.current
    val resources = androidx.compose.ui.platform.LocalResources.current
    val app = context.applicationContext as HorivyaApp
    val repo = app.container.aiConversations
    val scope = rememberCoroutineScope()
    val conversations by remember(repo) { repo.observeConversations() }.collectAsState(initial = null)
    var conversationId by rememberSaveable { mutableLongStateOf(0) }
    var draft by rememberSaveable { mutableStateOf("") }
    var streaming by remember { mutableStateOf(false) }
    var liveAnswer by remember { mutableStateOf("") }
    var processingLabel by remember { mutableStateOf(R.string.ai_thinking) }
    var menuOpen by remember { mutableStateOf(false) }
    var pending by remember { mutableStateOf<AiActionRequest?>(null) }
    var pendingError by remember { mutableStateOf<String?>(null) }
    var answer by remember { mutableStateOf<kotlinx.coroutines.CompletableDeferred<AiActionRequest?>?>(null) }
    var generation by remember { mutableStateOf<kotlinx.coroutines.Job?>(null) }
    var focusTask by remember { mutableStateOf<Long?>(null) }
    var undoAction by remember { mutableStateOf<(suspend () -> Unit)?>(null) }
    var autoSendVoice by rememberSaveable { mutableStateOf(false) }
    var autoReadAloud by rememberSaveable { mutableStateOf(false) }
    var voiceInputOpen by remember { mutableStateOf(false) }
    // Habilidad elegida (1.0.6): su guía especializada acompaña al envío y
    // la nota de voz lleva su prompt delante de la transcripción.
    var activeSkillId by rememberSaveable { mutableStateOf<String?>(null) }
    var voicePromptPrefix by rememberSaveable { mutableStateOf("") }
    var showAllExamples by rememberSaveable { mutableStateOf(false) }
    var speakingId by remember { mutableStateOf<Long?>(null) }
    val tts = remember {
        TextToSpeech(context) { status -> if (status == TextToSpeech.ERROR) speakingId = null }.apply {
            setOnUtteranceProgressListener(object : android.speech.tts.UtteranceProgressListener() {
                override fun onStart(utteranceId: String?) {}
                override fun onDone(utteranceId: String?) { speakingId = null }
                @Deprecated("Deprecated in Java")
                override fun onError(utteranceId: String?) { speakingId = null }
                override fun onError(utteranceId: String?, errorCode: Int) { speakingId = null }
            })
        }
    }
    androidx.compose.runtime.DisposableEffect(tts) { onDispose { tts.stop(); tts.shutdown() } }
    // Reading never follows you into another conversation.
    LaunchedEffect(conversationId) { tts.stop(); speakingId = null }
    val messageFlow = remember(repo, conversationId) {
        if (conversationId == 0L) flowOf(emptyList<AiMessageEntity>()) else repo.observeMessages(conversationId)
    }
    val storedMessages by messageFlow.collectAsState(emptyList())
    val messages = storedMessages.filter { message ->
        message.conversationId == conversationId && (message.role != "tool" ||
            message.toolName == "compound_actions" || com.horivya.app.ai.ToolRegistry.get(message.toolName.orEmpty())?.writes == true)
    }
    val chatList = rememberLazyListState()
    // Follow the stream only while the user is near the bottom; reading older messages must not be hijacked.
    LaunchedEffect(conversationId, messages.lastOrNull()?.id, streaming) {
        if (messages.isEmpty() && !streaming) {
            chatList.scrollToItem(0)
        } else {
            val skillCount = if (streaming) 0 else 1
            val streamCount = if ((streaming && pending == null) || liveAnswer.isNotBlank()) 1 else 0
            val count = messages.size + skillCount + streamCount
            if (count > 0) chatList.scrollToItem(count - 1)
        }
    }
    LaunchedEffect(liveAnswer) {
        if (liveAnswer.isBlank()) return@LaunchedEffect
        val visible = chatList.layoutInfo.visibleItemsInfo.lastOrNull()?.index
        if (visible == null || visible >= chatList.layoutInfo.totalItemsCount - 2) {
            chatList.animateScrollToItem(maxOf(0, chatList.layoutInfo.totalItemsCount - 1))
        }
    }
    val secure = remember { GeminiSecureStore(context) }
    val gateway = remember { GeminiGateway(secure) }
    val executor = remember { AiActionExecutor(app.container) }
    val microphone = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) voiceInputOpen = true
        else pendingError = resources.getString(R.string.ai_voice_error_permission)
    }
    var showMicExplanation by remember { mutableStateOf(false) }
    fun requestVoice() {
        tts.stop(); speakingId = null
        if (hasMicPermission(context)) voiceInputOpen = true else showMicExplanation = true
    }
    if (showMicExplanation) {
        MicPermissionDialog(
            onAllow = {
                showMicExplanation = false
                microphone.launch(android.Manifest.permission.RECORD_AUDIO)
            },
            onDismiss = { showMicExplanation = false },
        )
    }

    // A request handed over from another screen (e.g. "Organízamelo" on Today) lands in the
    // draft, ready to review and send; the microphone button there opens voice input directly.
    LaunchedEffect(prefill, startVoice) {
        if (prefill.isNullOrBlank() && !startVoice) return@LaunchedEffect
        if (!prefill.isNullOrBlank()) draft = prefill
        if (startVoice) requestVoice()
        onRequestConsumed()
    }

    LaunchedEffect(conversations != null, conversationId) {
        val loaded = conversations ?: return@LaunchedEffect
        if (conversationId == 0L) conversationId = loaded.firstOrNull()?.id ?: repo.create()
    }

    fun newConversation() { undoAction = null; focusTask = null; pendingError = null; liveAnswer = ""; scope.launch { conversationId = repo.create() } }
    fun send(recognizedText: String? = null) {
        val text = (recognizedText ?: draft).trim()
        if (text.isBlank() || streaming || conversationId == 0L) return
        val skill = com.horivya.app.domain.AiSkill.byId(activeSkillId.orEmpty())
        activeSkillId = null
        val id = conversationId
        draft = ""
        streaming = true
        pendingError = null
        liveAnswer = ""
        processingLabel = R.string.ai_thinking
        generation = scope.launch {
            var interruptedTurn: Long? = null
            try {
                var latestActionReceipt: String? = null
                var currentTurnUndo: (suspend () -> Unit)? = null
                val settings = app.container.settings.current()
                val mode = com.horivya.app.ai.AiMode.entries.firstOrNull { it.name == settings.aiMode } ?: com.horivya.app.ai.AiMode.BALANCED
                val previous = if (settings.aiMemoryEnabled) {
                    val stored = repo.recent(id).filter { it.status == "complete" && (it.role == "user" || it.role == "model") }
                        .takeLast(settings.aiContextTurns.coerceAtMost(mode.historySize))
                        .map { GeminiChatMessage(it.role, it.content) }
                    com.horivya.app.ai.ChatHistory.alternateForNextUser(stored)
                } else emptyList()
                val turnId = repo.addMessage(id, "user", text)
                interruptedTurn = turnId
                repo.touch(id, text.lineSequence().first().take(60))
                val model = if (settings.aiAutomaticModel) secure.automaticModel().orEmpty() else settings.geminiModel
                if (model.isNotBlank() && settings.aiAutomaticModel) app.container.settings.setGeminiModel(model)
                val memory = if (settings.sharesAiMemory) conversations?.firstOrNull { it.id == id }?.summary.orEmpty() else ""
                val result = when {
                    !settings.geminiEnabled || secure.read().isNullOrBlank() -> GeminiResult.Error("MISSING_KEY")
                    settings.aiAutomaticModel && model.isBlank() -> GeminiResult.Error("AUTO_MODEL_REQUIRED")
                    !GeminiGateway.isChatCapableModel(model) -> GeminiResult.Error("INVALID_MODEL")
                    else -> AiOrchestrator(gateway).run(model, savedAppLanguage(context),
                        previous + GeminiChatMessage("user", scopedCurrentRequest(text, memory, savedAppLanguage(context))),
                        text, mode, onUsage = { app.container.settings.recordAiUsage(it) },
                        onText = { liveAnswer += it },
                        confirm = { request ->
                            val choice = kotlinx.coroutines.CompletableDeferred<AiActionRequest?>()
                            answer = choice
                            pending = request
                            try { choice.await() } finally { pending = null; answer = null }
                        },
                        execute = { request ->
                            val outcome = if (!request.sensitive) executor.executePrepared(request).getOrThrow() else repo.recordAction(id, turnId, request.name, request.journalPayload(),
                                execute = { executor.executePrepared(request).getOrThrow() },
                                describe = { humanResult(context, it) })
                            if (request.name == "prepare_focus") focusTask = request.args.getLong("taskId")
                            outcome.undo?.let { currentUndo ->
                                val previousUndo = currentTurnUndo
                                currentTurnUndo = { currentUndo(); previousUndo?.invoke() }
                                undoAction = currentTurnUndo
                            }
                            if (request.sensitive) {
                                val receipt = humanResult(context, outcome.message)
                                latestActionReceipt = listOfNotNull(latestActionReceipt, receipt).joinToString("\n")
                            }
                            outcome
                        },
                        prepare = { request -> executor.prepare(request) },
                        systemContext = aiSystemContext(settings) +
                            (skill?.let { "\n" + com.horivya.app.domain.AiSkills.guidance(it) } ?: ""),
                        blockedTools = settings.aiDisabledTools.split(',').map(String::trim).filter(String::isNotBlank).toSet(),
                        allowWrites = settings.aiAutonomy != "CONSULTIVE",
                        maxRounds = 5,
                        outputLimit = (mode.outputLimit * settings.aiResponseLength.coerceIn(1, 3) / 2).coerceIn(256, 4096),
                        onProgress = { stage ->
                            if (stage == "incomplete" || stage.startsWith("request:")) liveAnswer = ""
                            processingLabel = when {
                                stage.startsWith("reading") -> R.string.ai_reading_local
                                stage == "preparing" -> R.string.ai_preparing_plan
                                stage == "applying" -> R.string.ai_applying_actions
                                else -> R.string.ai_thinking
                            }
                            if (settings.aiErrorLogging) android.util.Log.i("HorivyaAI", "stage=$stage")
                        })
                }
                when (result) {
                    is GeminiResult.Error -> {
                        if (settings.aiAutomaticModel && com.horivya.app.ai.AutomaticModelSelection.invalidatesAccess(result)) {
                            // Never replay a turn: local writes may already have committed.
                            secure.invalidateAutomaticModel(model)
                        }
                        if (settings.aiErrorLogging) {
                            val code = result.message.takeIf { it.matches(Regex("[A-Z_]{1,32}")) } ?: "UNKNOWN"
                            android.util.Log.w("HorivyaAI", "code=$code http=${result.httpStatus ?: 0}")
                        }
                        val visibleError = result.localized(context)
                        val committedReceipt = latestActionReceipt?.takeUnless { it.isBlank() }
                        val isCancellation = result.message == "CANCELLED"
                        // A cancelled turn without committed writes keeps no error bubble; other
                        // tool-limit/error turns still surface the failure.
                        if (committedReceipt == null && !isCancellation) pendingError = visibleError
                        liveAnswer = ""
                        // Keep failures in the conversation. A transient Compose state alone
                        // disappears when the screen is recreated or the conversation reorders.
                        try {
                            if (committedReceipt != null) {
                                repo.addMessage(id, "model", committedReceipt)
                                if (isCancellation) {
                                    repo.addMessage(id, "model", visibleError, status = "cancelled")
                                }
                            } else {
                                repo.addMessage(id, "model", visibleError, status = if (isCancellation) "cancelled" else "error")
                            }
                        } catch (_: Exception) {
                            // Keep the original Gemini error visible even if persistence fails.
                        }
                    }
                    is GeminiResult.Ok -> {
                        if (isGenericActionAcknowledgement(liveAnswer)) {
                            latestActionReceipt?.takeIf { it.isNotBlank() }?.let { liveAnswer = it }
                        }
                        if (liveAnswer.isBlank()) {
                            // A valid tool turn may contain no visible text. Never report that
                            // as a transport failure after a local action has succeeded.
                            liveAnswer = latestActionReceipt ?: resources.getString(R.string.ai_empty_text)
                        }
                        if (autoReadAloud && liveAnswer.isNotBlank()) {
                            tts.language = java.util.Locale.forLanguageTag(
                                SpeechRecognitionSupport.languageTagFor(savedAppLanguage(context)),
                            )
                            tts.setSpeechRate(settings.aiTtsRate)
                            tts.speak(liveAnswer, TextToSpeech.QUEUE_FLUSH, null, "horivya-auto-${turnId}")
                        }
                        if (liveAnswer.isNotBlank()) repo.addMessage(id, "model", liveAnswer)
                    }
                }
            } catch (error: kotlinx.coroutines.TimeoutCancellationException) {
                val visibleError = resources.getString(R.string.ai_timeout)
                pendingError = visibleError
                try {
                    repo.addMessage(id, "model", visibleError, status = "error")
                } catch (_: Exception) {
                    // Keep the original connection error visible even if persistence fails.
                }
            } catch (error: kotlinx.coroutines.CancellationException) {
                interruptedTurn?.let { turn ->
                    try {
                        kotlinx.coroutines.withContext(kotlinx.coroutines.NonCancellable) {
                            kotlinx.coroutines.withTimeout(3000) {
                                repo.recordInterruption(id, turn, resources.getString(R.string.ai_interrupted_no_changes),
                                    resources.getString(R.string.ai_interrupted_after_changes))
                            }
                        }
                    } catch (_: Exception) {
                        // Preserve the original cancellation if the database is unavailable.
                    }
                }
                throw error
            } catch (error: Exception) {
                val visibleError = resources.getString(R.string.ai_operation_failed)
                pendingError = visibleError
                try {
                    repo.addMessage(id, "model", visibleError, status = "error")
                } catch (_: Exception) {
                    // Keep the original operation error visible even if persistence fails.
                }
            } finally {
                streaming = false
                liveAnswer = ""
                pending = null
                answer = null
                generation = null
            }
        }
    }

    val preferences by app.container.settings.settings.collectAsState(initial = null)
    LaunchedEffect(preferences?.aiReadAloud) {
        preferences?.let { autoReadAloud = it.aiReadAloud }
    }
    LaunchedEffect(preferences?.aiAutoSendVoice) {
        preferences?.let { autoSendVoice = it.aiAutoSendVoice }
    }
    val mode = com.horivya.app.ai.AiMode.entries.firstOrNull { it.name == preferences?.aiMode } ?: com.horivya.app.ai.AiMode.BALANCED
    var showOptions by remember { mutableStateOf(false) }
    var diagnostic by remember { mutableStateOf("") }
    Scaffold(topBar = {
        TopAppBar(
            title = { Text(stringResource(R.string.nav_ai), color = MaterialTheme.colorScheme.onSurface) },
            navigationIcon = {
                AiOrb(
                    thinking = streaming,
                    listening = voiceInputOpen,
                    modifier = Modifier.padding(start = 16.dp),
                )
            },
            actions = {
                IconButton(onClick = openSettings) { Icon(HorivyaGlyphs.Filled.Settings, stringResource(R.string.ai_settings), tint = MaterialTheme.colorScheme.onSurface) }
                if (!streaming) {
                    IconButton(onClick = { menuOpen = true }) { Icon(HorivyaGlyphs.Filled.Add, stringResource(R.string.ai_conversations), tint = MaterialTheme.colorScheme.onSurface) }
                    if (menuOpen) ConversationLibrary(repo, onDismiss = { menuOpen = false }, onNew = { menuOpen = false; newConversation() },
                        onSelect = { conversationId = it; menuOpen = false; undoAction = null; focusTask = null; liveAnswer = ""; pendingError = null },
                        onRemoved = { if (it == conversationId) { conversationId = 0; undoAction = null; focusTask = null; liveAnswer = ""; pendingError = null } })
                }
            },
        )
    }) { padding ->
        Column(Modifier.fillMaxSize().padding(padding).imePadding().padding(horizontal = 16.dp)) {
            TextButton(enabled = !streaming, onClick = { showOptions = !showOptions }, modifier = Modifier.heightIn(min = 48.dp)) {
                Text(preferences?.geminiModel?.removePrefix("models/")?.takeIf { it.isNotBlank() } ?: stringResource(R.string.ai_model_options))
            }
            AnimatedExpand(showOptions) {
              Column {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    com.horivya.app.ai.AiMode.entries.forEach { option ->
                        val label = when (option) {
                            com.horivya.app.ai.AiMode.QUICK -> R.string.ai_quick
                            com.horivya.app.ai.AiMode.BALANCED -> R.string.ai_balanced
                            com.horivya.app.ai.AiMode.SAVER -> R.string.ai_saver
                        }
                        val chipInteraction = remember { MutableInteractionSource() }
                        androidx.compose.material3.FilterChip(
                            selected = mode == option,
                            onClick = { scope.launch { app.container.settings.setAiMode(option) } },
                            label = { Text(stringResource(label)) },
                            interactionSource = chipInteraction,
                            modifier = Modifier.heightIn(min = 48.dp).pressScale(chipInteraction),
                        )
                    }
                }
                Text(
                    stringResource(R.string.ai_usage_report, preferences?.aiCompletedCalls ?: 0L, preferences?.aiReportedTokens ?: 0L),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
                )
                TextButton(onClick = openSettings, modifier = Modifier.heightIn(min = 48.dp)) { Text(stringResource(R.string.ai_model_options)) }
            TextButton(enabled = !streaming && pending == null, onClick = {
                streaming = true
                diagnostic = ""
                scope.launch {
                    try {
                        when (val result = gateway.test(GeminiGateway.LITE, savedAppLanguage(context))) {
                            is GeminiResult.Ok -> {
                                app.container.settings.setGeminiModel(result.value)
                                app.container.settings.setGeminiEnabled(true)
                                diagnostic = resources.getString(R.string.ai_lite_ok)
                            }
                            is GeminiResult.Error -> diagnostic = result.localized(context)
                        }
                    } finally { streaming = false }
                }
            }) { Text(stringResource(R.string.ai_try_lite)) }
              }
            }
            if (diagnostic.isNotBlank()) Text(diagnostic, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.error, modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp))
            LazyColumn(Modifier.weight(1f).fillMaxWidth().padding(top = 12.dp), state = chatList, verticalArrangement = Arrangement.spacedBy(10.dp)) {
                if (messages.isEmpty() && !streaming) {
                    item(key = "welcome") {
                        Card(
                            Modifier.fillMaxWidth().staggeredEntrance(0),
                            shape = MaterialTheme.shapes.extraLarge,
                            colors = androidx.compose.material3.CardDefaults.cardColors(
                                containerColor = MaterialTheme.colorScheme.primaryContainer,
                            ),
                        ) {
                            Column(Modifier.padding(16.dp)) {
                                Text(
                                    stringResource(R.string.ai_welcome),
                                    style = MaterialTheme.typography.titleLarge,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                )
                                Spacer(Modifier.height(8.dp))
                                Text(
                                    stringResource(R.string.ai_privacy),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                )
                                Spacer(Modifier.height(16.dp))
                                // Example chips from the prototype: one tap leaves the request
                                // written in the draft, ready to review and send.
                                val examples = listOf(
                                    R.string.today_ai_organize to R.string.today_ai_organize_prompt,
                                    R.string.ai_action_organise_week to R.string.ai_action_organise_week_prompt,
                                    R.string.ai_example_capture_chip to R.string.ai_example_capture_prompt,
                                    R.string.ai_example_shopping_chip to R.string.ai_example_shopping_prompt,
                                    R.string.ai_example_chip to R.string.ai_example_prompt,
                                    R.string.ai102_example_report_chip to R.string.ai102_example_report_prompt,
                                    R.string.ai102_example_unfinished_chip to R.string.ai102_example_unfinished_prompt,
                                    R.string.ai104_example_delete_chip to R.string.ai104_example_delete_prompt,
                                    R.string.ai104_example_pause_chip to R.string.ai104_example_pause_prompt,
                                )
                                androidx.compose.foundation.layout.FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    (if (showAllExamples) examples else examples.take(3)).forEachIndexed { index, (label, prompt) ->
                                        val chipInteraction = remember { MutableInteractionSource() }
                                        AssistChip(
                                            onClick = { draft = resources.getString(prompt) },
                                            label = { Text(stringResource(label)) },
                                            interactionSource = chipInteraction,
                                            modifier = Modifier.heightIn(min = 48.dp).staggeredEntrance(index + 1).pressScale(chipInteraction),
                                        )
                                    }
                                }
                                TextButton(onClick = { showAllExamples = !showAllExamples }) {
                                    Text(stringResource(if (showAllExamples) R.string.ai_fewer_examples else R.string.ai_more_examples))
                                }
                            }
                        }
                    }
                }
                if (!streaming) {
                    item(key = "skills106") {
                        AiSkillsSection(
                            activeSkills = com.horivya.app.domain.AiSkills.active(preferences?.aiDisabledSkills.orEmpty()),
                            enabled = pending == null,
                            onOpenSettings = openSettings,
                            onSkill = { skill ->
                                when (skill.action) {
                                    com.horivya.app.domain.AiSkillAction.PROMPT -> {
                                        activeSkillId = skill.id
                                        aiSkillPromptRes(skill)?.let { draft = resources.getString(it) }
                                    }
                                    com.horivya.app.domain.AiSkillAction.VOICE_NOTE -> {
                                        activeSkillId = skill.id
                                        voicePromptPrefix = aiSkillPromptRes(skill)?.let { resources.getString(it) }.orEmpty()
                                        requestVoice()
                                    }
                                    com.horivya.app.domain.AiSkillAction.NIGHT_REVIEW -> openNightReview()
                                    com.horivya.app.domain.AiSkillAction.SEARCH -> openSearch()
                                    com.horivya.app.domain.AiSkillAction.ROUTINES -> openRoutines()
                                }
                            },
                        )
                    }
                }
                items(messages, key = { it.id }) { message ->
                    MessageBubble(message, modifier = Modifier.animateItem(), speaking = speakingId == message.id, onSpeak = {
                        if (speakingId == message.id) { tts.stop(); speakingId = null }
                        else {
                            tts.language = java.util.Locale.forLanguageTag(
                                SpeechRecognitionSupport.languageTagFor(savedAppLanguage(context)),
                            )
                            tts.setSpeechRate(preferences?.aiTtsRate ?: 1f)
                            tts.speak(message.content, TextToSpeech.QUEUE_FLUSH, null, "horivya-${message.id}")
                            speakingId = message.id
                        }
                    })
                }
                if ((streaming && pending == null) || liveAnswer.isNotBlank() && messages.lastOrNull()?.content != liveAnswer) {
                    item(key = "stream") {
                        MessageBubble(AiMessageEntity(id = -1, conversationId = conversationId, role = "model",
                            content = liveAnswer.ifBlank { stringResource(if (pending != null) R.string.ai_plan_ready else processingLabel) },
                            createdAt = 0, status = "streaming"), modifier = Modifier.animateItem())
                    }
                }
            }
            pending?.let { action ->
                if (action.plan != null) {
                  Box(Modifier.staggeredEntrance(0)) {
                    PlanPreviewCard(action,
                        replan = { request, items -> executor.replan(request, items) },
                        onConfirm = { edited -> answer?.complete(edited) },
                        onCancel = { answer?.complete(null) })
                  }
                } else {
                    Card(
                        Modifier.fillMaxWidth().staggeredEntrance(0).padding(vertical = 8.dp),
                        shape = MaterialTheme.shapes.large,
                    ) {
                        Column(Modifier.padding(16.dp)) {
                            Text(stringResource(R.string.ai_confirm_action), style = MaterialTheme.typography.titleMedium)
                            ActionPreview(action)
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                val confirmInteraction = remember { MutableInteractionSource() }
                                Button(onClick = { answer?.complete(action) }, interactionSource = confirmInteraction, modifier = Modifier.heightIn(min = 48.dp).pressScale(confirmInteraction)) { Text(stringResource(R.string.ai_confirm)) }
                                TextButton(onClick = { answer?.complete(null) }, modifier = Modifier.heightIn(min = 48.dp)) { Text(stringResource(R.string.action_cancel)) }
                            }
                        }
                    }
                }
            }
            focusTask?.let { taskId ->
                val focusInteraction = remember { MutableInteractionSource() }
                AssistChip(onClick = { focusTask = null; openFocus(taskId) }, interactionSource = focusInteraction, modifier = Modifier.heightIn(min = 48.dp).pressScale(focusInteraction), label = { Text(stringResource(R.string.ai_focus_prepare)) })
            }
            undoAction?.let { undo ->
                val undoInteraction = remember { MutableInteractionSource() }
                AssistChip(onClick = { undoAction = null; scope.launch { runCatching { undo() }.onFailure { pendingError = resources.getString(R.string.ai_operation_failed) } } }, interactionSource = undoInteraction, label = { Text(stringResource(R.string.ai_undo)) }, modifier = Modifier.padding(bottom = 4.dp).heightIn(min = 48.dp).pressScale(undoInteraction))
            }
            pendingError?.let { Text(it, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.error, modifier = Modifier.padding(horizontal = 4.dp, vertical = 4.dp)) }
            Row(
                Modifier.fillMaxWidth().padding(vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                OutlinedTextField(
                    draft, { draft = it }, Modifier.weight(1f).heightIn(min = 56.dp),
                    placeholder = { Text(stringResource(R.string.ai_input_hint)) },
                    maxLines = 6, enabled = !streaming, shape = MaterialTheme.shapes.large,
                )
                val micInteraction = remember { MutableInteractionSource() }
                val micPulse = rememberPulseScale(active = voiceInputOpen, minScale = 0.97f, maxScale = 1.07f)
                FilledTonalIconButton(onClick = { requestVoice() }, enabled = !streaming, interactionSource = micInteraction,
                    modifier = Modifier.size(52.dp).graphicsLayer { scaleX = micPulse; scaleY = micPulse }
                        .pressScale(micInteraction, pressedScale = 0.94f),
                ) { Icon(HorivyaGlyphs.Filled.Mic, stringResource(R.string.ai_voice)) }
                val sendInteraction = remember { MutableInteractionSource() }
                FilledIconButton(
                    onClick = { if (streaming) generation?.cancel() else send() },
                    enabled = generation != null || draft.isNotBlank() && !streaming,
                    interactionSource = sendInteraction,
                    modifier = Modifier.size(52.dp).pressScale(sendInteraction, pressedScale = 0.94f),
                ) {
                    Icon(
                        if (streaming) HorivyaGlyphs.Filled.StopCircle else HorivyaGlyphs.AutoMirrored.Filled.Send,
                        stringResource(if (streaming) R.string.action_cancel else R.string.ai_send),
                    )
                }
            }
            VoiceInputOverlay(
                visible = voiceInputOpen,
                autoSend = autoSendVoice,
                timeoutSeconds = preferences?.aiVoiceTimeoutSeconds ?: 60,
                preferOffline = preferences?.aiVoiceOfflinePreferred ?: true,
                languageTag = SpeechRecognitionSupport.languageTagFor(savedAppLanguage(context)),
                onDismiss = { voiceInputOpen = false },
                onResult = { text ->
                    voiceInputOpen = false
                    val full = (voicePromptPrefix + text).trim()
                    voicePromptPrefix = ""
                    if (autoSendVoice) send(full) else draft = full
                }
            )
        }
    }
}

/** The AI orb: a filled medallion that breathes while Horivya AI thinks or listens.
 *  The state is also its accessibility label, so it never relies on motion alone;
 *  with animations off it simply sits still in its active colour. */
@Composable
private fun AiOrb(thinking: Boolean, listening: Boolean, modifier: Modifier = Modifier) {
    val active = thinking || listening
    val pulse = rememberPulseScale(active = active)
    val label = stringResource(
        when {
            listening -> R.string.ai_orb_listening
            thinking -> R.string.ai_orb_thinking
            else -> R.string.ai_orb_idle
        },
    )
    Box(
        modifier.size(40.dp)
            .graphicsLayer { scaleX = pulse; scaleY = pulse }
            .clip(HorivyaLeafShape)
            .background(
                if (active) MaterialTheme.colorScheme.primary
                else MaterialTheme.colorScheme.primaryContainer,
            )
            .semantics { contentDescription = label },
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            HorivyaGlyphs.Filled.AutoAwesome, contentDescription = null,
            tint = if (active) MaterialTheme.colorScheme.onPrimary
            else MaterialTheme.colorScheme.onPrimaryContainer,
            modifier = Modifier.size(22.dp),
        )
    }
}

private fun isGenericActionAcknowledgement(value: String): Boolean =
    value.trim().lowercase(java.util.Locale.ROOT) in setOf(
        "listo", "listo.", "hecho", "hecho.", "tarea creada localmente", "tarea creada localmente.",
        "done", "done.", "completed", "completed."
    )

private fun aiSystemContext(settings: com.horivya.app.data.prefs.Settings): String = buildString {
    append("\nUSER AI PREFERENCES: personality=").append(settings.aiPersonality)
    append(", response_style=").append(settings.aiResponseStyle)
    append(", response_length=").append(settings.aiResponseLength)
    if (settings.aiCustomInstructions.isNotBlank()) append(". Custom instructions: ").append(settings.aiCustomInstructions)
    append(". Default task duration is ").append(settings.aiDefaultTaskMinutes).append(" minutes; planner break is ").append(settings.aiBreakMinutes).append(" minutes.")
    if (settings.aiAutoReplan) append(" Automatic replanning is allowed only as a proposal and still needs confirmation.")
    if (settings.aiAutonomy == "CONSULTIVE") append(" CONSULTIVE MODE: do not write or modify anything; explain what would be done.")
    append(" Protected quiet hours are ").append(settings.aiProtectedStart).append("-").append(settings.aiProtectedEnd).append(" minutes after midnight; never schedule over them.")
    append(" Keep answers natural, in the selected language, and respect the configured length and style.")
}

private fun scopedCurrentRequest(text: String, memory: String, language: String): String {
    val scope = if (language == "en") {
        "CURRENT REQUEST (use only this turn to create or schedule new items; previous turns are context only and must not add items unless the user explicitly says to include them)"
    } else {
        "PETICIÓN ACTUAL (usa solo este turno para crear o programar elementos nuevos; los turnos anteriores son solo contexto y no deben añadir elementos salvo que el usuario diga explícitamente que los incluya)"
    }
    return buildString {
        append(scope).append(":\n").append(text)
        if (memory.isNotBlank()) append("\n\nPreferencias guardadas del usuario (no son tareas nuevas): ").append(memory)
    }
}

@Composable
private fun MessageBubble(message: AiMessageEntity, modifier: Modifier = Modifier, speaking: Boolean = false, onSpeak: (() -> Unit)? = null) {
    Card(
        modifier.fillMaxWidth().padding(
            start = if (message.role == "user") 32.dp else 0.dp,
            end = if (message.role == "user") 0.dp else 32.dp,
        ),
        shape = MaterialTheme.shapes.large,
        colors = androidx.compose.material3.CardDefaults.cardColors(
        containerColor = when {
            message.status == "error" -> MaterialTheme.colorScheme.errorContainer
            message.role == "user" -> MaterialTheme.colorScheme.secondaryContainer
            else -> MaterialTheme.colorScheme.surfaceContainer
        }
    )) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            androidx.compose.foundation.text.selection.SelectionContainer(Modifier.weight(1f)) {
                Text(
                    message.content, Modifier.padding(4.dp), style = MaterialTheme.typography.bodyLarge,
                    color = when {
                        message.status == "error" -> MaterialTheme.colorScheme.onErrorContainer
                        message.role == "user" -> MaterialTheme.colorScheme.onSecondaryContainer
                        else -> MaterialTheme.colorScheme.onSurface
                    },
                )
            }
            if (message.role == "model" && onSpeak != null) {
                val speakInteraction = remember { MutableInteractionSource() }
                IconButton(onClick = onSpeak, interactionSource = speakInteraction, modifier = Modifier.pressScale(speakInteraction, pressedScale = 0.92f)) {
                    Icon(if (speaking) HorivyaGlyphs.Filled.StopCircle else HorivyaGlyphs.AutoMirrored.Filled.VolumeUp, stringResource(if (speaking) R.string.ai_voice_stop else R.string.ai_voice_read))
                }
            }
        }
    }
}

private fun planReceipt(context: android.content.Context, result: String): String {
    val header = result.lineSequence().first().split(':')
    val created = header.getOrNull(1)?.toIntOrNull() ?: 0
    val skipped = header.getOrNull(2)?.toIntOrNull() ?: 0
    if (created == 0) return context.getString(R.string.ai_plan_nothing_new)
    val items = result.lineSequence().drop(1).filter { it.contains('|') }.map { line ->
        val parts = line.split('|')
        val title = parts.getOrNull(1).orEmpty()
        val start = parts.getOrNull(2).orEmpty()
        val end = parts.getOrNull(3).orEmpty()
        if (start.isNotBlank() && end.isNotBlank()) context.getString(R.string.ai_plan_item_time, title, start, end)
        else context.getString(R.string.ai_plan_item_unscheduled, title)
    }.toList()
    val done = context.getString(R.string.ai_plan_done, items.joinToString(", "))
    return if (skipped > 0) done + " " + context.getString(R.string.ai_plan_skipped_note) else done
}

private fun humanResult(context: android.content.Context, result: String): String {
    val groups = mutableListOf<StringBuilder>()
    result.lineSequence().forEach { line ->
        if (groups.isEmpty() || !line.substringBefore('|').toLongOrNull().let { it != null }) groups += StringBuilder(line)
        else groups.last().append('\n').append(line)
    }
    if (groups.size > 1) return groups.joinToString("\n") { humanResult(context, it.toString()) }
    return when {
    result.startsWith("TASKS_CREATED") -> planReceipt(context, result)
    result.startsWith("TASK_CREATED") -> result.split(':').getOrNull(2)?.takeIf { it.isNotBlank() }
        ?.let { context.getString(R.string.ai_task_created, it) } ?: context.getString(R.string.ai_action_done)
    result.startsWith("TASK_ALREADY_EXISTS") -> context.getString(R.string.ai_task_already_exists)
    result.startsWith("TASK_COMPLETED") -> context.getString(R.string.ai_task_completed)
    result.startsWith("SHOPPING_ADDED:") -> context.getString(R.string.ai_shopping_added_named, result.substringAfter(':'))
    result.startsWith("SHOPPING_NOT_CHANGED") -> context.getString(R.string.ai_shopping_unchanged)
    result.startsWith("LIST_CREATED:") -> context.getString(R.string.ai_shopping_list_ready, result.split(':').drop(2).joinToString(":"))
    result.startsWith("AVAILABILITY_BLOCK_SET") -> context.getString(R.string.ai_availability_saved)
    result.startsWith("AVAILABILITY_RECURRING_SET") -> context.getString(R.string.ai_availability_saved)
    result.startsWith("PLAN_PREVIEW") -> context.getString(R.string.ai_plan_ready)
    result.startsWith("ROUTINES") -> context.getString(R.string.ai_routines_read)
    result.startsWith("AVAILABILITY") -> context.getString(R.string.ai_availability_read)
    result.startsWith("STATISTICS") -> context.getString(R.string.ai_statistics_read)
    result.startsWith("GAMIFICATION") -> context.getString(R.string.ai_gamification_read)
    result.startsWith("TASK_DETAILS") -> context.getString(R.string.ai_task_details_read)
    result.startsWith("TASK_DURATION_SET") -> context.getString(R.string.ai_task_duration_set)
    else -> context.getString(R.string.ai_action_done)
    }
}

private fun actionError(context: android.content.Context, error: Throwable): String = when (error.message) {
    "INVALID_DUE_DATE" -> context.getString(R.string.ai_invalid_due_date)
    "INVALID_DUE_TIME" -> context.getString(R.string.ai_invalid_due_time)
    else -> error.message ?: context.getString(R.string.ai_connection_error)
}

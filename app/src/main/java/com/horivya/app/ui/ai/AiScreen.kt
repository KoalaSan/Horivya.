package com.horivya.app.ui.ai

import android.app.Activity
import android.content.Intent
import android.speech.RecognizerIntent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.material.icons.outlined.Send
import androidx.compose.material.icons.outlined.StopCircle
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.horivya.app.HorivyaApp
import com.horivya.app.R
import com.horivya.app.ai.AiActionExecutor
import com.horivya.app.ai.AiActionRequest
import com.horivya.app.ai.GeminiChatMessage
import com.horivya.app.ai.GeminiGateway
import com.horivya.app.ai.GeminiResult
import com.horivya.app.ai.localized
import com.horivya.app.ai.GeminiSecureStore
import com.horivya.app.data.db.AiMessageEntity
import com.horivya.app.ui.common.savedAppLanguage
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch
import org.json.JSONObject

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AiScreen() {
    val context = LocalContext.current
    val app = context.applicationContext as HorivyaApp
    val repo = app.container.aiConversations
    val scope = rememberCoroutineScope()
    val conversations by repo.observeConversations().collectAsState(emptyList())
    var conversationId by rememberSaveable { mutableLongStateOf(0) }
    var draft by rememberSaveable { mutableStateOf("") }
    var streaming by remember { mutableStateOf(false) }
    var liveAnswer by remember { mutableStateOf("") }
    var menuOpen by remember { mutableStateOf(false) }
    var pending by remember { mutableStateOf<AiActionRequest?>(null) }
    var pendingError by remember { mutableStateOf<String?>(null) }
    var undoAction by remember { mutableStateOf<(suspend () -> Unit)?>(null) }
    val messages by (if (conversationId == 0L) flowOf(emptyList<AiMessageEntity>()) else repo.observeMessages(conversationId)).collectAsState(emptyList())
    val secure = remember { GeminiSecureStore(context) }
    val gateway = remember { GeminiGateway(secure) }
    val executor = remember { AiActionExecutor(app.container) }
    val voice = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        if (result.resultCode == Activity.RESULT_OK) draft = result.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)?.firstOrNull().orEmpty()
    }

    LaunchedEffect(conversations, conversationId) {
        if (conversationId == 0L) conversationId = conversations.firstOrNull()?.id ?: repo.create()
    }

    fun newConversation() { scope.launch { conversationId = repo.create() } }
    fun send() {
        val text = draft.trim().take(4000)
        if (text.isBlank() || streaming || conversationId == 0L) return
        val previous = messages.filter { it.role == "user" || it.role == "model" }.takeLast(16)
            .dropWhile { it.role != "user" }.map { GeminiChatMessage(it.role, it.content) }
        val conversationId = conversationId
        draft = ""
        streaming = true
        scope.launch {
            repo.addMessage(conversationId, "user", text)
            repo.touch(conversationId, text.lineSequence().first().take(60))
            liveAnswer = ""
            val localContext = app.container.tasks.openForPlanning(java.time.LocalDate.now()).take(12).joinToString("\n") { "task#${it.id}: ${it.title.take(100)}" }
            val history = previous + GeminiChatMessage("user", "Local context (selective, do not invent facts):\n$localContext\n\n$text")
            val settings = app.container.settings.current()
            val model = settings.geminiModel.takeIf { GeminiGateway.isChatCapableModel(it) } ?: GeminiGateway.LITE
            if (!settings.geminiEnabled || secure.read().isNullOrBlank()) {
                liveAnswer = context.getString(R.string.ai_missing_key)
            } else {
                when (val result = gateway.chat(model, savedAppLanguage(context), history) { chunk -> liveAnswer += chunk }) {
                    is com.horivya.app.ai.GeminiResult.Ok -> result.value.functionCalls.firstOrNull()?.let { call ->
                        val action = AiActionRequest(call.name, call.args)
                        if (action.sensitive) pending = action else executor.execute(action).getOrNull()?.let { repo.addMessage(conversationId, "tool", humanResult(context, it.message), toolName = action.name, toolArgs = action.args.toString(), toolResult = it.message) }
                    }
                    is GeminiResult.Error -> {
                        liveAnswer = result.localized(context)
                        streaming = false
                        return@launch
                    }
                }
            }
            if (liveAnswer.isNotBlank()) repo.addMessage(conversationId, "model", liveAnswer)
            streaming = false
        }
    }

    var diagnostic by remember { mutableStateOf("") }
    Scaffold(topBar = {
        TopAppBar(
            title = { Text(stringResource(R.string.nav_ai)) },
            navigationIcon = { Icon(Icons.Outlined.AutoAwesome, contentDescription = null, modifier = Modifier.padding(start = 16.dp)) },
            actions = {
                BoxMenu(conversations.map { it.id to it.title.ifBlank { stringResource(R.string.ai_new_conversation) } }, menuOpen, { menuOpen = it }, { conversationId = it; menuOpen = false }, ::newConversation)
            },
        )
    }) { padding ->
        Column(Modifier.fillMaxSize().padding(padding).padding(horizontal = 16.dp)) {
            TextButton(enabled = !streaming && pending == null, onClick = {
                streaming = true
                diagnostic = ""
                scope.launch {
                    try {
                        when (val result = gateway.test(GeminiGateway.LITE, savedAppLanguage(context))) {
                            is GeminiResult.Ok -> {
                                app.container.settings.setGeminiModel(result.value)
                                app.container.settings.setGeminiEnabled(true)
                                diagnostic = context.getString(R.string.ai_lite_ok)
                            }
                            is GeminiResult.Error -> diagnostic = result.localized(context)
                        }
                    } finally { streaming = false }
                }
            }) { Text(stringResource(R.string.ai_try_lite)) }
            if (diagnostic.isNotBlank()) Text(diagnostic)
            if (messages.isEmpty() && !streaming) {
                Card(Modifier.fillMaxWidth().padding(top = 16.dp)) { Column(Modifier.padding(20.dp)) { Text(stringResource(R.string.ai_welcome), style = MaterialTheme.typography.titleLarge); Spacer(Modifier.height(8.dp)); Text(stringResource(R.string.ai_privacy)); Spacer(Modifier.height(16.dp)); AssistChip(onClick = { draft = context.getString(R.string.ai_example_prompt) }, label = { Text(stringResource(R.string.ai_example_chip)) }) } }
            }
            LazyColumn(Modifier.weight(1f).fillMaxWidth().padding(top = 12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                items(messages, key = { it.id }) { message -> MessageBubble(message) }
                if (streaming || liveAnswer.isNotBlank() && messages.lastOrNull()?.content != liveAnswer) item(key = "stream") { MessageBubble(AiMessageEntity(id = -1, conversationId = conversationId, role = "model", content = liveAnswer.ifBlank { stringResource(R.string.ai_thinking) }, createdAt = 0, status = "streaming")) }
            }
            pending?.let { action ->
                Card(Modifier.fillMaxWidth().padding(vertical = 8.dp)) { Column(Modifier.padding(12.dp)) { Text(stringResource(R.string.ai_confirm_action), style = MaterialTheme.typography.titleSmall); Text(action.name, style = MaterialTheme.typography.bodyMedium); Text(action.args.toString(), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant); Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) { Button(onClick = { scope.launch { val result = executor.execute(action); pending = null; pendingError = result.exceptionOrNull()?.message; result.getOrNull()?.let { undoAction = it.undo; repo.addMessage(conversationId, "tool", humanResult(context, it.message), toolName = action.name, toolArgs = action.args.toString(), toolResult = it.message) } } }) { Text(stringResource(R.string.ai_confirm)) }; TextButton(onClick = { pending = null }) { Text(stringResource(R.string.action_cancel)) } } } }
            }
            undoAction?.let { undo ->
                AssistChip(onClick = { scope.launch { undo(); undoAction = null } }, label = { Text(stringResource(R.string.ai_undo)) }, modifier = Modifier.padding(bottom = 4.dp))
            }
            pendingError?.let { Text(stringResource(R.string.ai_action_error, it), color = MaterialTheme.colorScheme.error) }
            Row(Modifier.fillMaxWidth().padding(vertical = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(draft, { draft = it }, Modifier.weight(1f), placeholder = { Text(stringResource(R.string.ai_input_hint)) }, maxLines = 4, enabled = !streaming)
                IconButton(onClick = { voice.launch(Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM).putExtra(RecognizerIntent.EXTRA_LANGUAGE, savedAppLanguage(context))) }, enabled = !streaming) { Icon(Icons.Outlined.Mic, stringResource(R.string.ai_voice)) }
                IconButton(onClick = ::send, enabled = draft.isNotBlank() && !streaming) { Icon(if (streaming) Icons.Outlined.StopCircle else Icons.Outlined.Send, stringResource(R.string.ai_send)) }
            }
        }
    }
}

@Composable
private fun BoxMenu(items: List<Pair<Long, String>>, open: Boolean, setOpen: (Boolean) -> Unit, select: (Long) -> Unit, newConversation: () -> Unit) {
    IconButton(onClick = { setOpen(true) }) { Icon(Icons.Outlined.Add, stringResource(R.string.ai_new_conversation)) }
    DropdownMenu(expanded = open, onDismissRequest = { setOpen(false) }) {
        DropdownMenuItem(text = { Text(stringResource(R.string.ai_new_conversation)) }, onClick = { newConversation(); setOpen(false) })
        items.forEach { (id, title) -> DropdownMenuItem(text = { Text(title) }, onClick = { select(id) }) }
    }
}

@Composable
private fun MessageBubble(message: AiMessageEntity) {
    Card(Modifier.fillMaxWidth()) { Text(message.content, Modifier.padding(14.dp), color = if (message.role == "user") MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface) }
}

private fun humanResult(context: android.content.Context, result: String): String = when {
    result.startsWith("TASK_CREATED") -> context.getString(R.string.ai_task_created)
    result.startsWith("TASK_COMPLETED") -> context.getString(R.string.ai_task_completed)
    result.startsWith("SHOPPING_ADDED") -> context.getString(R.string.ai_shopping_added)
    result.startsWith("PLAN_PREVIEW") -> context.getString(R.string.ai_plan_ready)
    result.startsWith("ROUTINES") -> context.getString(R.string.ai_routines_read)
    result.startsWith("AVAILABILITY") -> context.getString(R.string.ai_availability_read)
    result.startsWith("STATISTICS") -> context.getString(R.string.ai_statistics_read)
    result.startsWith("GAMIFICATION") -> context.getString(R.string.ai_gamification_read)
    result.startsWith("TASK_DETAILS") -> context.getString(R.string.ai_task_details_read)
    result.startsWith("TASK_DURATION_SET") -> context.getString(R.string.ai_task_duration_set)
    else -> context.getString(R.string.ai_action_done)
}

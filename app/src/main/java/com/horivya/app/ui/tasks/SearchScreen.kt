package com.horivya.app.ui.tasks

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.horivya.app.R
import com.horivya.app.data.db.TaskRow
import com.horivya.app.data.repo.AiConversationRepository
import com.horivya.app.data.repo.RoutineRepository
import com.horivya.app.data.repo.ShoppingRepository
import com.horivya.app.data.repo.TaskRepository
import com.horivya.app.ui.common.EmptyState
import com.horivya.app.ui.common.SectionHeader
import com.horivya.app.ui.common.TaskItem
import com.horivya.app.ui.common.horivyaViewModel
import com.horivya.app.ui.common.pressScale
import com.horivya.app.ui.common.staggeredEntrance
import com.horivya.app.ui.navigation.AppNavigator
import com.horivya.app.ui.navigation.SmartViewKey
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn

data class ShoppingHit(val listId: Long, val listName: String, val itemName: String, val checked: Boolean)
data class RoutineHit(val id: Long, val name: String, val step: String?)
data class AiHit(val id: Long, val title: String, val snippet: String)
data class ExtraHits(val shopping: List<ShoppingHit>, val routines: List<RoutineHit>, val ai: List<AiHit>)

private fun normalize(text: String): String =
    java.text.Normalizer.normalize(text.lowercase(), java.text.Normalizer.Form.NFD)
        .replace(Regex("\\p{Mn}+"), "")

class SearchViewModel(
    tasks: TaskRepository,
    private val shopping: ShoppingRepository,
    private val routines: RoutineRepository,
    private val ai: AiConversationRepository,
) : TaskActionsViewModel(tasks) {
    val query = MutableStateFlow("")

    val results: StateFlow<List<TaskRow>?> = query.debounce(150).flatMapLatest { q ->
        if (q.isBlank()) flowOf(null) else tasks.search(q)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    /** Search-everything (1.0.5): shopping items, routines (+steps) and AI conversations. */
    val extras: StateFlow<ExtraHits?> = query.debounce(200).flatMapLatest { q ->
        if (q.isBlank()) flowOf(null) else kotlinx.coroutines.flow.flow<ExtraHits?> { emit(searchExtras(q.trim())) }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    private suspend fun searchExtras(q: String): ExtraHits {
        val needle = normalize(q)
        fun hit(vararg fields: String?) = fields.any { it != null && normalize(it).contains(needle) }
        val shoppingHits = mutableListOf<ShoppingHit>()
        for (list in shopping.getLists()) {
            for (item in shopping.getItems(list.id)) {
                if (hit(item.name, item.note, item.category)) {
                    shoppingHits += ShoppingHit(list.id, list.name, item.name, item.checked)
                }
            }
        }
        val routineHits = routines.getRoutines().mapNotNull { routine ->
            val step = routines.getSteps(routine.id).firstOrNull { hit(it.title) }
            if (hit(routine.name) || step != null) RoutineHit(routine.id, routine.name, step?.title) else null
        }
        val aiHits = mutableListOf<AiHit>()
        for (conv in ai.library().first().take(40)) {
            val messages = runCatching { ai.recent(conv.id) }.getOrDefault(emptyList())
            val match = messages.firstOrNull { hit(it.content) }
            if (hit(conv.title, conv.summary) || match != null) {
                aiHits += AiHit(conv.id, conv.title.ifBlank { match?.content?.take(60).orEmpty() },
                    (match?.content ?: conv.summary).take(120))
            }
        }
        return ExtraHits(shoppingHits.take(30), routineHits.take(30), aiHits.take(30))
    }

    val recentTitles: StateFlow<List<String>> = tasks.observeRecentTitles(12).stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
    val tags: StateFlow<List<String>> = tasks.observeTags().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
}

/** Local full-text-ish search over titles, notes, tags and checklist steps. */
@Composable
fun SearchScreen(nav: AppNavigator) {
    val vm = horivyaViewModel { c, _ -> SearchViewModel(c.tasks, c.shopping, c.routines, c.aiConversations) }
    val query by vm.query.collectAsStateWithLifecycle()
    val results by vm.results.collectAsStateWithLifecycle()
    val extras by vm.extras.collectAsStateWithLifecycle()
    val recent by vm.recentTitles.collectAsStateWithLifecycle()
    val tags by vm.tags.collectAsStateWithLifecycle()
    val streaks by vm.streaks.collectAsStateWithLifecycle()
    val focus = remember { FocusRequester() }
    val keyboard = LocalSoftwareKeyboardController.current
    TaskEventsEffect(vm)
    LaunchedEffect(Unit) { runCatching { focus.requestFocus() } }

    Scaffold(
        topBar = {
            TopAppBar(
                navigationIcon = { IconButton(onClick = nav::back) { Icon(Icons.AutoMirrored.Filled.ArrowBack, stringResource(R.string.action_back)) } },
                title = {
                    TextField(
                        value = query,
                        onValueChange = { vm.query.value = it },
                        placeholder = { Text(stringResource(R.string.search_hint)) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                        keyboardActions = KeyboardActions(onSearch = { keyboard?.hide() }),
                        trailingIcon = {
                            if (query.isNotEmpty()) IconButton(onClick = { vm.query.value = "" }) { Icon(Icons.Outlined.Close, stringResource(R.string.action_clear)) }
                        },
                        colors = TextFieldDefaults.colors(
                            focusedContainerColor = Color.Transparent, unfocusedContainerColor = Color.Transparent,
                            focusedIndicatorColor = Color.Transparent, unfocusedIndicatorColor = Color.Transparent,
                        ),
                        modifier = Modifier.fillMaxWidth().focusRequester(focus),
                    )
                },
            )
        },
    ) { padding ->
        val list = results
        LazyColumn(
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = padding.calculateTopPadding(), bottom = padding.calculateBottomPadding() + 24.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier.fillMaxSize().imePadding(),
        ) {
            if (list == null) {
                if (tags.isNotEmpty()) {
                    item(key = "tags") {
                        Column(Modifier.animateItem().staggeredEntrance(0)) {
                            SectionHeader(stringResource(R.string.tasks_tags))
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                tags.forEachIndexed { index, t ->
                                    val chipInteraction = remember { MutableInteractionSource() }
                                    AssistChip(onClick = { nav.openTaskList(SmartViewKey.TAG_PREFIX + t) }, interactionSource = chipInteraction, modifier = Modifier.heightIn(min = 48.dp).staggeredEntrance(index).pressScale(chipInteraction), label = { Text("#$t") })
                                }
                            }
                        }
                    }
                }
                if (recent.isNotEmpty()) {
                    item(key = "recent") {
                        Column(Modifier.animateItem().staggeredEntrance(1)) {
                            SectionHeader(stringResource(R.string.search_recent_titles))
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                recent.forEachIndexed { index, t ->
                                    val chipInteraction = remember { MutableInteractionSource() }
                                    AssistChip(onClick = { vm.query.value = t }, interactionSource = chipInteraction, modifier = Modifier.heightIn(min = 48.dp).staggeredEntrance(index).pressScale(chipInteraction), label = { Text(t, maxLines = 1) })
                                }
                            }
                        }
                    }
                }
            } else if (list.isEmpty() && extras?.let { it.shopping.isEmpty() && it.routines.isEmpty() && it.ai.isEmpty() } != false) {
                item(key = "none") {
                    EmptyState(
                        title = stringResource(R.string.search_no_results, query.trim()),
                        message = stringResource(R.string.search_try_other),
                        modifier = Modifier.animateItem().padding(top = 24.dp),
                        action = {
                            val clearInteraction = remember { MutableInteractionSource() }
                            Button(onClick = { vm.query.value = "" }, interactionSource = clearInteraction, modifier = Modifier.heightIn(min = 48.dp).pressScale(clearInteraction)) {
                                Text(stringResource(R.string.action_clear))
                            }
                        },
                    )
                }
            } else {
                if (list.isNotEmpty()) {
                    item(key = "h-tasks") { SectionHeader(stringResource(R.string.b105_search_tasks), count = list.size) }
                }
                items(list, key = { it.task.id }) { row ->
                    TaskItem(
                        row,
                        modifier = Modifier.animateItem(),
                        onToggle = { vm.toggle(row) },
                        onClick = { nav.openTask(row.task.id) },
                        onPostponeUnfinished = { vm.postponeUnfinished(row) },
                        onMoveToToday = { vm.moveToToday(row) },
                        streak = streaks[row.task.id]?.current ?: 0,
                        subtasks = vm,
                    )
                }
                extras?.let { ex ->
                    if (ex.shopping.isNotEmpty()) {
                        item(key = "h-shopping") { SectionHeader(stringResource(R.string.b105_search_shopping), count = ex.shopping.size) }
                        items(ex.shopping, key = { "shop-${it.listId}-${it.itemName}" }) { hit ->
                            SearchHitRow(
                                title = hit.itemName,
                                subtitle = hit.listName + if (hit.checked) " · " + stringResource(R.string.b105_search_checked) else "",
                            ) { nav.openShoppingList(hit.listId) }
                        }
                    }
                    if (ex.routines.isNotEmpty()) {
                        item(key = "h-routines") { SectionHeader(stringResource(R.string.b105_search_routines), count = ex.routines.size) }
                        items(ex.routines, key = { "routine-${it.id}" }) { hit ->
                            SearchHitRow(title = hit.name, subtitle = hit.step.orEmpty()) { nav.openRoutine(hit.id) }
                        }
                    }
                    if (ex.ai.isNotEmpty()) {
                        item(key = "h-ai") { SectionHeader(stringResource(R.string.b105_search_ai), count = ex.ai.size) }
                        items(ex.ai, key = { "ai-${it.id}" }) { hit ->
                            SearchHitRow(title = hit.title, subtitle = hit.snippet) { nav.openAi() }
                        }
                    }
                }
            }
        }
    }
}

@androidx.compose.runtime.Composable
private fun SearchHitRow(title: String, subtitle: String, onClick: () -> Unit) {
    Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick),
    ) {
        Column(Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
            Text(title, style = MaterialTheme.typography.titleSmall, maxLines = 1)
            if (subtitle.isNotBlank()) {
                Text(
                    subtitle, style = MaterialTheme.typography.bodySmall, maxLines = 2,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

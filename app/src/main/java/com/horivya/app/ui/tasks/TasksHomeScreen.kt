package com.horivya.app.ui.tasks

import com.horivya.app.domain.LogicalDay
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items as lazyItems
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.FormatListBulleted
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.Archive
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material.icons.outlined.CalendarViewMonth
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DateRange
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.EventBusy
import androidx.compose.material.icons.outlined.Flag
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Inbox
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material.icons.outlined.NewReleases
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material.icons.outlined.Today
import androidx.compose.material.icons.outlined.Upcoming
import androidx.compose.material.icons.outlined.ViewAgenda
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material.icons.outlined.WbTwilight
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LargeTopAppBar
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.horivya.app.R
import com.horivya.app.data.db.TaskListEntity
import com.horivya.app.data.db.TaskListWithCount
import com.horivya.app.data.db.TaskRow
import com.horivya.app.data.prefs.TaskSort
import com.horivya.app.data.prefs.SettingsRepository
import com.horivya.app.data.repo.TaskRepository
import com.horivya.app.ui.common.AiQuickActions
import com.horivya.app.ui.common.TaskItem
import com.horivya.app.ui.common.listColor
import com.horivya.app.ui.common.pressScale
import com.horivya.app.ui.common.staggeredEntrance
import com.horivya.app.ui.common.horivyaViewModel
import com.horivya.app.ui.navigation.AppNavigator
import com.horivya.app.ui.navigation.SmartViewKey
import com.horivya.app.ui.theme.LocalHorivyaColors
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.text.Normalizer

data class SmartViewInfo(val key: String, val label: Int, val icon: ImageVector)

val smartViews = listOf(
    SmartViewInfo(SmartViewKey.INBOX, R.string.view_inbox, Icons.Outlined.Inbox),
    SmartViewInfo(SmartViewKey.TODAY, R.string.view_today, Icons.Outlined.Today),
    SmartViewInfo(SmartViewKey.TOMORROW, R.string.view_tomorrow, Icons.Outlined.WbTwilight),
    SmartViewInfo(SmartViewKey.THIS_WEEK, R.string.view_this_week, Icons.Outlined.DateRange),
    SmartViewInfo(SmartViewKey.UPCOMING, R.string.view_upcoming, Icons.Outlined.Upcoming),
    SmartViewInfo(SmartViewKey.PLANS, R.string.view_plans, Icons.Outlined.CalendarViewMonth),
    SmartViewInfo(SmartViewKey.OVERDUE, R.string.view_overdue, Icons.Outlined.WarningAmber),
    SmartViewInfo(SmartViewKey.IMPORTANT, R.string.view_important, Icons.Outlined.Flag),
    SmartViewInfo(SmartViewKey.NO_DATE, R.string.view_no_date, Icons.Outlined.EventBusy),
    SmartViewInfo(SmartViewKey.RECENT, R.string.view_recent, Icons.Outlined.NewReleases),
    SmartViewInfo(SmartViewKey.ALL, R.string.view_all, Icons.Outlined.ViewAgenda),
)

fun smartViewLabel(key: String): Int? = when (key) {
    SmartViewKey.COMPLETED -> R.string.view_completed
    SmartViewKey.TRASH -> R.string.view_trash
    SmartViewKey.ARCHIVED -> R.string.view_archived
    else -> smartViews.firstOrNull { it.key == key }?.label
}

data class TasksHomeState(
    val loaded: Boolean = false,
    val counts: Map<String, Int> = emptyMap(),
    val lists: List<TaskListWithCount> = emptyList(),
    val tags: List<String> = emptyList(),
    /** Every open task, for the live search + list chips + grouping below. */
    val open: List<TaskRow> = emptyList(),
)

class TasksHomeViewModel(tasks: TaskRepository, settings: SettingsRepository) : TaskActionsViewModel(tasks) {
    val state: StateFlow<TasksHomeState> = combine(
        tasks.observeOpenRows(), tasks.observeListsWithCounts(), tasks.observeTags(), settings.settings,
    ) { open, lists, tags, s ->
        val today = LogicalDay.today()
        val recentSince = System.currentTimeMillis() - 7L * 24 * 60 * 60 * 1000
        TasksHomeState(
            loaded = true,
            open = TaskFilters.sort(open, TaskSort.SMART),
            counts = smartViews.associate { v ->
                v.key to TaskFilters.filter(v.key, open, today, s.weekStartsMonday, recentSinceMillis = recentSince).size
            },
            lists = lists,
            tags = tags,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), TasksHomeState())

    fun createList(name: String, color: Int) = viewModelScope.launch { tasks.createList(name, color) }
    fun updateList(list: TaskListEntity) = viewModelScope.launch { tasks.updateList(list) }
    fun deleteList(id: Long, keepTasks: Boolean) = viewModelScope.launch { tasks.deleteList(id, keepTasks) }
}

@Composable
fun TasksHomeScreen(nav: AppNavigator) {
    val vm = horivyaViewModel { c, _ -> TasksHomeViewModel(c.tasks, c.settings) }
    val state by vm.state.collectAsStateWithLifecycle()
    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()
    TaskEventsEffect(vm)
    var query by rememberSaveable { mutableStateOf("") }
    // null = «Todas»; otherwise the selected list id.
    var selectedListId by rememberSaveable { mutableStateOf<Long?>(null) }
    var editing by remember { mutableStateOf<TaskListEntity?>(null) }
    var creating by rememberSaveable { mutableStateOf(false) }
    var deleting by remember { mutableStateOf<TaskListEntity?>(null) }

    Scaffold(
        modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
        topBar = {
            LargeTopAppBar(
                title = { Text(stringResource(R.string.nav_tasks)) },
                actions = {
                    IconButton(onClick = nav::openSearch) { Icon(Icons.Outlined.Search, stringResource(R.string.nav_search)) }
                    IconButton(onClick = nav::openSettings) { Icon(Icons.Outlined.Settings, stringResource(R.string.nav_settings)) }
                },
                scrollBehavior = scrollBehavior,
            )
        },
        floatingActionButton = {
            val fabInteraction = remember { MutableInteractionSource() }
            FloatingActionButton(
                onClick = { nav.quickAdd() },
                interactionSource = fabInteraction,
                shape = MaterialTheme.shapes.large,
                modifier = Modifier.pressScale(fabInteraction, pressedScale = 0.94f),
            ) { Icon(Icons.Filled.Add, stringResource(R.string.action_add_task)) }
        },
    ) { padding ->
        LazyVerticalGrid(
            columns = GridCells.Adaptive(160.dp),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = padding.calculateTopPadding() + 4.dp, bottom = padding.calculateBottomPadding() + 96.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxSize(),
        ) {
            item(span = { GridItemSpan(maxLineSpan) }, key = "ai-actions") {
                AiQuickActions(
                    actions = listOf(
                        R.string.ai_action_prioritise to R.string.ai_action_prioritise_prompt,
                        R.string.ai104_chip_byname to R.string.ai104_chip_byname_prompt,
                        R.string.ai_action_duplicates to R.string.ai_action_duplicates_prompt,
                        R.string.ai_action_overdue to R.string.ai_action_overdue_prompt,
                    ),
                    onAsk = { nav.openAi(it) },
                    modifier = Modifier.animateItem().staggeredEntrance(0),
                )
            }
            item(span = { GridItemSpan(maxLineSpan) }, key = "search") {
                SearchPill(query = query, onQuery = { query = it }, modifier = Modifier.animateItem().staggeredEntrance(1))
            }
            item(span = { GridItemSpan(maxLineSpan) }, key = "list-chips") {
                ListChips(
                    lists = state.lists,
                    selectedListId = selectedListId,
                    onSelect = { selectedListId = it },
                    modifier = Modifier.animateItem().staggeredEntrance(2),
                )
            }
            // Grouped open tasks: live title search + chip filter, grouped by real list.
            val foldedQuery = foldForSearch(query.trim())
            val visible = state.open.filter { row ->
                (selectedListId == null || row.task.listId == selectedListId) &&
                    (foldedQuery.isEmpty() || foldForSearch(row.task.title).contains(foldedQuery))
            }
            val groups: List<Pair<TaskListWithCount?, List<TaskRow>>> = buildList {
                state.lists.forEach { l ->
                    val rows = visible.filter { it.task.listId == l.list.id }
                    if (rows.isNotEmpty()) add(l to rows)
                }
                val unlisted = visible.filter { row -> state.lists.none { it.list.id == row.task.listId } }
                if (unlisted.isNotEmpty()) add(null to unlisted)
            }
            if (state.loaded && visible.isEmpty()) {
                item(span = { GridItemSpan(maxLineSpan) }, key = "tasks-empty") {
                    when {
                        query.isNotBlank() -> TasksEmptyCard(
                            title = stringResource(R.string.tasks100_search_empty_title, query.trim()),
                            message = stringResource(R.string.tasks100_search_empty_message),
                            actionLabel = stringResource(R.string.tasks100_search_clear),
                            onAction = { query = "" },
                        )
                        selectedListId != null -> TasksEmptyCard(
                            title = stringResource(R.string.tasks100_list_empty_title),
                            message = stringResource(R.string.tasks100_list_empty_message),
                            actionLabel = stringResource(R.string.action_add_task),
                            onAction = { nav.quickAdd(listId = selectedListId) },
                        )
                        else -> TasksEmptyCard(
                            title = stringResource(R.string.tasks100_all_empty_title),
                            message = stringResource(R.string.tasks100_all_empty_message),
                            actionLabel = stringResource(R.string.action_add_task),
                            onAction = { nav.quickAdd() },
                        )
                    }
                }
            }
            groups.forEach { (list, rows) ->
                item(span = { GridItemSpan(maxLineSpan) }, key = "group-${list?.list?.id ?: 0}") {
                    GroupHeader(
                        modifier = Modifier.animateItem(),
                        name = list?.list?.name ?: stringResource(R.string.tasks100_no_list),
                        colorIndex = list?.list?.color,
                        pending = rows.size,
                        onClick = list?.let { l -> { nav.openTaskList(SmartViewKey.LIST, l.list.id) } },
                    )
                }
                items(rows, key = { "task-${it.task.id}" }, span = { GridItemSpan(maxLineSpan) }) { row ->
                    TaskItem(
                        row = row,
                        modifier = Modifier.animateItem(),
                        showList = false,
                        onToggle = { vm.toggle(row) },
                        onClick = { nav.openTask(row.task.id) },
                        onSwipeComplete = { vm.toggle(row) },
                        onSwipeDelete = { vm.delete(listOf(row.task.id)) },
                        onPostponeUnfinished = { vm.postponeUnfinished(row) },
                        onMoveToToday = { vm.moveToToday(row) },
                        subtasks = vm,
                    )
                }
            }

            item(span = { GridItemSpan(maxLineSpan) }, key = "smart-views") {
                Box(Modifier.animateItem()) {
                // Compact: one sideways row of chips instead of a full grid of tiles.
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp), contentPadding = PaddingValues(horizontal = 2.dp)) {
                    lazyItems(smartViews, key = { it.key }) { v ->
                        val count = state.counts[v.key] ?: 0
                        val label = stringResource(v.label)
                        val tint = if (v.key == SmartViewKey.OVERDUE && count > 0) LocalHorivyaColors.current.overdue
                        else MaterialTheme.colorScheme.primary
                        val chipInteraction = remember { MutableInteractionSource() }
                        AssistChip(
                            onClick = { nav.openTaskList(v.key) },
                            interactionSource = chipInteraction,
                            label = { Text(if (count > 0) "$label · $count" else label, maxLines = 1) },
                            leadingIcon = { Icon(v.icon, null, tint = tint, modifier = Modifier.size(18.dp)) },
                            modifier = Modifier.animateItem().heightIn(min = 48.dp).pressScale(chipInteraction)
                                .semantics(mergeDescendants = true) { contentDescription = "$label, $count" },
                        )
                    }
                }
                }
            }

            item(span = { GridItemSpan(maxLineSpan) }, key = "lists-h") {
                Row(Modifier.animateItem().padding(top = 14.dp, start = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(stringResource(R.string.tasks_my_lists), style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                    TextButton(onClick = { creating = true }, modifier = Modifier.heightIn(min = 48.dp)) {
                        Icon(Icons.Filled.Add, null, Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(stringResource(R.string.tasks_new_list))
                    }
                }
            }
            if (state.lists.isEmpty()) {
                item(span = { GridItemSpan(maxLineSpan) }, key = "lists-empty") {
                    Text(
                        stringResource(R.string.tasks_lists_empty),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.animateItem().padding(horizontal = 4.dp),
                    )
                }
            }
            items(state.lists, key = { "l${it.list.id}" }, span = { GridItemSpan(maxLineSpan) }) { l ->
                ListRow(
                    l,
                    onClick = { nav.openTaskList(SmartViewKey.LIST, l.list.id) },
                    onEdit = { editing = l.list },
                    onToggleFavorite = { vm.updateList(l.list.copy(favorite = !l.list.favorite)) },
                    onDelete = { deleting = l.list },
                    modifier = Modifier.animateItem(),
                )
            }

            if (state.tags.isNotEmpty()) {
                item(span = { GridItemSpan(maxLineSpan) }, key = "tags") {
                    Column(Modifier.animateItem().padding(top = 10.dp)) {
                        Text(stringResource(R.string.tasks_tags), style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(start = 4.dp, bottom = 6.dp))
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            state.tags.forEachIndexed { index, tag ->
                                val chipInteraction = remember { MutableInteractionSource() }
                                AssistChip(onClick = { nav.openTaskList(SmartViewKey.TAG_PREFIX + tag) }, interactionSource = chipInteraction, modifier = Modifier.heightIn(min = 48.dp).staggeredEntrance(index).pressScale(chipInteraction), label = { Text("#$tag") })
                            }
                        }
                    }
                }
            }

            item(span = { GridItemSpan(maxLineSpan) }, key = "more") {
                Column(Modifier.animateItem().padding(top = 12.dp)) {
                    MoreRow(Icons.Outlined.CheckCircle, stringResource(R.string.view_completed)) { nav.openTaskList(SmartViewKey.COMPLETED) }
                    MoreRow(Icons.Outlined.History, stringResource(R.string.view_trash)) { nav.openTaskList(SmartViewKey.TRASH) }
                    MoreRow(Icons.Outlined.Archive, stringResource(R.string.view_archived)) { nav.openTaskList(SmartViewKey.ARCHIVED) }
                    MoreRow(Icons.AutoMirrored.Outlined.FormatListBulleted, stringResource(R.string.tasks_templates)) { nav.openTemplates() }
                    MoreRow(Icons.Outlined.CalendarToday, stringResource(R.string.nav_calendar)) { nav.openCalendar() }
                }
            }
        }
    }

    if (creating) {
        ListEditDialog(initial = null, onDismiss = { creating = false }, onSave = { name, color -> vm.createList(name, color) })
    }
    editing?.let { list ->
        ListEditDialog(initial = list, onDismiss = { editing = null }, onSave = { name, color -> vm.updateList(list.copy(name = name, color = color)) })
    }
    deleting?.let { list ->
        DeleteListDialog(list, onDismiss = { deleting = null }, onDelete = { keep -> vm.deleteList(list.id, keep) })
    }
}

/** Accent- and case-insensitive folding so «camion» finds «Camión». */
private val combiningMarks = Regex("\\p{Mn}+")

private fun foldForSearch(text: String): String =
    Normalizer.normalize(text.lowercase(), Normalizer.Form.NFD).replace(combiningMarks, "")

@Composable
private fun SearchPill(query: String, onQuery: (String) -> Unit, modifier: Modifier = Modifier) {
    OutlinedTextField(
        value = query,
        onValueChange = onQuery,
        singleLine = true,
        shape = CircleShape,
        placeholder = { Text(stringResource(R.string.tasks100_search_hint)) },
        leadingIcon = { Icon(Icons.Outlined.Search, null) },
        trailingIcon = if (query.isNotEmpty()) {
            {
                IconButton(onClick = { onQuery("") }) {
                    Icon(Icons.Outlined.Close, stringResource(R.string.tasks100_search_clear))
                }
            }
        } else null,
        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences, imeAction = ImeAction.Search),
        colors = OutlinedTextFieldDefaults.colors(
            focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLow,
            unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLow,
            unfocusedBorderColor = androidx.compose.ui.graphics.Color.Transparent,
        ),
        modifier = modifier.fillMaxWidth().heightIn(min = 56.dp),
    )
}

@Composable
private fun ListChips(lists: List<TaskListWithCount>, selectedListId: Long?, onSelect: (Long?) -> Unit, modifier: Modifier = Modifier) {
    LazyRow(modifier = modifier, horizontalArrangement = Arrangement.spacedBy(8.dp), contentPadding = PaddingValues(horizontal = 2.dp)) {
        item(key = "chip-all") {
            val allInteraction = remember { MutableInteractionSource() }
            FilterChip(
                selected = selectedListId == null,
                onClick = { onSelect(null) },
                interactionSource = allInteraction,
                label = { Text(stringResource(R.string.tasks100_all)) },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                    selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
                ),
                modifier = Modifier.animateItem().heightIn(min = 48.dp).pressScale(allInteraction),
            )
        }
        lazyItems(lists, key = { "chip-${it.list.id}" }) { l ->
            val colour = listColor(l.list.color)
            val chipInteraction = remember { MutableInteractionSource() }
            FilterChip(
                selected = selectedListId == l.list.id,
                onClick = { onSelect(if (selectedListId == l.list.id) null else l.list.id) },
                interactionSource = chipInteraction,
                label = { Text(l.list.name, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                leadingIcon = {
                    Box(Modifier.size(12.dp).clip(CircleShape).background(colour))
                },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = colour.copy(alpha = 0.22f),
                ),
                modifier = Modifier.animateItem().heightIn(min = 48.dp).pressScale(chipInteraction),
            )
        }
    }
}

@Composable
private fun GroupHeader(name: String, colorIndex: Int?, pending: Int, onClick: (() -> Unit)?, modifier: Modifier = Modifier) {
    val interaction = remember { MutableInteractionSource() }
    Row(
        modifier.fillMaxWidth()
            .then(if (onClick != null) Modifier.pressScale(interaction, pressedScale = 0.99f).clip(MaterialTheme.shapes.medium).clickable(interactionSource = interaction, indication = ripple(), onClick = onClick) else Modifier)
            .heightIn(min = 48.dp)
            .padding(horizontal = 8.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(12.dp).clip(CircleShape).background(listColor(colorIndex)))
        Spacer(Modifier.width(10.dp))
        Text(
            name,
            style = MaterialTheme.typography.titleSmall,
            modifier = Modifier.weight(1f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Box(
            Modifier.clip(CircleShape)
                .background(MaterialTheme.colorScheme.surfaceContainerHighest)
                .padding(horizontal = 10.dp, vertical = 4.dp),
        ) {
            Text(
                pluralStringResource(R.plurals.tasks100_pending, pending, pending),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun TasksEmptyCard(title: String, message: String, actionLabel: String, onAction: () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
    ) {
        Column(
            Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(title, style = MaterialTheme.typography.titleMedium, textAlign = TextAlign.Center)
            Text(
                message,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(4.dp))
            val actionInteraction = remember { MutableInteractionSource() }
            FilledTonalButton(onClick = onAction, interactionSource = actionInteraction, modifier = Modifier.heightIn(min = 48.dp).pressScale(actionInteraction)) {
                Text(actionLabel)
            }
        }
    }
}

@Composable
private fun ListRow(l: TaskListWithCount, onClick: () -> Unit, onEdit: () -> Unit, onToggleFavorite: () -> Unit, onDelete: () -> Unit, modifier: Modifier = Modifier) {
    var menu by remember { mutableStateOf(false) }
    val interaction = remember { MutableInteractionSource() }
    Card(
        onClick = onClick,
        interactionSource = interaction,
        modifier = modifier.fillMaxWidth().pressScale(interaction, pressedScale = 0.99f),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        shape = MaterialTheme.shapes.large,
    ) {
        Row(Modifier.fillMaxWidth().padding(start = 16.dp, end = 4.dp, top = 6.dp, bottom = 6.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(14.dp).clip(CircleShape).background(listColor(l.list.color)))
            Spacer(Modifier.width(14.dp))
            Text(l.list.name, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
            if (l.list.favorite) Icon(Icons.Filled.Star, stringResource(R.string.tasks_favorite), tint = MaterialTheme.colorScheme.tertiary, modifier = Modifier.size(18.dp))
            if (l.openCount > 0) {
                Spacer(Modifier.width(8.dp))
                Text(l.openCount.toString(), style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Box {
                IconButton(onClick = { menu = true }) { Icon(Icons.Outlined.MoreVert, stringResource(R.string.action_more)) }
                DropdownMenu(menu, onDismissRequest = { menu = false }) {
                    DropdownMenuItem(text = { Text(stringResource(R.string.action_edit)) }, onClick = { menu = false; onEdit() })
                    DropdownMenuItem(
                        text = { Text(stringResource(if (l.list.favorite) R.string.tasks_unfavorite else R.string.tasks_favorite)) },
                        leadingIcon = { Icon(if (l.list.favorite) Icons.Outlined.StarOutline else Icons.Filled.Star, null) },
                        onClick = { menu = false; onToggleFavorite() },
                    )
                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.action_delete)) },
                        leadingIcon = { Icon(Icons.Outlined.Delete, null) },
                        onClick = { menu = false; onDelete() },
                    )
                }
            }
        }
    }
}

@Composable
private fun MoreRow(icon: ImageVector, label: String, onClick: () -> Unit) {
    val interaction = remember { MutableInteractionSource() }
    Row(
        Modifier.fillMaxWidth().pressScale(interaction, pressedScale = 0.99f).clip(MaterialTheme.shapes.medium)
            .clickable(interactionSource = interaction, indication = ripple(), onClick = onClick)
            .heightIn(min = 56.dp).padding(horizontal = 8.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.width(16.dp))
        Text(label, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
        Icon(Icons.AutoMirrored.Outlined.KeyboardArrowRight, null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
fun ListEditDialog(initial: TaskListEntity?, onDismiss: () -> Unit, onSave: (String, Int) -> Unit) {
    var name by rememberSaveable { mutableStateOf(initial?.name ?: "") }
    var color by rememberSaveable { mutableStateOf(initial?.color ?: 0) }
    val palette = LocalHorivyaColors.current.listColors
    AlertDialog(
        onDismissRequest = onDismiss,
        shape = MaterialTheme.shapes.extraLarge,
        title = { Text(stringResource(if (initial == null) R.string.tasks_new_list else R.string.tasks_edit_list)) },
        text = {
            Column {
                OutlinedTextField(
                    value = name, onValueChange = { name = it.take(60) }, singleLine = true,
                    label = { Text(stringResource(R.string.tasks_list_name)) },
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                )
                Spacer(Modifier.height(16.dp))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    palette.forEachIndexed { i, c ->
                        val colourDescription = stringResource(R.string.accessibility_colour, i + 1)
                        val dotInteraction = remember { MutableInteractionSource() }
                        Box(
                            Modifier.size(48.dp).pressScale(dotInteraction, pressedScale = 0.92f).clip(CircleShape).clickable(interactionSource = dotInteraction, indication = ripple(bounded = false)) { color = i }
                                .semantics {
                                    role = androidx.compose.ui.semantics.Role.RadioButton
                                    selected = i == color
                                    contentDescription = colourDescription
                                },
                            contentAlignment = Alignment.Center,
                        ) {
                            Box(
                                Modifier.size(36.dp).clip(CircleShape).background(c),
                                contentAlignment = Alignment.Center,
                            ) {
                                if (i == color) Box(Modifier.size(14.dp).clip(CircleShape).background(MaterialTheme.colorScheme.surface))
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            androidx.compose.material3.Button(enabled = name.isNotBlank(), onClick = { onSave(name.trim(), color); onDismiss() }) { Text(stringResource(R.string.action_save)) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_cancel)) } },
    )
}

@Composable
private fun DeleteListDialog(list: TaskListEntity, onDismiss: () -> Unit, onDelete: (keepTasks: Boolean) -> Unit) {
    var keep by remember { mutableStateOf(true) }
    AlertDialog(
        onDismissRequest = onDismiss,
        shape = MaterialTheme.shapes.extraLarge,
        title = { Text(stringResource(R.string.tasks_delete_list_title, list.name)) },
        text = {
            Column {
                Text(stringResource(R.string.tasks_delete_list_message))
                Row(Modifier.fillMaxWidth().heightIn(min = 56.dp).clickable { keep = !keep }.padding(top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = keep, onCheckedChange = { keep = it })
                    Text(stringResource(R.string.tasks_delete_list_keep))
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { onDelete(keep); onDismiss() }) { Text(stringResource(R.string.action_delete), color = MaterialTheme.colorScheme.error) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_cancel)) } },
    )
}

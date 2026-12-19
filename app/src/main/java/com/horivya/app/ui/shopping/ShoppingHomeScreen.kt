package com.horivya.app.ui.shopping

import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.DeleteSweep
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.LibraryAdd
import androidx.compose.material.icons.outlined.PhotoCamera
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material.icons.outlined.Remove
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.ShoppingCart
import androidx.compose.material.icons.outlined.ViewAgenda
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LargeTopAppBar
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.horivya.app.R
import com.horivya.app.data.db.ShoppingItemEntity
import com.horivya.app.data.db.ShoppingListWithCounts
import com.horivya.app.data.db.TemplateEntity
import com.horivya.app.data.db.TemplateKind
import com.horivya.app.data.repo.AddItemResult
import com.horivya.app.data.repo.ShoppingRepository
import com.horivya.app.data.repo.TemplateRepository
import com.horivya.app.ui.common.AiQuickActions
import com.horivya.app.ui.common.ConfirmDialog
import com.horivya.app.ui.common.EmptyState
import com.horivya.app.ui.common.LocalSnackbarHost
import com.horivya.app.ui.common.SectionHeader
import com.horivya.app.ui.common.TaskCheckbox
import com.horivya.app.ui.common.fabLabel
import com.horivya.app.ui.common.horivyaViewModel
import com.horivya.app.ui.common.listColor
import com.horivya.app.ui.common.pressScale
import com.horivya.app.ui.common.rememberAnimatedFraction
import com.horivya.app.ui.common.staggeredEntrance
import com.horivya.app.ui.common.showMessage
import com.horivya.app.ui.common.showUndo
import com.horivya.app.ui.navigation.AppNavigator
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class ShoppingHomeViewModel(
    private val shopping: ShoppingRepository,
    private val templateRepo: TemplateRepository,
    settingsRepo: com.horivya.app.data.prefs.SettingsRepository,
) : ViewModel() {
    val settings: StateFlow<com.horivya.app.data.prefs.Settings> =
        settingsRepo.settings.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), com.horivya.app.data.prefs.Settings())

    /** Adds the confirmed fridge proposal to [listId] (or a new default list). */
    fun addFridgeItems(listId: Long?, defaultName: String, names: List<String>, onDone: (Int, String) -> Unit) {
        viewModelScope.launch {
            val id = listId ?: shopping.createList(defaultName)
            val added = shopping.addAll(id, names)
            onDone(added, shopping.getList(id)?.name ?: defaultName)
        }
    }
    /** Null while the first query is running, so the empty state never flashes. */
    val lists: StateFlow<List<ShoppingListWithCounts>?> =
        shopping.observeLists().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    val templates: StateFlow<List<TemplateEntity>> = templateRepo.observeAll()
        .map { all -> all.filter { it.kind == TemplateKind.SHOPPING } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    /** Items of the list shown inline on this screen; null list means no list yet. */
    fun items(listId: Long?): Flow<List<ShoppingItemEntity>?> =
        if (listId == null) flowOf(emptyList()) else shopping.observeItems(listId)

    fun create(name: String, color: Int, onCreated: (Long) -> Unit) {
        viewModelScope.launch { onCreated(shopping.createList(name, color)) }
    }

    fun update(id: Long, name: String, color: Int) {
        viewModelScope.launch { shopping.updateList(id, name, color) }
    }

    fun duplicate(id: Long, copyName: String, onDone: (Long) -> Unit) {
        viewModelScope.launch { shopping.duplicateList(id, copyName)?.let(onDone) }
    }

    fun delete(id: Long) {
        viewModelScope.launch { shopping.deleteList(id) }
    }

    fun fromTemplate(template: TemplateEntity, onCreated: (Long) -> Unit) {
        viewModelScope.launch { onCreated(templateRepo.apply(template)) }
    }

    /** Quick add at the top of the screen. Parses "2 leche" / "rice 2kg" like the list screen does. */
    fun quickAdd(listId: Long, text: String, onResult: (AddItemResult) -> Unit) {
        val input = ShoppingRepository.parseInput(text)
        if (input.name.isBlank()) return
        viewModelScope.launch { onResult(shopping.addItem(listId, input)) }
    }

    /** First ever quick add: creates the default list and puts the item in it. */
    fun quickAddNewList(defaultName: String, text: String, onCreated: (Long) -> Unit) {
        val input = ShoppingRepository.parseInput(text)
        if (input.name.isBlank()) return
        viewModelScope.launch {
            val id = shopping.createList(defaultName)
            shopping.addItem(id, input)
            onCreated(id)
        }
    }

    fun setChecked(item: ShoppingItemEntity, checked: Boolean) {
        viewModelScope.launch { shopping.setChecked(item.id, checked) }
    }

    /** Stepper write. Only ever called with a positive integer quantity. */
    fun setQuantity(item: ShoppingItemEntity, quantity: Int) {
        if (quantity < 1) return
        viewModelScope.launch { shopping.updateItem(item.copy(quantity = quantity.toString())) }
    }

    /** "Vaciar cesta": deletes the checked items, returning them so the UI can offer undo. */
    fun clearBasket(listId: Long, onRemoved: (List<ShoppingItemEntity>) -> Unit) {
        viewModelScope.launch { onRemoved(shopping.clearChecked(listId)) }
    }

    fun restoreItems(items: List<ShoppingItemEntity>) {
        viewModelScope.launch { shopping.restoreItems(items) }
    }
}

@Composable
fun ShoppingHomeScreen(nav: AppNavigator) {
    val vm = horivyaViewModel { c, _ -> ShoppingHomeViewModel(c.shopping, c.templates, c.settings) }
    val lists by vm.lists.collectAsStateWithLifecycle()
    val templates by vm.templates.collectAsStateWithLifecycle()
    val snackbar = LocalSnackbarHost.current
    val scope = rememberCoroutineScope()
    val resources = LocalResources.current

    var creating by rememberSaveable { mutableStateOf(false) }
    var editingId by rememberSaveable { mutableStateOf<Long?>(null) }
    var deletingId by rememberSaveable { mutableStateOf<Long?>(null) }
    var showTemplates by rememberSaveable { mutableStateOf(false) }
    var menu by remember { mutableStateOf(false) }
    var showFridge by remember { mutableStateOf(false) }
    val fridgeSettings by vm.settings.collectAsStateWithLifecycle()
    var selectedId by rememberSaveable { mutableStateOf<Long?>(null) }
    var entry by rememberSaveable { mutableStateOf("") }

    // The list worked on inline: the one picked in the chips, else the first with things left to buy.
    val active = lists?.firstOrNull { it.list.id == selectedId }
        ?: lists?.firstOrNull { it.remaining > 0 }
        ?: lists?.firstOrNull()
    val activeId = active?.list?.id
    val activeItems by remember(activeId) { vm.items(activeId) }.collectAsStateWithLifecycle(initialValue = null)
    val grouped = remember(activeItems) { ShoppingLogic.group(activeItems.orEmpty()) }
    val toBuy = remember(grouped) { grouped.sections.flatMap { it.items } }

    fun submitEntry() {
        val text = entry.trim()
        if (text.isEmpty()) return
        val listId = activeId
        if (listId == null) {
            vm.quickAddNewList(resources.getString(R.string.ai_default_shopping_list), text) { newId ->
                selectedId = newId
                entry = ""
            }
        } else {
            vm.quickAdd(listId, text) { result ->
                when (result) {
                    is AddItemResult.Added -> entry = ""
                    is AddItemResult.AlreadyOnList ->
                        scope.showMessage(snackbar, resources.getString(R.string.b100_shop_already, result.existing.name))
                    AddItemResult.ListGone ->
                        scope.showMessage(snackbar, resources.getString(R.string.b100_shop_list_gone))
                }
            }
        }
    }

    fun clearBasket() {
        val listId = activeId ?: return
        vm.clearBasket(listId) { removed ->
            if (removed.isEmpty()) return@clearBasket
            scope.showUndo(
                snackbar,
                resources.getQuantityString(R.plurals.b100_shop_basket_emptied, removed.size, removed.size),
                resources.getString(R.string.action_undo),
            ) { vm.restoreItems(removed) }
        }
    }

    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()
    val listState = rememberLazyListState()
    val fabExpanded by remember { androidx.compose.runtime.derivedStateOf { listState.firstVisibleItemIndex == 0 } }

    Scaffold(
        modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
        topBar = {
            LargeTopAppBar(
                title = { Text(stringResource(R.string.shopping_title)) },
                scrollBehavior = scrollBehavior,
                actions = {
                    IconButton(onClick = { showFridge = true }) {
                        Icon(Icons.Outlined.PhotoCamera, stringResource(R.string.b105_fridge_button))
                    }
                    IconButton(onClick = { showTemplates = true }) {
                        Icon(Icons.Outlined.LibraryAdd, stringResource(R.string.shopping_from_template))
                    }
                    Box {
                        IconButton(onClick = { menu = true }) { Icon(Icons.Outlined.MoreVert, stringResource(R.string.action_more)) }
                        DropdownMenu(menu, onDismissRequest = { menu = false }) {
                            DropdownMenuItem(
                                text = { Text(stringResource(R.string.shopping_manage_templates)) },
                                leadingIcon = { Icon(Icons.Outlined.ViewAgenda, null) },
                                onClick = { menu = false; nav.openTemplates() },
                            )
                            DropdownMenuItem(
                                text = { Text(stringResource(R.string.nav_settings)) },
                                leadingIcon = { Icon(Icons.Outlined.Settings, null) },
                                onClick = { menu = false; nav.openSettings() },
                            )
                        }
                    }
                },
            )
        },
        floatingActionButton = {
            if (!lists.isNullOrEmpty()) {
                val fabInteraction = remember { MutableInteractionSource() }
                ExtendedFloatingActionButton(
                    text = { Text(stringResource(R.string.shopping_new_list)) },
                    icon = { Icon(Icons.Outlined.Add, null) },
                    expanded = fabExpanded,
                    onClick = { creating = true },
                    interactionSource = fabInteraction,
                    // Explicit label: TalkBack does not always see the text of an extended FAB.
                    modifier = Modifier.pressScale(fabInteraction, pressedScale = 0.97f).fabLabel(R.string.shopping_new_list),
                )
            }
        },
    ) { padding ->
        val current = lists
        if (current == null) {
            Box(Modifier.fillMaxSize().padding(padding))
        } else {
            LazyColumn(
                state = listState,
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(
                    start = 16.dp, end = 16.dp, top = padding.calculateTopPadding() + 4.dp,
                    bottom = padding.calculateBottomPadding() + 96.dp,
                ),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                item(key = "ai-actions") {
                    AiQuickActions(
                        actions = listOf(
                            R.string.ai_action_aisles to R.string.ai_action_aisles_prompt,
                            R.string.ai104_chip_week_shop to R.string.ai104_chip_week_shop_prompt,
                            R.string.ai_action_missing to R.string.ai_action_missing_prompt,
                        ),
                        onAsk = { nav.openAi(it) },
                        modifier = Modifier.animateItem().staggeredEntrance(0),
                    )
                }
                item(key = "quick-add") {
                    QuickAddBar(
                        text = entry,
                        onTextChange = { entry = it },
                        onSubmit = ::submitEntry,
                        listName = active?.list?.name ?: stringResource(R.string.ai_default_shopping_list),
                        modifier = Modifier.animateItem().staggeredEntrance(1),
                    )
                }
                if (current.size > 1) {
                    item(key = "list-picker") {
                        Row(
                            Modifier.animateItem().staggeredEntrance(2).fillMaxWidth().horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            current.forEach { row ->
                                val chipInteraction = remember { MutableInteractionSource() }
                                FilterChip(
                                    selected = row.list.id == activeId,
                                    onClick = { selectedId = row.list.id },
                                    interactionSource = chipInteraction,
                                    label = { Text(row.list.name, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                                    modifier = Modifier.heightIn(min = 48.dp).pressScale(chipInteraction),
                                )
                            }
                        }
                    }
                }
                if (active != null) {
                    item(key = "active-header") {
                        val headerInteraction = remember { MutableInteractionSource() }
                        Row(
                            Modifier
                                .animateItem()
                                .fillMaxWidth()
                                .pressScale(headerInteraction, pressedScale = 0.99f)
                                .clip(MaterialTheme.shapes.large)
                                .clickable(interactionSource = headerInteraction, indication = ripple()) { nav.openShoppingList(active.list.id) }
                                .heightIn(min = 48.dp)
                                .padding(horizontal = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Box(Modifier.size(12.dp).clip(CircleShape).background(listColor(active.list.color)))
                            Spacer(Modifier.width(10.dp))
                            Text(
                                active.list.name,
                                style = MaterialTheme.typography.titleMedium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f),
                            )
                            if (grouped.total > 0) {
                                Text(
                                    stringResource(R.string.b100_shop_progress, grouped.inCart.size, grouped.total),
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                Spacer(Modifier.width(4.dp))
                            }
                            Icon(
                                Icons.AutoMirrored.Outlined.KeyboardArrowRight, null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
                when {
                    current.isEmpty() -> item(key = "empty") {
                        EmptyState(
                            modifier = Modifier.animateItem(),
                            title = stringResource(R.string.shopping_empty_title),
                            message = stringResource(R.string.shopping_empty_message),
                            illustration = R.drawable.ic_cart,
                            action = {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Button(onClick = { creating = true }, modifier = Modifier.heightIn(min = 48.dp)) {
                                        Icon(Icons.Outlined.Add, null, Modifier.size(18.dp))
                                        Spacer(Modifier.width(8.dp))
                                        Text(stringResource(R.string.shopping_new_list))
                                    }
                                    if (templates.isNotEmpty()) {
                                        Spacer(Modifier.height(8.dp))
                                        OutlinedButton(onClick = { showTemplates = true }, modifier = Modifier.heightIn(min = 48.dp)) {
                                            Icon(Icons.Outlined.LibraryAdd, null, Modifier.size(18.dp))
                                            Spacer(Modifier.width(8.dp))
                                            Text(stringResource(R.string.shopping_from_template))
                                        }
                                    }
                                }
                            },
                        )
                    }
                    activeItems == null -> Unit // first item query still running; keep the area blank
                    grouped.total == 0 -> item(key = "list-empty") {
                        Text(
                            stringResource(R.string.b100_shop_list_empty),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.animateItem().padding(horizontal = 8.dp, vertical = 4.dp),
                        )
                    }
                    else -> {
                        item(key = "h-to-buy") {
                            SectionHeader(stringResource(R.string.b100_shop_to_buy), Modifier.animateItem(), count = toBuy.size)
                        }
                        if (toBuy.isEmpty()) {
                            item(key = "all-in-basket") {
                                Text(
                                    stringResource(R.string.b100_shop_all_in_basket),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.animateItem().padding(horizontal = 8.dp),
                                )
                            }
                        }
                        items(toBuy, key = { it.id }) { item ->
                            HomeShoppingItemRow(
                                item = item,
                                onToggle = { vm.setChecked(item, !item.checked) },
                                onQuantity = { vm.setQuantity(item, it) },
                                modifier = Modifier.animateItem(),
                            )
                        }
                        if (grouped.inCart.isNotEmpty()) {
                            item(key = "h-basket") {
                                SectionHeader(
                                    stringResource(R.string.b100_shop_in_basket),
                                    Modifier.animateItem(),
                                    count = grouped.inCart.size,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    trailing = {
                                        TextButton(onClick = ::clearBasket, modifier = Modifier.heightIn(min = 48.dp)) {
                                            Icon(Icons.Outlined.DeleteSweep, null, Modifier.size(18.dp))
                                            Spacer(Modifier.width(6.dp))
                                            Text(stringResource(R.string.b100_shop_empty_basket))
                                        }
                                    },
                                )
                            }
                            items(grouped.inCart, key = { it.id }) { item ->
                                HomeShoppingItemRow(
                                    item = item,
                                    onToggle = { vm.setChecked(item, !item.checked) },
                                    onQuantity = { vm.setQuantity(item, it) },
                                    modifier = Modifier.animateItem(),
                                )
                            }
                        }
                    }
                }
                if (current.isNotEmpty()) {
                    item(key = "h-lists") {
                        SectionHeader(stringResource(R.string.b100_shop_your_lists), Modifier.animateItem(), count = current.size)
                    }
                    items(current, key = { "list-${it.list.id}" }) { row ->
                        ShoppingListCard(
                            row = row,
                            onOpen = { nav.openShoppingList(row.list.id) },
                            onEdit = { editingId = row.list.id },
                            onDuplicate = {
                                vm.duplicate(row.list.id, resources.getString(R.string.shopping_copy_name, row.list.name)) { newId ->
                                    scope.showAction(snackbar, resources.getString(R.string.shopping_duplicated), resources.getString(R.string.action_open)) {
                                        nav.openShoppingList(newId)
                                    }
                                }
                            },
                            onDelete = { deletingId = row.list.id },
                            modifier = Modifier.animateItem(),
                        )
                    }
                }
            }
        }
    }

    if (showFridge) {
        FridgePhotoDialog(
            settings = fridgeSettings,
            onDismiss = { showFridge = false },
            onAdd = { names ->
                showFridge = false
                vm.addFridgeItems(activeId, resources.getString(R.string.ai_default_shopping_list), names) { added, listName ->
                    scope.showMessage(snackbar, resources.getString(R.string.b105_fridge_added, added, listName))
                }
            },
        )
    }
    if (creating) {
        ListEditorDialog(
            title = stringResource(R.string.shopping_new_list),
            confirmLabel = stringResource(R.string.shopping_create),
            initialName = "",
            initialColor = (lists?.size ?: 0) % paletteSize(),
            onConfirm = { name, color -> vm.create(name, color) { nav.openShoppingList(it) } },
            onDismiss = { creating = false },
        )
    }
    editingId?.let { id ->
        val list = lists?.firstOrNull { it.list.id == id }?.list
        if (list == null) {
            LaunchedEffect(id) { editingId = null }
        } else {
            ListEditorDialog(
                title = stringResource(R.string.shopping_edit_list),
                confirmLabel = stringResource(R.string.action_save),
                initialName = list.name,
                initialColor = list.color,
                onConfirm = { name, color -> vm.update(id, name, color) },
                onDismiss = { editingId = null },
            )
        }
    }
    deletingId?.let { id ->
        val name = lists?.firstOrNull { it.list.id == id }?.list?.name.orEmpty()
        ConfirmDialog(
            title = stringResource(R.string.shopping_delete_list_title),
            message = stringResource(R.string.shopping_delete_list_message, name),
            confirmLabel = stringResource(R.string.action_delete),
            onConfirm = { vm.delete(id) },
            onDismiss = { deletingId = null },
        )
    }
    if (showTemplates) {
        TemplatePickerSheet(
            title = stringResource(R.string.shopping_from_template),
            emptyMessage = stringResource(R.string.shopping_no_templates),
            templates = templates,
            onPick = { t -> vm.fromTemplate(t) { nav.openShoppingList(it) } },
            onManage = { nav.openTemplates() },
            onDismiss = { showTemplates = false },
        )
    }
}

/** Fast entry at the top of the screen: type, tap + (or the keyboard action), keep shopping. */
@Composable
private fun QuickAddBar(text: String, onTextChange: (String) -> Unit, onSubmit: () -> Unit, listName: String, modifier: Modifier = Modifier) {
    Row(modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        OutlinedTextField(
            value = text,
            onValueChange = onTextChange,
            placeholder = { Text(stringResource(R.string.b100_shop_quick_hint), maxLines = 1, overflow = TextOverflow.Ellipsis) },
            singleLine = true,
            shape = MaterialTheme.shapes.large,
            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences, imeAction = ImeAction.Done),
            keyboardActions = KeyboardActions(onDone = { onSubmit() }),
            modifier = Modifier.weight(1f).heightIn(min = 56.dp),
        )
        Spacer(Modifier.width(8.dp))
        val addInteraction = remember { MutableInteractionSource() }
        Button(
            onClick = onSubmit,
            enabled = text.isNotBlank(),
            interactionSource = addInteraction,
            shape = MaterialTheme.shapes.large,
            modifier = Modifier.heightIn(min = 56.dp).widthIn(min = 56.dp).pressScale(addInteraction, pressedScale = 0.94f),
        ) {
            Icon(Icons.Outlined.Add, stringResource(R.string.b100_shop_quick_add, listName))
        }
    }
}

/**
 * One item of the active list. The aisle pill comes from the persisted category; the −/+ stepper only
 * appears when the free-text quantity is a whole number, otherwise the quantity is shown as text.
 */
@Composable
private fun HomeShoppingItemRow(
    item: ShoppingItemEntity,
    onToggle: () -> Unit,
    onQuantity: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val muted = MaterialTheme.colorScheme.onSurfaceVariant
    val intQuantity = item.quantity.trim().toIntOrNull()?.takeIf { it > 0 }
    Surface(
        shape = MaterialTheme.shapes.large,
        color = if (item.checked) MaterialTheme.colorScheme.surfaceContainerLowest else MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = modifier.fillMaxWidth(),
    ) {
        Row(
            Modifier.heightIn(min = 64.dp).padding(start = 4.dp, end = 8.dp, top = 6.dp, bottom = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            TaskCheckbox(checked = item.checked, onToggle = onToggle, priority = 0, contentDescription = item.name)
            Column(Modifier.weight(1f)) {
                Text(
                    item.name,
                    style = MaterialTheme.typography.bodyLarge,
                    color = if (item.checked) muted else MaterialTheme.colorScheme.onSurface,
                    textDecoration = if (item.checked) TextDecoration.LineThrough else null,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(4.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    val aisle = categoryLabel(item.category)
                    val aisleDescription = stringResource(R.string.b100_shop_aisle, aisle)
                    Surface(
                        color = MaterialTheme.colorScheme.secondaryContainer,
                        shape = CircleShape,
                        modifier = Modifier.semantics { contentDescription = aisleDescription },
                    ) {
                        Text(
                            aisle,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                            maxLines = 1,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                        )
                    }
                    if (item.note.isNotBlank()) {
                        Spacer(Modifier.width(8.dp))
                        Text(
                            item.note,
                            style = MaterialTheme.typography.bodySmall,
                            color = muted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
            Spacer(Modifier.width(4.dp))
            if (intQuantity != null) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    val minusInteraction = remember { MutableInteractionSource() }
                    IconButton(
                        onClick = { onQuantity(intQuantity - 1) },
                        enabled = intQuantity > 1,
                        interactionSource = minusInteraction,
                        modifier = Modifier.size(48.dp).pressScale(minusInteraction, pressedScale = 0.9f),
                    ) {
                        Icon(Icons.Outlined.Remove, stringResource(R.string.b100_shop_decrease, item.name))
                    }
                    val quantityText = if (item.unit.isBlank()) intQuantity.toString() else "$intQuantity ${item.unit}"
                    val quantityDescription = stringResource(R.string.b100_shop_quantity, item.name, quantityText)
                    Text(
                        quantityText,
                        style = MaterialTheme.typography.labelLarge,
                        maxLines = 1,
                        textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                        modifier = Modifier.widthIn(min = 28.dp)
                            .semantics { contentDescription = quantityDescription },
                    )
                    val plusInteraction = remember { MutableInteractionSource() }
                    IconButton(
                        onClick = { onQuantity(intQuantity + 1) },
                        enabled = intQuantity < 999,
                        interactionSource = plusInteraction,
                        modifier = Modifier.size(48.dp).pressScale(plusInteraction, pressedScale = 0.9f),
                    ) {
                        Icon(Icons.Outlined.Add, stringResource(R.string.b100_shop_increase, item.name))
                    }
                }
            } else {
                val qty = ShoppingLogic.quantityLabel(item.quantity, item.unit)
                if (qty.isNotEmpty()) {
                    Surface(color = MaterialTheme.colorScheme.tertiaryContainer, shape = CircleShape) {
                        Text(
                            qty,
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onTertiaryContainer,
                            maxLines = 1,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ShoppingListCard(
    row: ShoppingListWithCounts,
    onOpen: () -> Unit,
    onEdit: () -> Unit,
    onDuplicate: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val color = listColor(row.list.color)
    val inCart = row.total - row.remaining
    val progress = rememberAnimatedFraction(if (row.total == 0) 0f else inCart.toFloat() / row.total, label = "listProgress")
    val allDone = row.total > 0 && row.remaining == 0
    var menu by remember { mutableStateOf(false) }

    val cardInteraction = remember { MutableInteractionSource() }
    Surface(
        onClick = onOpen,
        interactionSource = cardInteraction,
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = modifier.fillMaxWidth().pressScale(cardInteraction, pressedScale = 0.99f),
    ) {
        Column(Modifier.padding(start = 16.dp, top = 12.dp, bottom = 14.dp, end = 4.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    Modifier.size(44.dp).clip(CircleShape).background(color.copy(alpha = 0.16f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        if (allDone) Icons.Outlined.CheckCircle else Icons.Outlined.ShoppingCart,
                        null, tint = color, modifier = Modifier.size(22.dp),
                    )
                }
                Spacer(Modifier.width(14.dp))
                Column(Modifier.weight(1f).semantics(mergeDescendants = true) {}) {
                    Text(
                        row.list.name,
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        when {
                            row.total == 0 -> stringResource(R.string.shopping_card_empty)
                            allDone -> stringResource(R.string.shopping_card_all_done)
                            else -> pluralStringResource(R.plurals.shopping_card_remaining, row.remaining, row.remaining, row.total)
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = if (allDone) color else MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Box {
                    IconButton(onClick = { menu = true }, modifier = Modifier.size(48.dp)) {
                        Icon(Icons.Outlined.MoreVert, stringResource(R.string.shopping_list_options, row.list.name))
                    }
                    DropdownMenu(menu, onDismissRequest = { menu = false }) {
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.shopping_edit_list)) },
                            leadingIcon = { Icon(Icons.Outlined.Edit, null) },
                            onClick = { menu = false; onEdit() },
                        )
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.action_duplicate)) },
                            leadingIcon = { Icon(Icons.Outlined.ContentCopy, null) },
                            onClick = { menu = false; onDuplicate() },
                        )
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.action_delete)) },
                            leadingIcon = { Icon(Icons.Outlined.Delete, null) },
                            onClick = { menu = false; onDelete() },
                        )
                    }
                }
            }
            if (row.total > 0) {
                Spacer(Modifier.height(12.dp))
                LinearProgressIndicator(
                    progress = { progress },
                    color = color,
                    trackColor = color.copy(alpha = 0.15f),
                    strokeCap = StrokeCap.Round,
                    gapSize = 0.dp,
                    drawStopIndicator = {},
                    modifier = Modifier.fillMaxWidth().padding(end = 12.dp).height(6.dp),
                )
            }
        }
    }
}
